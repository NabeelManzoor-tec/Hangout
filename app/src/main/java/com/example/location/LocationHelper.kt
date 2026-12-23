package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.data.model.HangoutEvent
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val areaLabel: String,
)

fun hasLocationPermission(context: Context): Boolean {
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return coarseGranted || fineGranted
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentDeviceLocation(context: Context): Result<DeviceLocation> {
    if (!hasLocationPermission(context)) {
        return Result.failure(SecurityException("Location permission not granted"))
    }
    return try {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()
        var location: Location? = try {
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token,
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (location == null) {
            location = try {
                fusedClient.lastLocation.await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

        if (location == null) {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (manager != null) {
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                )
                for (provider in providers) {
                    val candidate = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                    if (candidate != null) {
                        location = candidate
                        break
                    }
                }
            }
        }

        if (location == null) {
            return Result.failure(
                IllegalStateException("Location unavailable. Turn on device location services and try again."),
            )
        }

        val areaLabel = reverseGeocodeArea(context, location.latitude, location.longitude)
        Result.success(
            DeviceLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                areaLabel = areaLabel,
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun reverseGeocodeArea(
    context: Context,
    latitude: Double,
    longitude: Double,
): String {
    if (!Geocoder.isPresent()) return "Current location"
    return try {
        val geocoder = Geocoder(context, Locale.getDefault())
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(latitude, longitude, 1) { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1).orEmpty()
            }
        }
        val first = addresses.firstOrNull()
        val locality = first?.locality?.takeIf { it.isNotBlank() }
        val subLocality = first?.subLocality?.takeIf { it.isNotBlank() }
        val admin = first?.adminArea?.takeIf { it.isNotBlank() }
        when {
            subLocality != null && locality != null && subLocality != locality -> "$subLocality, $locality"
            locality != null -> locality
            subLocality != null -> subLocality
            admin != null -> admin
            else -> "Current location"
        }.take(60)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        "Current location"
    }
}

suspend fun geocodeCityCoordinates(
    context: Context,
    city: String,
): Pair<Double, Double>? {
    val cleanCity = city.trim()
    if (cleanCity.isEmpty()) return null
    val geocoded = if (Geocoder.isPresent()) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(cleanCity, 1) { result ->
                        if (cont.isActive) cont.resume(result)
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName(cleanCity, 1).orEmpty()
                }
            }
            addresses.firstOrNull()?.let { it.latitude to it.longitude }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    } else {
        null
    }
    if (geocoded != null) return geocoded

    val key = cleanCity.lowercase(Locale.ROOT)
    return FALLBACK_CITY_COORDS.entries.firstOrNull { (name, _) -> key.contains(name) }?.value
}

private val FALLBACK_CITY_COORDS: Map<String, Pair<Double, Double>> = mapOf(
    "new york" to (40.7580 to -73.9855),
    "nyc" to (40.7580 to -73.9855),
    "manhattan" to (40.7831 to -73.9712),
    "brooklyn" to (40.6782 to -73.9442),
    "san francisco" to (37.7749 to -122.4194),
    "los angeles" to (34.0522 to -118.2437),
    "chicago" to (41.8781 to -87.6298),
    "austin" to (30.2672 to -97.7431),
    "seattle" to (47.6062 to -122.3321),
    "boston" to (42.3601 to -71.0589),
    "miami" to (25.7617 to -80.1918),
    "denver" to (39.7392 to -104.9903),
    "toronto" to (43.6532 to -79.3832),
    "london" to (51.5072 to -0.1276),
    "paris" to (48.8566 to 2.3522),
    "berlin" to (52.5200 to 13.4050),
    "tokyo" to (35.6762 to 139.6503),
    "dubai" to (25.2048 to 55.2708),
    "cairo" to (30.0444 to 31.2357),
    "sydney" to (-33.8688 to 151.2093),
)

fun resolveEventCoordinates(event: HangoutEvent): Pair<Double, Double> {
    val lat = event.latitude
    val lng = event.longitude
    if (lat != null && lng != null) {
        return lat to lng
    }
    val venue = event.venueName.lowercase(Locale.ROOT)
    return when {
        "central park" in venue -> 40.7829 to -73.9654
        "west village" in venue -> 40.7336 to -74.0027
        "hudson" in venue -> 41.4290 to -73.9560
        "soho" in venue -> 40.7233 to -74.0030
        "bryant" in venue -> 40.7536 to -73.9832
        else -> 40.7484 to -73.9857
    }
}

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
}

fun formatDistanceLabel(km: Double): String {
    return when {
        km < 1.0 -> "${(km * 1000.0).roundToInt().coerceAtLeast(50)} m away"
        km < 25.0 -> String.format(Locale.US, "%.1f km away", km)
        else -> "${km.roundToInt()} km away"
    }
}

@Stable
class LocationController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onError: (String) -> Unit,
    private val launchPermissionPrompt: () -> Unit,
) {
    var deviceLocation by mutableStateOf<DeviceLocation?>(null)
        private set
    var isLocating by mutableStateOf(false)
        private set

    private var pendingCallback: ((DeviceLocation) -> Unit)? = null

    fun requestLocation(onSuccess: (DeviceLocation) -> Unit) {
        if (hasLocationPermission(context)) {
            fetchAndDeliver(onSuccess)
        } else {
            pendingCallback = onSuccess
            launchPermissionPrompt()
        }
    }

    internal fun onPermissionResult(granted: Boolean) {
        val callback = pendingCallback
        pendingCallback = null
        if (granted) {
            fetchAndDeliver(callback ?: {})
        } else {
            isLocating = false
            onError("Allow location access to discover hangouts near you.")
        }
    }

    private fun fetchAndDeliver(onSuccess: (DeviceLocation) -> Unit) {
        if (isLocating) return
        isLocating = true
        scope.launch {
            val result = fetchCurrentDeviceLocation(context)
            isLocating = false
            result.onSuccess { loc ->
                deviceLocation = loc
                onSuccess(loc)
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Couldn't determine your current location.")
            }
        }
    }
}

@Composable
fun rememberLocationController(
    onError: (String) -> Unit,
): LocationController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    lateinit var controller: LocationController
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        controller.onPermissionResult(granted)
    }
    controller = remember(context, scope) {
        LocationController(
            context = context,
            scope = scope,
            onError = onError,
            launchPermissionPrompt = {
                permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            },
        )
    }
    return controller
}
