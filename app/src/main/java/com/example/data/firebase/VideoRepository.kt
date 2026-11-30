package com.example.data.firebase

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.ContentReport
import com.example.data.model.CreatorProfile
import com.example.data.model.ShortVideo
import com.example.data.model.VideoComment
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class VideoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserAndCreatorProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(120),
                    "role" to "creator",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            val creatorRef = db.collection("creators").document(uid)
            val creatorSnap = creatorRef.get().await()
            if (!creatorSnap.exists()) {
                val rawPrefix = (user.email?.substringBefore("@") ?: user.displayName ?: "creator")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .trim('_')
                    .ifBlank { "creator" }
                val username = (rawPrefix + "_" + uid.take(4)).take(30).padEnd(3, 'x')
                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Indian Creator").take(50)
                val photoUrl = (user.photoUrl?.toString() ?: "").take(500)
                val creatorPayload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to displayName,
                    "bio" to "Creating short videos on India Short Video App",
                    "photoUrl" to photoUrl,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "totalViews" to 0L,
                    "totalLikes" to 0L,
                    "verified" to false,
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                creatorRef.set(creatorPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (user.email.equals(AuthManager.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeActiveVideos(): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllVideosForAdmin(): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCreators(): Flow<List<CreatorProfile>> = flow {
        val uid = requireUserId()
        val path = "creators"
        emitAll(
            db.collection(path)
                .whereEqualTo("banned", false)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followersCount }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllCreatorsForAdmin(): Flow<List<CreatorProfile>> = flow {
        val uid = requireUserId()
        val path = "creators"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCreator(creatorId: String): Flow<CreatorProfile?> = flow {
        val uid = requireUserId()
        val path = "creators/$creatorId"
        emitAll(
            db.collection("creators").document(creatorId)
                .snapshots()
                .map { it.toObject(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/following"
        emitAll(
            db.collection("users").document(userId).collection("following")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
        val uid = requireUserId()
        val path = "videos/$videoId/comments"
        emitAll(
            db.collection("videos").document(videoId).collection("comments")
                .whereEqualTo("videoId", videoId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReports(userId: String, isAdmin: Boolean): Flow<List<ContentReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("reporterId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun isVideoLikedByCurrentUser(videoId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("videos").document(videoId).collection("likes").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun copyMediaToAppStorage(context: Context, uri: Uri, subDir: String, ext: String): Result<Pair<String, Long>> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, subDir).apply { mkdirs() }
                val destFile = File(dir, "${UUID.randomUUID()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Unable to open selected media file")

                var durationSec = 15L
                if (subDir == "videos") {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(destFile.absolutePath)
                        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15000L
                        durationSec = (ms / 1000L).coerceIn(1L, 300L)
                    } catch (e: Exception) {
                        Log.w("VideoRepository", "Could not extract duration: ${e.message}")
                    } finally {
                        retriever.release()
                    }
                }
                Result.success(Uri.fromFile(destFile).toString() to durationSec)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun uploadVideo(
        creator: CreatorProfile,
        caption: String,
        topic: String,
        hashtags: List<String>,
        videoUrl: String,
        durationSec: Long
    ): Result<String> {
        var docPath = "videos"
        return try {
            val uid = requireUserId()
            val trimmedCaption = caption.trim().take(300)
            require(trimmedCaption.isNotEmpty()) { "Caption cannot be empty." }
            val trimmedUrl = videoUrl.trim().take(1000)
            require(trimmedUrl.isNotEmpty()) { "Please select a video or enter a valid video URL." }
            val safeTopic = topic.trim().ifBlank { "Entertainment" }.take(40)
            val safeTags = hashtags.map { it.trim().removePrefix("#").take(30) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(10)
            val safeDuration = durationSec.coerceIn(1L, 300L)

            val docRef = db.collection("videos").document()
            docPath = docRef.path
            val payload = mapOf(
                "creatorId" to uid,
                "creatorUsername" to creator.username.ifBlank { "creator" }.take(30),
                "creatorDisplayName" to creator.displayName.ifBlank { "Creator" }.take(50),
                "creatorPhotoUrl" to creator.photoUrl.take(500),
                "caption" to trimmedCaption,
                "topic" to safeTopic,
                "hashtags" to safeTags,
                "videoUrl" to trimmedUrl,
                "thumbnailUrl" to "",
                "durationSec" to safeDuration,
                "viewsCount" to 0L,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "status" to "active",
                "featured" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(video: ShortVideo, actor: CreatorProfile): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val likeRef = db.collection("videos").document(video.id).collection("likes").document(uid)
        val videoRef = db.collection("videos").document(video.id)
        val creatorRef = db.collection("creators").document(video.creatorId)

        return try {
            val alreadyLiked = likeRef.get().await().exists()
            val nowLiked = !alreadyLiked
            val delta = if (nowLiked) 1L else -1L

            if (nowLiked) {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                likeRef.delete().await()
            }

            videoRef.update(
                mapOf(
                    "likesCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            try {
                creatorRef.update(
                    mapOf(
                        "totalLikes" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: Exception) {
                Log.w("VideoRepository", "Creator totalLikes update skipped: ${e.message}")
            }

            if (nowLiked && video.creatorId != uid) {
                sendNotification(
                    recipientId = video.creatorId,
                    actor = actor,
                    type = "like",
                    videoId = video.id,
                    message = "${actor.displayName.ifBlank { actor.username }} liked your video"
                )
            }
            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "videos/${video.id}/likes/$uid")
            Result.failure(e)
        }
    }

    suspend fun recordView(video: ShortVideo): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(video.id).update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            try {
                db.collection("creators").document(video.creatorId).update(
                    mapOf(
                        "totalViews" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "videos/${video.id}")
            Result.failure(e)
        }
    }

    suspend fun recordShare(videoId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "videos/$videoId")
            Result.failure(e)
        }
    }

    suspend fun addComment(video: ShortVideo, actor: CreatorProfile, text: String): Result<Unit> {
        val path = "videos/${video.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }

            val commentRef = db.collection("videos").document(video.id).collection("comments").document()
            commentRef.set(
                mapOf(
                    "videoId" to video.id,
                    "authorId" to uid,
                    "authorName" to actor.displayName.ifBlank { actor.username }.take(50),
                    "authorPhotoUrl" to actor.photoUrl.take(500),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("videos").document(video.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (video.creatorId != uid) {
                sendNotification(
                    recipientId = video.creatorId,
                    actor = actor,
                    type = "comment",
                    videoId = video.id,
                    message = "${actor.displayName.ifBlank { actor.username }} commented: \"${cleanText.take(60)}\""
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(targetCreator: CreatorProfile, currentCreator: CreatorProfile): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid == targetCreator.userId) return Result.failure(IllegalArgumentException("Cannot follow yourself"))

        val followerRef = db.collection("creators").document(targetCreator.userId).collection("followers").document(uid)
        val followingRef = db.collection("users").document(uid).collection("following").document(targetCreator.userId)
        val targetCreatorRef = db.collection("creators").document(targetCreator.userId)
        val currentCreatorRef = db.collection("creators").document(uid)

        return try {
            val alreadyFollowing = followerRef.get().await().exists()
            val nowFollowing = !alreadyFollowing
            val delta = if (nowFollowing) 1L else -1L

            if (nowFollowing) {
                followerRef.set(
                    mapOf(
                        "followerId" to uid,
                        "creatorId" to targetCreator.userId,
                        "followerName" to currentCreator.displayName.ifBlank { currentCreator.username }.take(50),
                        "followerPhotoUrl" to currentCreator.photoUrl.take(500),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                followingRef.set(
                    mapOf(
                        "creatorId" to targetCreator.userId,
                        "creatorName" to targetCreator.displayName.take(50),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                followerRef.delete().await()
                followingRef.delete().await()
            }

            targetCreatorRef.update(
                mapOf(
                    "followersCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            currentCreatorRef.update(
                mapOf(
                    "followingCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (nowFollowing) {
                sendNotification(
                    recipientId = targetCreator.userId,
                    actor = currentCreator,
                    type = "follow",
                    videoId = "",
                    message = "${currentCreator.displayName.ifBlank { currentCreator.username }} started following you"
                )
            }
            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "creators/${targetCreator.userId}/followers/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String
    ): Result<Unit> {
        var path = "creators"
        return try {
            val uid = requireUserId()
            path = "creators/$uid"
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "_").take(30)
            require(cleanUsername.length >= 2) { "Username must be at least 2 characters." }
            val cleanDisplay = displayName.trim().take(50)
            require(cleanDisplay.isNotEmpty()) { "Display name cannot be empty." }

            db.collection("creators").document(uid).update(
                mapOf(
                    "displayName" to cleanDisplay,
                    "username" to cleanUsername,
                    "bio" to bio.trim().take(200),
                    "photoUrl" to photoUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMyVideo(videoId: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "notifications"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val unread = notifications.filter { !it.read && it.id.isNotBlank() }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.forEach { n ->
                val ref = db.collection("users").document(uid).collection("notifications").document(n.id)
                batch.update(ref, mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/notifications")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        reporter: CreatorProfile,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().take(200)
            require(cleanReason.isNotEmpty()) { "Please provide a reason for reporting." }
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporter.displayName.ifBlank { reporter.username }.take(50),
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "targetTitle" to targetTitle.ifBlank { "Reported content" }.take(120),
                    "reason" to cleanReason,
                    "status" to "pending",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Panel Operations ---
    suspend fun adminSetVideoStatus(videoId: String, status: String): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleVideoFeatured(videoId: String, featured: Boolean): Result<Unit> {
        val path = "videos/$videoId"
        return try {
            requireUserId()
            db.collection("videos").document(videoId).update(
                mapOf("featured" to featured, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetCreatorVerified(creatorId: String, verified: Boolean): Result<Unit> {
        val path = "creators/$creatorId"
        return try {
            requireUserId()
            db.collection("creators").document(creatorId).update(
                mapOf("verified" to verified, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetCreatorBanned(creatorId: String, banned: Boolean): Result<Unit> {
        val path = "creators/$creatorId"
        return try {
            requireUserId()
            db.collection("creators").document(creatorId).update(
                mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: String, adminNote: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "adminNote" to adminNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotification(
        recipientId: String,
        actor: CreatorProfile,
        type: String,
        videoId: String,
        message: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("users").document(recipientId).collection("notifications").document()
                .set(
                    mapOf(
                        "recipientId" to recipientId,
                        "actorId" to uid,
                        "actorName" to actor.displayName.ifBlank { actor.username }.take(50),
                        "actorPhotoUrl" to actor.photoUrl.take(500),
                        "type" to type,
                        "videoId" to videoId.take(128),
                        "message" to message.take(250),
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (e: Exception) {
            Log.w("VideoRepository", "Notification skipped: ${e.message}")
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
