package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CreatorProfile
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.ReportDialog
import com.example.ui.components.VideoPlayerBox
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenCreator: (String) -> Unit
) {
    val context = LocalContext.current
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val activeCommentsVideoId by viewModel.activeCommentsVideoId.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val focusedVideoId by viewModel.focusedVideoId.collectAsStateWithLifecycle()

    var showFollowingOnly by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var reportingVideo by remember { mutableStateOf<ShortVideo?>(null) }

    val unreadCount = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    }
    val creatorsMap = remember(creatorsState) {
        ((creatorsState as? UiState.Success)?.data ?: emptyList()).associateBy { it.userId }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        when (val state = videosState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SaffronFlame)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is UiState.Success -> {
                val filteredVideos = remember(state.data, showFollowingOnly, followingIds) {
                    if (showFollowingOnly) {
                        state.data.filter { it.creatorId in followingIds }
                    } else {
                        state.data
                    }
                }

                if (filteredVideos.isEmpty()) {
                    EmptyFeedState(
                        isFollowingTab = showFollowingOnly,
                        onSwitchToForYou = { showFollowingOnly = false },
                        onOpenUpload = onOpenUpload
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { filteredVideos.size })

                    LaunchedEffect(focusedVideoId, filteredVideos) {
                        val targetId = focusedVideoId ?: return@LaunchedEffect
                        val idx = filteredVideos.indexOfFirst { it.id == targetId }
                        if (idx >= 0) {
                            pagerState.scrollToPage(idx)
                            viewModel.setFocusedVideo(null)
                        }
                    }

                    LaunchedEffect(pagerState.currentPage, filteredVideos) {
                        val active = filteredVideos.getOrNull(pagerState.currentPage)
                        if (active != null) {
                            viewModel.onVideoDisplayed(active)
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("video_vertical_pager"),
                        key = { index -> filteredVideos[index].id }
                    ) { page ->
                        val video = filteredVideos[page]
                        val isActive = pagerState.currentPage == page
                        val creator = creatorsMap[video.creatorId]
                        val isLiked = video.id in likedIds
                        val isFollowing = video.creatorId in followingIds
                        val isSelf = video.creatorId == viewModel.currentUserId

                        VideoFeedPage(
                            video = video,
                            creator = creator,
                            isActive = isActive,
                            isMuted = isMuted,
                            isLiked = isLiked,
                            isFollowing = isFollowing,
                            isSelf = isSelf,
                            onToggleMute = { isMuted = !isMuted },
                            onToggleLike = { viewModel.toggleLike(video) },
                            onOpenComments = { viewModel.openComments(video.id) },
                            onShare = {
                                viewModel.recordShare(video.id)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Watch ${video.creatorDisplayName}'s short video on India Short Video App: \"${video.caption}\""
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Short Video"))
                            },
                            onFollow = {
                                val target = creator ?: CreatorProfile(
                                    userId = video.creatorId,
                                    username = video.creatorUsername,
                                    displayName = video.creatorDisplayName,
                                    photoUrl = video.creatorPhotoUrl
                                )
                                viewModel.toggleFollow(target)
                            },
                            onOpenCreator = { onOpenCreator(video.creatorId) },
                            onReport = { reportingVideo = video }
                        )
                    }
                }
            }
        }

        // Top floating overlay bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                    .testTag("feed_search_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search creators and videos",
                    tint = Color.White
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.4f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { showFollowingOnly = false },
                        modifier = Modifier.testTag("feed_tab_for_you")
                    ) {
                        Text(
                            text = "For You",
                            color = if (!showFollowingOnly) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (!showFollowingOnly) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    Text(text = "|", color = Color.White.copy(alpha = 0.35f))
                    TextButton(
                        onClick = { showFollowingOnly = true },
                        modifier = Modifier.testTag("feed_tab_following")
                    ) {
                        Text(
                            text = "Following",
                            color = if (showFollowingOnly) Color.White else Color.White.copy(alpha = 0.6f),
                            fontWeight = if (showFollowingOnly) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                    .testTag("feed_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = ElectricCoral) {
                                Text(unreadCount.coerceAtMost(99).toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.White
                    )
                }
            }
        }
    }

    val activeVideo = (videosState as? UiState.Success)?.data?.firstOrNull { it.id == activeCommentsVideoId }
    if (activeVideo != null) {
        CommentsBottomSheet(
            video = activeVideo,
            commentsState = commentsState,
            onDismiss = { viewModel.openComments(null) },
            onPostComment = { text -> viewModel.postComment(activeVideo, text) }
        )
    }

    reportingVideo?.let { target ->
        ReportDialog(
            targetTitle = target.caption,
            onDismiss = { reportingVideo = null },
            onSubmit = { reason ->
                viewModel.submitReport(
                    targetType = "video",
                    targetId = target.id,
                    targetTitle = target.caption,
                    reason = reason
                )
                reportingVideo = null
            }
        )
    }
}

