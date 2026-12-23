package com.example.ui.guest

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.EventAttendee
import com.example.data.model.GroupMember
import com.example.data.model.HangoutEvent
import com.example.data.model.HangoutGroup
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.location.rememberLocationController
import com.example.ui.calendar.CalendarScreen
import com.example.ui.discover.DiscoverScreen
import com.example.ui.discover.EventDetailScreen
import com.example.ui.groups.GroupsScreen
import com.example.ui.messages.ChatDetailScreen
import com.example.ui.messages.MessagesScreen
import com.example.ui.passions.PassionsScreen
import com.example.ui.profile.PrivacyPolicyConfig
import com.example.ui.profile.PrivacyPolicyScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.profile.openLegalPage
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutInkMuted
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.example.ui.viewmodel.DiscoverFilters
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.util.UUID

private object GuestRoutes {
    const val DISCOVER = "guest_discover"
    const val CALENDAR = "guest_calendar"
    const val GROUPS = "guest_groups"
    const val MESSAGES = "guest_messages"
    const val PROFILE = "guest_profile"
    const val EVENT_DETAIL = "guest_event_detail"
    const val CHAT_DETAIL = "guest_chat_detail"
    const val EDIT_PASSIONS = "guest_edit_passions"
    const val PRIVACY_POLICY = "guest_privacy_policy"
}

