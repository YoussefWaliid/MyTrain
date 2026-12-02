package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

private data class HdDetailTile(
    val imageBitmap: ImageBitmap,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val renderedForScale: Float
)

/**
 * Zero-stutter, GPU-accelerated offline viewer for the official Cairo Metro Network PDF map.
 *
 * Architecture for 60/120fps smooth panning & zooming with zero loading pauses:
 * 1. Renders an instant preview, then immediately upgrades to a high-res full-page base bitmap
 *    (~2800px) kept permanently in memory — all panning and zooming runs purely on the GPU via
 *    `graphicsLayer` with zero CPU re-renders and zero blank edges.
 * 2. Only when deeply zoomed (> 2.2x) and movement settles, an overscanned vector HD detail tile
 *    is silently layered in page-normalized coordinates underneath the same GPU transform.
 */
@OptIn(FlowPreview::class)
@Composable
fun OfficialMetroMapViewer(
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    var pageWidth by remember { mutableIntStateOf(0) }
    var pageHeight by remember { mutableIntStateOf(0) }
    var baseImage by remember { mutableStateOf<ImageBitmap?>(null) }
    var detailTile by remember { mutableStateOf<HdDetailTile?>(null) }

    val pdfMutex = remember { Mutex() }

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

    fun computeFittedRect(size: IntSize, pw: Int, ph: Int): FloatArray {
        if (size.width <= 0 || size.height <= 0 || pw <= 0 || ph <= 0) {
            return floatArrayOf(0f, 0f, size.width.toFloat(), size.height.toFloat())
        }
        val fit = min(size.width.toFloat() / pw.toFloat(), size.height.toFloat() / ph.toFloat())
        val fw = pw * fit
        val fh = ph * fit
        val fl = (size.width - fw) / 2f
        val ft = (size.height - fh) / 2f
        return floatArrayOf(fl, ft, fw, fh)
    }

    fun clampPan(rawPan: Offset, targetScale: Float, size: IntSize): Offset {
        if (size.width == 0 || size.height == 0 || pageWidth == 0 || pageHeight == 0) return Offset.Zero
        val rect = computeFittedRect(size, pageWidth, pageHeight)
        val fw = rect[2]
        val fh = rect[3]
        val maxX = ((fw * targetScale - size.width) / 2f).coerceAtLeast(0f)
        val maxY = ((fh * targetScale - size.height) / 2f).coerceAtLeast(0f)
        return Offset(
            x = rawPan.x.coerceIn(-maxX, maxX),
            y = rawPan.y.coerceIn(-maxY, maxY)
        )
    }

    suspend fun animateTransformTo(targetScale: Float, targetPan: Offset) {
        val startScale = scale
        val startPan = pan
        val clampedEndPan = clampPan(targetPan, targetScale, canvasSize)
        val anim = Animatable(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        ) {
            val t = value
            scale = startScale + (targetScale - startScale) * t
            pan = Offset(
                x = startPan.x + (clampedEndPan.x - startPan.x) * t,
                y = startPan.y + (clampedEndPan.y - startPan.y) * t
            )
        }
    }

    suspend fun renderFullPageBitmap(maxSidePx: Int): Triple<ImageBitmap, Int, Int>? {
        val holder = pdfHolder ?: return null
        return withContext(Dispatchers.IO) {
            pdfMutex.withLock {
                holder.second.openPage(0).use { page ->
                    val pw = page.width
                    val ph = page.height
                    val renderScale = maxSidePx.toFloat() / maxOf(pw, ph).toFloat()
                    val bmpW = (pw * renderScale).roundToInt().coerceAtLeast(1)
                    val bmpH = (ph * renderScale).roundToInt().coerceAtLeast(1)
                    val matrix = Matrix().apply { setScale(renderScale, renderScale) }
                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(AndroidColor.WHITE)
                    page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    Triple(bmp.asImageBitmap(), pw, ph)
                }
            }
        }
    }

    // Load fast preview immediately (<50ms), then upgrade silently to high-res full-page bitmap
    LaunchedEffect(pdfHolder) {
        if (pdfHolder == null) return@LaunchedEffect
        renderFullPageBitmap(1280)?.let { (img, pw, ph) ->
            pageWidth = pw
            pageHeight = ph
            baseImage = img
        }
        renderFullPageBitmap(2800)?.let { (img, pw, ph) ->
            pageWidth = pw
            pageHeight = ph
            baseImage = img
        }
    }

    // Background-only overscanned HD vector detail tile when deeply zoomed (> 2.2x)
    LaunchedEffect(pdfHolder, canvasSize, pageWidth, pageHeight) {
        if (pdfHolder == null || canvasSize.width <= 0 || pageWidth <= 0) return@LaunchedEffect
        snapshotFlow { scale to pan }
            .debounce(160L)
            .collectLatest { (sc, pn) ->
                if (sc <= 2.2f) {
                    detailTile = null
                    return@collectLatest
                }

                val rect = computeFittedRect(canvasSize, pageWidth, pageHeight)
                val fl = rect[0]
                val ft = rect[1]
                val fw = rect[2]
                val fh = rect[3]
                if (fw <= 0f || fh <= 0f) return@collectLatest

                val cx = canvasSize.width / 2f
                val cy = canvasSize.height / 2f

                fun screenToNormX(sx: Float): Float {
                    val ux = (sx - cx - pn.x) / sc + cx
                    return (ux - fl) / fw
                }

                fun screenToNormY(sy: Float): Float {
                    val uy = (sy - cy - pn.y) / sc + cy
                    return (uy - ft) / fh
                }

                val visL = screenToNormX(0f).coerceIn(0f, 1f)
                val visR = screenToNormX(canvasSize.width.toFloat()).coerceIn(0f, 1f)
                val visT = screenToNormY(0f).coerceIn(0f, 1f)
                val visB = screenToNormY(canvasSize.height.toFloat()).coerceIn(0f, 1f)
                if (visR <= visL || visB <= visT) return@collectLatest

                // Skip re-rendering if existing HD tile already covers visible bounds at comparable resolution
                val existing = detailTile
                if (existing != null &&
                    visL >= existing.normLeft &&
                    visR <= existing.normRight &&
                    visT >= existing.normTop &&
                    visB <= existing.normBottom &&
                    sc <= existing.renderedForScale * 1.35f
                ) {
                    return@collectLatest
                }

                // Overscan by 35% around viewport so nearby panning stays 100% covered
                val padX = (visR - visL) * 0.35f
                val padY = (visB - visT) * 0.35f
                val tileL = (visL - padX).coerceIn(0f, 1f)
                val tileR = (visR + padX).coerceIn(0f, 1f)
                val tileT = (visT - padY).coerceIn(0f, 1f)
                val tileB = (visB + padY).coerceIn(0f, 1f)

                val regionW = (tileR - tileL) * pageWidth
                val regionH = (tileB - tileT) * pageHeight
                if (regionW <= 1f || regionH <= 1f) return@collectLatest

                val maxTileSide = 1600f
                val renderScale = maxTileSide / maxOf(regionW, regionH)
                val bmpW = (regionW * renderScale).roundToInt().coerceAtLeast(1)
                val bmpH = (regionH * renderScale).roundToInt().coerceAtLeast(1)

                val renderedTile = withContext(Dispatchers.IO) {
                    pdfMutex.withLock {
                        pdfHolder.second.openPage(0).use { page ->
                            val matrix = Matrix().apply {
                                setScale(renderScale, renderScale)
                                postTranslate(-tileL * pageWidth * renderScale, -tileT * pageHeight * renderScale)
                            }
                            val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(AndroidColor.WHITE)
                            page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            HdDetailTile(
                                imageBitmap = bmp.asImageBitmap(),
                                normLeft = tileL,
                                normTop = tileT,
                                normRight = tileR,
                                normBottom = tileB,
                                renderedForScale = sc
                            )
                        }
                    }
                }
                detailTile = renderedTile
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { canvasSize = it }
            .pointerInput(canvasSize, pageWidth, pageHeight) {
                detectTransformGestures { centroid, gesturePan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(1f, 8f)
                    val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                    val focus = centroid - center
                    val ratio = newScale / oldScale
                    val rawPan = (pan - focus) * ratio + focus + gesturePan
                    scale = newScale
                    pan = clampPan(rawPan, newScale, canvasSize)
                }
            }
            .pointerInput(canvasSize, pageWidth, pageHeight) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        scope.launch {
                            if (scale > 1.3f) {
                                animateTransformTo(1f, Offset.Zero)
                            } else {
                                val targetScale = 3.0f
                                val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
                                val focus = tap - center
                                val ratio = targetScale / scale
                                val rawPan = (pan - focus) * ratio + focus
                                animateTransformTo(targetScale, rawPan)
                            }
                        }
                    }
                )
            }
            .testTag("official_metro_pdf_viewer")
    ) {
        val base = baseImage
        if (base != null && pageWidth > 0 && pageHeight > 0) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = pan.x
                        translationY = pan.y
                    }
            ) {
                val rect = computeFittedRect(
                    IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    pageWidth,
                    pageHeight
                )
                val fl = rect[0]
                val ft = rect[1]
                val fw = rect[2]
                val fh = rect[3]

                drawImage(
                    image = base,
                    dstOffset = IntOffset(fl.roundToInt(), ft.roundToInt()),
                    dstSize = IntSize(fw.roundToInt().coerceAtLeast(1), fh.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.High
                )

                val tile = detailTile
                if (tile != null && scale > 2.2f) {
                    val tl = fl + tile.normLeft * fw
                    val tt = ft + tile.normTop * fh
                    val tw = ((tile.normRight - tile.normLeft) * fw).roundToInt().coerceAtLeast(1)
                    val th = ((tile.normBottom - tile.normTop) * fh).roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = tile.imageBitmap,
                        dstOffset = IntOffset(tl.roundToInt(), tt.roundToInt()),
                        dstSize = IntSize(tw, th),
                        filterQuality = FilterQuality.High
                    )
                }
            }
        } else {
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
                        scope.launch {
                            val next = (scale * 1.55f).coerceIn(1f, 8f)
                            animateTransformTo(next, pan * (next / scale))
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isArabic) "تكبير" else "Zoom in"
                    )
                }
                Text(
                    text = "${String.format("%.1f", scale)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = {
                        scope.launch {
                            val next = (scale / 1.55f).coerceIn(1f, 8f)
                            animateTransformTo(next, pan * (next / scale))
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = if (isArabic) "تصغير" else "Zoom out"
                    )
                }
                if (scale > 1.05f) {
                    IconButton(
                        onClick = {
                            scope.launch { animateTransformTo(1f, Offset.Zero) }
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
