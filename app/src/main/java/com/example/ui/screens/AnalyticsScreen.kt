package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MonetizationConfig
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MonetizationViewModel
import java.util.Locale

@Composable
fun AnalyticsScreen(
    viewModel: MainViewModel,
    monetizationViewModel: MonetizationViewModel? = null,
    onPlayVideoInFeed: (String) -> Unit
) {
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val creatorState by viewModel.currentCreatorState.collectAsStateWithLifecycle()
    val config = monetizationViewModel?.configState?.collectAsStateWithLifecycle()?.value ?: MonetizationConfig()
    val promotions = (monetizationViewModel?.promotionsState?.collectAsStateWithLifecycle()?.value as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 720.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = null,
                    tint = PeacockCyan,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "Creator Performance",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Views, engagement rate & video analytics",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when (val state = videosState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SaffronFlame)
                    }
                }
                is UiState.Error -> {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val myVideos = remember(state.data, viewModel.currentUserId) {
                        state.data.filter { it.creatorId == viewModel.currentUserId }
                    }
                    val totalViews = remember(myVideos) { myVideos.sumOf { it.viewsCount } }
                    val totalLikes = remember(myVideos) { myVideos.sumOf { it.likesCount } }
                    val totalComments = remember(myVideos) { myVideos.sumOf { it.commentsCount } }
                    val totalShares = remember(myVideos) { myVideos.sumOf { it.sharesCount } }
                    val engagementRate = remember(totalViews, totalLikes, totalComments, totalShares) {
                        if (totalViews <= 0L) 0.0
                        else ((totalLikes + totalComments + totalShares).toDouble() / totalViews.toDouble()) * 100.0
                    }
                    val followers = (creatorState as? UiState.Success)?.data?.followersCount ?: 0L

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiStatCard(
                                    title = "Total Views",
                                    value = formatCompactCount(totalViews),
                                    icon = Icons.Filled.Visibility,
                                    accent = SaffronFlame,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiStatCard(
                                    title = "Total Likes",
                                    value = formatCompactCount(totalLikes),
                                    icon = Icons.Filled.Favorite,
                                    accent = ElectricCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiStatCard(
                                    title = "Comments",
                                    value = formatCompactCount(totalComments),
                                    icon = Icons.AutoMirrored.Filled.Comment,
                                    accent = PeacockCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiStatCard(
                                    title = "Shares",
                                    value = formatCompactCount(totalShares),
                                    icon = Icons.Filled.Share,
                                    accent = RoyalGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Overall Engagement Rate",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${myVideos.size} videos • ${formatCompactCount(followers)} followers",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = PeacockCyan
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f%%", engagementRate),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = PeacockCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (monetizationViewModel != null) {
                            item {
                                val estimatedRewardInr = ((totalViews.toDouble() / 1000.0) * config.estimatedRpmInr.toDouble()).toLong()
                                val activeBoosts = promotions.count { it.status == "active" }
                                val pendingBoosts = promotions.count { it.status == "pending_payment" || it.status == "pending_review" }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KpiStatCard(
                                        title = "Est. Rewards (Pending)",
                                        value = "₹$estimatedRewardInr",
                                        icon = Icons.Filled.MonetizationOn,
                                        accent = RoyalGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    KpiStatCard(
                                        title = "Boost Activity",
                                        value = "$activeBoosts Active / $pendingBoosts Pend.",
                                        icon = Icons.Filled.RocketLaunch,
                                        accent = PeacockCyan,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (myVideos.isNotEmpty()) {
                            item {
                                PerformanceChartCard(videos = myVideos.take(6))
                            }
                        }

                        item {
                            Text(
                                text = "Video Breakdown (${myVideos.size})",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (myVideos.isEmpty()) {
                            item {
                                Surface(
                                    color = MidnightElevated,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Upload your first short video in Create to see views, likes, comments, shares, and engagement statistics here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        } else {
                            items(myVideos, key = { it.id }) { video ->
                                VideoAnalyticsRow(
                                    video = video,
                                    onPlay = { onPlayVideoInFeed(video.id) },
                                    onDelete = { viewModel.deleteMyVideo(video.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PerformanceChartCard(videos: List<ShortVideo>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Recent Videos Reach (Views vs Interactions)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = SaffronFlame, label = "Views")
                LegendDot(color = PeacockCyan, label = "Likes + Comments + Shares")
            }
            Spacer(modifier = Modifier.height(14.dp))

            val maxVal = remember(videos) {
                videos.maxOfOrNull { maxOf(it.viewsCount, it.likesCount + it.commentsCount + it.sharesCount) }
                    ?.coerceAtLeast(1L) ?: 1L
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val count = videos.size.coerceAtLeast(1)
                val groupWidth = size.width / count
                val barWidth = (groupWidth * 0.28f).coerceAtMost(28.dp.toPx())
                val gap = 4.dp.toPx()

                videos.forEachIndexed { index, v ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val viewsRatio = (v.viewsCount.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                    val engCount = v.likesCount + v.commentsCount + v.sharesCount
                    val engRatio = (engCount.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)

                    val viewsH = size.height * viewsRatio
                    val engH = size.height * engRatio

                    drawRoundRect(
                        color = SaffronFlame,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - viewsH),
                        size = Size(barWidth, viewsH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = PeacockCyan,
                        topLeft = Offset(centerX + gap / 2f, size.height - engH),
                        size = Size(barWidth, engH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VideoAnalyticsRow(
    video: ShortVideo,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = SaffronFlame.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play video",
                        tint = SaffronFlame
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = video.caption,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatCompactCount(video.viewsCount)} views • ${formatCompactCount(video.likesCount)} likes • ${formatCompactCount(video.commentsCount)} comments • ${formatCompactCount(video.sharesCount)} shares",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "Engagement: %.1f%%", video.engagementRatePercent()),
                    style = MaterialTheme.typography.labelSmall,
                    color = PeacockCyan
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_video_${video.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete video",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
