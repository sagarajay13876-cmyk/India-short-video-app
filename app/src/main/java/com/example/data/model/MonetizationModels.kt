package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class VideoPromotion(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val videoId: String = "",
    val videoCaption: String = "",
    val packageName: String = "Starter Boost",
    val targetBudgetInr: Long = 199L,
    val targetImpressions: Long = 2500L,
    val deliveredImpressions: Long = 0L,
    val status: String = "pending_payment",
    val paymentStatus: String = "demo_pending",
    val transactionId: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MembershipSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val planId: String = "free",
    val planName: String = "Free Creator",
    val monthlyPriceInr: Long = 0L,
    val status: String = "inactive",
    val paymentStatus: String = "none",
    val transactionId: String = "",
    val adFreeEnabled: Boolean = false,
    val analyticsProEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val purpose: String = "video_promotion",
    val referenceId: String = "",
    val amountInr: Long = 0L,
    val currency: String = "INR",
    val gatewayMode: String = "demo_pending",
    val paymentStatus: String = "pending_integration",
    val gatewayReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardClaim(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val eligibleViews: Long = 0L,
    val eligibleLikes: Long = 0L,
    val estimatedRewardInr: Long = 0L,
    val eligibilityTier: String = "Rising",
    val status: String = "pending_review",
    val fraudCheckStatus: String = "under_review",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BrandInquiry(
    @DocumentId val id: String = "",
    val submitterId: String = "",
    val brandName: String = "",
    val contactEmail: String = "",
    val campaignGoal: String = "Sponsored Challenges",
    val budgetRange: String = "",
    val brief: String = "",
    val status: String = "submitted",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonetizationConfig(
    @DocumentId val id: String = "",
    val configId: String = "global",
    val admobConnected: Boolean = false,
    val admobAppId: String = "",
    val bannerAdUnitId: String = "",
    val interstitialAdUnitId: String = "",
    val rewardedAdUnitId: String = "",
    val adsEnabled: Boolean = false,
    val feedAdFrequency: Long = 5L,
    val paymentGatewayMode: String = "demo_pending",
    val paymentConnected: Boolean = false,
    val minRewardViewsThreshold: Long = 1000L,
    val estimatedRpmInr: Long = 45L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BoostPackage(
    val name: String,
    val budgetInr: Long,
    val targetImpressions: Long,
    val tagline: String
)

data class MembershipPlanSpec(
    val planId: String,
    val planName: String,
    val monthlyPriceInr: Long,
    val perks: List<String>
)

object MonetizationCatalog {
    val boostPackages = listOf(
        BoostPackage("Starter Boost", 199L, 2500L, "Ideal for new talent & regional reach"),
        BoostPackage("City Spotlight", 499L, 7500L, "Boost across metro trending feeds"),
        BoostPackage("National Reach", 1499L, 25000L, "Priority discovery across India")
    )

    val membershipPlans = listOf(
        MembershipPlanSpec(
            planId = "free",
            planName = "Free Creator",
            monthlyPriceInr = 0L,
            perks = listOf("Unlimited short video uploads", "Standard analytics", "Ad-supported feed")
        ),
        MembershipPlanSpec(
            planId = "creator_plus",
            planName = "Creator Plus",
            monthlyPriceInr = 149L,
            perks = listOf("Ad-free viewing (when ads live)", "Priority Boost Video review", "Audience breakdown insights")
        ),
        MembershipPlanSpec(
            planId = "pro_studio",
            planName = "Pro Studio",
            monthlyPriceInr = 399L,
            perks = listOf("All Creator Plus perks", "Brand collab priority listing", "Verified badge fast-track review")
        )
    )

    val campaignGoals = listOf(
        "Sponsored Challenges",
        "Creator Collabs",
        "In-Feed Branded Reels",
        "Banner Sponsorship"
    )
}
