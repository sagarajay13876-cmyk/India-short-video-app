package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.CreatorProfile
import com.example.data.model.MembershipSubscription
import com.example.data.model.MonetizationCatalog
import com.example.data.model.MonetizationConfig
import com.example.data.model.PaymentTransaction
import com.example.data.model.RewardClaim
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.data.model.VideoPromotion
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MonetizationViewModel

@Composable
fun MonetizationHubScreen(
    mainViewModel: MainViewModel,
    monetizationViewModel: MonetizationViewModel,
    onBack: () -> Unit,
    onOpenPolicies: () -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val isAdmin by monetizationViewModel.isAdmin.collectAsStateWithLifecycle()
    val config by monetizationViewModel.configState.collectAsStateWithLifecycle()
    val creatorState by mainViewModel.currentCreatorState.collectAsStateWithLifecycle()
    val videosState by mainViewModel.videosState.collectAsStateWithLifecycle()
    val promotionsState by monetizationViewModel.promotionsState.collectAsStateWithLifecycle()
    val myMembershipState by monetizationViewModel.myMembershipState.collectAsStateWithLifecycle()
    val adminMembershipsState by monetizationViewModel.adminMembershipsState.collectAsStateWithLifecycle()
    val transactionsState by monetizationViewModel.transactionsState.collectAsStateWithLifecycle()
    val rewardClaimsState by monetizationViewModel.rewardClaimsState.collectAsStateWithLifecycle()
    val brandInquiriesState by monetizationViewModel.brandInquiriesState.collectAsStateWithLifecycle()

    val creator = (creatorState as? UiState.Success)?.data
    val allVideos = (videosState as? UiState.Success)?.data ?: emptyList()
    val myVideos = remember(allVideos, mainViewModel.currentUserId) {
        allVideos.filter { it.creatorId == mainViewModel.currentUserId }
    }
    val myMembership = (myMembershipState as? UiState.Success)?.data
    val isAdFree = myMembership?.status == "active" && myMembership.adFreeEnabled

    val tabLabels = remember(isAdmin) {
        listOf(
            if (isAdmin) "Owner" else "Overview",
            "Boost Video",
            "Premium",
            "Rewards",
            "Brands & Ads",
            "Ledger"
        )
    }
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
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("monetization_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = RoyalGold)
                    Column {
                        Text("Monetization Hub", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (config.paymentConnected) "Live Billing Configured" else "Demo & Pending Integration Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = PeacockCyan
                        )
                    }
                }
                IconButton(
                    onClick = onOpenPolicies,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_policies_button")
                ) {
                    Icon(Icons.Filled.Policy, contentDescription = "Rules, Fraud & Privacy")
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(tabLabels) { index, label ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronFlame,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("monetization_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> OwnerOverviewTab(
                    isAdmin = isAdmin,
                    config = config,
                    allVideos = allVideos,
                    myVideos = myVideos,
                    promotionsState = promotionsState,
                    myMembership = myMembership,
                    adminMembershipsState = adminMembershipsState,
                    transactionsState = transactionsState,
                    rewardClaimsState = rewardClaimsState,
                    onOpenAdminPanel = onOpenAdminPanel,
                    onOpenPolicies = onOpenPolicies
                )
                1 -> BoostVideoTab(
                    creator = creator,
                    myVideos = myVideos,
                    config = config,
                    promotionsState = promotionsState,
                    onRequestBoost = { video, pkg ->
                        if (creator != null) {
                            monetizationViewModel.requestBoost(creator, video, pkg)
                        }
                    }
                )
                2 -> PremiumMembershipTab(
                    creator = creator,
                    myMembershipState = myMembershipState,
                    config = config,
                    onSelectPlan = { plan ->
                        if (creator != null) {
                            monetizationViewModel.requestMembership(creator, plan)
                        }
                    }
                )
                3 -> RewardsTabContent(
                    creator = creator,
                    myVideos = myVideos,
                    config = config,
                    claimsState = rewardClaimsState,
                    onSubmitClaim = {
                        if (creator != null) {
                            monetizationViewModel.submitRewardClaim(creator, myVideos)
                        }
                    }
                )
                4 -> BrandsAndAdsTabContent(
                    config = config,
                    isAdFreeMember = isAdFree,
                    inquiriesState = brandInquiriesState,
                    onSubmitInquiry = monetizationViewModel::submitBrandInquiry
                )
                else -> TransactionsTabContent(transactionsState = transactionsState)
            }
        }
    }
}

