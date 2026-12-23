package com.example.ui.discover

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EventAttendee
import com.example.data.model.HangoutEvent
import com.example.location.isMapsApiKeyConfigured
import com.example.location.launchDirectionsInGoogleMaps
import com.example.location.rememberUpdatedMarkerState
import com.example.location.resolveEventCoordinates
import com.example.ui.calendar.launchAddToDeviceCalendar
import com.example.ui.components.AttendeeAvatarStack
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.RatingPill
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventDetailScreen(
    event: HangoutEvent,
    attendees: List<EventAttendee>,
    currentUserId: String = "",
    currentUserName: String = "You",
    isGoing: Boolean,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleRsvp: () -> Unit,
    onToggleBookmark: () -> Unit,
    onChatWithParticipant: (EventAttendee) -> Unit = {},
    onOpenEventGroupChat: () -> Unit = {},
    onUpdateEvent: (
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        scheduledAtMillis: Long?,
        venueName: String,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, onDone -> onDone() },
    onDeleteEvent: () -> Unit = {},
) {
    val context = LocalContext.current
    val isHost = currentUserId.isNotBlank() && event.hostUid == currentUserId
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val displayedParticipants = remember(attendees, event.hostUid, event.hostName, isGoing, currentUserId, currentUserName) {
        val merged = linkedMapOf<String, EventAttendee>()
        attendees.forEach { att ->
            val key = att.userId.ifBlank { att.id }
            if (key.isNotBlank()) merged[key] = att
        }
        if (event.hostUid.isNotBlank() && !merged.containsKey(event.hostUid) && (isGoing || event.hostUid != currentUserId)) {
            val hostInitials = event.hostName.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "OR" }
            merged[event.hostUid] = EventAttendee(
                id = event.hostUid,
                userId = event.hostUid,
                displayName = event.hostName.ifBlank { "Organizer" },
                avatarInitials = hostInitials,
            )
        }
        if (isGoing && currentUserId.isNotBlank() && !merged.containsKey(currentUserId)) {
            val cleanMe = currentUserName.ifBlank { "You" }
            val myInitials = cleanMe.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "YO" }
            merged[currentUserId] = EventAttendee(
                id = currentUserId,
                userId = currentUserId,
                displayName = cleanMe,
                avatarInitials = myInitials,
            )
        }
        merged.values.toList().sortedByDescending { it.userId == currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
            ) {
                HangoutCoverImage(
                    coverKey = event.coverKey,
                    coverUri = event.coverUri,
                    contentDescription = event.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Surface(
                        color = HangoutWhite.copy(alpha = 0.92f),
                        shape = CircleShape,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("event_detail_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = HangoutInk)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = HangoutWhite.copy(alpha = 0.92f),
                            shape = CircleShape,
                        ) {
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join me at ${event.title} (${event.dateTimeLabel}) at ${event.venueName} on Hangout!",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Hangout"))
                                },
                                modifier = Modifier.testTag("event_detail_share_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = HangoutInk)
                            }
                        }
                        Surface(
                            color = HangoutWhite.copy(alpha = 0.92f),
                            shape = CircleShape,
                        ) {
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("event_detail_bookmark_button"),
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = "Save event",
                                    tint = if (isBookmarked) HangoutViolet else HangoutInk,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Surface(
                    color = HangoutVioletSoft,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = event.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = HangoutViolet,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = HangoutInk,
                )

                Spacer(Modifier.height(12.dp))

                // Host group card
                Surface(
                    color = HangoutSurfaceSoft,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Surface(
                            color = HangoutViolet,
                            shape = CircleShape,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = HangoutWhite)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hosted by ${event.groupName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Organizer: ${event.hostName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        RatingPill(rating = event.rating)
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Schedule & Venue rows
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(event.dateTimeLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutCoral, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(event.venueName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { launchAddToDeviceCalendar(context, event) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("event_detail_add_calendar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = HangoutViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.add_to_calendar),
                            color = HangoutViolet,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        onClick = { launchDirectionsInGoogleMaps(context, event) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("event_detail_directions_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            tint = HangoutCoral,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.get_directions),
                            color = HangoutInk,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (isHost) {
                        OutlinedButton(
                            onClick = { showEditSheet = true },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("event_detail_edit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = HangoutViolet,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Edit / Reschedule", color = HangoutViolet, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, HangoutCoral.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HangoutCoral),
                            modifier = Modifier.testTag("event_detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                val mapsConfigured = remember { isMapsApiKeyConfigured() }
                if (mapsConfigured) {
                    val (evLat, evLng) = remember(event.id, event.latitude, event.longitude, event.venueName) {
                        resolveEventCoordinates(event)
                    }
                    val venueLatLng = remember(evLat, evLng) { LatLng(evLat, evLng) }
                    val miniMapCamera = rememberCameraPositionState(key = "${event.id}_$evLat,$evLng") {
                        position = CameraPosition.fromLatLngZoom(venueLatLng, 14.5f)
                    }
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = HangoutSurfaceSoft,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, HangoutOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .testTag("event_detail_mini_map"),
                    ) {
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = miniMapCamera,
                            uiSettings = MapUiSettings(
                                scrollGesturesEnabled = false,
                                zoomGesturesEnabled = false,
                                tiltGesturesEnabled = false,
                                rotationGesturesEnabled = false,
                                zoomControlsEnabled = false,
                                myLocationButtonEnabled = false,
                                mapToolbarEnabled = false,
                                compassEnabled = false,
                            ),
                            onMapClick = { launchDirectionsInGoogleMaps(context, event) },
                        ) {
                            Marker(
                                state = rememberUpdatedMarkerState(position = venueLatLng),
                                title = event.venueName,
                                snippet = event.title,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text("About this hangout", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = event.description.ifBlank { "Come meet friendly locals, share stories, and enjoy a relaxed hangout together." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isGoing) stringResource(R.string.event_participants_title) else "Who's going",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (isGoing) {
                        Button(
                            onClick = onOpenEventGroupChat,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HangoutVioletSoft,
                                contentColor = HangoutViolet,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("event_group_chat_button"),
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.event_group_chat_button),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                AttendeeAvatarStack(attendeeCount = event.attendeeCount, avatarSize = 34.dp)

                if (isGoing) {
                    Spacer(Modifier.height(12.dp))
                    val palette = listOf(HangoutViolet, HangoutCoral, HangoutMint, HangoutAmber)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_participants_list"),
                    ) {
                        displayedParticipants.forEachIndexed { idx, attendee ->
                            val isSelf = currentUserId.isNotBlank() && attendee.userId == currentUserId
                            val isHost = attendee.userId == event.hostUid
                            Surface(
                                color = HangoutSurfaceSoft,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, HangoutOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("participant_row_${attendee.userId}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    MemberAvatarCircle(
                                        name = attendee.displayName,
                                        color = palette[idx % palette.size],
                                        size = 42.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = attendee.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = HangoutInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val roleLabel = when {
                                            isSelf && isHost -> "You • Organizer"
                                            isSelf -> "You • Going"
                                            isHost -> "Organizer • Going"
                                            else -> "Going"
                                        }
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelf || isHost) HangoutViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (!isSelf && attendee.userId.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onChatWithParticipant(attendee) },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("chat_participant_${attendee.userId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = HangoutViolet,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.event_chat_with_member),
                                                color = HangoutViolet,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = HangoutSurfaceSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HangoutOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_participants_locked_hint"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = HangoutViolet,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.event_participants_rsvp_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Sticky RSVP bar
        Surface(
            color = HangoutWhite,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Column {
                    Text(
                        text = "${event.attendeeCount} going",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isGoing) "Your spot is saved!" else "Spots open",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isGoing) HangoutViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onToggleRsvp,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGoing) HangoutVioletSoft else HangoutViolet,
                        contentColor = if (isGoing) HangoutViolet else HangoutWhite,
                    ),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("event_rsvp_button"),
                ) {
                    if (isGoing) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_going), fontWeight = FontWeight.Bold)
                    } else {
                        Text(stringResource(R.string.action_im_going), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EventEditorBottomSheet(
            event = event,
            onDismiss = { showEditSheet = false },
            onSave = { title, desc, cat, bucket, dateLabel, scheduledMillis, venue ->
                onUpdateEvent(title, desc, cat, bucket, dateLabel, scheduledMillis, venue) {
                    showEditSheet = false
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${event.title}?") },
            text = { Text("This removes the hangout for all attendees. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteEvent()
                    },
                    modifier = Modifier.testTag("confirm_delete_event_button"),
                ) {
                    Text("Delete", color = HangoutCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
