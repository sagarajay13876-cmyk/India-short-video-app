package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.MonetizationConfig
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame

private data class PolicySection(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val points: List<String>
)

@Composable
fun PoliciesScreen(
    config: MonetizationConfig,
    onBack: () -> Unit
) {
    val sections = remember(config) {
        listOf(
            PolicySection(
                title = "Monetization Eligibility & Payout Rules",
                icon = Icons.Filled.MonetizationOn,
                accent = RoyalGold,
                points = listOf(
                    "Creator Rewards unlock after reaching at least ${config.minRewardViewsThreshold} verified views across active, original short videos.",
                    "Estimated rewards (₹${config.estimatedRpmInr} per 1,000 eligible views) are non-binding estimates until anti-fraud review and payout integration are complete.",
                    "Unconnected payment gateways or AdMob slots display 'Demo' or 'Pending Integration' and never confirm fake earnings or payments."
                )
            ),
            PolicySection(
                title = "Fraud Prevention & Anti-Abuse",
                icon = Icons.Filled.Security,
                accent = PeacockCyan,
                points = listOf(
                    "Automated and manual reviews screen for bot traffic, view-farming loops, coordinated like/share manipulation, and duplicate accounts.",
                    "All client reward claims start in 'under_review' and 'pending_review'; Firestore security rules block clients from self-approving payouts or activating memberships.",
                    "Transactions are append-only immutable records in Firestore; payment verification requires server/admin validation."
                )
            ),
            PolicySection(
                title = "Privacy & Data Protection",
                icon = Icons.Filled.Lock,
                accent = SaffronFlame,
                points = listOf(
                    "Private account records (email, transaction history, reward claims, and brand inquiries) are strictly scoped to the owner and verified admins.",
                    "Public creator profiles expose only display name, username, bio, avatar, and public engagement counters.",
                    "Media selection uses Android's zero-permission Photo Picker without requesting broad device storage access."
                )
            ),
            PolicySection(
                title = "Content Moderation & Brand Safety",
                icon = Icons.Filled.Gavel,
                accent = ElectricCoral,
                points = listOf(
                    "Videos containing hate speech, copyright infringement, spam, deceptive financial claims, or unsafe content are ineligible for Boost Video or Creator Rewards.",
                    "Any user can report videos or creators directly from the feed; verified admins can feature, remove, or suspend violating accounts.",
                    "Boost Video promotions are manually reviewed before becoming active in trending or discovery feeds."
                )
            )
        )
    }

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
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("policies_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Filled.Policy, contentDescription = null, tint = PeacockCyan)
                Column {
                    Text("Rules, Fraud & Privacy", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Platform safety, transparency & monetization standards",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(sections) { section ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(section.icon, contentDescription = null, tint = section.accent)
                                Text(section.title, style = MaterialTheme.typography.titleLarge)
                            }
                            section.points.forEach { point ->
                                Text(
                                    text = "• $point",
                                    style = MaterialTheme.typography.bodyMedium,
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
