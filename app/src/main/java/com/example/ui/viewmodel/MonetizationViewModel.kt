package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AuthManager
import com.example.data.firebase.MonetizationRepository
import com.example.data.model.BoostPackage
import com.example.data.model.BrandInquiry
import com.example.data.model.CreatorProfile
import com.example.data.model.MembershipPlanSpec
import com.example.data.model.MembershipSubscription
import com.example.data.model.MonetizationConfig
import com.example.data.model.PaymentTransaction
import com.example.data.model.RewardClaim
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.VideoPromotion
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
class MonetizationViewModel(
    private val repository: MonetizationRepository,
    val currentUserId: String,
    firebaseUser: FirebaseUser
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        firebaseUser.email.equals(AuthManager.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && firebaseUser.isEmailVerified
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    val configState: StateFlow<MonetizationConfig> = repository.observeMonetizationConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MonetizationConfig())

    val promotionsState: StateFlow<UiState<List<VideoPromotion>>> = _isAdmin
        .flatMapLatest { admin ->
            repository.observePromotions(currentUserId, admin)
                .map<List<VideoPromotion>, UiState<List<VideoPromotion>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("promotions", error, "Failed to load promotions")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myMembershipState: StateFlow<UiState<MembershipSubscription?>> = repository.observeMyMembership(currentUserId)
        .map<MembershipSubscription?, UiState<MembershipSubscription?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapError("membership", error, "Failed to load membership")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val adminMembershipsState: StateFlow<UiState<List<MembershipSubscription>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllMembershipsForAdmin()
                .map<List<MembershipSubscription>, UiState<List<MembershipSubscription>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("adminMemberships", error, "Failed to load memberships")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val transactionsState: StateFlow<UiState<List<PaymentTransaction>>> = _isAdmin
        .flatMapLatest { admin ->
            repository.observeTransactions(currentUserId, admin)
                .map<List<PaymentTransaction>, UiState<List<PaymentTransaction>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("transactions", error, "Failed to load transactions")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val rewardClaimsState: StateFlow<UiState<List<RewardClaim>>> = _isAdmin
        .flatMapLatest { admin ->
            repository.observeRewardClaims(currentUserId, admin)
                .map<List<RewardClaim>, UiState<List<RewardClaim>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("rewards", error, "Failed to load reward claims")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val brandInquiriesState: StateFlow<UiState<List<BrandInquiry>>> = _isAdmin
        .flatMapLatest { admin ->
            repository.observeBrandInquiries(currentUserId, admin)
                .map<List<BrandInquiry>, UiState<List<BrandInquiry>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapError("brands", error, "Failed to load brand inquiries")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun setAdminStatus(admin: Boolean) {
        _isAdmin.value = admin
    }

    fun requestBoost(creator: CreatorProfile, video: ShortVideo, pkg: BoostPackage) {
        viewModelScope.launch {
            val mode = configState.value.paymentGatewayMode
            repository.requestVideoPromotion(creator, video, pkg, mode)
                .onSuccess {
                    _messages.tryEmit("Boost request submitted (Demo / Pending Payment Integration)")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Failed to submit boost request")
                }
        }
    }

    fun requestMembership(creator: CreatorProfile, plan: MembershipPlanSpec) {
        viewModelScope.launch {
            val mode = configState.value.paymentGatewayMode
            repository.requestMembershipPlan(creator, plan, mode)
                .onSuccess {
                    _messages.tryEmit(
                        if (plan.monthlyPriceInr == 0L) "Switched to Free Creator plan"
                        else "Membership request recorded (Pending Billing Integration)"
                    )
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Failed to update membership request")
                }
        }
    }

    fun submitRewardClaim(creator: CreatorProfile, myVideos: List<ShortVideo>) {
        val cfg = configState.value
        val views = myVideos.sumOf { it.viewsCount }
        val likes = myVideos.sumOf { it.likesCount }
        if (views < cfg.minRewardViewsThreshold) {
            _messages.tryEmit("Need at least ${cfg.minRewardViewsThreshold} total views to apply for Creator Rewards.")
            return
        }
        val estimatedInr = ((views.toDouble() / 1000.0) * cfg.estimatedRpmInr.toDouble()).toLong()
        val tier = when {
            views >= 50_000L -> "Gold"
            views >= 10_000L -> "Silver"
            else -> "Rising"
        }
        viewModelScope.launch {
            repository.submitRewardClaim(creator, views, likes, estimatedInr, tier)
                .onSuccess {
                    _messages.tryEmit("Reward claim submitted for anti-fraud & admin review")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Failed to submit reward claim")
                }
        }
    }

    fun submitBrandInquiry(
        brandName: String,
        contactEmail: String,
        campaignGoal: String,
        budgetRange: String,
        brief: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.submitBrandInquiry(brandName, contactEmail, campaignGoal, budgetRange, brief)
                .onSuccess {
                    _messages.tryEmit("Brand partnership inquiry submitted!")
                    onSuccess()
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Failed to submit inquiry")
                }
        }
    }

    fun saveMonetizationConfig(config: MonetizationConfig) {
        viewModelScope.launch {
            repository.adminSaveMonetizationConfig(config)
                .onSuccess { _messages.tryEmit("Monetization & AdMob config saved") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Could not save config") }
        }
    }

    fun adminApprovePromotion(promo: VideoPromotion) {
        viewModelScope.launch {
            repository.adminUpdatePromotion(promo, "active", "verified", "Approved by admin")
                .onSuccess { _messages.tryEmit("Promotion activated") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun adminRejectPromotion(promo: VideoPromotion) {
        viewModelScope.launch {
            repository.adminUpdatePromotion(promo, "rejected", "failed", "Rejected by moderation")
                .onSuccess { _messages.tryEmit("Promotion rejected") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun adminActivateMembership(membership: MembershipSubscription) {
        viewModelScope.launch {
            repository.adminUpdateMembership(
                membership = membership,
                newStatus = "active",
                newPaymentStatus = "verified",
                adFree = membership.planId != "free",
                analyticsPro = membership.planId != "free"
            )
                .onSuccess { _messages.tryEmit("${membership.planName} activated for ${membership.userName}") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Membership update failed") }
        }
    }

    fun adminCancelMembership(membership: MembershipSubscription) {
        viewModelScope.launch {
            repository.adminUpdateMembership(
                membership = membership,
                newStatus = "cancelled",
                newPaymentStatus = "none",
                adFree = false,
                analyticsPro = false
            )
                .onSuccess { _messages.tryEmit("Membership cancelled") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Membership update failed") }
        }
    }

    fun adminUpdateReward(claim: RewardClaim, status: String, fraudStatus: String, note: String) {
        viewModelScope.launch {
            repository.adminUpdateRewardClaim(claim, status, fraudStatus, note)
                .onSuccess { _messages.tryEmit("Reward claim updated ($status)") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Reward update failed") }
        }
    }

    fun adminUpdateBrand(inquiry: BrandInquiry, status: String, note: String) {
        viewModelScope.launch {
            repository.adminUpdateBrandInquiry(inquiry, status, note)
                .onSuccess { _messages.tryEmit("Brand inquiry marked $status") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Inquiry update failed") }
        }
    }

    private fun <T> unwrapError(tag: String, error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("MonetizationVM", "$tag error", rootError)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
