package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object FeedRoute

@Serializable
object TrendingRoute

@Serializable
object UploadRoute

@Serializable
object AnalyticsRoute

@Serializable
object ProfileRoute

@Serializable
object SearchRoute

@Serializable
object NotificationsRoute

@Serializable
object AdminRoute

@Serializable
object MonetizationRoute

@Serializable
object PoliciesRoute

@Serializable
data class CreatorDetailRoute(val creatorId: String)
