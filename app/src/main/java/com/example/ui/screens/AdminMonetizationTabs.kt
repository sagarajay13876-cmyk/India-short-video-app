package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.BrandInquiry
import com.example.data.model.MembershipSubscription
import com.example.data.model.MonetizationConfig
import com.example.data.model.PaymentTransaction
import com.example.data.model.RewardClaim
import com.example.data.model.UiState
import com.example.data.model.VideoPromotion
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame

@Composable
fun AdminPromotionsList(
    state: UiState<List<VideoPromotion>>,
    onApprove: (VideoPromotion) -> Unit,
    onReject: (VideoPromotion) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text(
                    text = "No video promotion requests yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.data, key = { it.id }) { promo ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${promo.packageName} • ₹${promo.targetBudgetInr}", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                    Text(promo.status.uppercase(), style = MaterialTheme.typography.labelMedium, color = PeacockCyan)
                                }
                                Text(promo.videoCaption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "Creator: ${promo.creatorName} • Payment: ${promo.paymentStatus}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (promo.status == "pending_payment" || promo.status == "pending_review") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onApprove(promo) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Activate") }
                                        OutlinedButton(
                                            onClick = { onReject(promo) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Reject") }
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
fun AdminMembershipsList(
    state: UiState<List<MembershipSubscription>>,
    onActivate: (MembershipSubscription) -> Unit,
    onCancel: (MembershipSubscription) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text(
                    text = "No membership requests yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.data, key = { it.userId }) { sub ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${sub.userName} • ${sub.planName}", style = MaterialTheme.typography.titleMedium)
                                    Text("₹${sub.monthlyPriceInr}/mo", style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                                }
                                Text(
                                    text = "Status: ${sub.status} • Payment: ${sub.paymentStatus} • Ad-Free: ${sub.adFreeEnabled}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PeacockCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onActivate(sub) },
                                        colors = ButtonDefaults.buttonColors(containerColor = PeacockCyan, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Activate") }
                                    OutlinedButton(
                                        onClick = { onCancel(sub) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Cancel") }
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
fun AdminRewardsList(
    state: UiState<List<RewardClaim>>,
    onUpdateReward: (RewardClaim, String, String, String) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = SaffronFlame)
        }
        is UiState.Error -> Text(state.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                Text(
                    text = "No creator reward claims to review.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(state.data, key = { it.id }) { claim ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${claim.creatorName} (${claim.eligibilityTier})", style = MaterialTheme.typography.titleMedium)
                                    Text("₹${claim.estimatedRewardInr} Est.", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                                }
                                Text(
                                    text = "${formatCompactCount(claim.eligibleViews)} views • Status: ${claim.status} • Fraud: ${claim.fraudCheckStatus}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PeacockCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onUpdateReward(claim, "approved", "passed", "Anti-fraud check passed") },
                                        colors = ButtonDefaults.buttonColors(containerColor = PeacockCyan, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Approve") }
                                    Button(
                                        onClick = { onUpdateReward(claim, "paid_demo", "passed", "Marked paid (demo ledger)") },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Demo Paid") }
                                    OutlinedButton(
                                        onClick = { onUpdateReward(claim, "rejected", "flagged", "Flagged during anti-fraud check") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Flag", color = ErrorCrimson) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAdMobAndOwnerTab(
    config: MonetizationConfig,
    brandInquiriesState: UiState<List<BrandInquiry>>,
    transactionsState: UiState<List<PaymentTransaction>>,
    onSaveConfig: (MonetizationConfig) -> Unit,
    onUpdateBrand: (BrandInquiry, String, String) -> Unit
) {
    var admobAppId by remember(config.admobAppId) { mutableStateOf(config.admobAppId) }
    var bannerId by remember(config.bannerAdUnitId) { mutableStateOf(config.bannerAdUnitId) }
    var interstitialId by remember(config.interstitialAdUnitId) { mutableStateOf(config.interstitialAdUnitId) }
    var rewardedId by remember(config.rewardedAdUnitId) { mutableStateOf(config.rewardedAdUnitId) }
    var admobConnected by remember(config.admobConnected) { mutableStateOf(config.admobConnected) }
    var adsEnabled by remember(config.adsEnabled) { mutableStateOf(config.adsEnabled) }
    var frequencyText by remember(config.feedAdFrequency) { mutableStateOf(config.feedAdFrequency.toString()) }
    var gatewayMode by remember(config.paymentGatewayMode) { mutableStateOf(config.paymentGatewayMode) }
    var paymentConnected by remember(config.paymentConnected) { mutableStateOf(config.paymentConnected) }
    var thresholdText by remember(config.minRewardViewsThreshold) { mutableStateOf(config.minRewardViewsThreshold.toString()) }
    var rpmText by remember(config.estimatedRpmInr) { mutableStateOf(config.estimatedRpmInr.toString()) }

    val inquiries = (brandInquiriesState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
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
                    Text("AdMob & Payment Gateway Settings", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                    OutlinedTextField(
                        value = admobAppId,
                        onValueChange = { if (it.length <= 120) admobAppId = it },
                        label = { Text("AdMob App ID (optional until live)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bannerId,
                        onValueChange = { if (it.length <= 120) bannerId = it },
                        label = { Text("Banner Ad Unit ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = interstitialId,
                        onValueChange = { if (it.length <= 120) interstitialId = it },
                        label = { Text("Interstitial Ad Unit ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rewardedId,
                        onValueChange = { if (it.length <= 120) rewardedId = it },
                        label = { Text("Rewarded Ad Unit ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("AdMob Connected", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = admobConnected, onCheckedChange = { admobConnected = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Ad Slots", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = frequencyText,
                            onValueChange = { frequencyText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Ad Freq (1-20)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { thresholdText = it.filter { c -> c.isDigit() }.take(7) },
                            label = { Text("Reward Views Min") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rpmText,
                            onValueChange = { rpmText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("RPM (₹)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Gateway Mode", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("demo_pending", "razorpay_pending", "play_billing_pending").forEach { mode ->
                            FilterChip(
                                selected = gatewayMode == mode,
                                onClick = { gatewayMode = mode },
                                label = { Text(mode) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronFlame,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Payment Gateway Connected", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = paymentConnected, onCheckedChange = { paymentConnected = it })
                    }
                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    admobAppId = admobAppId,
                                    bannerAdUnitId = bannerId,
                                    interstitialAdUnitId = interstitialId,
                                    rewardedAdUnitId = rewardedId,
                                    admobConnected = admobConnected,
                                    adsEnabled = adsEnabled,
                                    feedAdFrequency = (frequencyText.toLongOrNull() ?: 5L).coerceIn(1L, 20L),
                                    paymentGatewayMode = gatewayMode,
                                    paymentConnected = paymentConnected,
                                    minRewardViewsThreshold = (thresholdText.toLongOrNull() ?: 1000L).coerceIn(100L, 1_000_000L),
                                    estimatedRpmInr = (rpmText.toLongOrNull() ?: 45L).coerceIn(1L, 500L)
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_monetization_config_button")
                    ) {
                        Text("Save Owner Monetization Config", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("Brand Partnership Inquiries (${inquiries.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(inquiries, key = { it.id }) { inquiry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(inquiry.brandName, style = MaterialTheme.typography.titleMedium)
                        Text(inquiry.status.uppercase(), style = MaterialTheme.typography.labelMedium, color = PeacockCyan)
                    }
                    Text("${inquiry.contactEmail} • ${inquiry.campaignGoal} • ${inquiry.budgetRange}", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                    Text(inquiry.brief, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (inquiry.status == "submitted" || inquiry.status == "in_discussion") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onUpdateBrand(inquiry, "approved", "Approved for campaign setup") },
                                colors = ButtonDefaults.buttonColors(containerColor = PeacockCyan, contentColor = ObsidianBg),
                                modifier = Modifier.weight(1f)
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { onUpdateBrand(inquiry, "declined", "Declined by owner") },
                                modifier = Modifier.weight(1f)
                            ) { Text("Decline") }
                        }
                    }
                }
            }
        }

        item {
            Text("Recent Transactions (${transactions.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(transactions.take(15), key = { it.id }) { tx ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.userName} • ${tx.purpose}", style = MaterialTheme.typography.labelLarge)
                        Text("${tx.paymentStatus} (${tx.gatewayMode})", style = MaterialTheme.typography.labelSmall, color = PeacockCyan)
                    }
                    Text("₹${tx.amountInr}", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                }
            }
        }
    }
}
