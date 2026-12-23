package com.example.ui.discover

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HangoutCatalog
import com.example.data.model.HangoutEvent
import com.example.data.model.UiState
import com.example.location.DeviceLocation
import com.example.location.formatDistanceLabel
import com.example.location.haversineKm
import com.example.location.resolveEventCoordinates
import com.example.ui.calendar.DayKey
import com.example.ui.calendar.addDays
import com.example.ui.calendar.dayKeyToUtcPickerMillis
import com.example.ui.calendar.formatDateButtonLabel
import com.example.ui.calendar.formatScheduleLabel
import com.example.ui.calendar.formatTimeButtonLabel
import com.example.ui.calendar.inferTimeBucket
import com.example.ui.calendar.millisFromDayAndTime
import com.example.ui.calendar.todayDayKey
import com.example.ui.calendar.utcPickerMillisToDayKey
import com.example.ui.components.AttendeeAvatarStack
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.HangoutEmptyState
import com.example.ui.components.HangoutErrorState
import com.example.ui.components.HangoutLoadingState
import com.example.ui.components.RatingPill
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.example.ui.viewmodel.DiscoverFilters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    eventsState: UiState<List<HangoutEvent>>,
    filters: DiscoverFilters,
    rsvpIds: Set<String>,
    bookmarkIds: Set<String>,
    joinedGroupIds: Set<String>,
    userPassions: List<String>,
    onSearchChange: (String) -> Unit,
    onTimeBucketChange: (String) -> Unit,
    onEventTabChange: (String) -> Unit,
    onSavedOnlyChange: (Boolean) -> Unit,
    onMatchPassionsOnlyChange: (Boolean) -> Unit,
    onToggleMapMode: () -> Unit,
    onEventClick: (HangoutEvent) -> Unit,
    onBookmarkClick: (HangoutEvent) -> Unit,
    onCreateEvent: (
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        venueName: String,
        groupName: String,
        coverKey: String,
        coverUri: String?,
        latitude: Double?,
        longitude: Double?,
        scheduledAtMillis: Long?,
        onDone: () -> Unit,
    ) -> Unit,
    profileCity: String = "New York",
    deviceLocation: DeviceLocation? = null,
    isLocating: Boolean = false,
    onRequestCurrentLocation: ((DeviceLocation) -> Unit) -> Unit = {},
    onNearMeChange: (Boolean) -> Unit = {},
    onRadiusKmChange: (Int?) -> Unit = {},
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }

    val distanceByEventId = remember(eventsState, deviceLocation) {
        val all = (eventsState as? UiState.Success)?.data ?: emptyList()
        if (deviceLocation == null) {
            emptyMap()
        } else {
            all.associate { event ->
                val (lat, lng) = resolveEventCoordinates(event)
                event.id to haversineKm(deviceLocation.latitude, deviceLocation.longitude, lat, lng)
            }
        }
    }

    val filteredEvents = remember(eventsState, filters, bookmarkIds, joinedGroupIds, userPassions, deviceLocation, distanceByEventId) {
        val all = (eventsState as? UiState.Success)?.data ?: emptyList()
        val matched = all.filter { event ->
            val matchesQuery = filters.query.isBlank() ||
                event.title.contains(filters.query, ignoreCase = true) ||
                event.groupName.contains(filters.query, ignoreCase = true) ||
                event.venueName.contains(filters.query, ignoreCase = true) ||
                event.category.contains(filters.query, ignoreCase = true)

            val matchesTime = filters.timeBucket == "upcoming" || event.timeBucket == filters.timeBucket

            val matchesTab = when (filters.selectedTab) {
                "All Events" -> true
                "New groups" -> event.attendeeCount < 45L
                "Your groups" -> event.groupId in joinedGroupIds || event.id in rsvpIds
                "Social activities" -> event.category.equals("Social activities", ignoreCase = true) ||
                    event.category.equals("Food & Drink", ignoreCase = true)
                "Hobbies" -> event.category.equals("Hobbies", ignoreCase = true) ||
                    event.category.equals("Arts & Culture", ignoreCase = true) ||
                    event.category.equals("Outdoors", ignoreCase = true)
                else -> true
            }

            val matchesSaved = !filters.savedOnly || event.id in bookmarkIds
            val matchesPassion = !filters.matchPassionsOnly || userPassions.isEmpty() ||
                userPassions.any { passion ->
                    event.category.contains(passion, ignoreCase = true) ||
                        event.title.contains(passion, ignoreCase = true) ||
                        event.description.contains(passion, ignoreCase = true)
                }

            val radius = filters.radiusKm
            val matchesRadius = if (filters.nearMeEnabled && radius != null && deviceLocation != null) {
                val distKm = distanceByEventId[event.id] ?: Double.MAX_VALUE
                distKm <= radius.toDouble()
            } else {
                true
            }

            matchesQuery && matchesTime && matchesTab && matchesSaved && matchesPassion && matchesRadius
        }
        if (filters.nearMeEnabled && deviceLocation != null) {
            matched.sortedBy { distanceByEventId[it.id] ?: Double.MAX_VALUE }
        } else {
            matched
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search & Filter Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Surface(
                    color = HangoutWhite,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, HangoutOutline),
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        androidx.compose.foundation.text.BasicTextField(
                            value = filters.query,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = HangoutInk),
                            decorationBox = { inner ->
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                ) {
                                    if (filters.query.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.search_placeholder),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discover_search_input"),
                        )
                        if (filters.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = if (filters.savedOnly || filters.matchPassionsOnly || filters.nearMeEnabled) HangoutVioletSoft else HangoutWhite,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HangoutOutline),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showFilterSheet = true }
                        .testTag("discover_filter_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filter events",
                            tint = if (filters.savedOnly || filters.matchPassionsOnly || filters.nearMeEnabled) HangoutViolet else HangoutInk,
                        )
                    }
                }
            }

            // Near-me & time-horizon pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                val nearMeActive = filters.nearMeEnabled && deviceLocation != null
                Surface(
                    color = if (nearMeActive) HangoutViolet else HangoutVioletSoft,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !isLocating) {
                            if (nearMeActive) {
                                onNearMeChange(false)
                                onRadiusKmChange(null)
                            } else {
                                onRequestCurrentLocation {
                                    onNearMeChange(true)
                                }
                            }
                        }
                        .testTag("discover_near_me_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = if (nearMeActive) HangoutWhite else HangoutViolet,
                                modifier = Modifier.size(14.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = if (nearMeActive) HangoutWhite else HangoutViolet,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isLocating -> stringResource(R.string.locating_label)
                                nearMeActive -> "Near ${deviceLocation!!.areaLabel}"
                                else -> stringResource(R.string.near_me)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (nearMeActive) HangoutWhite else HangoutViolet,
                            maxLines = 1,
                        )
                    }
                }

                HangoutCatalog.timeBuckets.forEach { (key, label) ->
                    val selected = filters.timeBucket == key
                    Surface(
                        color = if (selected) HangoutViolet else HangoutSurfaceSoft,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { onTimeBucketChange(key) }
                            .testTag("time_pill_$key"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) HangoutWhite else HangoutInk,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            if (filters.nearMeEnabled && deviceLocation != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                ) {
                    listOf(null to "Nearest first", 10 to "Within 10 km", 25 to "Within 25 km", 50 to "Within 50 km").forEach { (km, label) ->
                        val active = filters.radiusKm == km
                        FilterChip(
                            selected = active,
                            onClick = { onRadiusKmChange(km) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HangoutVioletSoft,
                                selectedLabelColor = HangoutViolet,
                            ),
                            modifier = Modifier.testTag("radius_chip_${km ?: "all"}"),
                        )
                    }
                }
            }

            // Icon category tab strip matching Screenshot 1
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                HangoutCatalog.eventTabs.forEach { tab ->
                    val selected = filters.selectedTab == tab
                    val (icon, tint) = tabIconAndTint(tab)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onEventTabChange(tab) }
                            .padding(vertical = 4.dp)
                            .testTag("event_tab_${tab.lowercase().replace(" ", "_")}"),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab,
                            tint = if (selected) HangoutViolet else tint,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) HangoutInk else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .height(2.5.dp)
                                .background(if (selected) HangoutInk else Color.Transparent, RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }

            // Feed or Map content
            when (eventsState) {
                is UiState.Loading -> HangoutLoadingState("Finding hangouts near you…")
                is UiState.Error -> HangoutErrorState(eventsState.message)
                is UiState.Success -> {
                    AnimatedContent(
                        targetState = filters.mapMode,
                        label = "feedMapToggle",
                        modifier = Modifier.weight(1f),
                    ) { isMap ->
                        if (isMap) {
                            InteractiveMapView(
                                events = filteredEvents,
                                rsvpIds = rsvpIds,
                                bookmarkIds = bookmarkIds,
                                onEventClick = onEventClick,
                                onBookmarkClick = onBookmarkClick,
                                profileCity = profileCity,
                                deviceLocation = deviceLocation,
                                isLocating = isLocating,
                                onRequestLocation = {
                                    onRequestCurrentLocation {
                                        onNearMeChange(true)
                                    }
                                },
                            )
                        } else if (filteredEvents.isEmpty()) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                HangoutEmptyState(
                                    title = "No matching hangouts",
                                    subtitle = if (filters.nearMeEnabled && filters.radiusKm != null) {
                                        "No events within ${filters.radiusKm} km. Try expanding your radius or hosting one nearby!"
                                    } else {
                                        "Try another time filter or host a new hangout yourself!"
                                    },
                                    actionLabel = if (filters.nearMeEnabled && filters.radiusKm != null) "Show all distances" else "Host a Hangout",
                                    onAction = {
                                        if (filters.nearMeEnabled && filters.radiusKm != null) {
                                            onRadiusKmChange(null)
                                        } else {
                                            showCreateSheet = true
                                        }
                                    },
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                                verticalArrangement = Arrangement.spacedBy(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("discover_events_list"),
                            ) {
                                items(filteredEvents, key = { it.id }) { event ->
                                    EventFeedCard(
                                        event = event,
                                        going = event.id in rsvpIds,
                                        bookmarked = event.id in bookmarkIds,
                                        distanceLabel = distanceByEventId[event.id]?.let(::formatDistanceLabel),
                                        onClick = { onEventClick(event) },
                                        onBookmarkClick = { onBookmarkClick(event) },
                                        onShareClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join me at ${event.title} (${event.dateTimeLabel}) at ${event.venueName} on Hangout!",
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Hangout"))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Centered floating Map / List toggle pill matching Screenshot 1
        Surface(
            color = HangoutViolet,
            shape = RoundedCornerShape(50),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .clickable(onClick = onToggleMapMode)
                .testTag("map_list_toggle_pill"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = if (filters.mapMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.Map,
                    contentDescription = null,
                    tint = HangoutWhite,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (filters.mapMode) stringResource(R.string.list_button) else stringResource(R.string.map_button),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HangoutWhite,
                )
            }
        }

        // Create Event FAB
        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = HangoutInk,
            contentColor = HangoutWhite,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 16.dp)
                .testTag("create_event_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Host a Hangout")
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HangoutWhite,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Text("Filter hangouts", style = MaterialTheme.typography.headlineMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Saved / bookmarked only", style = MaterialTheme.typography.titleMedium)
                        Text("Show events you bookmarked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = filters.savedOnly,
                        onCheckedChange = onSavedOnlyChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = HangoutViolet),
                        modifier = Modifier.testTag("filter_saved_switch"),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text("Match my passions", style = MaterialTheme.typography.titleMedium)
                        Text("Highlight topics you picked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = filters.matchPassionsOnly,
                        onCheckedChange = onMatchPassionsOnlyChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = HangoutViolet),
                        modifier = Modifier.testTag("filter_passions_switch"),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Near my current location", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = deviceLocation?.let { "Sorted nearest to ${it.areaLabel}" }
                                ?: "Use device location to sort nearby events",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = filters.nearMeEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && deviceLocation == null) {
                                onRequestCurrentLocation {
                                    onNearMeChange(true)
                                }
                            } else {
                                onNearMeChange(enabled)
                                if (!enabled) onRadiusKmChange(null)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = HangoutViolet),
                        modifier = Modifier.testTag("filter_near_me_switch"),
                    )
                }
                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Apply filters")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateSheet) {
        CreateEventBottomSheet(
            profileCity = profileCity,
            deviceLocation = deviceLocation,
            isLocating = isLocating,
            onRequestCurrentLocation = onRequestCurrentLocation,
            onDismiss = { showCreateSheet = false },
            onSubmit = { title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt ->
                onCreateEvent(title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt) {
                    showCreateSheet = false
                }
            },
        )
    }
}

@Composable
private fun EventFeedCard(
    event: HangoutEvent,
    going: Boolean,
    bookmarked: Boolean,
    distanceLabel: String? = null,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("event_card_${event.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            HangoutCoverImage(
                coverKey = event.coverKey,
                coverUri = event.coverUri,
                contentDescription = event.title,
                modifier = Modifier.fillMaxSize(),
            )

            if (going) {
                Surface(
                    color = HangoutAmberSoft,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "Going ✓",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = HangoutInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
            ) {
                Surface(
                    color = HangoutInk.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onShareClick)
                        .testTag("event_share_${event.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share event",
                            tint = HangoutWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Surface(
                    color = HangoutInk.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBookmarkClick)
                        .testTag("event_bookmark_${event.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save event",
                            tint = if (bookmarked) HangoutAmber else HangoutWhite,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = event.title,
            style = MaterialTheme.typography.titleLarge,
            color = HangoutInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "${event.dateTimeLabel} • ${event.venueName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "by ${event.groupName} • ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            RatingPill(rating = event.rating)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            AttendeeAvatarStack(attendeeCount = event.attendeeCount)
            if (distanceLabel != null) {
                Surface(
                    color = HangoutVioletSoft,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.22f)),
                    modifier = Modifier.testTag("event_distance_pill_${event.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NearMe,
                            contentDescription = null,
                            tint = HangoutViolet,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = distanceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = HangoutViolet,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEventBottomSheet(
    initialDay: DayKey? = null,
    profileCity: String = "New York",
    deviceLocation: DeviceLocation? = null,
    isLocating: Boolean,
    onRequestCurrentLocation: ((DeviceLocation) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        venueName: String,
        groupName: String,
        coverKey: String,
        coverUri: String?,
        latitude: Double?,
        longitude: Double?,
        scheduledAtMillis: Long?,
    ) -> Unit,
) {
    val defaultDay = remember(initialDay) { initialDay ?: addDays(todayDayKey(), 1) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedDay by remember(defaultDay) { mutableStateOf(defaultDay) }
    var selectedHour by remember { mutableIntStateOf(14) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var venueName by remember { mutableStateOf("") }
    var venueLat by remember { mutableStateOf<Double?>(null) }
    var venueLng by remember { mutableStateOf<Double?>(null) }
    var groupName by remember { mutableStateOf("Hangout Social") }
    var category by remember { mutableStateOf("Social activities") }
    var timeBucket by remember(defaultDay) { mutableStateOf(inferTimeBucket(defaultDay)) }
    var coverKey by remember { mutableStateOf("picnic") }
    var pickedCoverUri by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val scheduledMillis = remember(selectedDay, selectedHour, selectedMinute) {
        millisFromDayAndTime(selectedDay, selectedHour, selectedMinute)
    }
    val computedDateLabel = remember(scheduledMillis) {
        formatScheduleLabel(scheduledMillis)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedCoverUri = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(stringResource(R.string.create_event_title), style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                label = { Text("Event title") },
                placeholder = { Text("e.g., Golden Hour Park Picnic") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("create_event_title_input"),
            )

            OutlinedTextField(
                value = venueName,
                onValueChange = {
                    if (it.length <= 80) {
                        venueName = it
                        venueLat = null
                        venueLng = null
                    }
                },
                label = { Text("Venue or neighborhood") },
                placeholder = { Text("e.g., Bryant Park Lawn") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("create_event_venue_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onRequestCurrentLocation { loc ->
                            venueName = loc.areaLabel
                            venueLat = loc.latitude
                            venueLng = loc.longitude
                        }
                    },
                    enabled = !isLocating,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("create_event_use_location_button"),
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLocating) stringResource(R.string.locating_label) else stringResource(R.string.use_current_location),
                    )
                }

                OutlinedButton(
                    onClick = { showMapPicker = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("create_event_pick_map_button"),
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.pick_on_map), color = HangoutViolet)
                }
            }

            Text("Date & time", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    color = HangoutVioletSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showDatePicker = true }
                        .testTag("create_event_date_picker_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Pick date",
                            tint = HangoutViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatDateButtonLabel(selectedDay),
                            style = MaterialTheme.typography.labelLarge,
                            color = HangoutInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    color = HangoutSurfaceSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HangoutOutline),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showTimePicker = true }
                        .testTag("create_event_time_picker_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessTime,
                            contentDescription = "Pick time",
                            tint = HangoutViolet,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatTimeButtonLabel(selectedHour, selectedMinute),
                            style = MaterialTheme.typography.labelLarge,
                            color = HangoutInk,
                            maxLines = 1,
                        )
                    }
                }
            }

            Text(
                text = "Scheduled for $computedDateLabel",
                style = MaterialTheme.typography.bodySmall,
                color = HangoutViolet,
                fontWeight = FontWeight.Medium,
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 600) description = it },
                label = { Text("What's the vibe?") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("create_event_desc_input"),
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HangoutCatalog.eventCategories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HangoutVioletSoft,
                            selectedLabelColor = HangoutViolet,
                        ),
                    )
                }
            }

            Text("When", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HangoutCatalog.timeBuckets.forEach { (key, label) ->
                    FilterChip(
                        selected = timeBucket == key,
                        onClick = { timeBucket = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HangoutVioletSoft,
                            selectedLabelColor = HangoutViolet,
                        ),
                    )
                }
            }

            Text("Cover theme", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf("picnic" to "Park", "pottery" to "Studio", "hiking" to "Trail", "welcome" to "Cafe").forEach { (key, label) ->
                    FilterChip(
                        selected = coverKey == key && pickedCoverUri == null,
                        onClick = {
                            coverKey = key
                            pickedCoverUri = null
                        },
                        label = { Text(label) },
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedCoverUri != null) "Photo picked ✓" else "Pick photo")
                }
            }

            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = HangoutCoral)
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 2 -> validationError = "Please enter an event title (2+ characters)."
                        venueName.trim().length < 2 -> validationError = "Please enter a venue or neighborhood."
                        else -> onSubmit(
                            title,
                            description,
                            category,
                            timeBucket,
                            computedDateLabel,
                            venueName,
                            groupName,
                            coverKey,
                            pickedCoverUri,
                            venueLat,
                            venueLng,
                            scheduledMillis,
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_event_button"),
            ) {
                Text("Publish Hangout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dayKeyToUtcPickerMillis(selectedDay),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val picked = utcPickerMillisToDayKey(utcMillis)
                            selectedDay = picked
                            timeBucket = inferTimeBucket(picked)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Set date", color = HangoutViolet, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = HangoutWhite,
            title = { Text("Pick hangout time", style = MaterialTheme.typography.titleLarge) },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    },
                ) {
                    Text("Set time", color = HangoutViolet, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showMapPicker) {
        LocationPickerDialog(
            initialLat = venueLat,
            initialLng = venueLng,
            initialLabel = venueName,
            profileCity = profileCity,
            deviceLocation = deviceLocation,
            isLocating = isLocating,
            onRequestCurrentLocation = onRequestCurrentLocation,
            onDismiss = { showMapPicker = false },
            onConfirm = { areaLabel, lat, lng ->
                venueName = areaLabel.take(80)
                venueLat = lat
                venueLng = lng
                showMapPicker = false
            },
        )
    }
}

private fun tabIconAndTint(tab: String): Pair<ImageVector, Color> = when (tab) {
    "All Events" -> Icons.Rounded.AutoAwesome to HangoutAmber
    "New groups" -> Icons.Rounded.Person to HangoutViolet
    "Your groups" -> Icons.Rounded.EventNote to HangoutCoral
    "Social activities" -> Icons.Rounded.Celebration to Color(0xFFF59E0B)
    "Hobbies" -> Icons.Rounded.Palette to HangoutViolet
    else -> Icons.Rounded.Groups to HangoutViolet
}
