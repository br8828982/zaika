package com.zaika.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Real device GPS via android LocationManager (GPS + NETWORK providers).
 * Deliberately no Google Play Services dependency, so it works on every
 * phone, including ones without Play Services. Location is only read
 * while the owning screen is open and [active] is true.
 */
data class LatLng(val lat: Double, val lng: Double)

class DeviceLocationState {
    var permissionGranted by mutableStateOf(false)
    var permissionDenied by mutableStateOf(false)
    var gpsEnabled by mutableStateOf(true)
    var fix by mutableStateOf<LatLng?>(null)
    var fixTimeMillis by mutableStateOf(0L)

    /** Set by the composable; call to show the system permission dialog. */
    var requestPermission: () -> Unit = {}

    val statusText: String
        get() = when {
            permissionDenied -> "Location permission denied — enable it in Settings > Apps > Zaika > Permissions"
            !permissionGranted -> "Location permission not granted yet"
            !gpsEnabled -> "Device location is switched off — turn on Location in phone settings"
            fix == null -> "Searching for GPS fix…"
            else -> "GPS fix acquired"
        }
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

@Composable
fun rememberDeviceLocation(active: Boolean): DeviceLocationState {
    val context = LocalContext.current
    val state = remember { DeviceLocationState() }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.any { it }
        state.permissionGranted = granted
        state.permissionDenied = !granted
    }
    state.requestPermission = {
        launcher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    LaunchedEffect(active) {
        state.permissionGranted = hasLocationPermission(context)
        if (state.permissionGranted) state.permissionDenied = false
    }

    DisposableEffect(active, state.permissionGranted) {
        if (!active || !state.permissionGranted) {
            return@DisposableEffect onDispose { }
        }
        val locationManager =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@DisposableEffect onDispose { }

        state.gpsEnabled = try {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) {
            false
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                state.fix = LatLng(location.latitude, location.longitude)
                state.fixTimeMillis = System.currentTimeMillis()
                state.gpsEnabled = true
            }

            @Deprecated("Deprecated in API 29, still called on older devices")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
                // No-op; provider enabled/disabled callbacks cover state.
            }

            override fun onProviderEnabled(provider: String) {
                state.gpsEnabled = true
            }

            override fun onProviderDisabled(provider: String) {
                state.gpsEnabled = try {
                    locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                        locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                } catch (_: Exception) {
                    false
                }
            }
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { provider ->
            try {
                locationManager.getProvider(provider) != null
            } catch (_: Exception) {
                false
            }
        }

        // Seed with the freshest last-known fix so the map is useful at once.
        try {
            providers.mapNotNull { locationManager.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
                ?.let { last ->
                    if (state.fix == null) {
                        state.fix = LatLng(last.latitude, last.longitude)
                        state.fixTimeMillis = last.time
                    }
                }
        } catch (_: SecurityException) {
            state.permissionGranted = false
        }

        try {
            providers.forEach { provider ->
                locationManager.requestLocationUpdates(provider, 4000L, 5f, listener)
            }
        } catch (_: SecurityException) {
            state.permissionGranted = false
        } catch (_: IllegalArgumentException) {
            // Provider vanished; the other provider may still deliver.
        }

        onDispose {
            try {
                locationManager.removeUpdates(listener)
            } catch (_: Exception) {
                // Already removed.
            }
        }
    }

    return state
}
