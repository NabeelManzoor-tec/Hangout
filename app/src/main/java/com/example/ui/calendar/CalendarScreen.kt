package com.example.ui.calendar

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HangoutEvent
import com.example.data.model.UiState
import com.example.location.DeviceLocation
import com.example.location.formatDistanceLabel
import com.example.location.haversineKm
import com.example.location.resolveEventCoordinates
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.HangoutErrorState
import com.example.ui.components.HangoutLoadingState
import com.example.ui.discover.CreateEventBottomSheet
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite

@Composable
fun CalendarScreen(
    eventsState: UiState<List<HangoutEvent>>,
    rsvpIds: Set<String>,
    profileCity: String = "New York",
    deviceLocation: DeviceLocation? = null,
    isLocating: Boolean = false,
    onRequestCurrentLocation: ((DeviceLocation) -> Unit) -> Unit = {},
    onEventClick: (HangoutEvent) -> Unit,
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
) {
    val context = LocalContext.current
    val today = remember { todayDayKey() }
    var displayYear by remember { mutableIntStateOf(today.year) }
    var displayMonth by remember { mutableIntStateOf(today.monthZeroBased) }
    var selectedDay by remember { mutableStateOf(today) }
    var showScheduleSheet by remember { mutableStateOf(false) }

    val monthCells = remember(displayYear, displayMonth) {
        buildMonthGridDays(displayYear, displayMonth)
    }

    val allEvents = (eventsState as? UiState.Success)?.data ?: emptyList()

    val eventsByDay = remember(allEvents) {
        allEvents
            .sortedBy { resolveEventScheduledMillis(it) }
            .groupBy { resolveEventDayKey(it) }
    }

    val selectedDayEvents = remember(eventsByDay, selectedDay) {
        eventsByDay[selectedDay].orEmpty()
    }

    val upcomingEvents = remember(allEvents) {
        allEvents.sortedBy { resolveEventScheduledMillis(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite),
    ) {
        // Screen Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.nav_calendar),
                    style = MaterialTheme.typography.headlineLarge,
                    color = HangoutInk,
                )
                Text(
                    text = "Plan and browse upcoming hangouts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedDay != today || displayYear != today.year || displayMonth != today.monthZeroBased) {
                    OutlinedButton(
                        onClick = {
                            displayYear = today.year
                            displayMonth = today.monthZeroBased
                            selectedDay = today
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, HangoutOutline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_today_button"),
                    ) {
                        Text("Today", style = MaterialTheme.typography.labelLarge, color = HangoutViolet)
                    }
                }
                Button(
                    onClick = { showScheduleSheet = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_schedule_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Schedule", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        when (eventsState) {
            is UiState.Loading -> HangoutLoadingState("Loading your hangout schedule…")
            is UiState.Error -> HangoutErrorState(eventsState.message)
            is UiState.Success -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("calendar_scroll_list"),
                ) {
                    // Month Grid Card
                    item {
                        Surface(
                            color = HangoutWhite,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, HangoutOutline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            ) {
                                // Month controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    IconButton(
                                        onClick = {
                                            val (y, m) = shiftMonth(displayYear, displayMonth, -1)
                                            displayYear = y
                                            displayMonth = m
                                        },
                                        modifier = Modifier.testTag("calendar_prev_month"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = "Previous month",
                                            tint = HangoutInk,
                                        )
                                    }
                                    Text(
                                        text = formatMonthYear(displayYear, displayMonth),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = HangoutInk,
                                    )
                                    IconButton(
                                        onClick = {
                                            val (y, m) = shiftMonth(displayYear, displayMonth, 1)
                                            displayYear = y
                                            displayMonth = m
                                        },
                                        modifier = Modifier.testTag("calendar_next_month"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Next month",
                                            tint = HangoutInk,
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                // Day-of-week header
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dow ->
                                        Text(
                                            text = dow,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                // Month day rows
                                val weeks = monthCells.chunked(7)
                                weeks.forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        week.forEach { day ->
                                            if (day == null) {
                                                Box(modifier = Modifier.weight(1f).height(48.dp))
                                            } else {
                                                val dayEvents = eventsByDay[day].orEmpty()
                                                val hasGoing = dayEvents.any { it.id in rsvpIds }
                                                val isSelected = day == selectedDay
                                                val isToday = day == today

                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            when {
                                                                isSelected -> HangoutViolet
                                                                isToday -> HangoutVioletSoft
                                                                else -> HangoutWhite
                                                            },
                                                        )
                                                        .clickable { selectedDay = day }
                                                        .padding(vertical = 6.dp)
                                                        .testTag("calendar_day_${day.storageKey()}"),
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = day.dayOfMonth.toString(),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                            color = when {
                                                                isSelected -> HangoutWhite
                                                                isToday -> HangoutViolet
                                                                else -> HangoutInk
                                                            },
                                                        )
                                                        Spacer(Modifier.height(3.dp))
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            modifier = Modifier.height(6.dp),
                                                        ) {
                                                            if (hasGoing) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (isSelected) HangoutAmberSoft else HangoutCoral),
                                                                )
                                                            }
                                                            if (dayEvents.isNotEmpty() && (!hasGoing || dayEvents.size > 1)) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (isSelected) HangoutWhite else HangoutViolet),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                // Legend
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(HangoutCoral))
                                        Spacer(Modifier.width(6.dp))
                                        Text("You're going", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(HangoutViolet))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Hangout scheduled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Selected day header
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatShortDayHeader(selectedDay),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = HangoutInk,
                                )
                                Text(
                                    text = if (selectedDayEvents.isEmpty()) "Open day" else "${selectedDayEvents.size} hangout(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { showScheduleSheet = true },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, HangoutViolet),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("calendar_schedule_day_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.schedule_hangout), color = HangoutViolet)
                            }
                        }
                    }

                    if (selectedDayEvents.isEmpty()) {
                        item {
                            Surface(
                                color = HangoutSurfaceSoft,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(18.dp),
                                ) {
                                    Surface(
                                        color = HangoutVioletSoft,
                                        shape = CircleShape,
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = HangoutViolet)
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Nothing scheduled for this day",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Tap Schedule hangout to invite friends here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(selectedDayEvents, key = { "sel_${it.id}" }) { event ->
                            ScheduledEventCard(
                                event = event,
                                isGoing = event.id in rsvpIds,
                                distanceLabel = deviceLocation?.let { loc ->
                                    val (lat, lng) = resolveEventCoordinates(event)
                                    formatDistanceLabel(haversineKm(loc.latitude, loc.longitude, lat, lng))
                                },
                                onClick = { onEventClick(event) },
                                onExportToDeviceCalendar = { launchAddToDeviceCalendar(context, event) },
                            )
                        }
                    }

                    // All upcoming scheduled list
                    if (upcomingEvents.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "All upcoming hangouts",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = HangoutInk,
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth(),
                            )
                        }

                        items(upcomingEvents, key = { "up_${it.id}" }) { event ->
                            ScheduledEventCard(
                                event = event,
                                isGoing = event.id in rsvpIds,
                                distanceLabel = deviceLocation?.let { loc ->
                                    val (lat, lng) = resolveEventCoordinates(event)
                                    formatDistanceLabel(haversineKm(loc.latitude, loc.longitude, lat, lng))
                                },
                                onClick = { onEventClick(event) },
                                onExportToDeviceCalendar = { launchAddToDeviceCalendar(context, event) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showScheduleSheet) {
        CreateEventBottomSheet(
            initialDay = selectedDay,
            profileCity = profileCity,
            deviceLocation = deviceLocation,
            isLocating = isLocating,
            onRequestCurrentLocation = onRequestCurrentLocation,
            onDismiss = { showScheduleSheet = false },
            onSubmit = { title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt ->
                onCreateEvent(title, desc, cat, bucket, date, venue, group, coverKey, coverUri, lat, lng, scheduledAt) {
                    showScheduleSheet = false
                }
            },
        )
    }
}

@Composable
private fun ScheduledEventCard(
    event: HangoutEvent,
    isGoing: Boolean,
    distanceLabel: String?,
    onClick: () -> Unit,
    onExportToDeviceCalendar: () -> Unit,
) {
    Surface(
        color = HangoutWhite,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HangoutOutline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_event_card_${event.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            HangoutCoverImage(
                coverKey = event.coverKey,
                coverUri = event.coverUri,
                contentDescription = event.title,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isGoing) {
                        Surface(
                            color = HangoutAmberSoft,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = "Going ✓",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HangoutInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (distanceLabel != null) {
                        Text(
                            text = distanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = HangoutViolet,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = HangoutViolet,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = event.dateTimeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = HangoutCoral,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = event.venueName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onExportToDeviceCalendar,
                modifier = Modifier.testTag("calendar_export_${event.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = stringResource(R.string.add_to_calendar),
                    tint = HangoutViolet,
                )
            }
        }
    }
}
