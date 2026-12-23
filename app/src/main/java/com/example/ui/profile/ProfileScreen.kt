package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.HangoutEvent
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.location.DeviceLocation
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutCoralSoft
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    eventsState: UiState<List<HangoutEvent>>,
    rsvpIds: Set<String>,
    bookmarkIds: Set<String>,
    joinedGroupCount: Int,
    onEditPassions: () -> Unit,
    onEventClick: (HangoutEvent) -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (displayName: String, city: String, onDone: () -> Unit) -> Unit = { _, _, onDone -> onDone() },
    isLocating: Boolean = false,
    onRequestCurrentLocation: ((DeviceLocation) -> Unit) -> Unit = {},
    isGuest: Boolean = false,
    userEmail: String = "",
    isPasswordLinked: Boolean = false,
    onPasswordActionComplete: (message: String) -> Unit = {},
    onSendResetEmail: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenDeleteAccount: (() -> Unit)? = null,
    onSignInWithGoogle: (() -> Unit)? = null,
) {
    val profile = (profileState as? UiState.Success)?.data
    val allEvents = (eventsState as? UiState.Success)?.data ?: emptyList()
    val goingEvents = allEvents.filter { it.id in rsvpIds }
    val savedEvents = allEvents.filter { it.id in bookmarkIds }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showPasswordSheet by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
        ) {
            // Identity Card
            Surface(
                color = HangoutVioletSoft,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(18.dp),
                ) {
                    val photoUrl = profile?.avatarUrl
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape),
                        )
                    } else {
                        MemberAvatarCircle(
                            name = profile?.displayName ?: "Hangout Member",
                            color = HangoutViolet,
                            size = 64.dp,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Hangout Member",
                            style = MaterialTheme.typography.headlineMedium,
                            color = HangoutInk,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = profile?.city?.ifBlank { "New York" } ?: "New York",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = HangoutWhite,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showEditProfileSheet = true }
                            .testTag("edit_profile_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.edit_profile_button),
                                tint = HangoutViolet,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = HangoutViolet,
                            )
                        }
                    }
                }
            }

            // Stats Strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfileStatPill(
                    icon = Icons.Rounded.EventAvailable,
                    count = goingEvents.size,
                    label = "Going",
                    containerColor = HangoutAmberSoft,
                    modifier = Modifier.weight(1f),
                )
                ProfileStatPill(
                    icon = Icons.Rounded.Bookmark,
                    count = savedEvents.size,
                    label = "Saved",
                    containerColor = HangoutCoralSoft,
                    modifier = Modifier.weight(1f),
                )
                ProfileStatPill(
                    icon = Icons.Rounded.Groups,
                    count = joinedGroupCount,
                    label = "Groups",
                    containerColor = HangoutVioletSoft,
                    modifier = Modifier.weight(1f),
                )
            }

            // Passions section
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Your passions", style = MaterialTheme.typography.titleLarge)
                    Surface(
                        color = HangoutSurfaceSoft,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onEditPassions)
                            .testTag("edit_passions_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium, color = HangoutViolet)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (profile?.passions ?: emptyList()).forEach { passion ->
                        Surface(
                            color = HangoutVioletSoft,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = passion,
                                style = MaterialTheme.typography.labelLarge,
                                color = HangoutViolet,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // Upcoming RSVPs
            if (goingEvents.isNotEmpty()) {
                Text("Your upcoming hangouts", style = MaterialTheme.typography.titleLarge)
                goingEvents.forEach { evt ->
                    MiniEventRow(event = evt, onClick = { onEventClick(evt) })
                }
            }

            // Saved bookmarks
            if (savedEvents.isNotEmpty()) {
                Text("Saved for later", style = MaterialTheme.typography.titleLarge)
                savedEvents.forEach { evt ->
                    MiniEventRow(event = evt, onClick = { onEventClick(evt) })
                }
            }

            Spacer(Modifier.height(8.dp))

            AccountSignInCard(
                userEmail = userEmail,
                passwordLinked = isPasswordLinked,
                isGuest = isGuest,
                onOpenPasswordSheet = { showPasswordSheet = true },
                onSendResetEmail = onSendResetEmail,
            )

            Surface(
                color = HangoutSurfaceSoft,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HangoutOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenPrivacyPolicy)
                    .testTag("profile_privacy_policy_row"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = HangoutViolet,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.privacy_policy_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HangoutInk,
                        )
                        Text(
                            text = stringResource(R.string.privacy_policy_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (onOpenDeleteAccount != null) {
                Surface(
                    color = HangoutSurfaceSoft,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HangoutOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenDeleteAccount)
                        .testTag("profile_delete_account_row"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = HangoutCoral,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.delete_account_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = HangoutCoral,
                            )
                            Text(
                                text = stringResource(R.string.delete_account_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            if (isGuest && onSignInWithGoogle != null) {
                Button(
                    onClick = onSignInWithGoogle,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HangoutViolet,
                        contentColor = HangoutWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_profile_sign_in_button"),
                ) {
                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign in with Google to sync", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, HangoutCoral),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HangoutCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isGuest) "Exit Guest Mode" else stringResource(R.string.action_sign_out),
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showEditProfileSheet) {
        var displayName by remember(profile) {
            mutableStateOf(profile?.displayName?.ifBlank { "Hangout Member" } ?: "Hangout Member")
        }
        var city by remember(profile) {
            mutableStateOf(profile?.city?.ifBlank { "New York" } ?: "New York")
        }
        var validationError by remember { mutableStateOf<String?>(null) }

        val sheetScope = rememberCoroutineScope()
        val cityBringIntoViewRequester = remember { BringIntoViewRequester() }

        ModalBottomSheet(
            onDismissRequest = { showEditProfileSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HangoutWhite,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .testTag("edit_profile_sheet"),
            ) {
                Text(
                    text = stringResource(R.string.edit_profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = HangoutInk,
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        if (it.length <= 60) {
                            displayName = it
                            validationError = null
                        }
                    },
                    label = { Text(stringResource(R.string.display_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input"),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 60) city = it },
                    label = { Text(stringResource(R.string.city_label)) },
                    placeholder = { Text("e.g., New York") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(cityBringIntoViewRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                sheetScope.launch {
                                    delay(200)
                                    cityBringIntoViewRequester.bringIntoView()
                                }
                            }
                        }
                        .testTag("edit_profile_city_input"),
                )
                OutlinedButton(
                    onClick = {
                        onRequestCurrentLocation { loc ->
                            city = loc.areaLabel
                        }
                    },
                    enabled = !isLocating,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("edit_profile_use_location_button"),
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLocating) stringResource(R.string.locating_label) else stringResource(R.string.use_current_location),
                    )
                }
                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = HangoutCoral,
                    )
                }
                Button(
                    onClick = {
                        if (displayName.trim().isEmpty()) {
                            validationError = "Please enter your display name."
                        } else {
                            onUpdateProfile(displayName.trim(), city.trim()) {
                                showEditProfileSheet = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_button"),
                ) {
                    Text(
                        text = stringResource(R.string.save_changes),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPasswordSheet && !isGuest) {
        EmailPasswordSetupSheet(
            defaultEmail = userEmail,
            passwordLinked = isPasswordLinked,
            onDismiss = { showPasswordSheet = false },
            onSuccess = { msg ->
                showPasswordSheet = false
                onPasswordActionComplete(msg)
            },
        )
    }
}

@Composable
private fun ProfileStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = HangoutInk, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniEventRow(
    event: HangoutEvent,
    onClick: () -> Unit,
) {
    Surface(
        color = HangoutWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HangoutOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp),
        ) {
            HangoutCoverImage(
                coverKey = event.coverKey,
                coverUri = event.coverUri,
                contentDescription = event.title,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${event.dateTimeLabel} • ${event.venueName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