@Composable
private fun OwnerOverviewTab(
    isAdmin: Boolean,
    config: MonetizationConfig,
    allVideos: List<ShortVideo>,
    myVideos: List<ShortVideo>,
    promotionsState: UiState<List<VideoPromotion>>,
    myMembership: MembershipSubscription?,
    adminMembershipsState: UiState<List<MembershipSubscription>>,
    transactionsState: UiState<List<PaymentTransaction>>,
    rewardClaimsState: UiState<List<RewardClaim>>,
    onOpenAdminPanel: () -> Unit,
    onOpenPolicies: () -> Unit
) {
    val promotions = (promotionsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val claims = (rewardClaimsState as? UiState.Success)?.data ?: emptyList()
    val adminMemberships = (adminMembershipsState as? UiState.Success)?.data ?: emptyList()

    val verifiedRevenueInr = transactions.filter { it.paymentStatus == "verified" }.sumOf { it.amountInr }
    val pendingVolumeInr = transactions.filter { it.paymentStatus != "verified" }.sumOf { it.amountInr }
    val relevantViews = if (isAdmin) allVideos.sumOf { it.viewsCount } else myVideos.sumOf { it.viewsCount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                color = MidnightElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MidnightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isAdmin) "App Owner Monetization Dashboard" else "Creator Monetization Overview",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalGold
                    )
                    Text(
                        text = "All metrics below come directly from Firestore. Payment gateways and AdMob SDK are cleanly separated and labeled as pending integration until live keys are activated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(
                    title = "Verified Revenue",
                    value = "₹$verifiedRevenueInr",
                    subtitle = if (config.paymentConnected) "Gateway Connected" else "Pending Gateway",
                    accent = PeacockCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "Demo / Pending Requests",
                    value = "₹$pendingVolumeInr",
                    subtitle = "${transactions.size} ledger entries",
                    accent = RoyalGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox(
                    title = if (isAdmin) "Platform Views" else "Your Video Views",
                    value = formatCompactCount(relevantViews),
                    subtitle = "RPM Est. ₹${config.estimatedRpmInr}/1K",
                    accent = SaffronFlame,
                    modifier = Modifier.weight(1f)
                )
                MetricBox(
                    title = "Boost Campaigns",
                    value = "${promotions.size}",
                    subtitle = "${promotions.count { it.status == "active" }} active • ${promotions.count { it.status == "pending_payment" }} pending",
                    accent = PeacockCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Integration & Operations Status", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "• Google AdMob: ${if (config.admobConnected && config.adsEnabled) "Configured" else "Pending SDK Integration (Demo slot active)"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Payment Gateway: ${if (config.paymentConnected) config.paymentGatewayMode else "Pending Integration (${config.paymentGatewayMode})"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (isAdmin) {
                            "• Memberships: ${adminMemberships.count { it.status == "active" }} active / ${adminMemberships.size} total • Reward Claims: ${claims.size}"
                        } else {
                            "• Your Plan: ${myMembership?.planName ?: "Free Creator"} (${myMembership?.status ?: "free"}) • Claims: ${claims.size}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenPolicies,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Rules & Fraud Policy")
                        }
                        if (isAdmin) {
                            Button(
                                onClick = onOpenAdminPanel,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Manage in Admin", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoostVideoTab(
    creator: CreatorProfile?,
    myVideos: List<ShortVideo>,
    config: MonetizationConfig,
    promotionsState: UiState<List<VideoPromotion>>,
    onRequestBoost: (ShortVideo, com.example.data.model.BoostPackage) -> Unit
) {
    val activeVideos = remember(myVideos) { myVideos.filter { it.status == "active" } }
    var selectedVideoId by remember(activeVideos) { mutableStateOf(activeVideos.firstOrNull()?.id ?: "") }
    var selectedPackageIndex by remember { mutableIntStateOf(0) }
    val selectedVideo = activeVideos.firstOrNull { it.id == selectedVideoId } ?: activeVideos.firstOrNull()
    val selectedPackage = MonetizationCatalog.boostPackages[selectedPackageIndex]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = SaffronFlame)
                        Text("Boost Short Video", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = if (config.paymentConnected) {
                            "Select a video and campaign tier to promote across Indian feeds."
                        } else {
                            "Payment Gateway Pending Integration: Submitting records a Demo Promotion Request and Pending Transaction for admin verification. No real charge occurs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (activeVideos.isEmpty()) {
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Upload at least one active short video first before requesting a Boost campaign.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalGold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Text("1. Choose Your Video", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeVideos, key = { it.id }) { video ->
                                FilterChip(
                                    selected = selectedVideo?.id == video.id,
                                    onClick = { selectedVideoId = video.id },
                                    label = {
                                        Text(
                                            text = video.caption.take(24),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PeacockCyan,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }

                        Text("2. Select Boost Tier", style = MaterialTheme.typography.labelLarge)
                        MonetizationCatalog.boostPackages.forEachIndexed { idx, pkg ->
                            val isSelected = selectedPackageIndex == idx
                            Surface(
                                color = if (isSelected) SaffronFlame.copy(alpha = 0.16f) else ObsidianBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (isSelected) SaffronFlame else MidnightBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPackageIndex = idx }
                                    .testTag("boost_pkg_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pkg.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "~${formatCompactCount(pkg.targetImpressions)} est. reach • ${pkg.tagline}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "₹${pkg.budgetInr}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (selectedVideo != null) {
                                    onRequestBoost(selectedVideo, selectedPackage)
                                }
                            },
                            enabled = creator != null && selectedVideo != null,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_boost_button")
                        ) {
                            Text("Request ${selectedPackage.name} (₹${selectedPackage.budgetInr} Demo)")
                        }
                    }
                }
            }
        }

        item {
            Text("Promotion Campaigns", style = MaterialTheme.typography.titleLarge)
        }

        when (promotionsState) {
            is UiState.Loading -> item { CircularProgressIndicator(color = SaffronFlame) }
            is UiState.Error -> item { Text(promotionsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (promotionsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No promotion campaigns submitted yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(promotionsState.data, key = { it.id }) { promo ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(promo.packageName, style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                    Text(promo.status.uppercase(), style = MaterialTheme.typography.labelMedium, color = PeacockCyan)
                                }
                                Text(
                                    text = promo.videoCaption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "₹${promo.targetBudgetInr} • Payment: ${promo.paymentStatus} • Target: ${formatCompactCount(promo.targetImpressions)} reach",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun PremiumMembershipTab(
    creator: CreatorProfile?,
    myMembershipState: UiState<MembershipSubscription?>,
    config: MonetizationConfig,
    onSelectPlan: (com.example.data.model.MembershipPlanSpec) -> Unit
) {
    val activeSub = (myMembershipState as? UiState.Success)?.data
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = RoyalGold)
                        Text("Creator Membership Plans", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Current Status: ${activeSub?.planName ?: "Free Creator"} (${activeSub?.status ?: "free"})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PeacockCyan
                    )
                    Text(
                        text = if (config.paymentConnected) {
                            "Manage your subscription tier below."
                        } else {
                            "Billing Pending Integration: Paid plan requests record a pending transaction for admin review without charging your card."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(MonetizationCatalog.membershipPlans, key = { it.planId }) { plan ->
            val isCurrent = activeSub?.planId == plan.planId && activeSub.status == "active"
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                border = if (isCurrent) BorderStroke(1.dp, PeacockCyan) else null,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(plan.planName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (plan.monthlyPriceInr == 0L) "Free" else "₹${plan.monthlyPriceInr}/mo",
                            style = MaterialTheme.typography.titleLarge,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    plan.perks.forEach { perk ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PeacockCyan, modifier = Modifier.size(16.dp))
                            Text(perk, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(
                        onClick = { onSelectPlan(plan) },
                        enabled = creator != null && !isCurrent,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (plan.monthlyPriceInr == 0L) MidnightBorder else SaffronFlame,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("membership_plan_${plan.planId}")
                    ) {
                        Text(
                            when {
                                isCurrent -> "Active Plan"
                                plan.monthlyPriceInr == 0L -> "Use Free Plan"
                                else -> "Request ${plan.planName} (Demo)"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