@Composable
private fun VideoFeedPage(
    video: ShortVideo,
    creator: CreatorProfile?,
    isActive: Boolean,
    isMuted: Boolean,
    isLiked: Boolean,
    isFollowing: Boolean,
    isSelf: Boolean,
    onToggleMute: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onOpenCreator: () -> Unit,
    onReport: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        VideoPlayerBox(
            videoUrl = video.videoUrl,
            isActive = isActive,
            isMuted = isMuted,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Right engagement rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                Box(modifier = Modifier.clickable { onOpenCreator() }) {
                    CreatorAvatar(
                        photoUrl = creator?.photoUrl ?: video.creatorPhotoUrl,
                        displayName = creator?.displayName ?: video.creatorDisplayName,
                        size = 48.dp,
                        verified = creator?.verified == true
                    )
                }
                if (!isSelf) {
                    Surface(
                        color = if (isFollowing) PeacockCyan else ElectricCoral,
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(top = 38.dp)
                            .size(22.dp)
                            .clickable { onFollow() }
                            .testTag("follow_creator_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = if (isFollowing) "Unfollow" else "Follow creator",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            RailActionButton(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                label = formatCompactCount(video.likesCount),
                tint = if (isLiked) ElectricCoral else Color.White,
                contentDescription = "Like video",
                testTag = "like_video_button",
                onClick = onToggleLike
            )

            RailActionButton(
                icon = Icons.AutoMirrored.Filled.Comment,
                label = formatCompactCount(video.commentsCount),
                tint = Color.White,
                contentDescription = "Open comments",
                testTag = "comments_video_button",
                onClick = onOpenComments
            )

            RailActionButton(
                icon = Icons.Filled.Share,
                label = formatCompactCount(video.sharesCount),
                tint = Color.White,
                contentDescription = "Share video",
                testTag = "share_video_button",
                onClick = onShare
            )

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = Color.White
                )
            }

            IconButton(
                onClick = onReport,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    .testTag("report_video_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = "Report video",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Bottom left metadata overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 86.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { onOpenCreator() }
            ) {
                Text(
                    text = "@${creator?.username ?: video.creatorUsername}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (creator?.verified == true) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified",
                        tint = PeacockCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Surface(
                    color = SaffronFlame.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = video.topic,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = video.caption,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (video.hashtags.isNotEmpty()) {
                Text(
                    text = video.hashtags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelMedium,
                    color = PeacockCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${formatCompactCount(video.viewsCount)} views",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyFeedState(
    isFollowingTab: Boolean,
    onSwitchToForYou: () -> Unit,
    onOpenUpload: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_reels),
                contentDescription = "Empty short video stage",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = if (isFollowingTab) "No Followed Creators Yet" else "Your Stage Awaits",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isFollowingTab) {
                    "Follow creators from the For You feed or Search to build your personalized reel stream."
                } else {
                    "Upload your first short video with a caption and hashtags to spark the feed."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (isFollowingTab) {
                Button(
                    onClick = onSwitchToForYou,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Explore For You")
                }
            } else {
                Button(
                    onClick = onOpenUpload,
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_upload_cta")
                ) {
                    Text("Upload Short Video")
                }
            }
        }
    }
}
