package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.data.model.CreatorProfile
import com.example.data.model.MonetizationCatalog
import com.example.data.model.MonetizationConfig
import com.example.data.model.PaymentTransaction
import com.example.data.model.RewardClaim
import com.example.data.model.ShortVideo
import com.example.data.model.UiState
import com.example.ui.components.AdMobIntegrationSlotCard
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame

@Composable
fun RewardsTabContent(
    creator: CreatorProfile?,
    myVideos: List<ShortVideo>,
    config: MonetizationConfig,
    claimsState: UiState<List<RewardClaim>>,
    onSubmitClaim: () -> Unit
) {
    val totalViews = remember(myVideos) { myVideos.sumOf { it.viewsCount } }
    val totalLikes = remember(myVideos) { myVideos.sumOf { it.likesCount } }
    val threshold = config.minRewardViewsThreshold.coerceAtLeast(1L)
    val progress = (totalViews.toFloat() / threshold.toFloat()).coerceIn(0f, 1f)
    val estimatedInr = ((totalViews.toDouble() / 1000.0) * config.estimatedRpmInr.toDouble()).toLong()
    val eligible = totalViews >= threshold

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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = RoyalGold)
                        Text("Creator Rewards Dashboard", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Estimated rewards are calculated strictly from your real Firestore video views (${formatCompactCount(totalViews)} views • ${formatCompactCount(totalLikes)} likes) at ₹${config.estimatedRpmInr}/1K views. Payouts require anti-fraud review and live payout gateway integration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Estimated Reward (Demo)", style = MaterialTheme.typography.labelMedium, color = PeacockCyan)
                            Text(
                                text = "₹$estimatedInr",
                                style = MaterialTheme.typography.headlineMedium,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Eligibility Threshold", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = "${formatCompactCount(totalViews)} / ${formatCompactCount(threshold)} views",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (eligible) PeacockCyan else SaffronFlame
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = if (eligible) PeacockCyan else SaffronFlame,
                        trackColor = ObsidianBg
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = PeacockCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Anti-fraud check runs before any approval (spike & bot filtering).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onSubmitClaim,
                        enabled = creator != null && eligible,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronFlame,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_reward_claim_button")
                    ) {
                        Text(
                            if (eligible) "Apply for Reward Review (Demo)" else "Reach $threshold views to unlock"
                        )
                    }
                }
            }
        }

        item {
            Text("Your Reward Claims", style = MaterialTheme.typography.titleLarge)
        }

        when (claimsState) {
            is UiState.Loading -> item { CircularProgressIndicator(color = SaffronFlame) }
            is UiState.Error -> item { Text(claimsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (claimsState.data.isEmpty()) {
                    item {
                        Surface(
                            color = MidnightElevated,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No reward claims submitted yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(claimsState.data, key = { it.id }) { claim ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${claim.eligibilityTier} Tier • ₹${claim.estimatedRewardInr} (Est.)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalGold
                                    )
                                    Text(
                                        text = claim.status.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (claim.status == "rejected") ErrorCrimson else PeacockCyan
                                    )
                                }
                                Text(
                                    text = "${formatCompactCount(claim.eligibleViews)} views • Fraud Check: ${claim.fraudCheckStatus}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (claim.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Note: ${claim.adminNote}",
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrandsAndAdsTabContent(
    config: MonetizationConfig,
    isAdFreeMember: Boolean,
    inquiriesState: UiState<List<BrandInquiry>>,
    onSubmitInquiry: (
        brandName: String,
        contactEmail: String,
        campaignGoal: String,
        budgetRange: String,
        brief: String,
        onSuccess: () -> Unit
    ) -> Unit
) {
    var brandName by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var selectedGoal by remember { mutableStateOf(MonetizationCatalog.campaignGoals.first()) }
    var budgetRange by remember { mutableStateOf("") }
    var brief by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text("Google AdMob Integration Structure", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            AdMobIntegrationSlotCard(config = config, isAdFreeMember = isAdFreeMember)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (config.admobConnected) "AdMob Status: Configured" else "AdMob Status: Pending SDK & App ID Integration",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (config.admobConnected) PeacockCyan else RoyalGold
                    )
                    Text(
                        text = "Banner Unit: ${config.bannerAdUnitId.ifBlank { "Pending" }} • Interstitial: ${config.interstitialAdUnitId.ifBlank { "Pending" }} • Rewarded: ${config.rewardedAdUnitId.ifBlank { "Pending" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAdFreeMember) {
                        Text(
                            text = "Your active membership disables ad placements.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PeacockCyan
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = SaffronFlame)
                        Text("Brand Partnerships & Sponsorships", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = "Partner with creators on India Short Video App for sponsored challenges, branded reels, and banner placements.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { if (it.length <= 80) brandName = it },
                        label = { Text("Brand / Agency Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brand_name_input")
                    )
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = { if (it.length <= 120) contactEmail = it },
                        label = { Text("Business Email") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brand_email_input")
                    )
                    Text("Campaign Goal", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonetizationCatalog.campaignGoals.forEach { goal ->
                            FilterChip(
                                selected = selectedGoal == goal,
                                onClick = { selectedGoal = goal },
                                label = { Text(goal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronFlame,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = budgetRange,
                        onValueChange = { if (it.length <= 50) budgetRange = it },
                        label = { Text("Estimated Budget (INR)") },
                        placeholder = { Text("e.g. ₹25,000 - ₹1,00,000") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = brief,
                        onValueChange = { if (it.length <= 400) brief = it },
                        label = { Text("Campaign Brief") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brand_brief_input")
                    )
                    Button(
                        onClick = {
                            onSubmitInquiry(brandName, contactEmail, selectedGoal, budgetRange, brief) {
                                brandName = ""
                                contactEmail = ""
                                budgetRange = ""
                                brief = ""
                            }
                        },
                        enabled = brandName.trim().length >= 2 && contactEmail.contains("@") && brief.trim().length >= 10,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronFlame, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_brand_inquiry_button")
                    ) {
                        Text("Submit Brand Inquiry")
                    }
                }
            }
        }

        item {
            Text("Submitted Brand Inquiries", style = MaterialTheme.typography.titleLarge)
        }

        when (inquiriesState) {
            is UiState.Loading -> item { CircularProgressIndicator(color = SaffronFlame) }
            is UiState.Error -> item { Text(inquiriesState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (inquiriesState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No brand partnership inquiries submitted yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(inquiriesState.data, key = { it.id }) { inquiry ->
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
                                    Text(inquiry.brandName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        inquiry.status.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PeacockCyan
                                    )
                                }
                                Text(
                                    text = "${inquiry.campaignGoal} • ${inquiry.budgetRange}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGold
                                )
                                Text(
                                    text = inquiry.brief,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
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
fun TransactionsTabContent(transactionsState: UiState<List<PaymentTransaction>>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                color = MidnightElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MidnightBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = PeacockCyan)
                    Text(
                        text = "Immutable transaction ledger. Unconnected gateways record requests as 'demo_recorded' or 'pending_integration'—never fake confirmations.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> item { CircularProgressIndicator(color = SaffronFlame) }
            is UiState.Error -> item { Text(transactionsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        Text(
                            text = "No transactions recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else {
                    items(transactionsState.data, key = { it.id }) { tx ->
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
                                    Text(
                                        text = tx.purpose.replace('_', ' ').uppercase(),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "₹${tx.amountInr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Status: ${tx.paymentStatus} • Mode: ${tx.gatewayMode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (tx.paymentStatus == "verified") PeacockCyan else SaffronFlame
                                )
                                Text(
                                    text = "Ref ID: ${tx.id.take(12)} • User: ${tx.userName}",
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
