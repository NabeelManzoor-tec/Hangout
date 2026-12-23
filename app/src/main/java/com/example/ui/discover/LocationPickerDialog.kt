package com.example.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.R
import com.example.location.DeviceLocation
import com.example.location.geocodeCityCoordinates
import com.example.location.isMapsApiKeyConfigured
import com.example.location.rememberUpdatedMarkerState
import com.example.location.reverseGeocodeArea
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LocationPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    initialLabel: String,
    profileCity: String = "New York",
    deviceLocation: DeviceLocation?,
    isLocating: Boolean,
    onRequestCurrentLocation: ((DeviceLocation) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (areaLabel: String, latitude: Double, longitude: Double) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mapsConfigured = remember { isMapsApiKeyConfigured() }

    val startLat = initialLat ?: deviceLocation?.latitude ?: 40.7580
    val startLng = initialLng ?: deviceLocation?.longitude ?: -73.9855
    var pickedLatLng by remember { mutableStateOf(LatLng(startLat, startLng)) }
    var areaLabel by remember {
        mutableStateOf(
            initialLabel.trim().ifEmpty {
                deviceLocation?.areaLabel ?: profileCity.ifBlank { "Tap map to place pin" }
            },
        )
    }
    var isGeocoding by remember { mutableStateOf(false) }

    LaunchedEffect(profileCity, initialLat, initialLng, deviceLocation) {
        if (initialLat == null && initialLng == null && deviceLocation == null && profileCity.isNotBlank()) {
            val coords = geocodeCityCoordinates(context, profileCity)
            if (coords != null) {
                pickedLatLng = LatLng(coords.first, coords.second)
            }
        }
    }

    fun updatePickedPoint(latLng: LatLng) {
        pickedLatLng = latLng
        isGeocoding = true
        scope.launch {
            val resolved = reverseGeocodeArea(context, latLng.latitude, latLng.longitude)
            areaLabel = if (resolved == "Current location") {
                String.format(Locale.US, "Pinned spot (%.4f, %.4f)", latLng.latitude, latLng.longitude)
            } else {
                resolved
            }
            isGeocoding = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }
        Surface(
            color = HangoutWhite,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (mapsConfigured) {
                    val cameraPositionState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(pickedLatLng, 14f)
                    }

                    LaunchedEffect(pickedLatLng.latitude, pickedLatLng.longitude) {
                        runCatching {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLng(pickedLatLng),
                            )
                        }
                    }

                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        uiSettings = MapUiSettings(
                            myLocationButtonEnabled = false,
                            zoomControlsEnabled = false,
                            mapToolbarEnabled = false,
                        ),
                        onMapClick = { latLng ->
                            updatePickedPoint(latLng)
                        },
                    ) {
                        Marker(
                            state = rememberUpdatedMarkerState(position = pickedLatLng),
                            title = areaLabel,
                        )
                    }
                } else {
                    var normX by remember { mutableFloatStateOf(0.5f) }
                    var normY by remember { mutableFloatStateOf(0.45f) }
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF3F1F8))
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0.15f, 0.78f)
                                    normX = nx
                                    normY = ny
                                    val newLat = startLat + (0.5f - ny) * 0.04
                                    val newLng = startLng + (nx - 0.5f) * 0.04
                                    updatePickedPoint(LatLng(newLat, newLng))
                                }
                            },
                    ) {
                        val w = constraints.maxWidth.toFloat()
                        val h = constraints.maxHeight.toFloat()
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(Color(0xFFF3F1F8))
                            val roadColor = HangoutWhite.copy(alpha = 0.92f)
                            for (i in 1..6) {
                                val y = size.height * (i / 7f)
                                drawLine(roadColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 6f)
                            }
                            for (i in 1..5) {
                                val x = size.width * (i / 6f)
                                drawLine(roadColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 6f)
                            }
                        }
                        Surface(
                            color = HangoutViolet,
                            shape = CircleShape,
                            border = BorderStroke(3.dp, HangoutWhite),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .offset {
                                    IntOffset((normX * w - 22).roundToInt(), (normY * h - 22).roundToInt())
                                }
                                .size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutWhite)
                            }
                        }
                    }
                }

                // Top header bar
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Surface(
                        color = HangoutWhite.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, HangoutOutline),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("location_picker_close_button"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close map picker", tint = HangoutInk)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pick hangout spot",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HangoutInk,
                                )
                                Text(
                                    text = "Tap anywhere on the map",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    onRequestCurrentLocation { loc ->
                                        pickedLatLng = LatLng(loc.latitude, loc.longitude)
                                        areaLabel = loc.areaLabel
                                    }
                                },
                                enabled = !isLocating,
                                modifier = Modifier.testTag("location_picker_my_location"),
                            ) {
                                if (isLocating) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = HangoutViolet, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = "Center on my location", tint = HangoutViolet)
                                }
                            }
                        }
                    }

                    if (!mapsConfigured) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = HangoutAmberSoft,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.2f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.maps_key_missing_banner),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HangoutInk,
                                )
                            }
                        }
                    }
                }

                // Bottom confirmation sheet (safely inset above system nav buttons)
                Surface(
                    color = HangoutWhite,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 22.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = HangoutVioletSoft,
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isGeocoding) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, color = HangoutViolet, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutViolet)
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = areaLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.4f, %.4f",
                                        pickedLatLng.latitude,
                                        pickedLatLng.longitude,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val finalLabel = if (areaLabel == "Tap map to place pin" || areaLabel.isBlank()) {
                                    String.format(Locale.US, "Pinned spot (%.4f, %.4f)", pickedLatLng.latitude, pickedLatLng.longitude)
                                } else {
                                    areaLabel
                                }
                                onConfirm(finalLabel, pickedLatLng.latitude, pickedLatLng.longitude)
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("location_picker_confirm_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.confirm_location),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
