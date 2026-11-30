package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalViews: Long = 0L,
    val totalLikes: Long = 0L,
    val verified: Boolean = false,
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortVideo(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val creatorDisplayName: String = "",
    val creatorPhotoUrl: String = "",
    val caption: String = "",
    val topic: String = "Entertainment",
    val hashtags: List<String> = emptyList(),
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Long = 15L,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val status: String = "active",
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun trendingScore(): Double {
        return viewsCount.toDouble() + (likesCount * 3.0) + (commentsCount * 2.5) + (sharesCount * 5.0) + (if (featured) 500.0 else 0.0)
    }

    fun engagementRatePercent(): Double {
        if (viewsCount <= 0L) return 0.0
        val interactions = likesCount + commentsCount + sharesCount
        return (interactions.toDouble() / viewsCount.toDouble()) * 100.0
    }
}

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorPhotoUrl: String = "",
    val type: String = "like",
    val videoId: String = "",
    val message: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val status: String = "pending",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AppTopics {
    val all = listOf(
        "Dance",
        "Comedy",
        "Music",
        "Food",
        "Travel",
        "Tech",
        "Fitness",
        "Art",
        "Cricket",
        "Fashion"
    )
}
