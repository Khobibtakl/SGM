package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BentoAmber
import com.example.ui.theme.BentoEmerald
import com.example.ui.theme.BentoRose
import com.example.ui.theme.GoldAccent
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.sin

data class AnimLayerSpec(
    val type: String,
    val cx: Float = 24f,
    val cy: Float = 24f,
    val r: Float = 12f,
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
    val rx: Float = 0f,
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val start: Float = 0f,
    val sweep: Float = 90f,
    val stroke: Float = 2f,
    val alpha: Float = 1f,
    val anim: String = "none",
    val min: Float = 0.9f,
    val max: Float = 1.1f,
    val amp: Float = 1.5f,
    val speed: Float = 1f,
    val phase: Float = 0f,
    val colorRole: String = "primary",
    val colorHex: String? = null,
    val points: List<Pair<Float, Float>> = emptyList()
)

data class OfflineAnimAsset(
    val name: String,
    val durationMs: Int,
    val viewBox: Float,
    val layers: List<AnimLayerSpec>
)

object OfflineAnimAssetLoader {
    private val cache = ConcurrentHashMap<String, OfflineAnimAsset>()

    fun load(context: Context, assetName: String): OfflineAnimAsset? {
        val fileName = if (assetName.endsWith(".json")) assetName else "$assetName.json"
        cache[fileName]?.let { return it }

        return try {
            val jsonText = context.assets.open("icons/$fileName").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonText)
            val layersArr = root.optJSONArray("layers") ?: JSONArray()
            val layers = mutableListOf<AnimLayerSpec>()

            for (i in 0 until layersArr.length()) {
                val obj = layersArr.getJSONObject(i)
                val ptsArr = obj.optJSONArray("points")
                val points = mutableListOf<Pair<Float, Float>>()
                if (ptsArr != null) {
                    for (j in 0 until ptsArr.length()) {
                        val pt = ptsArr.optJSONArray(j)
                        if (pt != null && pt.length() >= 2) {
                            points.add(pt.optDouble(0, 0.0).toFloat() to pt.optDouble(1, 0.0).toFloat())
                        }
                    }
                }
                layers.add(
                    AnimLayerSpec(
                        type = obj.optString("type", "circle"),
                        cx = obj.optDouble("cx", 24.0).toFloat(),
                        cy = obj.optDouble("cy", 24.0).toFloat(),
                        r = obj.optDouble("r", 12.0).toFloat(),
                        x = obj.optDouble("x", 0.0).toFloat(),
                        y = obj.optDouble("y", 0.0).toFloat(),
                        w = obj.optDouble("w", 0.0).toFloat(),
                        h = obj.optDouble("h", 0.0).toFloat(),
                        rx = obj.optDouble("rx", 0.0).toFloat(),
                        x1 = obj.optDouble("x1", 0.0).toFloat(),
                        y1 = obj.optDouble("y1", 0.0).toFloat(),
                        x2 = obj.optDouble("x2", 0.0).toFloat(),
                        y2 = obj.optDouble("y2", 0.0).toFloat(),
                        start = obj.optDouble("start", 0.0).toFloat(),
                        sweep = obj.optDouble("sweep", 90.0).toFloat(),
                        stroke = obj.optDouble("stroke", 2.0).toFloat(),
                        alpha = obj.optDouble("alpha", 1.0).toFloat().coerceIn(0f, 1f),
                        anim = obj.optString("anim", "none"),
                        min = obj.optDouble("min", 0.9).toFloat(),
                        max = obj.optDouble("max", 1.1).toFloat(),
                        amp = obj.optDouble("amp", 1.5).toFloat(),
                        speed = obj.optDouble("speed", 1.0).toFloat(),
                        phase = obj.optDouble("phase", 0.0).toFloat(),
                        colorRole = obj.optString("colorRole", "primary"),
                        colorHex = if (obj.has("color")) obj.optString("color") else null,
                        points = points
                    )
                )
            }

            val parsed = OfflineAnimAsset(
                name = root.optString("name", fileName),
                durationMs = root.optInt("durationMs", 2200).coerceAtLeast(600),
                viewBox = root.optDouble("viewBox", 48.0).toFloat().coerceAtLeast(1f),
                layers = layers
            )
            cache[fileName] = parsed
            parsed
        } catch (_: Exception) {
            null
        }
    }

    fun countBundledAssets(context: Context): Int {
        return try {
            context.assets.list("icons")?.count { it.endsWith(".json") } ?: 0
        } catch (_: Exception) {
            0
        }
    }
}

