package com.example.location

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.BuildConfig
import com.example.data.model.HangoutEvent
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MarkerState

fun isMapsApiKeyConfigured(): Boolean {
    val key = BuildConfig.MAPS_API_KEY.trim()
    return key.isNotEmpty() &&
        key != "MY_MAPS_API_KEY" &&
        key != "YOUR_API_KEY" &&
        !key.equals("null", ignoreCase = true)
}

@Composable
fun rememberUpdatedMarkerState(position: LatLng): MarkerState {
    return remember {
        MarkerState(position = position)
    }.apply {
        this.position = position
    }
}

fun launchDirectionsInGoogleMaps(context: Context, event: HangoutEvent) {
    val (lat, lng) = resolveEventCoordinates(event)
    val mapsAppUri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng",
    )
    val geoFallbackUri = Uri.parse(
        "geo:$lat,$lng?q=$lat,$lng(${Uri.encode(event.venueName)})",
    )

    val googleMapsIntent = Intent(Intent.ACTION_VIEW, mapsAppUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    val handledByMapsApp = runCatching {
        if (googleMapsIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(googleMapsIntent)
            true
        } else {
            false
        }
    }.getOrDefault(false)

    if (handledByMapsApp) return

    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, mapsAppUri))
    }.recoverCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, geoFallbackUri))
    }.onFailure {
        Toast.makeText(
            context,
            "No maps or browser app available for directions.",
            Toast.LENGTH_SHORT,
        ).show()
    }
}
