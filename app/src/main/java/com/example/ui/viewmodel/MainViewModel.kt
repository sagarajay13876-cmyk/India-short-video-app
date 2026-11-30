package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.VideoRepository
import com.example.data.model.AppNotification
import com.example.data.model.ContentReport
import com.example.data.model.CreatorProfile
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.VideoComment
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: VideoRepository,
    val currentUserId: String,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    private val _viewedThisSession = MutableStateFlow<Set<String>>(emptySet())

    private val _activeCommentsVideoId = MutableStateFlow<String?>(null)
    val activeCommentsVideoId: StateFlow<String?> = _activeCommentsVideoId.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _focusedVideoId = MutableStateFlow<String?>(null)
    val focusedVideoId: StateFlow<String?> = _focusedVideoId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserAndCreatorProfile(firebaseUser)
            _isAdmin.value = repository.checkIsAdmin(firebaseUser)
        }
    }

    val videosState: StateFlow<UiState<List<ShortVideo>>> = repository.observeActiveVideos()
        .map<List<ShortVideo>, UiState<List<ShortVideo>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError("observeVideos", error, "Failed to load video feed")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val creatorsState: StateFlow<UiState<List<CreatorProfile>>> = repository.observeCreators()
        .map<List<CreatorProfile>, UiState<List<CreatorProfile>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError("observeCreators", error, "Failed to load creators")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val currentCreatorState: StateFlow<UiState<CreatorProfile?>> = repository.observeCreator(currentUserId)
        .map<CreatorProfile?, UiState<CreatorProfile?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError("observeCreator", error, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val followingIds: StateFlow<Set<String>> = repository.observeFollowingIds(currentUserId)
        .catch { error ->
            unwrapError<Set<String>>("observeFollowing", error, "Failed to load following")
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError("observeNotifications", error, "Failed to load notifications")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val commentsState: StateFlow<UiState<List<VideoComment>>> = _activeCommentsVideoId
        .flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(videoId)
                    .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapError("observeComments", error, "Failed to load comments")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    val reportsState: StateFlow<UiState<List<ContentReport>>> = _isAdmin
        .flatMapLatest { admin ->
            repository.observeReports(currentUserId, admin)
                .map<List<ContentReport>, UiState<List<ContentReport>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("observeReports", error, "Failed to load reports")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminVideosState: StateFlow<UiState<List<ShortVideo>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllVideosForAdmin()
                .map<List<ShortVideo>, UiState<List<ShortVideo>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("adminVideos", error, "Failed to load all videos")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminCreatorsState: StateFlow<UiState<List<CreatorProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllCreatorsForAdmin()
                .map<List<CreatorProfile>, UiState<List<CreatorProfile>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("adminCreators", error, "Failed to load all creators")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun setFocusedVideo(videoId: String?) {
        _focusedVideoId.value = videoId
    }

    fun onVideoDisplayed(video: ShortVideo) {
        viewModelScope.launch {
            val liked = repository.isVideoLikedByCurrentUser(video.id)
            if (liked) {
                _likedVideoIds.value = _likedVideoIds.value + video.id
            }
            if (video.id !in _viewedThisSession.value) {
                _viewedThisSession.value = _viewedThisSession.value + video.id
                repository.recordView(video)
            }
        }
    }

    fun toggleLike(video: ShortVideo) {
        val actor = currentCreatorSnapshot()
        viewModelScope.launch {
            val result = repository.toggleLike(video, actor)
            result.onSuccess { nowLiked ->
                _likedVideoIds.value = if (nowLiked) {
                    _likedVideoIds.value + video.id
                } else {
                    _likedVideoIds.value - video.id
                }
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Unable to update like")
            }
        }
    }

    fun recordShare(videoId: String) {
        viewModelScope.launch {
            repository.recordShare(videoId)
        }
    }

    fun openComments(videoId: String?) {
        _activeCommentsVideoId.value = videoId
    }

    fun postComment(video: ShortVideo, text: String) {
        val actor = currentCreatorSnapshot()
        viewModelScope.launch {
            repository.addComment(video, actor, text)
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Failed to post comment") }
        }
    }

    fun toggleFollow(targetCreator: CreatorProfile) {
        val actor = currentCreatorSnapshot()
        viewModelScope.launch {
            repository.toggleFollow(targetCreator, actor)
                .onSuccess { nowFollowing ->
                    _messages.tryEmit(
                        if (nowFollowing) "Following ${targetCreator.displayName}"
                        else "Unfollowed ${targetCreator.displayName}"
                    )
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Follow update failed") }
        }
    }

    fun uploadVideo(
        context: Context,
        pickedUri: Uri?,
        remoteUrl: String,
        caption: String,
        topic: String,
        hashtagsInput: String,
        onSuccess: (String) -> Unit
    ) {
        val creator = currentCreatorSnapshot()
        if (creator.banned) {
            _messages.tryEmit("Your account is suspended from uploading.")
            return
        }
        viewModelScope.launch {
            _isUploading.value = true
            try {
                var finalUrl = remoteUrl.trim()
                var durationSec = 20L
                if (pickedUri != null) {
                    val copied = repository.copyMediaToAppStorage(context, pickedUri, "videos", "mp4")
                    copied.onSuccess { (path, dur) ->
                        finalUrl = path
                        durationSec = dur
                    }.onFailure {
                        _messages.tryEmit("Failed to prepare selected video: ${it.localizedMessage}")
                        _isUploading.value = false
                        return@launch
                    }
                }
                val tags = hashtagsInput
                    .split(",", " ", "#")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }

                val result = repository.uploadVideo(
                    creator = creator,
                    caption = caption,
                    topic = topic,
                    hashtags = tags,
                    videoUrl = finalUrl,
                    durationSec = durationSec
                )
                result.onSuccess { videoId ->
                    _messages.tryEmit("Short video published!")
                    onSuccess(videoId)
                }.onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Publish failed")
                }
            } finally {
                _isUploading.value = false
            }
        }
    }

    fun updateProfile(
        context: Context,
        displayName: String,
        username: String,
        bio: String,
        pickedAvatarUri: Uri?,
        existingPhotoUrl: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            var photoUrl = existingPhotoUrl
            if (pickedAvatarUri != null) {
                repository.copyMediaToAppStorage(context, pickedAvatarUri, "avatars", "jpg")
                    .onSuccess { (path, _) -> photoUrl = path }
            }
            repository.updateProfile(displayName, username, bio, photoUrl)
                .onSuccess {
                    _messages.tryEmit("Profile updated")
                    onComplete()
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Could not update profile")
                }
        }
    }

    fun deleteMyVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteMyVideo(videoId)
                .onSuccess { _messages.tryEmit("Video deleted") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val list = (notificationsState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(list)
        }
    }

    fun submitReport(targetType: String, targetId: String, targetTitle: String, reason: String) {
        val reporter = currentCreatorSnapshot()
        viewModelScope.launch {
            repository.submitReport(reporter, targetType, targetId, targetTitle, reason)
                .onSuccess { _messages.tryEmit("Report submitted for admin review") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Could not submit report") }
        }
    }

    // --- Admin Actions ---
    fun adminToggleVideoStatus(video: ShortVideo) {
        val next = if (video.status == "active") "removed" else "active"
        viewModelScope.launch {
            repository.adminSetVideoStatus(video.id, next)
                .onSuccess { _messages.tryEmit("Video status set to $next") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Admin action failed") }
        }
    }

    fun adminToggleVideoFeatured(video: ShortVideo) {
        viewModelScope.launch {
            repository.adminToggleVideoFeatured(video.id, !video.featured)
                .onSuccess { _messages.tryEmit(if (!video.featured) "Video featured" else "Removed from featured") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Admin action failed") }
        }
    }

    fun adminToggleCreatorVerified(creator: CreatorProfile) {
        viewModelScope.launch {
            repository.adminSetCreatorVerified(creator.userId, !creator.verified)
                .onSuccess { _messages.tryEmit(if (!creator.verified) "Creator verified" else "Verification removed") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Admin action failed") }
        }
    }

    fun adminToggleCreatorBanned(creator: CreatorProfile) {
        viewModelScope.launch {
            repository.adminSetCreatorBanned(creator.userId, !creator.banned)
                .onSuccess { _messages.tryEmit(if (!creator.banned) "Creator suspended" else "Creator restored") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Admin action failed") }
        }
    }

    fun adminResolveReport(report: ContentReport, status: String, note: String) {
        viewModelScope.launch {
            repository.adminUpdateReportStatus(report.id, status, note)
                .onSuccess { _messages.tryEmit("Report marked $status") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Admin action failed") }
        }
    }

    private fun currentCreatorSnapshot(): CreatorProfile {
        val state = currentCreatorState.value
        if (state is UiState.Success && state.data != null) return state.data
        return CreatorProfile(
            userId = currentUserId,
            username = firebaseUser.email?.substringBefore("@")?.take(20) ?: "creator",
            displayName = firebaseUser.displayName ?: "Creator",
            photoUrl = firebaseUser.photoUrl?.toString() ?: ""
        )
    }

    private fun <T> unwrapError(tag: String, error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "$tag error", rootError)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
