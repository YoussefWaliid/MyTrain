package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.EstimatedTrainPosition
import com.example.model.LocationUiState
import com.example.model.Station
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.EmeraldAccent
import com.example.utils.GeoUtils
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapScreen(
    isArabic: Boolean,
    isOffline: Boolean,
    stations: List<Station>,
    estimatedTrains: List<EstimatedTrainPosition>,
    locationState: LocationUiState,
    onSetDeparture: (String) -> Unit,
    onRefreshLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Default to Offline Vector Map when offline, or OpenStreetMap when online
    var mapMode by remember(isOffline) { mutableIntStateOf(if (isOffline) 1 else 0) }
    var selectedStation by remember(stations) { mutableStateOf(stations.firstOrNull()) }
    var centerTrigger by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = mapMode == 0,
                    onClick = { mapMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("map_osm_tab")
                ) {
                    Text(if (isArabic) "خريطة الشوارع" else "Street Map")
                }
                SegmentedButton(
                    selected = mapMode == 1,
                    onClick = { mapMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("map_offline_tab")
                ) {
                    Text(if (isArabic) "مخطط أوفلاين" else "Offline Rail Map")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                IconButton(
                    onClick = {
                        onRefreshLocation()
                        centerTrigger++
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = if (isArabic) "تحديد موقعي" else "Center on me",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (mapMode == 0) {
                OsmRailMapView(
                    isArabic = isArabic,
                    stations = stations,
                    estimatedTrains = estimatedTrains,
                    locationState = locationState,
                    centerTrigger = centerTrigger,
                    onStationSelected = { selectedStation = it }
                )
            } else {
                OfflineGeoSchematicCanvas(
                    isArabic = isArabic,
                    stations = stations,
                    estimatedTrains = estimatedTrains,
                    locationState = locationState,
                    selectedStationId = selectedStation?.id,
                    onStationSelected = { selectedStation = it }
                )
            }

            // Live estimated train floating pill
            val leadTrain = estimatedTrains.firstOrNull()
            if (leadTrain != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Train,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (leadTrain.isRunning) {
                                if (isArabic)
                                    "قطار ${leadTrain.trainId} يتحرك قرب ${leadTrain.currentStation.name} → ${leadTrain.nextStation?.name ?: ""}"
                                else
                                    "Train ${leadTrain.trainId} near ${leadTrain.currentStation.nameEn}"
                            } else {
                                if (isArabic)
                                    "القطار القادم ${leadTrain.trainId} من ${leadTrain.currentStation.name} خلال ${leadTrain.minutesToNextStation} د"
                                else
                                    "Next Train ${leadTrain.trainId} from ${leadTrain.currentStation.nameEn} in ${leadTrain.minutesToNextStation}m"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Selected Station Info Bar
        selectedStation?.let { st ->
            Card(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = st.localizedName(isArabic),
                            style = MaterialTheme.typography.titleMedium
                        )
                        val distText = (locationState as? LocationUiState.Available)?.let { loc ->
                            val d = GeoUtils.haversineMeters(loc.lat, loc.lng, st.coords.lat, st.coords.lng)
                            GeoUtils.formatDistance(d, isArabic)
                        }
                        Text(
                            text = if (isArabic) {
                                "نطاق التنبيه: ${st.geofenceRadiusM} م" + (distText?.let { " • تبعد $it" } ?: "")
                            } else {
                                "Geofence: ${st.geofenceRadiusM}m" + (distText?.let { " • $it away" } ?: "")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSetDeparture(st.id) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isArabic) "محطة القيام" else "Depart Here")
                    }
                }
            }
        }
    }
}

@Composable
private fun OsmRailMapView(
    isArabic: Boolean,
    stations: List<Station>,
    estimatedTrains: List<EstimatedTrainPosition>,
    locationState: LocationUiState,
    centerTrigger: Int,
    onStationSelected: (Station) -> Unit
) {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(12.2)
            // Center roughly on El-Khanka / Abu Zaabal midpoint
            controller.setCenter(GeoPoint(30.2372, 31.4250))
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }

    AndroidView(
        factory = { mapView },
        update = { map ->
            map.overlays.clear()

            if (stations.isNotEmpty()) {
                val line = Polyline(map).apply {
                    setPoints(stations.map { GeoPoint(it.coords.lat, it.coords.lng) })
                    outlinePaint.color = AndroidColor.parseColor("#1E3A8A")
                    outlinePaint.strokeWidth = 9f
                }
                map.overlays.add(line)

                for (st in stations) {
                    val point = GeoPoint(st.coords.lat, st.coords.lng)
                    val geofenceCircle = Polygon(map).apply {
                        points = Polygon.pointsAsCircle(point, st.geofenceRadiusM.toDouble())
                        fillPaint.color = AndroidColor.argb(30, 5, 150, 105)
                        outlinePaint.color = AndroidColor.argb(120, 5, 150, 105)
                        outlinePaint.strokeWidth = 2f
                    }
                    map.overlays.add(geofenceCircle)

                    val marker = Marker(map).apply {
                        position = point
                        title = st.localizedName(isArabic)
                        snippet = if (isArabic) "نطاق الوصول: ${st.geofenceRadiusM} متر" else "Geofence: ${st.geofenceRadiusM}m"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onStationSelected(st)
                            showInfoWindow()
                            true
                        }
                    }
                    map.overlays.add(marker)
                }
            }

            // Estimated train markers
            for (tr in estimatedTrains) {
                val trainMarker = Marker(map).apply {
                    position = GeoPoint(tr.coords.lat, tr.coords.lng)
                    title = if (isArabic) "قطار ${tr.trainId}" else "Train ${tr.trainId}"
                    snippet = if (tr.isRunning) {
                        if (isArabic) "متجه إلى ${tr.nextStation?.name ?: ""}" else "Next: ${tr.nextStation?.nameEn ?: ""}"
                    } else {
                        if (isArabic) "ينطلق خلال ${tr.minutesToNextStation} دقيقة" else "Departs in ${tr.minutesToNextStation}m"
                    }
                    icon = context.getDrawable(android.R.drawable.ic_menu_directions)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                map.overlays.add(trainMarker)
            }

            // User GPS position
            if (locationState is LocationUiState.Available) {
                val userPoint = GeoPoint(locationState.lat, locationState.lng)
                val userMarker = Marker(map).apply {
                    position = userPoint
                    title = if (isArabic) "موقعك الحالي" else "Your Location"
                    icon = context.getDrawable(android.R.drawable.ic_menu_mylocation)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                map.overlays.add(userMarker)
                if (centerTrigger > 0) {
                    map.controller.animateTo(userPoint)
                }
            }

            map.invalidate()
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun OfflineGeoSchematicCanvas(
    isArabic: Boolean,
    stations: List<Station>,
    estimatedTrains: List<EstimatedTrainPosition>,
    locationState: LocationUiState,
    selectedStationId: String?,
    onStationSelected: (Station) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val surfaceColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val primaryColor = BrandBlueLight

    val minLat = remember(stations) { stations.minOfOrNull { it.coords.lat } ?: 30.17 }
    val maxLat = remember(stations) { stations.maxOfOrNull { it.coords.lat } ?: 30.32 }
    val minLng = remember(stations) { stations.minOfOrNull { it.coords.lng } ?: 31.36 }
    val maxLng = remember(stations) { stations.maxOfOrNull { it.coords.lng } ?: 31.47 }

    val labelPaint = remember(textColor) {
        Paint().apply {
            isAntiAlias = true
            textSize = 31f
            color = AndroidColor.rgb(
                (textColor.red * 255).toInt(),
                (textColor.green * 255).toInt(),
                (textColor.blue * 255).toInt()
            )
            isFakeBoldText = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.85f, 3.0f)
                    panOffset += pan
                }
            }
            .pointerInput(stations, scale, panOffset) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed && !change.previousPressed) {
                            val tap = change.position
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val pad = 70f
                            val latSpan = (maxLat - minLat).coerceAtLeast(0.01)
                            val lngSpan = (maxLng - minLng).coerceAtLeast(0.01)

                            val hit = stations.minByOrNull { st ->
                                val baseX = pad + ((st.coords.lng - minLng) / lngSpan).toFloat() * (w - 2 * pad)
                                val baseY = h - pad - ((st.coords.lat - minLat) / latSpan).toFloat() * (h - 2 * pad)
                                val sx = (baseX - w / 2f) * scale + w / 2f + panOffset.x
                                val sy = (baseY - h / 2f) * scale + h / 2f + panOffset.y
                                kotlin.math.hypot(tap.x - sx, tap.y - sy)
                            }
                            if (hit != null) {
                                val baseX = pad + ((hit.coords.lng - minLng) / lngSpan).toFloat() * (w - 2 * pad)
                                val baseY = h - pad - ((hit.coords.lat - minLat) / latSpan).toFloat() * (h - 2 * pad)
                                val sx = (baseX - w / 2f) * scale + w / 2f + panOffset.x
                                val sy = (baseY - h / 2f) * scale + h / 2f + panOffset.y
                                if (kotlin.math.hypot(tap.x - sx, tap.y - sy) < 60f) {
                                    onStationSelected(hit)
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(surfaceColor)
            if (stations.isEmpty()) return@Canvas

            val w = size.width
            val h = size.height
            val pad = 70f
            val latSpan = (maxLat - minLat).coerceAtLeast(0.01)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.01)

            fun toScreen(lat: Double, lng: Double): Offset {
                val bx = pad + ((lng - minLng) / lngSpan).toFloat() * (w - 2 * pad)
                val by = h - pad - ((lat - minLat) / latSpan).toFloat() * (h - 2 * pad)
                return Offset(
                    x = (bx - w / 2f) * scale + w / 2f + panOffset.x,
                    y = (by - h / 2f) * scale + h / 2f + panOffset.y
                )
            }

            // Draw rail line segments
            val pts = stations.map { toScreen(it.coords.lat, it.coords.lng) }
            for (i in 0 until pts.lastIndex) {
                drawLine(
                    color = primaryColor,
                    start = pts[i],
                    end = pts[i + 1],
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = pts[i],
                    end = pts[i + 1],
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                )
            }

            // Draw station geofences & nodes
            stations.forEachIndexed { idx, st ->
                val p = pts[idx]
                val isSelected = st.id == selectedStationId
                drawCircle(
                    color = EmeraldAccent.copy(alpha = 0.14f),
                    radius = (st.geofenceRadiusM / 8f) * scale,
                    center = p
                )
                drawCircle(
                    color = if (isSelected) EmeraldAccent else Color.White,
                    radius = if (isSelected) 14f else 10f,
                    center = p
                )
                drawCircle(
                    color = BrandBlue,
                    radius = if (isSelected) 14f else 10f,
                    center = p,
                    style = Stroke(width = 4f)
                )

                val textX = if (idx % 2 == 0) p.x + 18f else p.x - 18f
                labelPaint.textAlign = if (idx % 2 == 0) Paint.Align.LEFT else Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    st.localizedName(isArabic),
                    textX,
                    p.y + 10f,
                    labelPaint
                )
            }

            // Draw estimated train markers
            estimatedTrains.forEach { tr ->
                val p = toScreen(tr.coords.lat, tr.coords.lng)
                drawCircle(
                    color = Color(0xFFD97706),
                    radius = 15f,
                    center = p
                )
                drawCircle(
                    color = Color.White,
                    radius = 7f,
                    center = p
                )
            }

            // Draw user position
            if (locationState is LocationUiState.Available) {
                val up = toScreen(locationState.lat, locationState.lng)
                drawCircle(
                    color = EmeraldAccent.copy(alpha = 0.25f),
                    radius = 28f,
                    center = up
                )
                drawCircle(
                    color = EmeraldAccent,
                    radius = 11f,
                    center = up
                )
            }
        }
    }
}
