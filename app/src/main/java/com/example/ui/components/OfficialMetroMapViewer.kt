package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min

private data class RenderedPdfViewport(
    val bitmap: Bitmap,
    val renderedScale: Float,
    val renderedPan: Offset
)

/**
 * Vector-sharp offline viewer for the official Cairo Metro Network PDF map
 * (National Authority for Tunnels / RATP Dev Mobility Cairo).
 * Re-renders the exact visible viewport from PDF vectors whenever zoom/pan settles,
 * keeping text and station dots crystal clear even at 10x zoom without pixelation.
 */
@OptIn(FlowPreview::class)
@Composable
fun OfficialMetroMapViewer(
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var targetScale by remember { mutableFloatStateOf(1f) }
    var targetPan by remember { mutableStateOf(Offset.Zero) }
    var renderedState by remember { mutableStateOf<RenderedPdfViewport?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var pageWidth by remember { mutableIntStateOf(1) }
    var pageHeight by remember { mutableIntStateOf(1) }

    val pdfMutex = remember { Mutex() }

    // Cache PDF asset to internal cache once so PdfRenderer can open a seekable ParcelFileDescriptor
    val pdfHolder = remember {
        runCatching {
            val outFile = File(context.cacheDir, "cairo_metro_official_map.pdf")
            if (!outFile.exists() || outFile.length() == 0L) {
                context.assets.open("cairo_metro_official_map.pdf").use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
            val pfd = ParcelFileDescriptor.open(outFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            Triple(pfd, renderer, outFile)
        }.getOrNull()
    }

    DisposableEffect(pdfHolder) {
        onDispose {
            runCatching { pdfHolder?.second?.close() }
            runCatching { pdfHolder?.first?.close() }
        }
    }

    fun clampPan(pan: Offset, scale: Float, size: IntSize): Offset {
        if (size.width == 0 || size.height == 0) return Offset.Zero
        val maxX = ((size.width * scale) - size.width).coerceAtLeast(0f) / 2f + size.width * 0.25f
        val maxY = ((size.height * scale) - size.height).coerceAtLeast(0f) / 2f + size.height * 0.25f
        return Offset(
            x = pan.x.coerceIn(-maxX, maxX),
            y = pan.y.coerceIn(-maxY, maxY)
        )
    }

    suspend fun renderViewport(scale: Float, pan: Offset, size: IntSize) {
        val holder = pdfHolder ?: return
        if (size.width <= 0 || size.height <= 0) return

        val maxSide = 1600f
        val downSample = if (maxOf(size.width, size.height) > maxSide) {
            maxSide / maxOf(size.width, size.height).toFloat()
        } else 1f
        val bmpW = (size.width * downSample).toInt().coerceAtLeast(1)
        val bmpH = (size.height * downSample).toInt().coerceAtLeast(1)

        val newViewport = withContext(Dispatchers.IO) {
            pdfMutex.withLock {
                holder.second.openPage(0).use { page ->
                    pageWidth = page.width
                    pageHeight = page.height

                    val fitScale = min(
                        bmpW.toFloat() / page.width.toFloat(),
                        bmpH.toFloat() / page.height.toFloat()
                    )
                    val totalScale = fitScale * scale
                    val tx = (bmpW - page.width * totalScale) / 2f + pan.x * downSample
                    val ty = (bmpH - page.height * totalScale) / 2f + pan.y * downSample

                    val matrix = Matrix().apply {
                        setScale(totalScale, totalScale)
                        postTranslate(tx, ty)
                    }
                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    RenderedPdfViewport(
                        bitmap = bmp,
                        renderedScale = scale,
                        renderedPan = pan
                    )
                }
            }
        }
        renderedState = newViewport
        isRendering = false
    }

    // Initial render when view size is known
    LaunchedEffect(canvasSize, pdfHolder) {
        if (canvasSize.width > 0 && canvasSize.height > 0 && renderedState == null) {
            renderViewport(targetScale, targetPan, canvasSize)
        }
    }

    // Re-render vector PDF sharply whenever pan/zoom settles
    LaunchedEffect(canvasSize, pdfHolder) {
        snapshotFlow { targetScale to targetPan }
            .debounce(110L)
            .collectLatest { (sc, pn) ->
                val cur = renderedState
                if (canvasSize.width > 0 && canvasSize.height > 0 &&
                    (cur == null || kotlin.math.abs(cur.renderedScale - sc) > 0.01f ||
                        (cur.renderedPan - pn).getDistance() > 2f)
                ) {
                    renderViewport(sc, pn, canvasSize)
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { canvasSize = it }
            .pointerInput(canvasSize) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = targetScale
                    val newScale = (oldScale * zoom).coerceIn(1f, 10f)
                    val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    val focus = centroid - center
                    val scaleRatio = newScale / oldScale
                    val rawPan = (targetPan - focus) * scaleRatio + focus + pan
                    targetScale = newScale
                    targetPan = clampPan(rawPan, newScale, canvasSize)
                }
            }
            .pointerInput(canvasSize) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (targetScale > 1.3f) {
                            targetScale = 1f
                            targetPan = Offset.Zero
                        } else {
                            val newScale = 3.2f
                            val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                            val focus = tap - center
                            val rawPan = (targetPan - focus) * newScale + focus
                            targetScale = newScale
                            targetPan = clampPan(rawPan, newScale, canvasSize)
                        }
                    }
                )
            }
            .testTag("official_metro_pdf_viewer")
    ) {
        val current = renderedState
        if (current != null) {
            // Instant 60fps delta transform between settled bitmap and current gesture
            val deltaScale = targetScale / current.renderedScale
            val deltaPan = targetPan - current.renderedPan * deltaScale

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = deltaScale
                        scaleY = deltaScale
                        translationX = deltaPan.x
                        translationY = deltaPan.y
                    }
            ) {
                val imgBmp = current.bitmap.asImageBitmap()
                drawImage(
                    image = imgBmp,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
            }
        }

        if (isRendering) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Top attribution badge
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp, start = 14.dp, end = 14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isArabic)
                        "خريطة مترو القاهرة الرسمية (أوفلاين • دقة فيكتور)"
                    else
                        "Official Cairo Metro Map (Offline Vector HD)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom-end Zoom Controls
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        val next = (targetScale * 1.5f).coerceIn(1f, 10f)
                        targetPan = clampPan(targetPan * (next / targetScale), next, canvasSize)
                        targetScale = next
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isArabic) "تكبير" else "Zoom in"
                    )
                }
                Text(
                    text = "${String.format("%.1f", targetScale)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = {
                        val next = (targetScale / 1.5f).coerceIn(1f, 10f)
                        targetPan = clampPan(targetPan * (next / targetScale), next, canvasSize)
                        targetScale = next
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = if (isArabic) "تصغير" else "Zoom out"
                    )
                }
                if (targetScale > 1.05f) {
                    IconButton(
                        onClick = {
                            targetScale = 1f
                            targetPan = Offset.Zero
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CenterFocusStrong,
                            contentDescription = if (isArabic) "إعادة ضبط" else "Reset zoom",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
