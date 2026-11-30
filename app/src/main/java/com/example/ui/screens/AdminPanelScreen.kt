package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ContentReport
import com.example.data.model.CreatorProfile
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MonetizationViewModel

@Composable
fun AdminPanelScreen(
    viewModel: MainViewModel,
    monetizationViewModel: MonetizationViewModel,
    onBack: () -> Unit
) {
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val adminVideosState by viewModel.adminVideosState.collectAsStateWithLifecycle()
    val adminCreatorsState by viewModel.adminCreatorsState.collectAsStateWithLifecycle()
    val promotionsState by monetizationViewModel.promotionsState.collectAsStateWithLifecycle()
    val adminMembershipsState by monetizationViewModel.adminMembershipsState.collectAsStateWithLifecycle()
    val rewardClaimsState by monetizationViewModel.rewardClaimsState.collectAsStateWithLifecycle()
    val brandInquiriesState by monetizationViewModel.brandInquiriesState.collectAsStateWithLifecycle()
    val transactionsState by monetizationViewModel.transactionsState.collectAsStateWithLifecycle()
    val config by monetizationViewModel.configState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 760.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = RoyalGold
                )
                Text(
                    text = "Admin & Monetization Panel",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (!isAdmin) {
                Surface(
                    color = MidnightElevated,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Administrator Access Required",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGold
                        )
                        Text(
                            text = "Moderation and monetization controls are restricted to verified platform administrators.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MidnightElevated,
                    contentColor = SaffronFlame,
                    edgePadding = 8.dp
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Reports") },
                        modifier = Modifier.testTag("admin_tab_reports")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Videos") },
                        modifier = Modifier.testTag("admin_tab_videos")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Users") },
                        modifier = Modifier.testTag("admin_tab_users")
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Promotions") },
                        modifier = Modifier.testTag("admin_tab_promotions")
                    )
                    Tab(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        text = { Text("Memberships") },
                        modifier = Modifier.testTag("admin_tab_memberships")
                    )
                    Tab(
                        selected = selectedTab == 5,
                        onClick = { selectedTab = 5 },
                        text = { Text("Rewards") },
                        modifier = Modifier.testTag("admin_tab_rewards")
                    )
                    Tab(
                        selected = selectedTab == 6,
                        onClick = { selectedTab = 6 },
                        text = { Text("AdMob & Owner") },
                        modifier = Modifier.testTag("admin_tab_admob_owner")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> AdminReportsList(
                        state = reportsState,
                        onResolve = { report ->
                            viewModel.adminResolveReport(report, "resolved", "Reviewed and actioned by admin")
                        },
                        onDismiss = { report ->
                            viewModel.adminResolveReport(report, "dismissed", "No policy violation found")
                        }
                    )
                    1 -> AdminVideosList(
                        state = adminVideosState,
                        onToggleFeatured = { viewModel.adminToggleVideoFeatured(it) },
                        onToggleStatus = { viewModel.adminToggleVideoStatus(it) }
                    )
                    2 -> AdminCreatorsList(
                        state = adminCreatorsState,
                        onToggleVerified = { viewModel.adminToggleCreatorVerified(it) },
                        onToggleBanned = { viewModel.adminToggleCreatorBanned(it) }
                    )
                    3 -> AdminPromotionsList(
                        state = promotionsState,
                        onApprove = { monetizationViewModel.adminApprovePromotion(it) },
                        onReject = { monetizationViewModel.adminRejectPromotion(it) }
                    )
                    4 -> AdminMembershipsList(
                        state = adminMembershipsState,
                        onActivate = { monetizationViewModel.adminActivateMembership(it) },
                        onCancel = { monetizationViewModel.adminCancelMembership(it) }
                    )
                    5 -> AdminRewardsList(
                        state = rewardClaimsState,
                        onUpdateReward = monetizationViewModel::adminUpdateReward
                    )
                    else -> AdminAdMobAndOwnerTab(
                        config = config,
                        brandInquiriesState = brandInquiriesState,
                        transactionsState = transactionsState,
                        onSaveConfig = monetizationViewModel::saveMonetizationConfig,
                        onUpdateBrand = monetizationViewModel::adminUpdateBrand
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminReportsList(
    state: UiState<List<ContentReport>>,
    onResolve: (ContentReport) -> Unit,
    onDismiss: (ContentReport) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text(
                    text = "No reported content in the moderation queue.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.data, key = { it.id }) { report ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${report.targetType.uppercase()} • ${report.status.uppercase()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (report.status == "pending") RoyalGold else PeacockCyan
                                    )
                                    Text(
                                        text = "By ${report.reporterName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = report.targetTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Reason: ${report.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (report.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onResolve(report) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(" Resolve")
                                        }
                                        OutlinedButton(
                                            onClick = { onDismiss(report) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Dismiss")
                                        }
                                    }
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
private fun AdminVideosList(
    state: UiState<List<ShortVideo>>,
    onToggleFeatured: (ShortVideo) -> Unit,
    onToggleStatus: (ShortVideo) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.data, key = { it.id }) { video ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = video.caption,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${video.creatorUsername} • ${formatCompactCount(video.viewsCount)} views • Status: ${video.status}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleFeatured(video) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (video.featured) RoyalGold else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(if (video.featured) " Unfeature" else " Feature")
                                }
                                Button(
                                    onClick = { onToggleStatus(video) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (video.status == "active") ErrorCrimson else PeacockCyan,
                                        contentColor = if (video.status == "active") Color.White else ObsidianBg
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (video.status == "active") "Remove Video" else "Restore Video")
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
private fun AdminCreatorsList(
    state: UiState<List<CreatorProfile>>,
    onToggleVerified: (CreatorProfile) -> Unit,
    onToggleBanned: (CreatorProfile) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.data, key = { it.userId }) { creator ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CreatorAvatar(
                                    photoUrl = creator.photoUrl,
                                    displayName = creator.displayName,
                                    size = 42.dp,
                                    verified = creator.verified
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = creator.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "@${creator.username} • ${if (creator.banned) "SUSPENDED" else "Active"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (creator.banned) ErrorCrimson else PeacockCyan
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleVerified(creator) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = PeacockCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(if (creator.verified) " Unverify" else " Verify")
                                }
                                Button(
                                    onClick = { onToggleBanned(creator) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (creator.banned) PeacockCyan else ErrorCrimson,
                                        contentColor = if (creator.banned) ObsidianBg else Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(if (creator.banned) " Unban" else " Suspend")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
