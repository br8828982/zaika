package com.zaika.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zaika.app.data.Nominatim
import com.zaika.app.data.PickedLocation
import com.zaika.app.ui.theme.LocalZaikaTokens
import com.zaika.app.ui.theme.ZaikaRadius
import com.zaika.app.ui.theme.ZaikaSpacing
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File

/**
 * Zomato-style location picker: full-screen OpenStreetMap, fixed centre
 * pin (map moves under it), debounced Nominatim reverse geocoding on
 * settle, place search, and a real-GPS "current location" button.
 * If reverse geocoding fails the card shows raw coordinates — an
 * address is never invented.
 */
@Composable
fun LocationPickerDialog(
    initial: LatLng?,
    onDismiss: () -> Unit,
    onConfirm: (PickedLocation) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LocationPickerContent(initial, onDismiss, onConfirm)
    }
}

@Composable
private fun LocationPickerContent(
    initial: LatLng?,
    onDismiss: () -> Unit,
    onConfirm: (PickedLocation) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalZaikaTokens.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Kolkata is only the opening camera when nothing is known yet;
    // the pin/address always come from the real map centre.
    val startPoint = initial ?: LatLng(22.5726, 88.3639)
    var centre by remember { mutableStateOf(startPoint) }
    var picked by remember { mutableStateOf<PickedLocation?>(null) }
    var geocoding by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PickedLocation>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var gpsRequested by remember { mutableStateOf(false) }
    var centredOnGps by remember { mutableStateOf(false) }
    val deviceLocation = rememberDeviceLocation(active = true)

    val mapView = remember {
        val config = Configuration.getInstance()
        config.userAgentValue = "Zaika/0.2.1 (Android)"
        val basePath = File(context.cacheDir, "osmdroid")
        config.osmdroidBasePath = basePath
        config.osmdroidTileCache = File(basePath, "tiles")
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            controller.setZoom(if (initial != null) 16.0 else 12.0)
            controller.setCenter(GeoPoint(startPoint.lat, startPoint.lng))
            zoomController.setVisibility(
                org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER
            )
            addMapListener(object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean {
                    val c = mapCenter
                    centre = LatLng(c.latitude, c.longitude)
                    return false
                }

                override fun onZoom(event: ZoomEvent?): Boolean = false
            })
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    fun moveTo(point: LatLng, zoom: Double = 16.0) {
        mapView.controller.animateTo(GeoPoint(point.lat, point.lng), zoom, 600L)
        centre = point
    }

    // Centre on a real GPS fix: once on open (if already permitted and
    // no initial point), and whenever the user taps the GPS button.
    LaunchedEffect(deviceLocation.fix, gpsRequested) {
        val fix = deviceLocation.fix ?: return@LaunchedEffect
        if (gpsRequested || (initial == null && !centredOnGps)) {
            centredOnGps = true
            moveTo(fix)
        }
    }

    // Debounced reverse geocode — runs after the map settles, not on
    // every scroll event (Nominatim fair-use).
    LaunchedEffect(centre) {
        geocoding = true
        delay(700)
        val result = Nominatim.reverse(centre.lat, centre.lng)
        picked = result ?: PickedLocation(
            latitude = centre.lat,
            longitude = centre.lng,
            title = "Pinned location",
            addressLine = String.format("%.5f, %.5f", centre.lat, centre.lng)
        )
        geocoding = false
    }

    // Debounced place search.
    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.length < 3) {
            searchResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(600)
        searchResults = Nominatim.search(query)
        searching = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(tokens.background)
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                map.overlayManager.tilesOverlay.setColorFilter(
                    if (tokens.isDark) TilesOverlay.INVERT_COLORS else null
                )
            }
        )

        // Fixed centre pin; tip sits on the map centre.
        Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = tokens.primary,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-24).dp)
                .size(48.dp)
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .size(6.dp)
                .clip(CircleShape)
                .background(tokens.primary)
        )

        Text(
            "© OpenStreetMap contributors",
            color = Color.Black.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 168.dp)
                .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )

        // Top bar: back + search.
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = ZaikaSpacing.screenPadding, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(tokens.surface)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.ArrowBack, contentDescription = "Back",
                        tint = tokens.textPrimary, modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search area, street, landmark…") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search, contentDescription = null,
                            tint = tokens.primary
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            Icon(
                                Icons.Filled.Close, contentDescription = "Clear search",
                                tint = tokens.textSecondary,
                                modifier = Modifier.clickable { searchQuery = "" }
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(ZaikaRadius.pill),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.surface,
                        unfocusedContainerColor = tokens.surface,
                        focusedBorderColor = tokens.primary,
                        unfocusedBorderColor = tokens.border,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            if (searching || searchResults.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(ZaikaRadius.card))
                        .clip(RoundedCornerShape(ZaikaRadius.card))
                        .background(tokens.surface)
                        .border(1.dp, tokens.border, RoundedCornerShape(ZaikaRadius.card))
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp)
                ) {
                    if (searching) {
                        Text(
                            "Searching…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    } else {
                        searchResults.forEach { result ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val lat = result.latitude
                                        val lng = result.longitude
                                        if (lat != null && lng != null) {
                                            moveTo(LatLng(lat, lng))
                                        }
                                        searchQuery = ""
                                        searchResults = emptyList()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn, contentDescription = null,
                                    tint = tokens.primary, modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        result.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.textPrimary,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        result.addressLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // GPS button above the bottom card.
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = ZaikaSpacing.screenPadding, bottom = 176.dp)
                .size(48.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(tokens.surface)
                .clickable {
                    gpsRequested = true
                    if (!deviceLocation.permissionGranted) {
                        deviceLocation.requestPermission()
                    } else {
                        deviceLocation.fix?.let { moveTo(it) }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.MyLocation, contentDescription = "Use current location",
                tint = tokens.primary, modifier = Modifier.size(24.dp)
            )
        }

        // Bottom card: picked place + confirm.
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(tokens.surface)
                .navigationBarsPadding()
                .padding(horizontal = ZaikaSpacing.screenPadding, vertical = 16.dp)
        ) {
            Text(
                "Deliver here",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accent,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.LocationOn, contentDescription = null,
                    tint = tokens.primary, modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            geocoding -> "Finding address…"
                            picked != null -> picked!!.title
                            else -> "Move the map to your location"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        when {
                            geocoding -> String.format(
                                "%.5f, %.5f", centre.lat, centre.lng
                            )
                            picked != null -> picked!!.addressLine
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    if (gpsRequested && deviceLocation.fix == null) {
                        Text(
                            deviceLocation.statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accent
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = "Confirm location",
                enabled = picked != null && !geocoding,
                onClick = { picked?.let(onConfirm) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
