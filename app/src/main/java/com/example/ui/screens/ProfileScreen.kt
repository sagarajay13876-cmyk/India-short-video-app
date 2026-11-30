package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.AuthManager
import com.example.data.model.CreatorProfile
import com.example.data.model.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MidnightElevated
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeacockCyan
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SaffronFlame
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    targetCreatorId: String? = null,
    onBack: (() -> Unit)? = null,
    onOpenNotifications: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenMonetization: () -> Unit = {},
    onOpenPolicies: () -> Unit = {},
    onPlayVideoInFeed: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val currentCreatorState by viewModel.currentCreatorState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val effectiveCreatorId = targetCreatorId ?: viewModel.currentUserId
    val isOwnProfile = effectiveCreatorId == viewModel.currentUserId

    val creator: CreatorProfile? = remember(effectiveCreatorId, isOwnProfile, currentCreatorState, creatorsState) {
        if (isOwnProfile) {
            (currentCreatorState as? UiState.Success)?.data
        } else {
            ((creatorsState as? UiState.Success)?.data ?: emptyList()).firstOrNull { it.userId == effectiveCreatorId }
        }
    }

    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            val videos = (videosState as? UiState.Success)?.data?.filter { it.creatorId == effectiveCreatorId } ?: emptyList()

            if (creator == null && currentCreatorState is UiState.Loading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SaffronFlame)
                }
            } else {
                val profile = creator ?: CreatorProfile(
                    userId = effectiveCreatorId,
                    username = "creator",
                    displayName = "Creator"
                )
                val isFollowing = effectiveCreatorId in followingIds

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(span = { GridItemSpan(3) }) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onBack != null) {
                                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                } else {
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PeacockCyan
                                    )
                                }

                                if (isOwnProfile) {
                                    Row {
                                        IconButton(
                                            onClick = onOpenNotifications,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("profile_notifications_button")
                                        ) {
                                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
                                        }
                                        IconButton(
                                            onClick = {
                                                AuthManager.signOut(credentialManager, scope)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("sign_out_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            CreatorAvatar(
                                photoUrl = profile.photoUrl,
                                displayName = profile.displayName,
                                size = 86.dp,
                                verified = profile.verified
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                if (profile.verified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified creator",
                                        tint = PeacockCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (profile.bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProfileCounter("Followers", formatCompactCount(profile.followersCount))
                                ProfileCounter("Following", formatCompactCount(profile.followingCount))
                                ProfileCounter("Views", formatCompactCount(profile.totalViews))
                                ProfileCounter("Likes", formatCompactCount(profile.totalLikes))
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (isOwnProfile) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showEditDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("edit_profile_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Edit Profile")
                                    }

                                    if (isAdmin) {
                                        Button(
                                            onClick = onOpenAdminPanel,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RoyalGold,
                                                contentColor = ObsidianBg
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_admin_panel_button")
                                        ) {
                                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Admin Panel", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onOpenMonetization,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SaffronFlame,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_monetization_button")
                                    ) {
                                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Monetization", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = onOpenPolicies,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_policies_profile_button")
                                    ) {
                                        Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rules & Safety")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.toggleFollow(profile) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFollowing) MidnightElevated else SaffronFlame
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(48.dp)
                                ) {
                                    Text(if (isFollowing) "Following" else "Follow Creator")
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "Videos (${videos.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }

                    if (videos.isEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Surface(
                                color = MidnightElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No videos published yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(videos, key = { it.id }) { video ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MidnightElevated),
                                modifier = Modifier
                                    .height(155.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onPlayVideoInFeed(video.id) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(SaffronFlame.copy(alpha = 0.28f), ElectricCoral.copy(alpha = 0.22f))
                                            )
                                        )
                                        .padding(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play video",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .align(Alignment.Center)
                                    )
                                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                        Text(
                                            text = video.caption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatCompactCount(video.viewsCount)} views",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PeacockCyan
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

    if (showEditDialog && creator != null) {
        EditProfileDialog(
            creator = creator,
            onDismiss = { showEditDialog = false },
            onSave = { displayName, username, bio, avatarUri ->
                viewModel.updateProfile(
                    context = context,
                    displayName = displayName,
                    username = username,
                    bio = bio,
                    pickedAvatarUri = avatarUri,
                    existingPhotoUrl = creator.photoUrl,
                    onComplete = { showEditDialog = false }
                )
            }
        )
    }
}

@Composable
private fun ProfileCounter(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditProfileDialog(
    creator: CreatorProfile,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, avatarUri: Uri?) -> Unit
) {
    var displayName by remember { mutableStateOf(creator.displayName) }
    var username by remember { mutableStateOf(creator.username) }
    var bio by remember { mutableStateOf(creator.bio) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Creator Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CreatorAvatar(
                        photoUrl = pickedAvatarUri?.toString() ?: creator.photoUrl,
                        displayName = displayName.ifBlank { "C" },
                        size = 52.dp
                    )
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text("Change Photo")
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 30) username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 200) bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, username, bio, pickedAvatarUri) },
                enabled = displayName.trim().isNotEmpty() && username.trim().length >= 2
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
