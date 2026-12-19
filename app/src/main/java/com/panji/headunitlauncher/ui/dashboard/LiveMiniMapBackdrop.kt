package com.panji.headunitlauncher.ui.dashboard

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private object MapTileCache {
    private val cache = LruCache<String, ImageBitmap>(32)

    fun get(key: String): ImageBitmap? = cache.get(key)

    suspend fun getOrFetch(zoom: Int, x: Int, y: Int): ImageBitmap? {
        val maxTile = (1 shl zoom)
        if (y < 0 || y >= maxTile) return null
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        val key = "$zoom/$wrappedX/$y"
        cache.get(key)?.let { return it }

        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://tile.openstreetmap.org/$zoom/$wrappedX/$y.png")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4_000
                    readTimeout = 4_000
                    setRequestProperty(
                        "User-Agent",
                        "TS10SAutoLauncher/1.1 (+https://github.com/panjiprasetyoputro/TS10S_Launcher)",
                    )
                }
                try {
                    if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                    conn.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        } ?: return null

        cache.put(key, bitmap)
        return bitmap
    }
}

@Composable
fun LiveMiniMapBackdrop(
    latitude: Double?,
    longitude: Double?,
    bearingDegrees: Float,
    isDark: Boolean,
    isNightDimmed: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val zoom = 16
    var tileRevision by remember { mutableIntStateOf(0) }
    var tileTimedOut by remember(latitude, longitude) { mutableStateOf(false) }

    // Invert + 180deg hue-rotate so OSM raster tiles match dark mode without an API key
    val darkTileFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.517f, -1.287f, -0.130f, 0f, 246f,
                    -0.383f, -0.387f, -0.130f, 0f, 246f,
                    -0.383f, -1.287f, 0.770f, 0f, 246f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }

    val tileCoords = remember(latitude, longitude) {
        if (latitude == null || longitude == null) {
            null
        } else {
            val n = 2.0.pow(zoom)
            val xFloat = (longitude + 180.0) / 360.0 * n
            val latRad = latitude * PI / 180.0
            val yFloat = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
            Triple(xFloat, yFloat, Pair(floor(xFloat).toInt(), floor(yFloat).toInt()))
        }
    }

    LaunchedEffect(tileCoords) {
        val center = tileCoords?.third ?: return@LaunchedEffect
        tileTimedOut = false
        val timeoutJob = launch {
            delay(3_500)
            tileTimedOut = true
        }
        for (dx in -1..1) {
            for (dy in -1..1) {
                val tx = center.first + dx
                val ty = center.second + dy
                launch {
                    val fetched = MapTileCache.getOrFetch(zoom, tx, ty)
                    if (fetched != null) {
                        tileRevision++
                        timeoutJob.cancel()
                    }
                }
            }
        }
    }

    val hasAnyCachedTile = remember(tileCoords, tileRevision) {
        val center = tileCoords?.third ?: return@remember false
        val maxTile = 1 shl zoom
        (-1..1).any { dx ->
            (-1..1).any { dy ->
                val tx = (((center.first + dx) % maxTile) + maxTile) % maxTile
                val ty = center.second + dy
                MapTileCache.get("$zoom/$tx/$ty") != null
            }
        }
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read tileRevision to re-draw as tiles stream in
            @Suppress("UNUSED_EXPRESSION")
            tileRevision

            val tileSizePx = 256
            if (tileCoords != null) {
                val (xFloat, yFloat, center) = tileCoords
                val fracX = (xFloat - center.first).toFloat()
                val fracY = (yFloat - center.second).toFloat()
                val originX = size.width * 0.5f - fracX * tileSizePx
                val originY = size.height * 0.55f - fracY * tileSizePx

                val maxTile = 1 shl zoom
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        val tx = (((center.first + dx) % maxTile) + maxTile) % maxTile
                        val ty = center.second + dy
                        val key = "$zoom/$tx/$ty"
                        val bmp = MapTileCache.get(key) ?: continue
                        val dstX = (originX + dx * tileSizePx).roundToInt()
                        val dstY = (originY + dy * tileSizePx).roundToInt()
                        val baseAlpha = if (isDark) 0.78f else 0.68f
                        drawImage(
                            image = bmp,
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(tileSizePx, tileSizePx),
                            alpha = if (isNightDimmed) baseAlpha * 0.45f else baseAlpha,
                            colorFilter = if (isDark) darkTileFilter else null,
                        )
                    }
                }
            }

            // Vehicle heading marker at map center
            val centerPt = Offset(size.width * 0.5f, size.height * 0.55f)
            drawCircle(
                color = colors.accent.copy(alpha = 0.22f),
                radius = 22f,
                center = centerPt,
            )
            rotate(degrees = bearingDegrees, pivot = centerPt) {
                val arrow = Path().apply {
                    moveTo(centerPt.x, centerPt.y - 14f)
                    lineTo(centerPt.x + 10f, centerPt.y + 10f)
                    lineTo(centerPt.x, centerPt.y + 5f)
                    lineTo(centerPt.x - 10f, centerPt.y + 10f)
                    close()
                }
                drawPath(arrow, color = colors.accent)
            }
        }

        // Top/Bottom legibility scrim for turn-by-turn banner and speed footer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.cardSurface.copy(alpha = 0.88f),
                        0.32f to colors.cardSurface.copy(alpha = 0.42f),
                        0.68f to colors.cardSurface.copy(alpha = 0.36f),
                        1.0f to colors.cardSurface.copy(alpha = 0.90f),
                    ),
                ),
        )

        val statusHint = when {
            tileCoords == null -> "Menunggu sinyal GPS..."
            !hasAnyCachedTile && tileTimedOut -> "Peta offline (GPS aktif)"
            !hasAnyCachedTile -> "Memuat peta..."
            else -> null
        }
        if (statusHint != null) {
            Text(
                text = statusHint,
                color = colors.secondaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(HeadunitRadii.small))
                    .background(colors.cardSurface.copy(alpha = 0.85f))
                    .border(0.75.dp, colors.cardBorder.copy(alpha = 0.5f), RoundedCornerShape(HeadunitRadii.small))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
