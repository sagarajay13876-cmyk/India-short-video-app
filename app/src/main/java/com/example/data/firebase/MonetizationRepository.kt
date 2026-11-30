package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.BoostPackage
import com.example.data.model.BrandInquiry
import com.example.data.model.CreatorProfile
import com.example.data.model.MembershipPlanSpec
import com.example.data.model.MembershipSubscription
import com.example.data.model.MonetizationConfig
import com.example.data.model.PaymentTransaction
import com.example.data.model.RewardClaim
import com.example.data.model.ShortVideo
import com.example.data.model.VideoPromotion
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MonetizationRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing monetization data.")
    }

    fun observeMonetizationConfig(): Flow<MonetizationConfig> = flow {
        val uid = requireUserId()
        val path = "monetization_config/global"
        emitAll(
            db.collection("monetization_config").document("global")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(MonetizationConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: MonetizationConfig()
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    emit(MonetizationConfig())
                }
        )
    }

    fun observePromotions(userId: String, isAdmin: Boolean): Flow<List<VideoPromotion>> = flow {
        val uid = requireUserId()
        val path = "promotions"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("creatorId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoPromotion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyMembership(userId: String): Flow<MembershipSubscription?> = flow {
        val uid = requireUserId()
        val path = "memberships/$userId"
        emitAll(
            db.collection("memberships").document(userId)
                .snapshots()
                .map { it.toObject(MembershipSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeAllMembershipsForAdmin(): Flow<List<MembershipSubscription>> = flow {
        val uid = requireUserId()
        val path = "memberships"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MembershipSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String, isAdmin: Boolean): Flow<List<PaymentTransaction>> = flow {
        val uid = requireUserId()
        val path = "transactions"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRewardClaims(userId: String, isAdmin: Boolean): Flow<List<RewardClaim>> = flow {
        val uid = requireUserId()
        val path = "reward_claims"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("creatorId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RewardClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBrandInquiries(userId: String, isAdmin: Boolean): Flow<List<BrandInquiry>> = flow {
        val uid = requireUserId()
        val path = "brand_inquiries"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("submitterId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BrandInquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun requestVideoPromotion(
        creator: CreatorProfile,
        video: ShortVideo,
        pkg: BoostPackage,
        gatewayMode: String
    ): Result<Unit> {
        var path = "promotions"
        return try {
            val uid = requireUserId()
            require(video.id.isNotBlank()) { "Please select a valid video." }
            require(video.status == "active") { "Only active videos can be promoted." }

            val promoRef = db.collection("promotions").document()
            val txRef = db.collection("transactions").document()
            val safeMode = gatewayMode.takeIf {
                it in listOf("demo_pending", "razorpay_pending", "play_billing_pending")
            } ?: "demo_pending"

            path = txRef.path
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to creator.displayName.ifBlank { creator.username }.take(50),
                    "purpose" to "video_promotion",
                    "referenceId" to promoRef.id,
                    "amountInr" to pkg.budgetInr,
                    "currency" to "INR",
                    "gatewayMode" to safeMode,
                    "paymentStatus" to if (safeMode == "demo_pending") "demo_recorded" else "pending_integration",
                    "gatewayReference" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            path = promoRef.path
            promoRef.set(
                mapOf(
                    "creatorId" to uid,
                    "creatorName" to creator.displayName.ifBlank { creator.username }.take(50),
                    "videoId" to video.id,
                    "videoCaption" to video.caption.ifBlank { "Short Video" }.take(200),
                    "packageName" to pkg.name,
                    "targetBudgetInr" to pkg.budgetInr,
                    "targetImpressions" to pkg.targetImpressions,
                    "deliveredImpressions" to 0L,
                    "status" to "pending_payment",
                    "paymentStatus" to if (safeMode == "demo_pending") "demo_pending" else "pending_gateway",
                    "transactionId" to txRef.id,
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

    suspend fun requestMembershipPlan(
        creator: CreatorProfile,
        plan: MembershipPlanSpec,
        gatewayMode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        var path = "memberships/$uid"
        return try {
            val memRef = db.collection("memberships").document(uid)
            val existing = memRef.get().await()

            var txId = ""
            if (plan.monthlyPriceInr > 0L) {
                val txRef = db.collection("transactions").document()
                val safeMode = gatewayMode.takeIf {
                    it in listOf("demo_pending", "razorpay_pending", "play_billing_pending")
                } ?: "demo_pending"
                path = txRef.path
                txRef.set(
                    mapOf(
                        "userId" to uid,
                        "userName" to creator.displayName.ifBlank { creator.username }.take(50),
                        "purpose" to "premium_membership",
                        "referenceId" to uid,
                        "amountInr" to plan.monthlyPriceInr,
                        "currency" to "INR",
                        "gatewayMode" to safeMode,
                        "paymentStatus" to if (safeMode == "demo_pending") "demo_recorded" else "pending_integration",
                        "gatewayReference" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                txId = txRef.id
            }

            path = memRef.path
            val targetStatus = if (plan.planId == "free") "cancelled" else "pending_verification"
            val targetPayment = if (plan.monthlyPriceInr == 0L) "none" else "demo_pending"

            if (!existing.exists()) {
                memRef.set(
                    mapOf(
                        "userId" to uid,
                        "userName" to creator.displayName.ifBlank { creator.username }.take(50),
                        "planId" to plan.planId,
                        "planName" to plan.planName,
                        "monthlyPriceInr" to plan.monthlyPriceInr,
                        "status" to targetStatus,
                        "paymentStatus" to targetPayment,
                        "transactionId" to txId,
                        "adFreeEnabled" to false,
                        "analyticsProEnabled" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                memRef.update(
                    mapOf(
                        "planId" to plan.planId,
                        "planName" to plan.planName,
                        "monthlyPriceInr" to plan.monthlyPriceInr,
                        "status" to targetStatus,
                        "paymentStatus" to targetPayment,
                        "transactionId" to txId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitRewardClaim(
        creator: CreatorProfile,
        eligibleViews: Long,
        eligibleLikes: Long,
        estimatedRewardInr: Long,
        tier: String
    ): Result<Unit> {
        var path = "reward_claims"
        return try {
            val uid = requireUserId()
            require(eligibleViews > 0L) { "Eligible views must be greater than zero to request a reward review." }
            val ref = db.collection("reward_claims").document()
            path = ref.path
            ref.set(
                mapOf(
                    "creatorId" to uid,
                    "creatorName" to creator.displayName.ifBlank { creator.username }.take(50),
                    "eligibleViews" to eligibleViews,
                    "eligibleLikes" to eligibleLikes,
                    "estimatedRewardInr" to estimatedRewardInr.coerceIn(0L, 500000L),
                    "eligibilityTier" to tier.take(30),
                    "status" to "pending_review",
                    "fraudCheckStatus" to "under_review",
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

    suspend fun submitBrandInquiry(
        brandName: String,
        contactEmail: String,
        campaignGoal: String,
        budgetRange: String,
        brief: String
    ): Result<Unit> {
        var path = "brand_inquiries"
        return try {
            val uid = requireUserId()
            require(brandName.trim().length >= 2) { "Enter a valid brand name." }
            require(contactEmail.trim().contains("@")) { "Enter a valid contact email." }
            require(brief.trim().length >= 10) { "Campaign brief must be at least 10 characters." }

            val ref = db.collection("brand_inquiries").document()
            path = ref.path
            ref.set(
                mapOf(
                    "submitterId" to uid,
                    "brandName" to brandName.trim().take(80),
                    "contactEmail" to contactEmail.trim().take(120),
                    "campaignGoal" to campaignGoal.trim().take(60),
                    "budgetRange" to budgetRange.trim().ifBlank { "Custom" }.take(50),
                    "brief" to brief.trim().take(400),
                    "status" to "submitted",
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

    // --- Admin / Owner Management ---
    suspend fun adminSaveMonetizationConfig(config: MonetizationConfig): Result<Unit> {
        val path = "monetization_config/global"
        return try {
            requireUserId()
            db.collection("monetization_config").document("global")
                .set(
                    mapOf(
                        "configId" to "global",
                        "admobConnected" to config.admobConnected,
                        "admobAppId" to config.admobAppId.trim().take(120),
                        "bannerAdUnitId" to config.bannerAdUnitId.trim().take(120),
                        "interstitialAdUnitId" to config.interstitialAdUnitId.trim().take(120),
                        "rewardedAdUnitId" to config.rewardedAdUnitId.trim().take(120),
                        "adsEnabled" to config.adsEnabled,
                        "feedAdFrequency" to config.feedAdFrequency.coerceIn(1L, 20L),
                        "paymentGatewayMode" to config.paymentGatewayMode.take(40),
                        "paymentConnected" to config.paymentConnected,
                        "minRewardViewsThreshold" to config.minRewardViewsThreshold.coerceIn(100L, 1000000L),
                        "estimatedRpmInr" to config.estimatedRpmInr.coerceIn(1L, 500L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePromotion(
        promotion: VideoPromotion,
        newStatus: String,
        newPaymentStatus: String,
        note: String
    ): Result<Unit> {
        val path = "promotions/${promotion.id}"
        return try {
            requireUserId()
            db.collection("promotions").document(promotion.id).update(
                mapOf(
                    "status" to newStatus,
                    "paymentStatus" to newPaymentStatus,
                    "adminNote" to note.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (promotion.transactionId.isNotBlank() && newPaymentStatus == "verified") {
                db.collection("transactions").document(promotion.transactionId).update(
                    mapOf(
                        "paymentStatus" to "verified",
                        "gatewayReference" to "ADMIN_REVIEWED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateMembership(
        membership: MembershipSubscription,
        newStatus: String,
        newPaymentStatus: String,
        adFree: Boolean,
        analyticsPro: Boolean
    ): Result<Unit> {
        val path = "memberships/${membership.userId}"
        return try {
            requireUserId()
            db.collection("memberships").document(membership.userId).update(
                mapOf(
                    "status" to newStatus,
                    "paymentStatus" to newPaymentStatus,
                    "adFreeEnabled" to adFree,
                    "analyticsProEnabled" to analyticsPro,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (membership.transactionId.isNotBlank() && newPaymentStatus == "verified") {
                db.collection("transactions").document(membership.transactionId).update(
                    mapOf(
                        "paymentStatus" to "verified",
                        "gatewayReference" to "ADMIN_REVIEWED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRewardClaim(
        claim: RewardClaim,
        newStatus: String,
        fraudCheckStatus: String,
        note: String
    ): Result<Unit> {
        val path = "reward_claims/${claim.id}"
        return try {
            requireUserId()
            db.collection("reward_claims").document(claim.id).update(
                mapOf(
                    "status" to newStatus,
                    "fraudCheckStatus" to fraudCheckStatus,
                    "adminNote" to note.trim().take(200),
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

    suspend fun adminUpdateBrandInquiry(
        inquiry: BrandInquiry,
        newStatus: String,
        note: String
    ): Result<Unit> {
        val path = "brand_inquiries/${inquiry.id}"
        return try {
            requireUserId()
            db.collection("brand_inquiries").document(inquiry.id).update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to note.trim().take(200),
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

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
        Log.w("MonetizationRepo", "Stream error at $path", error)
    }
}
