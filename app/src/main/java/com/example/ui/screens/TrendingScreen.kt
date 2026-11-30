package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppTopics
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.AdMobIntegrationSlotCard
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MonetizationViewModel

@Composable
fun TrendingScreen(
    viewModel: MainViewModel,
    monetizationViewModel: MonetizationViewModel? = null,
    onOpenSearch: () -> Unit,
    onPlayVideoInFeed: (String) -> Unit,
    onOpenCreator: (String) -> Unit
) {
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val config = monetizationViewModel?.configState?.collectAsStateWithLifecycle()?.value
    val myMembership = (monetizationViewModel?.myMembershipState?.collectAsStateWithLifecycle()?.value as? UiState.Success)?.data
    val isAdFreeMember = myMembership?.status == "active" && myMembership.adFreeEnabled
    var selectedTopic by remember { mutableStateOf("All") }
    val topics = remember { listOf("All") + AppTopics.all }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Whatshot,
                        contentDescription = null,
                        tint = SaffronFlame,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "Trending Across India",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Ranked by views, likes & shares",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("trending_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(topics) { topic ->
                    val selected = selectedTopic == topic
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTopic = topic },
                        label = { Text(topic) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronFlame,
                            selectedLabelColor = Color.White
                        )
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
                    val ranked = remember(state.data, selectedTopic) {
                        state.data
                            .filter { selectedTopic == "All" || it.topic.equals(selectedTopic, ignoreCase = true) }
                            .sortedByDescending { it.trendingScore() }
                    }
                    if (ranked.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No trending videos in $selectedTopic yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            itemsIndexed(ranked, key = { _, v -> v.id }) { index, video ->
                                TrendingVideoCard(
                                    rank = index + 1,
                                    video = video,
                                    onWatch = { onPlayVideoInFeed(video.id) },
                                    onOpenCreator = { onOpenCreator(video.creatorId) }
                                )
                            }
                            if (config != null && !isAdFreeMember) {
                                item {
                                    AdMobIntegrationSlotCard(
                                        config = config,
                                        isAdFreeMember = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendingVideoCard(
    rank: Int,
    video: ShortVideo,
    onWatch: () -> Unit,
    onOpenCreator: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> RoyalGold
        2 -> PeacockCyan
        3 -> ElectricCoral
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onWatch() }
            .testTag("trending_video_card_$rank")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(SaffronFlame.copy(alpha = 0.35f), ElectricCoral.copy(alpha = 0.28f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play trending video",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
                Surface(
                    color = rankColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianBg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable { onOpenCreator() }
                ) {
                    CreatorAvatar(
                        photoUrl = video.creatorPhotoUrl,
                        displayName = video.creatorDisplayName,
                        size = 28.dp,
                        showGradientRing = false
                    )
                    Text(
                        text = "@${video.creatorUsername}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PeacockCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (video.featured) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Featured spotlight",
                            tint = RoyalGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = video.caption,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MetricBadge(Icons.Filled.Visibility, formatCompactCount(video.viewsCount))
                    MetricBadge(Icons.Filled.Favorite, formatCompactCount(video.likesCount))
                    MetricBadge(Icons.Filled.Share, formatCompactCount(video.sharesCount))
                }
            }
        }
    }
}

@Composable
private fun MetricBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