/**
 * Renders an animated vector icon loaded 100% offline from app/src/main/assets/icons/<assetName>.json.
 * Colors automatically adapt to the active Material 3 color theme and dark/light mode.
 */
@Composable
fun OfflineAnimatedIcon(
    assetName: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tintOverride: Color? = null,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val asset = remember(assetName) { OfflineAnimAssetLoader.load(context, assetName) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface

    val infiniteTransition = rememberInfiniteTransition(label = "offline_anim_$assetName")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = asset?.durationMs ?: 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress_$assetName"
    )

    val semanticModifier = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticModifier.size(size)) {
        if (asset == null) {
            // Safe fallback circle if asset is missing
            drawCircle(
                color = (tintOverride ?: primary).copy(alpha = 0.25f),
                radius = this.size.minDimension * 0.4f
            )
            return@Canvas
        }

        val scale = this.size.minDimension / asset.viewBox
        val offsetX = (this.size.width - asset.viewBox * scale) / 2f
        val offsetY = (this.size.height - asset.viewBox * scale) / 2f

        asset.layers.forEach { layer ->
            val p = (progress + layer.phase) % 1f
            val wave = (sin(p * 2f * PI.toFloat()) + 1f) / 2f // 0..1 smooth sine
            val signedWave = sin(p * 2f * PI.toFloat()) // -1..1 smooth sine

            val baseColor = resolveLayerColor(
                layer = layer,
                tintOverride = tintOverride,
                primary = primary,
                secondary = secondary,
                tertiary = tertiary,
                onSurface = onSurface
            )

            val animAlpha = when (layer.anim) {
                "fade" -> layer.alpha * (layer.min + (layer.max - layer.min) * wave)
                "radar" -> layer.alpha * (1f - p)
                else -> layer.alpha
            }.coerceIn(0f, 1f)

            val drawColor = baseColor.copy(alpha = animAlpha)

            val animScale = when (layer.anim) {
                "pulse" -> layer.min + (layer.max - layer.min) * wave
                "radar" -> 0.55f + 0.62f * p
                else -> 1f
            }

            val floatOffsetY = when (layer.anim) {
                "floatY" -> signedWave * layer.amp * scale
                else -> 0f
            }

            val rotDeg = when (layer.anim) {
                "rotate" -> (progress * 360f * layer.speed) % 360f
                else -> 0f
            }

            val drawBlock: DrawScope.() -> Unit = {
                drawLayerPrimitive(
                    layer = layer,
                    color = drawColor,
                    scale = scale,
                    ox = offsetX,
                    oy = offsetY + floatOffsetY,
                    animScale = animScale,
                    wave = wave,
                    progress = p
                )
            }

            if (rotDeg != 0f) {
                val pivot = Offset(
                    offsetX + layer.cx * scale,
                    offsetY + layer.cy * scale
                )
                rotate(degrees = rotDeg, pivot = pivot, block = drawBlock)
            } else {
                drawBlock()
            }
        }
    }
}

private fun resolveLayerColor(
    layer: AnimLayerSpec,
    tintOverride: Color?,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    onSurface: Color
): Color {
    if (tintOverride != null) return tintOverride
    if (!layer.colorHex.isNullOrBlank()) {
        return try {
            Color(android.graphics.Color.parseColor(layer.colorHex))
        } catch (_: Exception) {
            primary
        }
    }
    return when (layer.colorRole) {
        "primary" -> primary
        "secondary" -> secondary
        "tertiary" -> tertiary
        "emerald" -> BentoEmerald
        "amber" -> BentoAmber
        "rose" -> BentoRose
        "gold" -> GoldAccent
        "white" -> Color.White
        "onSurface" -> onSurface
        else -> primary
    }
}

