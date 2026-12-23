package com.example.ui.discover

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HangoutEvent
import com.example.location.DeviceLocation
import com.example.location.formatDistanceLabel
import com.example.location.geocodeCityCoordinates
import com.example.location.hasLocationPermission
import com.example.location.haversineKm
import com.example.location.isMapsApiKeyConfigured
import com.example.location.rememberUpdatedMarkerState
import com.example.location.resolveEventCoordinates
import com.example.ui.components.AttendeeAvatarStack
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.RatingPill
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutSky
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveMapView(
    events: List<HangoutEvent>,
    rsvpIds: Set<String>,
    bookmarkIds: Set<String>,
    onEventClick: (HangoutEvent) -> Unit,
    onBookmarkClick: (HangoutEvent) -> Unit,
    modifier: Modifier = Modifier,
    profileCity: String = "New York",
    deviceLocation: DeviceLocation? = null,
    isLocating: Boolean = false,
    onRequestLocation: () -> Unit = {},
) {
    val context = LocalContext.current
    val mapsConfigured = remember { isMapsApiKeyConfigured() }
    var selectedEventId by remember(events) { mutableStateOf<String?>(null) }
    val selectedEvent = selectedEventId?.let { id -> events.firstOrNull { it.id == id } }

    val cleanProfileCity = profileCity.trim().ifBlank { "New York" }
    var cityLatLng by remember { mutableStateOf<LatLng?>(null) }
    LaunchedEffect(cleanProfileCity) {
        val coords = geocodeCityCoordinates(context, cleanProfileCity)
        if (coords != null) {
            cityLatLng = LatLng(coords.first, coords.second)
        }
    }

    val userLatLng = remember(deviceLocation, cityLatLng) {
        when {
            deviceLocation != null -> LatLng(deviceLocation.latitude, deviceLocation.longitude)
            cityLatLng != null -> cityLatLng
            else -> null
        }
    }
    val userLocationLabel = deviceLocation?.areaLabel ?: cleanProfileCity

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3F1F8))
            .testTag("interactive_map_canvas"),
    ) {
        if (mapsConfigured) {
            val initialLatLng = remember(userLatLng, events) {
                when {
                    userLatLng != null -> userLatLng
                    events.isNotEmpty() -> resolveEventCoordinates(events.first()).let { LatLng(it.first, it.second) }
                    else -> LatLng(40.7580, -73.9855)
                }
            }
            val cameraPositionState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(initialLatLng, 12.2f)
            }

            LaunchedEffect(userLatLng?.latitude, userLatLng?.longitude) {
                userLatLng?.let { loc ->
                    runCatching {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(loc, 12.5f),
                        )
                    }
                }
            }

            val hasPermission = hasLocationPermission(context)
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                contentPadding = PaddingValues(
                    top = 56.dp,
                    bottom = if (selectedEvent != null) 168.dp else 76.dp,
                ),
                properties = MapProperties(
                    isMyLocationEnabled = hasPermission && deviceLocation != null,
                ),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = false,
                    zoomControlsEnabled = false,
                    mapToolbarEnabled = false,
                    compassEnabled = true,
                ),
                onMapClick = { selectedEventId = null },
            ) {
                if (userLatLng != null) {
                    val youState = rememberUpdatedMarkerState(position = userLatLng)
                    MarkerComposable(
                        keys = arrayOf<Any>("you_marker", userLocationLabel, userLatLng.latitude, userLatLng.longitude),
                        state = youState,
                        title = if (deviceLocation != null) "Current location: $userLocationLabel" else "Profile city: $userLocationLabel",
                        zIndex = 3f,
                    ) {
                        UserLocationPinChip(
                            label = userLocationLabel,
                            isLiveGps = deviceLocation != null,
                        )
                    }
                }

                events.forEach { event ->
                    val isSelected = event.id == selectedEvent?.id
                    val isGoing = event.id in rsvpIds
                    val (lat, lng) = resolveEventCoordinates(event)
                    val pos = LatLng(lat, lng)
                    val markerState = rememberUpdatedMarkerState(position = pos)

                    MarkerComposable(
                        keys = arrayOf<Any>(event.id, isSelected, isGoing, event.title, pos),
                        state = markerState,
                        title = event.title,
                        snippet = event.venueName,
                        zIndex = if (isSelected) 2f else if (isGoing) 1f else 0f,
                        onClick = {
                            selectedEventId = event.id
                            true
                        },
                    ) {
                        MapEventPinChip(
                            eventTitle = event.title,
                            isSelected = isSelected,
                            isGoing = isGoing,
                        )
                    }
                }
            }
        } else {
            FallbackStylizedMapCanvas(
                events = events,
                selectedEvent = selectedEvent,
                rsvpIds = rsvpIds,
                userLocationLabel = userLocationLabel,
                isLiveGps = deviceLocation != null,
                onSelectEvent = { selectedEventId = it },
            )
        }

        // Top neighborhood pill + My Location button (+ missing API key notice if needed)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = HangoutWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(50),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = HangoutViolet,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (deviceLocation != null) {
                                "Near ${deviceLocation.areaLabel} • ${events.size} hangouts"
                            } else {
                                "$userLocationLabel • ${events.size} hangouts"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = HangoutInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    color = if (deviceLocation != null) HangoutViolet else HangoutWhite.copy(alpha = 0.94f),
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isLocating, onClick = onRequestLocation)
                        .testTag("map_my_location_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = if (deviceLocation != null) HangoutWhite else HangoutViolet,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Use current location",
                                tint = if (deviceLocation != null) HangoutWhite else HangoutViolet,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (!mapsConfigured) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = HangoutAmberSoft.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.2f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("maps_key_missing_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = HangoutViolet,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.maps_key_missing_banner),
                            style = MaterialTheme.typography.labelSmall,
                            color = HangoutInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Compact selected event preview card shown only when a pin is tapped
        if (selectedEvent != null) {
            val bookmarked = selectedEvent.id in bookmarkIds
            Surface(
                color = HangoutWhite,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 76.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clickable { onEventClick(selectedEvent) }
                    .testTag("map_selected_event_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp),
                ) {
                    HangoutCoverImage(
                        coverKey = selectedEvent.coverKey,
                        coverUri = selectedEvent.coverUri,
                        contentDescription = selectedEvent.title,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedEvent.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${selectedEvent.dateTimeLabel} • ${selectedEvent.venueName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AttendeeAvatarStack(attendeeCount = selectedEvent.attendeeCount, avatarSize = 20.dp)
                            RatingPill(rating = selectedEvent.rating)
                            if (deviceLocation != null) {
                                val (evLat, evLng) = resolveEventCoordinates(selectedEvent)
                                val distKm = haversineKm(deviceLocation.latitude, deviceLocation.longitude, evLat, evLng)
                                Surface(
                                    color = HangoutVioletSoft,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NearMe,
                                            contentDescription = null,
                                            tint = HangoutViolet,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = formatDistanceLabel(distKm),
                                            style = MaterialTheme.typography.labelSmall,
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
                    IconButton(
                        onClick = { onBookmarkClick(selectedEvent) },
                        modifier = Modifier.testTag("map_card_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save event",
                            tint = if (bookmarked) HangoutViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { selectedEventId = null },
                        modifier = Modifier.testTag("map_card_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hide event card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapEventPinChip(
    eventTitle: String,
    isSelected: Boolean,
    isGoing: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = when {
            isSelected -> HangoutViolet
            isGoing -> HangoutCoral
            else -> HangoutWhite
        },
        shape = RoundedCornerShape(50),
        shadowElevation = if (isSelected) 8.dp else 4.dp,
        border = BorderStroke(
            width = 2.dp,
            color = if (isSelected || isGoing) HangoutWhite else HangoutViolet.copy(alpha = 0.45f),
        ),
        modifier = modifier.widthIn(max = 176.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (isSelected || isGoing) HangoutWhite else HangoutViolet,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = eventTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isSelected || isGoing) HangoutWhite else HangoutInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UserLocationPinChip(
    label: String,
    isLiveGps: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = HangoutInk,
        shape = RoundedCornerShape(50),
        shadowElevation = 6.dp,
        border = BorderStroke(2.dp, HangoutWhite),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = if (isLiveGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = HangoutMint,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "You • ${label.take(18)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = HangoutWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FallbackStylizedMapCanvas(
    events: List<HangoutEvent>,
    selectedEvent: HangoutEvent?,
    rsvpIds: Set<String>,
    userLocationLabel: String,
    isLiveGps: Boolean,
    onSelectEvent: (String?) -> Unit,
) {
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onSelectEvent(null) }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    zoom = (zoom * zoomChange).coerceIn(0.85f, 1.8f)
                    panX = (panX + pan.x).coerceIn(-180f, 180f)
                    panY = (panY + pan.y).coerceIn(-180f, 180f)
                }
            },
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color(0xFFF3F1F8))

            val riverPath = Path().apply {
                moveTo(0f, size.height * 0.14f)
                cubicTo(
                    size.width * 0.25f, size.height * 0.24f,
                    size.width * 0.12f, size.height * 0.65f,
                    size.width * 0.22f, size.height,
                )
            }
            drawPath(
                path = riverPath,
                color = HangoutSky.copy(alpha = 0.42f),
                style = Stroke(width = 64f, cap = StrokeCap.Round),
            )

            drawRoundRect(
                color = HangoutMint.copy(alpha = 0.34f),
                topLeft = Offset(size.width * 0.34f + panX * 0.3f, size.height * 0.18f + panY * 0.3f),
                size = Size(size.width * 0.26f, size.height * 0.26f),
                cornerRadius = CornerRadius(36f, 36f),
            )
            drawRoundRect(
                color = HangoutMint.copy(alpha = 0.26f),
                topLeft = Offset(size.width * 0.62f + panX * 0.3f, size.height * 0.52f + panY * 0.3f),
                size = Size(size.width * 0.24f, size.height * 0.18f),
                cornerRadius = CornerRadius(28f, 28f),
            )

            val roadColor = HangoutWhite.copy(alpha = 0.9f)
            for (i in 1..6) {
                val y = size.height * (i / 7f) + panY * 0.2f
                drawLine(roadColor, Offset(0f, y), Offset(size.width, y), strokeWidth = if (i % 2 == 0) 9f else 4f)
            }
            for (i in 1..5) {
                val x = size.width * (i / 6f) + panX * 0.2f
                drawLine(roadColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = if (i == 3) 10f else 4f)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset {
                IntOffset(
                    (0.5f * widthPx + panX - 58).roundToInt().coerceIn(12, (widthPx - 140).roundToInt().coerceAtLeast(12)),
                    (0.36f * heightPx + panY - 28).roundToInt().coerceIn(72, (heightPx * 0.62f).roundToInt().coerceAtLeast(72)),
                )
            },
        ) {
            UserLocationPinChip(
                label = userLocationLabel,
                isLiveGps = isLiveGps,
                modifier = Modifier.testTag("map_user_location_pin"),
            )
        }

        events.forEach { event ->
            val isSelected = event.id == selectedEvent?.id
            val isGoing = event.id in rsvpIds
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.15f else 1f,
                animationSpec = spring(),
                label = "pinScale",
            )
            val px = ((event.mapX.toFloat() - 0.5f) * zoom + 0.5f) * widthPx + panX
            val py = ((event.mapY.toFloat() - 0.5f) * zoom + 0.5f) * (heightPx * 0.72f) + panY + heightPx * 0.06f

            MapEventPinChip(
                eventTitle = event.title,
                isSelected = isSelected,
                isGoing = isGoing,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (px - 60).roundToInt().coerceIn(12, (widthPx - 160).roundToInt().coerceAtLeast(12)),
                            (py - 28).roundToInt().coerceIn(88, (heightPx * 0.68f).roundToInt().coerceAtLeast(88)),
                        )
                    }
                    .scale(scale)
                    .clickable { onSelectEvent(event.id) }
                    .testTag("map_pin_${event.id}"),
            )
        }
    }
}
