package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.guest.GuestHangoutShell
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.hasPasswordProvider
import com.example.auth.sendPasswordResetEmailSafe
import com.example.auth.signOut
import com.example.data.model.UiState
import com.example.data.repository.HangoutRepository
import com.example.location.rememberLocationController
import com.example.ui.auth.AuthScreen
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
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutInkMuted
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.example.ui.viewmodel.HangoutMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object HangoutRoutes {
    const val DISCOVER = "discover"
    const val CALENDAR = "calendar"
    const val GROUPS = "groups"
    const val MESSAGES = "messages"
    const val PROFILE = "profile"
    const val EVENT_DETAIL = "event_detail"
    const val CHAT_DETAIL = "chat_detail"
    const val EDIT_PASSIONS = "edit_passions"
    const val PRIVACY_POLICY = "privacy_policy"
    const val DELETE_ACCOUNT = "delete_account"
}

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topDestinations = listOf(
    TopDestination(HangoutRoutes.DISCOVER, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    TopDestination(HangoutRoutes.CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    TopDestination(HangoutRoutes.GROUPS, R.string.nav_groups, Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_groups"),
    TopDestination(HangoutRoutes.MESSAGES, R.string.nav_messages, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_messages"),
    TopDestination(HangoutRoutes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile"),
)

@Composable
fun HangoutApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    if (user == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = { isGuestMode = false },
            onContinueAsGuest = { isGuestMode = true },
        )
    } else if (user == null && isGuestMode) {
        GuestHangoutShell(
            onExitGuest = { isGuestMode = false },
            onSignInSuccess = { isGuestMode = false },
        )
    } else if (user != null) {
        key(user.uid) {
            AuthenticatedHangoutShell(currentUser = user)
        }
    }
}

@Composable
private fun AuthenticatedHangoutShell(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HangoutMainViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HangoutMainViewModel(
                    repository = HangoutRepository(db),
                    currentUserId = currentUser.uid,
                    currentUser = currentUser,
                )
            }
        },
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeAttendees by viewModel.activeEventAttendees.collectAsStateWithLifecycle()
    val activeGroupMembers by viewModel.activeGroupMembers.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val rsvpIds by viewModel.rsvpIds.collectAsStateWithLifecycle()
    val bookmarkIds by viewModel.bookmarkIds.collectAsStateWithLifecycle()
    val joinedGroupIds by viewModel.joinedGroupIds.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val locationController = rememberLocationController { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // First-time onboarding passions gate
    val profile = (profileState as? UiState.Success)?.data
    if (profile != null && !profile.onboardingDone) {
        PassionsScreen(
            initialPassions = profile.passions,
            initialCity = profile.city,
            showBackButton = false,
            onBack = {},
            onSave = { passions, city ->
                viewModel.savePassions(passions, city)
            },
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: HangoutRoutes.DISCOVER
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()

    val showChrome = currentRoute in topDestinations.map { it.route }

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
                        topDestinations.forEach { dest ->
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
                                    if (dest.route == HangoutRoutes.MESSAGES && unreadCount > 0) {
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
                        topDestinations.forEach { dest ->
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
                                    if (dest.route == HangoutRoutes.MESSAGES && unreadCount > 0) {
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

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = HangoutRoutes.DISCOVER,
                    ) {
                        composable(HangoutRoutes.DISCOVER) {
                            DiscoverScreen(
                                eventsState = eventsState,
                                filters = filters,
                                rsvpIds = rsvpIds,
                                bookmarkIds = bookmarkIds,
                                joinedGroupIds = joinedGroupIds,
                                userPassions = profile?.passions ?: emptyList(),
                                onSearchChange = viewModel::updateSearchQuery,
                                onTimeBucketChange = viewModel::updateTimeBucket,
                                onEventTabChange = viewModel::updateEventTab,
                                onSavedOnlyChange = viewModel::updateSavedOnly,
                                onMatchPassionsOnlyChange = viewModel::updateMatchPassionsOnly,
                                onToggleMapMode = viewModel::toggleMapMode,
                                onEventClick = { event ->
                                    selectedEventId = event.id
                                    viewModel.setActiveEvent(event.id)
                                    navController.navigate(HangoutRoutes.EVENT_DETAIL)
                                },
                                onBookmarkClick = viewModel::toggleBookmark,
                                onCreateEvent = { title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt, onDone ->
                                    viewModel.createEvent(title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt, onDone)
                                },
                                profileCity = profile?.city?.ifBlank { "New York" } ?: "New York",
                                deviceLocation = locationController.deviceLocation,
                                isLocating = locationController.isLocating,
                                onRequestCurrentLocation = locationController::requestLocation,
                                onNearMeChange = viewModel::updateNearMeEnabled,
                                onRadiusKmChange = viewModel::updateRadiusKm,
                            )
                        }

                        composable(HangoutRoutes.CALENDAR) {
                            CalendarScreen(
                                eventsState = eventsState,
                                rsvpIds = rsvpIds,
                                profileCity = profile?.city?.ifBlank { "New York" } ?: "New York",
                                deviceLocation = locationController.deviceLocation,
                                isLocating = locationController.isLocating,
                                onRequestCurrentLocation = locationController::requestLocation,
                                onEventClick = { event ->
                                    selectedEventId = event.id
                                    viewModel.setActiveEvent(event.id)
                                    navController.navigate(HangoutRoutes.EVENT_DETAIL)
                                },
                                onCreateEvent = { title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt, onDone ->
                                    viewModel.createEvent(title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt, onDone)
                                },
                            )
                        }

                        composable(HangoutRoutes.GROUPS) {
                            GroupsScreen(
                                groupsState = groupsState,
                                eventsState = eventsState,
                                joinedGroupIds = joinedGroupIds,
                                currentUserId = currentUser.uid,
                                activeGroupMembers = activeGroupMembers,
                                onGroupSelected = viewModel::setActiveGroup,
                                onToggleJoinGroup = viewModel::toggleJoinGroup,
                                onCreateGroup = viewModel::createGroup,
                                onUpdateGroup = viewModel::updateGroup,
                                onRescheduleGroup = viewModel::rescheduleGroup,
                                onPassOrganizer = viewModel::passGroupOrganizer,
                                onStepDownAndLeave = viewModel::stepDownAndLeaveGroup,
                                onClaimOrganizer = { group -> viewModel.claimGroupOrganizer(group) },
                                onDeleteGroup = viewModel::deleteGroup,
                                onEventClick = { event ->
                                    selectedEventId = event.id
                                    viewModel.setActiveEvent(event.id)
                                    navController.navigate(HangoutRoutes.EVENT_DETAIL)
                                },
                            )
                        }

                        composable(HangoutRoutes.MESSAGES) {
                            MessagesScreen(
                                conversationsState = conversationsState,
                                currentUserId = currentUser.uid,
                                unreadCount = unreadCount,
                                onConversationClick = { conv ->
                                    viewModel.openConversation(conv)
                                    navController.navigate(HangoutRoutes.CHAT_DETAIL)
                                },
                                onCreateConversation = { title, initialMsg, groupChat, onDone ->
                                    viewModel.createConversation(title, initialMsg, groupChat) {
                                        onDone()
                                        navController.navigate(HangoutRoutes.CHAT_DETAIL)
                                    }
                                },
                            )
                        }

                        composable(HangoutRoutes.PROFILE) {
                            var passwordLinked by remember(currentUser.uid) {
                                mutableStateOf(hasPasswordProvider(currentUser))
                            }
                            ProfileScreen(
                                profileState = profileState,
                                eventsState = eventsState,
                                rsvpIds = rsvpIds,
                                bookmarkIds = bookmarkIds,
                                joinedGroupCount = joinedGroupIds.size,
                                onEditPassions = { navController.navigate(HangoutRoutes.EDIT_PASSIONS) },
                                onEventClick = { event ->
                                    selectedEventId = event.id
                                    viewModel.setActiveEvent(event.id)
                                    navController.navigate(HangoutRoutes.EVENT_DETAIL)
                                },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onUpdateProfile = { displayName, city, onDone ->
                                    viewModel.updateProfile(displayName, city, onDone)
                                },
                                isLocating = locationController.isLocating,
                                onRequestCurrentLocation = locationController::requestLocation,
                                userEmail = currentUser.email.orEmpty(),
                                isPasswordLinked = passwordLinked,
                                onPasswordActionComplete = { msg ->
                                    passwordLinked = hasPasswordProvider(Firebase.auth.currentUser) || passwordLinked
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onSendResetEmail = {
                                    val email = currentUser.email.orEmpty()
                                    if (email.isNotBlank()) {
                                        scope.launch {
                                            sendPasswordResetEmailSafe(email)
                                                .onSuccess { snackbarHostState.showSnackbar("Reset link sent to $email") }
                                                .onFailure { snackbarHostState.showSnackbar(it.localizedMessage ?: "Could not send reset link") }
                                        }
                                    }
                                },
                                onOpenPrivacyPolicy = {
                                    openLegalPage(
                                        context = context,
                                        hostedUrl = PrivacyPolicyConfig.HOSTED_URL,
                                        onFallback = { navController.navigate(HangoutRoutes.PRIVACY_POLICY) },
                                    )
                                },
                                onOpenDeleteAccount = {
                                    openLegalPage(
                                        context = context,
                                        hostedUrl = PrivacyPolicyConfig.DELETE_ACCOUNT_URL,
                                        onFallback = { navController.navigate(HangoutRoutes.DELETE_ACCOUNT) },
                                    )
                                },
                            )
                        }

                        composable(HangoutRoutes.EVENT_DETAIL) {
                            val event = (eventsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedEventId }
                            if (event != null) {
                                EventDetailScreen(
                                    event = event,
                                    attendees = activeAttendees,
                                    currentUserId = currentUser.uid,
                                    currentUserName = profile?.displayName ?: currentUser.displayName ?: "You",
                                    isGoing = event.id in rsvpIds,
                                    isBookmarked = event.id in bookmarkIds,
                                    onBack = {
                                        viewModel.setActiveEvent(null)
                                        navController.popBackStack()
                                    },
                                    onToggleRsvp = { viewModel.toggleRsvp(event) },
                                    onToggleBookmark = { viewModel.toggleBookmark(event) },
                                    onChatWithParticipant = { attendee ->
                                        viewModel.openOrCreateDirectConversation(
                                            targetUid = attendee.userId,
                                            targetName = attendee.displayName,
                                        ) {
                                            navController.navigate(HangoutRoutes.CHAT_DETAIL)
                                        }
                                    },
                                    onOpenEventGroupChat = {
                                        viewModel.openOrCreateEventGroupChat(
                                            event = event,
                                            attendees = activeAttendees,
                                        ) {
                                            navController.navigate(HangoutRoutes.CHAT_DETAIL)
                                        }
                                    },
                                    onUpdateEvent = { title, desc, cat, bucket, dateLabel, scheduledMillis, venue, onDone ->
                                        viewModel.updateEvent(event.id, title, desc, cat, bucket, dateLabel, scheduledMillis, venue, onDone)
                                    },
                                    onDeleteEvent = {
                                        viewModel.deleteEvent(event.id, event.title) {
                                            viewModel.setActiveEvent(null)
                                            navController.popBackStack()
                                        }
                                    },
                                )
                            } else {
                                BackHandler { navController.popBackStack() }
                            }
                        }

                        composable(HangoutRoutes.CHAT_DETAIL) {
                            val conv = (conversationsState as? UiState.Success)?.data?.firstOrNull { it.id == activeConvId }
                            if (conv != null) {
                                ChatDetailScreen(
                                    conversation = conv,
                                    messagesState = activeMessagesState,
                                    currentUserId = currentUser.uid,
                                    onBack = {
                                        viewModel.closeConversation()
                                        navController.popBackStack()
                                    },
                                    onSendMessage = { text, onSent ->
                                        viewModel.sendMessage(conv, text, onSent)
                                    },
                                )
                            } else {
                                BackHandler { navController.popBackStack() }
                            }
                        }

                        composable(HangoutRoutes.EDIT_PASSIONS) {
                            PassionsScreen(
                                initialPassions = profile?.passions ?: emptyList(),
                                initialCity = profile?.city ?: "New York",
                                showBackButton = true,
                                onBack = { navController.popBackStack() },
                                onSave = { passions, city ->
                                    viewModel.savePassions(passions, city) {
                                        navController.popBackStack()
                                    }
                                },
                            )
                        }

                        composable(HangoutRoutes.PRIVACY_POLICY) {
                            PrivacyPolicyScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(HangoutRoutes.DELETE_ACCOUNT) {
                            PrivacyPolicyScreen(
                                onBack = { navController.popBackStack() },
                                titleRes = R.string.delete_account_title,
                                localAssetUrl = PrivacyPolicyConfig.DELETE_ACCOUNT_ASSET_URL,
                                hostedUrl = PrivacyPolicyConfig.DELETE_ACCOUNT_URL,
                            )
                        }
                    }
                }
            }
        }
    }
}