private fun DrawScope.drawLayerPrimitive(
    layer: AnimLayerSpec,
    color: Color,
    scale: Float,
    ox: Float,
    oy: Float,
    animScale: Float,
    wave: Float,
    progress: Float
) {
    val strokePx = (layer.stroke * scale).coerceAtLeast(0f)

    when (layer.type) {
        "circle" -> {
            val center = Offset(ox + layer.cx * scale, oy + layer.cy * scale)
            val rad = layer.r * scale * animScale
            if (strokePx > 0f) {
                drawCircle(color = color, radius = rad, center = center, style = Stroke(width = strokePx))
            } else {
                drawCircle(color = color, radius = rad, center = center)
            }
        }

        "ring" -> {
            val center = Offset(ox + layer.cx * scale, oy + layer.cy * scale)
            val rad = layer.r * scale * animScale
            drawCircle(
                color = color,
                radius = rad,
                center = center,
                style = Stroke(width = strokePx.coerceAtLeast(1f))
            )
        }

        "arc" -> {
            val rad = layer.r * scale * animScale
            val topLeft = Offset(ox + layer.cx * scale - rad, oy + layer.cy * scale - rad)
            drawArc(
                color = color,
                startAngle = layer.start,
                sweepAngle = layer.sweep,
                useCenter = false,
                topLeft = topLeft,
                size = Size(rad * 2f, rad * 2f),
                style = Stroke(width = strokePx.coerceAtLeast(1f), cap = StrokeCap.Round)
            )
        }

        "rect" -> {
            val wScaled = layer.w * scale
            val hScaled = if (layer.anim == "barWave") {
                val factor = layer.min + (layer.max - layer.min) * wave
                layer.h * scale * factor
            } else {
                layer.h * scale * animScale
            }
            val topY = if (layer.anim == "barWave") {
                oy + (layer.y + layer.h) * scale - hScaled
            } else {
                val baseY = oy + layer.y * scale
                val diff = (layer.h * scale - hScaled) / 2f
                baseY + diff
            }
            val leftX = ox + layer.x * scale + (layer.w * scale - wScaled) / 2f
            val corner = CornerRadius(layer.rx * scale, layer.rx * scale)
            if (strokePx > 0f) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(leftX, topY),
                    size = Size(wScaled, hScaled),
                    cornerRadius = corner,
                    style = Stroke(width = strokePx)
                )
            } else {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(leftX, topY),
                    size = Size(wScaled, hScaled),
                    cornerRadius = corner
                )
            }
        }

        "line" -> {
            val p1 = Offset(ox + layer.x1 * scale, oy + layer.y1 * scale)
            val p2 = Offset(ox + layer.x2 * scale, oy + layer.y2 * scale)
            drawLine(
                color = color,
                start = p1,
                end = p2,
                strokeWidth = strokePx.coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }

        "polyline", "polygon" -> {
            if (layer.points.size < 2) return
            val path = Path().apply {
                val first = layer.points.first()
                moveTo(ox + first.first * scale, oy + first.second * scale)
                for (i in 1 until layer.points.size) {
                    val pt = layer.points[i]
                    lineTo(ox + pt.first * scale, oy + pt.second * scale)
                }
                if (layer.type == "polygon") close()
            }

            if (layer.anim == "drawProgress") {
                val measure = PathMeasure().apply { setPath(path, false) }
                val totalLen = measure.length
                val drawFraction = when {
                    progress < 0.6f -> (progress / 0.6f)
                    progress < 0.85f -> 1f
                    else -> ((1f - progress) / 0.15f).coerceIn(0f, 1f)
                }
                val segPath = Path()
                measure.getSegment(0f, totalLen * drawFraction, segPath, true)
                drawPath(
                    path = segPath,
                    color = color,
                    style = Stroke(
                        width = strokePx.coerceAtLeast(1f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else {
                drawPath(
                    path = path,
                    color = color,
                    style = if (strokePx > 0f) {
                        Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    } else {
                        androidx.compose.ui.graphics.drawscope.Fill
                    }
                )
            }
        }
    }
}