private data class GuestDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val guestDestinations = listOf(
    GuestDestination(GuestRoutes.DISCOVER, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    GuestDestination(GuestRoutes.CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    GuestDestination(GuestRoutes.GROUPS, R.string.nav_groups, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_groups"),
    GuestDestination(GuestRoutes.MESSAGES, R.string.nav_messages, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    GuestDestination(GuestRoutes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile"),
)

private const val GUEST_UID = "guest_local"

@Composable
fun GuestHangoutShell(
    onExitGuest: () -> Unit,
    onSignInSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val events = remember {
        mutableStateListOf(
            HangoutEvent(
                id = "guest_evt_park",
                hostUid = "host_isla",
                hostName = "Isla Banks",
                title = "Hang out at the park",
                description = "Bring a picnic blanket, grab a slice, and meet warm new faces on the Great Lawn.",
                category = "Social activities",
                timeBucket = "today",
                dateTimeLabel = "Tue, Jun 10 • 11:30 AM EDT",
                venueName = "Central Park",
                mapX = 0.44,
                mapY = 0.34,
                latitude = 40.7829,
                longitude = -73.9654,
                groupId = "guest_grp_food",
                groupName = "NYC Food Fanatics",
                rating = 4.9,
                attendeeCount = 107L,
                coverKey = "picnic",
            ),
            HangoutEvent(
                id = "guest_evt_brunch",
                hostUid = "host_faye",
                hostName = "Faye Lin",
                title = "Brunch & clay",
                description = "Hand-build your own mug over pastries and espresso in our sunny ceramic studio.",
                category = "Hobbies",
                timeBucket = "tomorrow",
                dateTimeLabel = "Wed, Jun 11 • 10:30 AM EDT",
                venueName = "West Village Studio",
                mapX = 0.26,
                mapY = 0.62,
                latitude = 40.7336,
                longitude = -74.0027,
                groupId = "guest_grp_botanical",
                groupName = "Faye - Botanical Studio",
                rating = 4.8,
                attendeeCount = 24L,
                coverKey = "pottery",
            ),
            HangoutEvent(
                id = "guest_evt_hike",
                hostUid = "host_noe",
                hostName = "Noe Jones",
                title = "Golden Hour Ridge Hike",
                description = "Scenic 5-mile coastal loop followed by sunset tacos. Beginners very welcome!",
                category = "Outdoors",
                timeBucket = "weekend",
                dateTimeLabel = "Sat, Jun 14 • 4:30 PM EDT",
                venueName = "Hudson Highlands Trail",
                mapX = 0.72,
                mapY = 0.28,
                latitude = 41.4290,
                longitude = -73.9560,
                groupId = "guest_grp_runners",
                groupName = "Runners of NY",
                rating = 4.9,
                attendeeCount = 42L,
                coverKey = "hiking",
            ),
            HangoutEvent(
                id = "guest_evt_cafe",
                hostUid = "host_ava",
                hostName = "Ava Taylor",
                title = "Espresso & Sketchbook Social",
                description = "Casual courtyard table for sketching, swapping city tips, and making new friends.",
                category = "Arts & Culture",
                timeBucket = "upcoming",
                dateTimeLabel = "Sun, Jun 15 • 2:00 PM EDT",
                venueName = "SoHo Garden Cafe",
                mapX = 0.58,
                mapY = 0.72,
                latitude = 40.7233,
                longitude = -74.0030,
                groupId = "guest_grp_food",
                groupName = "NYC Food Fanatics",
                rating = 4.7,
                attendeeCount = 19L,
                coverKey = "welcome",
            ),
        )
    }

    val groups = remember {
        mutableStateListOf(
            HangoutGroup(
                id = "guest_grp_food",
                ownerUid = "host_isla",
                name = "NYC Food Fanatics",
                description = "Weekly park picnics, hidden supper clubs, and casual neighborhood bites.",
                category = "Food & Drink",
                city = "New York",
                memberCount = 248L,
                coverKey = "picnic",
            ),
            HangoutGroup(
                id = "guest_grp_botanical",
                ownerUid = "host_faye",
                name = "Faye - Botanical Studio",
                description = "Plant swaps, ceramic planter workshops, and cozy Sunday creative mornings.",
                category = "Arts & Culture",
                city = "New York",
                memberCount = 35L,
                coverKey = "pottery",
            ),
            HangoutGroup(
                id = "guest_grp_runners",
                ownerUid = "host_noe",
                name = "Runners of NY",
                description = "All-pace morning trail runs, sunset ridge hikes, and post-run iced matcha.",
                category = "Fitness",
                city = "New York",
                memberCount = 108L,
                coverKey = "hiking",
            ),
        )
    }

    val conversations = remember {
        mutableStateListOf(
            Conversation(
                id = "guest_conv_isla",
                title = "Isla Banks",
                groupChat = false,
                creatorUid = "host_isla",
                participantUids = listOf(GUEST_UID, "host_isla"),
                participantNames = listOf("Guest", "Isla Banks"),
                lastMessage = "Nice to hear from you! Are you coming to the park?",
                lastSenderUid = "host_isla",
                unreadByUids = listOf(GUEST_UID),
                avatarKey = "picnic",
                updatedAt = Timestamp.now(),
            ),
            Conversation(
                id = "guest_conv_ava",
                title = "Ava Taylor",
                groupChat = false,
                creatorUid = "host_ava",
                participantUids = listOf(GUEST_UID, "host_ava"),
                participantNames = listOf("Guest", "Ava Taylor"),
                lastMessage = "You know what to do :D",
                lastSenderUid = GUEST_UID,
                unreadByUids = emptyList(),
                avatarKey = "hiking",
                updatedAt = Timestamp.now(),
            ),
            Conversation(
                id = "guest_conv_crew",
                title = "Noe Jones, Kaya Hu, Albe Mayer",
                groupChat = true,
                creatorUid = "host_noe",
                participantUids = listOf(GUEST_UID, "host_noe", "host_kaya"),
                participantNames = listOf("Guest", "Noe Jones", "Kaya Hu"),
                lastMessage = "Guysss let's organize again!",
                lastSenderUid = "host_noe",
                unreadByUids = listOf(GUEST_UID),
                avatarKey = "welcome",
                updatedAt = Timestamp.now(),
            ),
        )
    }

    val messagesByConv = remember { mutableStateMapOf<String, List<ChatMessage>>() }
    var guestDisplayName by remember { mutableStateOf("Guest Explorer") }
    var guestPassions by remember { mutableStateOf(listOf("Social activities", "Hiking", "Ceramics")) }
    var guestCity by remember { mutableStateOf("New York") }
    var rsvpIds by remember { mutableStateOf(emptySet<String>()) }
    var bookmarkIds by remember { mutableStateOf(emptySet<String>()) }
    var joinedGroupIds by remember { mutableStateOf(setOf("guest_grp_food")) }
    var filters by remember { mutableStateOf(DiscoverFilters()) }

    fun showToast(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val locationController = rememberLocationController { msg -> showToast(msg) }

    fun launchGoogleSignIn() {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onSignInSuccess,
            onAuthError = { msg -> showToast(msg) },
            scope = scope,
            onAuthCancelled = {},
        )
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: GuestRoutes.DISCOVER
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    var activeConvId by remember { mutableStateOf<String?>(null) }

    val unreadCount = conversations.count { GUEST_UID in it.unreadByUids }
    val showChrome = currentRoute in guestDestinations.map { it.route }

    val guestProfile = UserProfile(
        id = GUEST_UID,
        userId = GUEST_UID,
        displayName = guestDisplayName,
        city = guestCity,
        passions = guestPassions,
        onboardingDone = true,
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = HangoutWhite,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = HangoutWhite,
                        tonalElevation = 6.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        guestDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (dest.route == GuestRoutes.MESSAGES && unreadCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = HangoutCoral, contentColor = HangoutWhite) {
                                                    Text(unreadCount.toString())
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = HangoutViolet,
                                    selectedTextColor = HangoutViolet,
                                    indicatorColor = HangoutVioletSoft,
                                    unselectedIconColor = HangoutInkMuted,
                                    unselectedTextColor = HangoutInkMuted,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .let { if (showChrome) it.windowInsetsPadding(WindowInsets.statusBars) else it },
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(
                        containerColor = HangoutWhite,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        guestDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (dest.route == GuestRoutes.MESSAGES && unreadCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = HangoutCoral, contentColor = HangoutWhite) {
                                                    Text(unreadCount.toString())
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = HangoutViolet,
                                    selectedTextColor = HangoutViolet,
                                    indicatorColor = HangoutVioletSoft,
                                    unselectedIconColor = HangoutInkMuted,
                                    unselectedTextColor = HangoutInkMuted,
                                ),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (showChrome) {
                        GuestModeBanner(onSignInClick = ::launchGoogleSignIn)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = GuestRoutes.DISCOVER,
                        ) {
                            composable(GuestRoutes.DISCOVER) {
                                DiscoverScreen(
                                    eventsState = UiState.Success(events.toList()),
                                    filters = filters,
                                    rsvpIds = rsvpIds,
                                    bookmarkIds = bookmarkIds,
                                    joinedGroupIds = joinedGroupIds,
                                    userPassions = guestPassions,
                                    onSearchChange = { filters = filters.copy(query = it) },
                                    onTimeBucketChange = { filters = filters.copy(timeBucket = it) },
                                    onEventTabChange = { filters = filters.copy(selectedTab = it) },
                                    onSavedOnlyChange = { filters = filters.copy(savedOnly = it) },
                                    onMatchPassionsOnlyChange = { filters = filters.copy(matchPassionsOnly = it) },
                                    onToggleMapMode = { filters = filters.copy(mapMode = !filters.mapMode) },
                                    onEventClick = { event ->
                                        selectedEventId = event.id
                                        navController.navigate(GuestRoutes.EVENT_DETAIL)
                                    },
                                    onBookmarkClick = { event ->
                                        val wasSaved = event.id in bookmarkIds
                                        bookmarkIds = if (wasSaved) bookmarkIds - event.id else bookmarkIds + event.id
                                        showToast(if (wasSaved) "Removed from saved" else "Saved locally in Guest Mode")
                                    },
                                    onCreateEvent = { title, desc, cat, bucket, date, venue, groupName, coverKey, coverUri, lat, lng, scheduledAt, onDone ->
                                        val newId = "guest_evt_${UUID.randomUUID().toString().take(8)}"
                                        events.add(
                                            0,
                                            HangoutEvent(
                                                id = newId,
                                                hostUid = GUEST_UID,
                                                hostName = guestDisplayName,
                                                title = title.trim(),
                                                description = desc.trim(),
                                                category = cat,
                                                timeBucket = bucket,
                                                dateTimeLabel = date.trim().ifEmpty { "This Weekend • 3:00 PM" },
                                                scheduledAtMillis = scheduledAt,
                                                venueName = venue.trim(),
                                                mapX = 0.5,
                                                mapY = 0.5,
                                                latitude = lat,
                                                longitude = lng,
                                                groupId = "community",
                                                groupName = groupName.trim().ifEmpty { "Hangout Guest" },
                                                rating = 5.0,
                                                attendeeCount = 1L,
                                                coverKey = coverKey,
                                                coverUri = coverUri,
                                            ),
                                        )
                                        rsvpIds = rsvpIds + newId
                                        showToast("Created locally! Sign in with Google to publish to everyone.")
                                        onDone()
                                    },
                                    profileCity = guestCity,
                                    deviceLocation = locationController.deviceLocation,
                                    isLocating = locationController.isLocating,
                                    onRequestCurrentLocation = locationController::requestLocation,
                                    onNearMeChange = { filters = filters.copy(nearMeEnabled = it) },
                                    onRadiusKmChange = { filters = filters.copy(radiusKm = it) },
                                )
                            }

                            composable(GuestRoutes.CALENDAR) {
                                CalendarScreen(
                                    eventsState = UiState.Success(events.toList()),
                                    rsvpIds = rsvpIds,
                                    profileCity = guestCity,
                                    deviceLocation = locationController.deviceLocation,
                                    isLocating = locationController.isLocating,
                                    onRequestCurrentLocation = locationController::requestLocation,
                                    onEventClick = { event ->
                                        selectedEventId = event.id
                                        navController.navigate(GuestRoutes.EVENT_DETAIL)
                                    },
                                    onCreateEvent = { title, desc, cat, bucket, date, venue, groupName, coverKey, coverUri, lat, lng, scheduledAt, onDone ->
                                        val newId = "guest_evt_${UUID.randomUUID().toString().take(8)}"
                                        events.add(
                                            0,
                                            HangoutEvent(
                                                id = newId,
                                                hostUid = GUEST_UID,
                                                hostName = guestDisplayName,
                                                title = title.trim(),
                                                description = desc.trim(),
                                                category = cat,
                                                timeBucket = bucket,
                                                dateTimeLabel = date.trim().ifEmpty { "This Weekend • 3:00 PM" },
                                                scheduledAtMillis = scheduledAt,
                                                venueName = venue.trim(),
                                                mapX = 0.5,
                                                mapY = 0.5,
                                                latitude = lat,
                                                longitude = lng,
                                                groupId = "community",
                                                groupName = groupName.trim().ifEmpty { "Hangout Guest" },
                                                rating = 5.0,
                                                attendeeCount = 1L,
                                                coverKey = coverKey,
                                                coverUri = coverUri,
                                            ),
                                        )
                                        rsvpIds = rsvpIds + newId
                                        showToast("Scheduled locally! Sign in with Google to publish to everyone.")
                                        onDone()
                                    },
                                )
                            }

                            composable(GuestRoutes.GROUPS) {
                                val demoMembers = remember(guestDisplayName) {
                                    listOf(
                                        GroupMember(id = "host_isla", userId = "host_isla", displayName = "Isla Banks", avatarInitials = "IB"),
                                        GroupMember(id = "host_noe", userId = "host_noe", displayName = "Noe Jones", avatarInitials = "NJ"),
                                        GroupMember(id = "host_ava", userId = "host_ava", displayName = "Ava Taylor", avatarInitials = "AT"),
                                    )
                                }
                                GroupsScreen(
                                    groupsState = UiState.Success(groups.toList()),
                                    eventsState = UiState.Success(events.toList()),
                                    joinedGroupIds = joinedGroupIds,
                                    currentUserId = GUEST_UID,
                                    activeGroupMembers = demoMembers,
                                    onToggleJoinGroup = { group ->
                                        val idx = groups.indexOfFirst { it.id == group.id }
                                        val wasJoined = group.id in joinedGroupIds
                                        joinedGroupIds = if (wasJoined) joinedGroupIds - group.id else joinedGroupIds + group.id
                                        if (idx >= 0) {
                                            val delta = if (wasJoined) -1L else 1L
                                            groups[idx] = group.copy(memberCount = (group.memberCount + delta).coerceAtLeast(0L))
                                        }
                                        showToast(if (wasJoined) "Left ${group.name}" else "Joined ${group.name} (local preview)")
                                    },
                                    onCreateGroup = { name, desc, cat, city, coverKey, onDone ->
                                        val newId = "guest_grp_${UUID.randomUUID().toString().take(8)}"
                                        groups.add(
                                            0,
                                            HangoutGroup(
                                                id = newId,
                                                ownerUid = GUEST_UID,
                                                ownerName = guestDisplayName,
                                                name = name.trim(),
                                                description = desc.trim(),
                                                category = cat,
                                                city = city.trim().ifEmpty { "New York" },
                                                memberCount = 1L,
                                                coverKey = coverKey,
                                            ),
                                        )
                                        joinedGroupIds = joinedGroupIds + newId
                                        showToast("Group preview created! Sign in with Google to sync.")
                                        onDone()
                                    },
                                    onUpdateGroup = { groupId, name, desc, cat, city, coverKey, onDone ->
                                        val idx = groups.indexOfFirst { it.id == groupId }
                                        if (idx >= 0) {
                                            groups[idx] = groups[idx].copy(
                                                name = name,
                                                description = desc,
                                                category = cat,
                                                city = city,
                                                coverKey = coverKey,
                                            )
                                        }
                                        showToast("Group updated (local preview)!")
                                        onDone()
                                    },
                                    onRescheduleGroup = { groupId, label, millis, onDone ->
                                        val idx = groups.indexOfFirst { it.id == groupId }
                                        if (idx >= 0) {
                                            groups[idx] = groups[idx].copy(
                                                nextSessionLabel = label,
                                                nextSessionAtMillis = millis,
                                            )
                                        }
                                        showToast("Group rescheduled (local preview)!")
                                        onDone()
                                    },
                                    onPassOrganizer = { groupId, newOwnerUid, newOwnerName, onDone ->
                                        val idx = groups.indexOfFirst { it.id == groupId }
                                        if (idx >= 0) {
                                            groups[idx] = groups[idx].copy(
                                                ownerUid = newOwnerUid,
                                                ownerName = newOwnerName,
                                            )
                                        }
                                        showToast("Passed organizer role to $newOwnerName")
                                        onDone()
                                    },
                                    onStepDownAndLeave = { group, alsoLeave, onDone ->
                                        val idx = groups.indexOfFirst { it.id == group.id }
                                        if (idx >= 0) {
                                            groups[idx] = groups[idx].copy(
                                                ownerUid = "",
                                                ownerName = "",
                                                memberCount = if (alsoLeave) (group.memberCount - 1L).coerceAtLeast(0L) else group.memberCount,
                                            )
                                        }
                                        if (alsoLeave) {
                                            joinedGroupIds = joinedGroupIds - group.id
                                        }
                                        showToast("Left ${group.name}. Any member can now become organizer.")
                                        onDone()
                                    },
                                    onClaimOrganizer = { group ->
                                        val idx = groups.indexOfFirst { it.id == group.id }
                                        val alreadyJoined = group.id in joinedGroupIds
                                        if (idx >= 0) {
                                            groups[idx] = groups[idx].copy(
                                                ownerUid = GUEST_UID,
                                                ownerName = guestDisplayName,
                                                memberCount = if (alreadyJoined) group.memberCount else group.memberCount + 1L,
                                            )
                                        }
                                        joinedGroupIds = joinedGroupIds + group.id
                                        showToast("You are now the organizer of ${group.name}!")
                                    },
                                    onDeleteGroup = { groupId, groupName, onDone ->
                                        groups.removeAll { it.id == groupId }
                                        joinedGroupIds = joinedGroupIds - groupId
                                        showToast("Deleted $groupName (local preview)")
                                        onDone()
                                    },
                                    onEventClick = { event ->
                                        selectedEventId = event.id
                                        navController.navigate(GuestRoutes.EVENT_DETAIL)
                                    },
                                )
                            }

                            composable(GuestRoutes.MESSAGES) {
                                MessagesScreen(
                                    conversationsState = UiState.Success(conversations.toList()),
                                    currentUserId = GUEST_UID,
                                    unreadCount = unreadCount,
                                    onConversationClick = { conv ->
                                        activeConvId = conv.id
                                        val idx = conversations.indexOfFirst { it.id == conv.id }
                                        if (idx >= 0) {
                                            conversations[idx] = conv.copy(unreadByUids = conv.unreadByUids - GUEST_UID)
                                        }
                                        navController.navigate(GuestRoutes.CHAT_DETAIL)
                                    },
                                    onCreateConversation = { title, initialMsg, isGroup, onDone ->
                                        val newId = "guest_conv_${UUID.randomUUID().toString().take(8)}"
                                        val text = initialMsg.trim().ifEmpty { "Hey! Excited to hang out!" }
                                        conversations.add(
                                            0,
                                            Conversation(
                                                id = newId,
                                                title = title.trim(),
                                                groupChat = isGroup,
                                                creatorUid = GUEST_UID,
                                                participantUids = listOf(GUEST_UID, "member_demo"),
                                                participantNames = listOf(guestDisplayName, title.trim()),
                                                lastMessage = text,
                                                lastSenderUid = GUEST_UID,
                                                unreadByUids = emptyList(),
                                                avatarKey = if (isGroup) "welcome" else "picnic",
                                                updatedAt = Timestamp.now(),
                                            ),
                                        )
                                        messagesByConv[newId] = listOf(
                                            ChatMessage(
                                                id = "msg_1",
                                                conversationId = newId,
                                                senderUid = GUEST_UID,
                                                senderName = guestDisplayName,
                                                text = text,
                                                participantUids = listOf(GUEST_UID, "member_demo"),
                                                createdAt = Timestamp.now(),
                                            ),
                                        )
                                        activeConvId = newId
                                        onDone()
                                        navController.navigate(GuestRoutes.CHAT_DETAIL)
                                    },
                                )
                            }

                            composable(GuestRoutes.PROFILE) {
                                ProfileScreen(
                                    profileState = UiState.Success(guestProfile),
                                    eventsState = UiState.Success(events.toList()),
                                    rsvpIds = rsvpIds,
                                    bookmarkIds = bookmarkIds,
                                    joinedGroupCount = joinedGroupIds.size,
                                    onEditPassions = { navController.navigate(GuestRoutes.EDIT_PASSIONS) },
                                    onEventClick = { event ->
                                        selectedEventId = event.id
                                        navController.navigate(GuestRoutes.EVENT_DETAIL)
                                    },
                                    onSignOut = onExitGuest,
                                    onUpdateProfile = { newName, newCity, onDone ->
                                        guestDisplayName = newName.ifBlank { "Guest Explorer" }
                                        guestCity = newCity.ifBlank { "New York" }
                                        showToast("Guest profile updated!")
                                        onDone()
                                    },
                                    isLocating = locationController.isLocating,
                                    onRequestCurrentLocation = locationController::requestLocation,
                                    isGuest = true,
                                    onOpenPrivacyPolicy = {
                                        openLegalPage(
                                            context = context,
                                            hostedUrl = PrivacyPolicyConfig.HOSTED_URL,
                                            onFallback = { navController.navigate(GuestRoutes.PRIVACY_POLICY) },
                                        )
                                    },
                                    onSignInWithGoogle = ::launchGoogleSignIn,
                                )
                            }

                            composable(GuestRoutes.EVENT_DETAIL) {
                                val event = events.firstOrNull { it.id == selectedEventId }
                                if (event != null) {
                                    val isGoing = event.id in rsvpIds
                                    val attendees = remember(isGoing, event.id, guestDisplayName) {
                                        val initials = guestDisplayName.split(" ").filter { it.isNotBlank() }.take(2)
                                            .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "GE" }
                                        buildList {
                                            if (isGoing) {
                                                add(EventAttendee(id = GUEST_UID, userId = GUEST_UID, displayName = guestDisplayName, avatarInitials = initials))
                                            }
                                            add(EventAttendee(id = "host_isla", userId = "host_isla", displayName = "Isla Banks", avatarInitials = "IB"))
                                            add(EventAttendee(id = "host_noe", userId = "host_noe", displayName = "Noe Jones", avatarInitials = "NJ"))
                                            add(EventAttendee(id = "host_ava", userId = "host_ava", displayName = "Ava Taylor", avatarInitials = "AT"))
                                        }
                                    }
                                    EventDetailScreen(
                                        event = event,
                                        attendees = attendees,
                                        currentUserId = GUEST_UID,
                                        currentUserName = guestDisplayName,
                                        isGoing = isGoing,
                                        isBookmarked = event.id in bookmarkIds,
                                        onBack = { navController.popBackStack() },
                                        onToggleRsvp = {
                                            val idx = events.indexOfFirst { it.id == event.id }
                                            rsvpIds = if (isGoing) rsvpIds - event.id else rsvpIds + event.id
                                            if (idx >= 0) {
                                                val delta = if (isGoing) -1L else 1L
                                                events[idx] = event.copy(attendeeCount = (event.attendeeCount + delta).coerceAtLeast(0L))
                                            }
                                            showToast(if (isGoing) "RSVP canceled" else "Added to local RSVPs!")
                                        },
                                        onToggleBookmark = {
                                            val wasSaved = event.id in bookmarkIds
                                            bookmarkIds = if (wasSaved) bookmarkIds - event.id else bookmarkIds + event.id
                                            showToast(if (wasSaved) "Removed from saved" else "Saved locally!")
                                        },
                                        onChatWithParticipant = { attendee ->
                                            val existing = conversations.firstOrNull { conv ->
                                                !conv.groupChat && attendee.userId in conv.participantUids
                                            }
                                            if (existing != null) {
                                                activeConvId = existing.id
                                            } else {
                                                val newId = "guest_conv_${UUID.randomUUID().toString().take(8)}"
                                                val initialText = "Hey ${attendee.displayName}! Excited for ${event.title}."
                                                conversations.add(
                                                    0,
                                                    Conversation(
                                                        id = newId,
                                                        title = attendee.displayName,
                                                        groupChat = false,
                                                        creatorUid = GUEST_UID,
                                                        participantUids = listOf(GUEST_UID, attendee.userId),
                                                        participantNames = listOf(guestDisplayName, attendee.displayName),
                                                        lastMessage = initialText,
                                                        lastSenderUid = GUEST_UID,
                                                        unreadByUids = emptyList(),
                                                        avatarKey = event.coverKey,
                                                        updatedAt = Timestamp.now(),
                                                    ),
                                                )
                                                messagesByConv[newId] = listOf(
                                                    ChatMessage(
                                                        id = "msg_1",
                                                        conversationId = newId,
                                                        senderUid = GUEST_UID,
                                                        senderName = guestDisplayName,
                                                        text = initialText,
                                                        participantUids = listOf(GUEST_UID, attendee.userId),
                                                        createdAt = Timestamp.now(),
                                                    ),
                                                )
                                                activeConvId = newId
                                            }
                                            navController.navigate(GuestRoutes.CHAT_DETAIL)
                                        },
                                        onOpenEventGroupChat = {
                                            val convId = "guest_conv_evt_${event.id}"
                                            val existing = conversations.firstOrNull { it.id == convId || it.eventId == event.id }
                                            if (existing != null) {
                                                activeConvId = existing.id
                                            } else {
                                                val uids = attendees.map { it.userId }.distinct()
                                                val names = attendees.map { it.displayName }
                                                val welcome = "Welcome to ${event.title} group chat!"
                                                conversations.add(
                                                    0,
                                                    Conversation(
                                                        id = convId,
                                                        title = event.title,
                                                        groupChat = true,
                                                        eventId = event.id,
                                                        creatorUid = GUEST_UID,
                                                        participantUids = uids,
                                                        participantNames = names,
                                                        lastMessage = welcome,
                                                        lastSenderUid = GUEST_UID,
                                                        unreadByUids = emptyList(),
                                                        avatarKey = event.coverKey,
                                                        updatedAt = Timestamp.now(),
                                                    ),
                                                )
                                                messagesByConv[convId] = listOf(
                                                    ChatMessage(
                                                        id = "msg_1",
                                                        conversationId = convId,
                                                        senderUid = GUEST_UID,
                                                        senderName = guestDisplayName,
                                                        text = welcome,
                                                        participantUids = uids,
                                                        createdAt = Timestamp.now(),
                                                    ),
                                                )
                                                activeConvId = convId
                                            }
                                            navController.navigate(GuestRoutes.CHAT_DETAIL)
                                        },
                                        onUpdateEvent = { title, desc, cat, bucket, dateLabel, scheduledMillis, venue, onDone ->
                                            val idx = events.indexOfFirst { it.id == event.id }
                                            if (idx >= 0) {
                                                events[idx] = events[idx].copy(
                                                    title = title,
                                                    description = desc,
                                                    category = cat,
                                                    timeBucket = bucket,
                                                    dateTimeLabel = dateLabel,
                                                    scheduledAtMillis = scheduledMillis,
                                                    venueName = venue,
                                                )
                                            }
                                            showToast("Event updated (local preview)!")
                                            onDone()
                                        },
                                        onDeleteEvent = {
                                            events.removeAll { it.id == event.id }
                                            rsvpIds = rsvpIds - event.id
                                            bookmarkIds = bookmarkIds - event.id
                                            showToast("Deleted ${event.title}")
                                            navController.popBackStack()
                                        },
                                    )
                                } else {
                                    BackHandler { navController.popBackStack() }
                                }
                            }

                            composable(GuestRoutes.CHAT_DETAIL) {
                                val conv = conversations.firstOrNull { it.id == activeConvId }
                                if (conv != null) {
                                    val msgs = messagesByConv[conv.id] ?: emptyList()
                                    ChatDetailScreen(
                                        conversation = conv,
                                        messagesState = UiState.Success(msgs),
                                        currentUserId = GUEST_UID,
                                        onBack = { navController.popBackStack() },
                                        onSendMessage = { text, onSent ->
                                            val clean = text.trim()
                                            if (clean.isNotEmpty()) {
                                                val newMsg = ChatMessage(
                                                    id = "msg_${UUID.randomUUID().toString().take(8)}",
                                                    conversationId = conv.id,
                                                    senderUid = GUEST_UID,
                                                    senderName = guestDisplayName,
                                                    text = clean,
                                                    participantUids = conv.participantUids,
                                                    createdAt = Timestamp.now(),
                                                )
                                                messagesByConv[conv.id] = msgs + newMsg
                                                val idx = conversations.indexOfFirst { it.id == conv.id }
                                                if (idx >= 0) {
                                                    conversations[idx] = conv.copy(
                                                        lastMessage = clean,
                                                        lastSenderUid = GUEST_UID,
                                                        updatedAt = Timestamp.now(),
                                                    )
                                                }
                                                onSent()
                                            }
                                        },
                                    )
                                } else {
                                    BackHandler { navController.popBackStack() }
                                }
                            }

                            composable(GuestRoutes.EDIT_PASSIONS) {
                                PassionsScreen(
                                    initialPassions = guestPassions,
                                    initialCity = guestCity,
                                    showBackButton = true,
                                    onBack = { navController.popBackStack() },
                                    onSave = { passions, city ->
                                        guestPassions = passions
                                        guestCity = city.ifBlank { "New York" }
                                        showToast("Guest passions updated!")
                                        navController.popBackStack()
                                    },
                                )
                            }

                            composable(GuestRoutes.PRIVACY_POLICY) {
                                PrivacyPolicyScreen(
                                    onBack = { navController.popBackStack() },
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
private fun GuestModeBanner(
    onSignInClick: () -> Unit,
) {
    Surface(
        color = HangoutAmberSoft,
        border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guest_mode_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = HangoutViolet,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Guest Mode • Local preview",
                    style = MaterialTheme.typography.labelMedium,
                    color = HangoutInk,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Surface(
                color = HangoutViolet,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .clickable(onClick = onSignInClick)
                    .testTag("guest_banner_sign_in_button"),
            ) {
                Text(
                    text = "Sign in to sync",
                    style = MaterialTheme.typography.labelMedium,
                    color = HangoutWhite,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
