package com.shadhinkhan.aqiweather.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.shadhinkhan.aqiweather.data.SkyCondition
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class Star(val x: Float, val y: Float, val r: Float, val phase: Float)
private data class CloudPuff(val x: Float, val y: Float, val scale: Float, val speed: Float)
private data class Drop(val x: Float, val speed: Float, val len: Float, val alpha: Float, val phase: Float)
private data class Flake(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)
private data class MistBlob(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)
private data class Speck(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)

// Aurora veil colours (huge radial gradients fading to transparent — the
// "blur" is the gradient itself, no bitmap work).
private val AURORA_TEAL = Color(0xFF2DE1C2)
private val AURORA_VIOLET = Color(0xFF8E6BE8)

// ============================================================================
//  REAL-SKY CLOUDS (v2.2) — fractal Brownian noise in an AGSL shader
//  (android.graphics.RuntimeShader, API 33+), wrapped as a ShaderBrush.
//  The v2.1 clouds were clusters of overlapping ellipses and read as
//  balloons/dots; fbm noise produces genuine soft cloud texture — wispy
//  edges, denser bellies, no hard shapes anywhere. On API < 33 (or if the
//  shader cannot be created) the sky falls back to wide, heavily
//  gradient-feathered washes (drawCloudWash) — still no solid shapes.
// ============================================================================

private const val CLOUD_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float iAlpha;
uniform float4 iTint;
uniform float iCover;
uniform float iSeed;
uniform float2 iScale;
float hash(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123); }
float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), u.x),
               mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x), u.y);
}
float fbm(float2 p) {
    float v = 0.0;
    float a = 0.55;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p = p * 2.03 + float2(19.7, 7.3);
        a *= 0.55;
    }
    return v;
}
half4 main(float2 fragCoord) {
    float2 uv = fragCoord / iResolution;
    float2 p = uv * iScale + iSeed * 17.31;
    p.x += iTime * 0.012;
    p.y += iTime * 0.0025;
    float n = fbm(p + 0.55 * fbm(p * 1.35 - iTime * 0.006));
    float d = smoothstep(1.08 - iCover * 0.72, 1.30 - iCover * 0.55, n + (1.0 - uv.y) * 0.22);
    float band = smoothstep(0.02, 0.22, uv.y) * smoothstep(1.0, 0.42, uv.y);
    float a = d * band * iAlpha;
    return half4(iTint.rgb * a, a);
}
"""

/** ShaderBrush over a framework shader (the AGSL cloud layer). */
private class FrameworkShaderBrush(private val shader: android.graphics.Shader) : ShaderBrush() {
    override fun createShader(size: Size): android.graphics.Shader = shader
}

/**
 * v2.2.1 HOTFIX — session-level kill-switch for the AGSL cloud path.
 * v2.2 crashed on first draw: `iTint` is declared in the AGSL as a plain
 * `uniform float4` (no `layout(color)`), but the draw code set it with
 * `setColorUniform`, which throws IllegalArgumentException for non-color
 * uniforms. The try/catch only covered shader CREATION, not the per-frame
 * uniform sets. Now: (a) iTint is set with setFloatUniform (see draw code),
 * (b) the shader is validated once at creation (all uniforms set + a 1×1
 * test draw), and (c) the per-frame shader path is wrapped in a catch that
 * flips this gate — the gradient-wash fallback then serves the rest of the
 * session. The sky can never crash the app again.
 */
private object CloudShaderGate {
    @Volatile var disabled: Boolean = false
}

/** One-time probe: set EVERY uniform exactly as the real draw does and
 *  rasterise a 1×1 rect. Any Throwable → the shader path is unsafe here. */
private fun validateCloudShader(shader: android.graphics.RuntimeShader): Boolean {
    return try {
        shader.setFloatUniform("iResolution", 1f, 1f)
        shader.setFloatUniform("iTime", 0f)
        shader.setFloatUniform("iAlpha", 1f)
        shader.setFloatUniform("iTint", 1f, 1f, 1f, 1f)
        shader.setFloatUniform("iCover", 0.5f)
        shader.setFloatUniform("iSeed", 0f)
        shader.setFloatUniform("iScale", 3.2f, 1.7f)
        val bmp = android.graphics.Bitmap.createBitmap(
            1, 1, android.graphics.Bitmap.Config.ARGB_8888,
        )
        try {
            val canvas = android.graphics.Canvas(bmp)
            val paint = android.graphics.Paint().apply { this.shader = shader }
            canvas.drawRect(0f, 0f, 1f, 1f, paint)
        } finally {
            bmp.recycle()
        }
        true
    } catch (t: Throwable) {
        false
    }
}

/** Creates the cloud RuntimeShader on API 33+; null (→ wash fallback) otherwise. */
private fun createCloudShader(): android.graphics.RuntimeShader? {
    if (android.os.Build.VERSION.SDK_INT < 33) return null
    if (CloudShaderGate.disabled) return null
    return try {
        val shader = android.graphics.RuntimeShader(CLOUD_AGSL)
        if (validateCloudShader(shader)) {
            shader
        } else {
            CloudShaderGate.disabled = true
            null
        }
    } catch (t: Throwable) {
        CloudShaderGate.disabled = true
        null
    }
}

/**
 * Fallback cloud wash (API < 33): wide radial gradients squashed vertically
 * — pure feathered light, no solid shapes, no hard edges.
 */
private fun DrawScope.drawCloudWash(cx: Float, cy: Float, r: Float, color: Color) {
    withTransform({
        translate(cx, cy)
        scale(1f, 0.40f)
        translate(-cx, -cy)
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = color.alpha * 0.55f), color.copy(alpha = 0f)),
                center = Offset(cx, cy), radius = r,
            ),
            radius = r, center = Offset(cx, cy),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = color.alpha * 0.35f), color.copy(alpha = 0f)),
                center = Offset(cx + r * 0.45f, cy - r * 0.10f), radius = r * 0.7f,
            ),
            radius = r * 0.7f, center = Offset(cx + r * 0.45f, cy - r * 0.10f),
        )
    }
}

// ============================================================================
//  THE PREMIUM SUN & MOON — one drawn family used by the sky, the weather
//  glyphs and the Sun Path card (v2.1). No emoji, no font glyphs, no cartoon
//  triangle/line rays: the sun is a layered radial-gradient core (near-white
//  hot centre → warm gold → soft amber rim, no hard edge) inside 2–3 nested
//  glow halos at very low alpha, so it reads as LIGHT, not a sticker. The
//  moon is a soft shaded disc with a halo and faint crater shading.
// ============================================================================

/**
 * Draws the premium sun centred at [center] with core radius [radius].
 * [breathe] (0..1) gently pulses the halos. [diffused] draws ONLY the glow
 * (no core) — the sun hiding behind overcast/rain cloud.
 */
internal fun DrawScope.drawPremiumSun(
    center: Offset,
    radius: Float,
    alpha: Float,
    breathe: Float = 1f,
    diffused: Boolean = false,
) {
    if (alpha <= 0.01f || radius <= 0f) return
    val pulse = 0.92f + 0.10f * breathe
    // Nested glow halos — large, very low alpha.
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFC46B).copy(alpha = 0.10f * alpha), Color(0xFFFFC46B).copy(alpha = 0f)),
            center = center, radius = radius * 5.2f * pulse,
        ),
        radius = radius * 5.2f * pulse, center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFD98A).copy(alpha = 0.15f * alpha), Color(0xFFFFD98A).copy(alpha = 0f)),
            center = center, radius = radius * 3.1f * pulse,
        ),
        radius = radius * 3.1f * pulse, center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFE9A8).copy(alpha = 0.20f * alpha), Color(0xFFFFE9A8).copy(alpha = 0f)),
            center = center, radius = radius * 1.85f,
        ),
        radius = radius * 1.85f, center = center,
    )
    if (!diffused) {
        // Layered core: hot near-white centre → gold → amber rim, no hard edge.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color(0xFFFFFDF4).copy(alpha = alpha),
                    0.55f to Color(0xFFFFE9A8).copy(alpha = alpha),
                    0.85f to Color(0xFFFFC46B).copy(alpha = alpha),
                    1f to Color(0xFFFFAB4A).copy(alpha = alpha),
                ),
                center = center, radius = radius,
            ),
            radius = radius, center = center,
        )
        // Hot centre spot.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.50f * alpha), Color.White.copy(alpha = 0f)),
                center = center, radius = radius * 0.45f,
            ),
            radius = radius * 0.45f, center = center,
        )
    }
}

/**
 * The crescent silhouette as a true PATH (v2.2): the outer limb arc plus an
 * inner ellipse arc back — a real crescent shape that reads correctly over
 * ANY background. (The v2.1 approach — carving with an offset disc painted
 * in the sky's top colour — only worked over a flat sky, and the plain full
 * disc read as a yellow ball in the hourly strip.)
 */
internal fun crescentPath(center: Offset, radius: Float): androidx.compose.ui.graphics.Path {
    val p = androidx.compose.ui.graphics.Path()
    val outer = androidx.compose.ui.geometry.Rect(
        center.x - radius, center.y - radius, center.x + radius, center.y + radius,
    )
    // Inner ellipse: leftmost point at cx − 0.65r → lit width ≈ 0.35r.
    val inner = androidx.compose.ui.geometry.Rect(
        center.x + 0.10f * radius - 0.75f * radius, center.y - radius,
        center.x + 0.10f * radius + 0.75f * radius, center.y + radius,
    )
    p.moveTo(center.x, center.y - radius)
    p.arcTo(outer, -90f, -180f, false) // top → left limb → bottom
    p.arcTo(inner, 90f, 180f, false) // bottom → inner curve → top
    p.close()
    return p
}

/**
 * Draws the premium moon (v2.2, next level): a breathing halo, a faint
 * EARTHSHINE disc (the dark limb just visible — the mark of a real night
 * sky), and a true crescent filled with a lit gradient, soft crater
 * patches clipped inside the lit part, gentle terminator shading toward
 * the inner curve, and a bright rim light along the lit limb. The caller
 * floats the centre slowly (see LivingSky) so the moon feels suspended,
 * not pasted. No background-coloured carve discs anywhere.
 */
internal fun DrawScope.drawPremiumMoon(
    center: Offset,
    radius: Float,
    alpha: Float,
    breathe: Float = 1f,
) {
    if (alpha <= 0.01f || radius <= 0f) return
    val pulse = 0.94f + 0.08f * breathe
    // Halo — soft, breathing.
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF3C4).copy(alpha = 0.13f * alpha), Color(0xFFFFF3C4).copy(alpha = 0f)),
            center = center, radius = radius * 2.6f * pulse,
        ),
        radius = radius * 2.6f * pulse, center = center,
    )
    // Earthshine — the unlit disc, barely there.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color(0xFFDCE6F5).copy(alpha = 0.10f * alpha),
                0.8f to Color(0xFFDCE6F5).copy(alpha = 0.07f * alpha),
                1f to Color(0xFFDCE6F5).copy(alpha = 0.02f * alpha),
            ),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.25f,
        ),
        radius = radius, center = center,
    )
    val crescent = crescentPath(center, radius)
    clipPath(crescent) {
        // Lit body: warm gradient, light falling from the upper left.
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color(0xFFFFFBEA).copy(alpha = alpha),
                    0.55f to Color(0xFFF5E7BC).copy(alpha = alpha),
                    1f to Color(0xFFD9BE82).copy(alpha = alpha),
                ),
                center = Offset(center.x - radius * 0.42f, center.y - radius * 0.38f),
                radius = radius * 1.45f,
            ),
            radius = radius, center = center,
        )
        // Crater patches — soft radial spots inside the lit crescent.
        val craters = listOf(
            Triple(-0.48f, -0.18f, 0.30f),
            Triple(-0.20f, 0.34f, 0.22f),
            Triple(-0.58f, 0.28f, 0.15f),
            Triple(-0.28f, -0.52f, 0.17f),
        )
        for ((fx, fy, fr) in craters) {
            val cc = Offset(center.x + fx * radius, center.y + fy * radius)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFFB39B5E).copy(alpha = 0.20f * alpha),
                        Color(0xFFB39B5E).copy(alpha = 0f),
                    ),
                    center = cc, radius = fr * radius,
                ),
                radius = fr * radius, center = cc,
            )
        }
        // Terminator shading — the lit surface darkens toward the inner
        // curve, giving the crescent its spherical roundness.
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFF2A3350).copy(alpha = 0f),
                    Color(0xFF2A3350).copy(alpha = 0.20f * alpha),
                ),
                startX = center.x - radius * 0.15f, endX = center.x + radius * 0.55f,
            ),
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
        )
    }
    // Rim light — a bright edge along the lit (left) limb.
    drawArc(
        Color(0xFFFFF6D8).copy(alpha = 0.38f * alpha),
        startAngle = 90f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2f, radius * 2f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = radius * 0.06f),
    )
}

/**
 * Contained mini sun for small canvases (icons, glyphs): the premium
 * gradient core with ONE halo capped at 2× the core radius, so the whole
 * glow fits inside the icon box. (v2.1 drew the full-size premium sun into
 * 19 dp icon canvases — its 5.2× halos overflowed and read as stray suns
 * stuck to card corners.)
 */
internal fun DrawScope.drawMiniSun(center: Offset, radius: Float, alpha: Float) {
    if (alpha <= 0.01f || radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFD98A).copy(alpha = 0.22f * alpha), Color(0xFFFFD98A).copy(alpha = 0f)),
            center = center, radius = radius * 2f,
        ),
        radius = radius * 2f, center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color(0xFFFFFDF4).copy(alpha = alpha),
                0.55f to Color(0xFFFFE9A8).copy(alpha = alpha),
                0.85f to Color(0xFFFFC46B).copy(alpha = alpha),
                1f to Color(0xFFFFAB4A).copy(alpha = alpha),
            ),
            center = center, radius = radius,
        ),
        radius = radius, center = center,
    )
}

/** Contained mini crescent moon for small canvases (hourly/glyph icons). */
internal fun DrawScope.drawMiniMoon(center: Offset, radius: Float, alpha: Float) {
    if (alpha <= 0.01f || radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF3C4).copy(alpha = 0.16f * alpha), Color(0xFFFFF3C4).copy(alpha = 0f)),
            center = center, radius = radius * 1.6f,
        ),
        radius = radius * 1.6f, center = center,
    )
    val crescent = crescentPath(center, radius)
    clipPath(crescent) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color(0xFFFFFBEA).copy(alpha = alpha),
                    0.6f to Color(0xFFF5E7BC).copy(alpha = alpha),
                    1f to Color(0xFFD9BE82).copy(alpha = alpha),
                ),
                center = Offset(center.x - radius * 0.4f, center.y - radius * 0.35f),
                radius = radius * 1.4f,
            ),
            radius = radius, center = center,
        )
        val cc = Offset(center.x - radius * 0.42f, center.y + radius * 0.10f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFB39B5E).copy(alpha = 0.22f * alpha), Color(0xFFB39B5E).copy(alpha = 0f)),
                center = cc, radius = radius * 0.30f,
            ),
            radius = radius * 0.30f, center = cc,
        )
    }
}

/** Deterministic 0..1 hash — meteor scheduling without any state. */
private fun skyHash(n: Int, k: Int): Float {
    val x = sin(n * 127.1f + k * 311.7f) * 43758.5453f
    return x - floor(x)
}

/**
 * Ultra-soft sun rays (v2.3): five wide wedges radiating from the sun,
 * each filled with a gradient that dies along its length and screened
 * over the sky — light haze beams, never cartoon triangles. [alpha] is
 * the caller's scene gate (already ≤ ~0.05); [angleDeg] rotates the
 * whole fan very slowly; [warmth] warms the beam colour toward amber.
 */
private fun DrawScope.drawSunRays(
    center: Offset,
    length: Float,
    alpha: Float,
    angleDeg: Float,
    warmth: Float,
) {
    if (alpha <= 0.003f || length <= 0f) return
    val beam = lerp(Color(0xFFFFF3D6), Color(0xFFFFB066), warmth)
    for (i in 0 until 5) {
        withTransform({ rotate(angleDeg + i * 72f, center) }) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + length, center.y - length * 0.055f)
                lineTo(center.x + length, center.y + length * 0.055f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    listOf(beam.copy(alpha = alpha), beam.copy(alpha = 0f)),
                    start = center,
                    end = Offset(center.x + length, center.y),
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
            )
        }
    }
}

/**
 * One meteor, a pure function of [elapsed] seconds since its start: a bright
 * head with a long gradient tail, accelerating smoothly (distance ∝ p^1.6),
 * fading in and out over ~1.1 s. Drawn only in clear/partly night skies.
 */
private fun DrawScope.drawMeteor(elapsed: Float, seedN: Int, seedK: Int, w: Float, h: Float, alpha: Float) {
    val dur = 1.1f
    if (elapsed < 0f || elapsed > dur || alpha <= 0.01f) return
    val p = elapsed / dur
    val dist = p.pow(1.6f)
    val x0 = (0.15f + skyHash(seedN, seedK + 11) * 0.55f) * w
    val y0 = (0.03f + skyHash(seedN, seedK + 23) * 0.20f) * h
    val dirX = if (skyHash(seedN, seedK + 37) < 0.5f) -1f else 1f
    val travelX = dirX * 0.34f * w
    val travelY = 0.20f * h
    val hx = x0 + travelX * dist
    val hy = y0 + travelY * dist
    val mag = kotlin.math.sqrt(travelX * travelX + travelY * travelY)
    val ux = travelX / mag
    val uy = travelY / mag
    val tailLen = mag * 0.42f * (0.35f + 0.65f * dist)
    val tail = Offset(hx - ux * tailLen, hy - uy * tailLen)
    val headA = sin(PI.toFloat() * p).coerceIn(0f, 1f).pow(0.8f) * 0.9f * alpha
    if (headA <= 0.01f) return
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = headA)),
            start = tail, end = Offset(hx, hy),
        ),
        start = tail, end = Offset(hx, hy),
        strokeWidth = 2.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = headA * 0.5f), Color.White.copy(alpha = 0f)),
            center = Offset(hx, hy), radius = 8f,
        ),
        radius = 8f, center = Offset(hx, hy),
    )
    drawCircle(Color.White.copy(alpha = headA), 1.9f, Offset(hx, hy))
}

/**
 * Full-screen living sky — a condition-driven SCENE SYSTEM (v2.1):
 * the Open-Meteo weather code + is_day pick a scene (clear day/night,
 * partly, overcast, fog, drizzle, rain, snow, thunderstorm); each scene's
 * element groups (sun, moon+stars, cloud masses, rain, snow, fog, aurora)
 * CROSSFADE over ~1.2 s via per-group alpha animatables, on top of the
 * existing palette crossfade. Realistic light and motion throughout:
 * a premium gradient sun with breathing glow and a warm wash by day,
 * a shaded moon + twinkling stars + graceful meteors every ~6–12 s by
 * night, layered cloud masses drifting in parallax, thin varied rain
 * streaks at a slight wind angle, low sliding mist in fog, and for
 * thunderstorms only a soft distant brightness pulse (no bolt, no flash).
 * All particles are preallocated; counts scale with screen width and cap
 * on small screens; the frame clock PAUSES while the app is not RESUMED.
 */
/** Cloud coverage target (0..1) for a scene — shared by the AGSL deck
 *  inside [LivingSky] and the Lottie cloud layer the app root lays over
 *  it, so both systems always agree on how cloudy the sky reads. */
internal fun cloudCoverageFor(condition: SkyCondition): Float = when (condition) {
    SkyCondition.CLEAR_DAY -> 0.15f
    SkyCondition.CLEAR_NIGHT -> 0.10f
    SkyCondition.PARTLY_DAY, SkyCondition.PARTLY_NIGHT -> 0.38f
    SkyCondition.OVERCAST, SkyCondition.RAIN, SkyCondition.THUNDER -> 0.55f
    SkyCondition.DRIZZLE -> 0.50f
    SkyCondition.FOG -> 0.32f
    SkyCondition.SNOW -> 0.45f
}

@Composable
fun LivingSky(
    condition: SkyCondition,
    localHour: Int,
    modifier: Modifier = Modifier,
    sunProgress: Float = 0.5f,
) {
    // Lifecycle-aware frame clock: time only advances while the app is
    // RESUMED, so nothing animates (or burns battery) in the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    var skyActive by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            skyActive = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = -1L
        var acc = 0f
        while (true) {
            withFrameMillis { frame ->
                if (last < 0) last = frame
                if (skyActive) acc += (frame - last) / 1000f
                last = frame
                timeSec = acc
            }
        }
    }

    // AGSL cloud shader (API 33+) + its brush; null → gradient-wash fallback.
    val cloudShader = remember { createCloudShader() }
    val cloudBrush = remember(cloudShader) { cloudShader?.let { FrameworkShaderBrush(it) } }

    val stars = remember { List(90) { Star(Random(1000 + it).nextFloat(), Random(2000 + it).nextFloat() * 0.55f, 1f + Random(3000 + it).nextFloat() * 1.8f, Random(4000 + it).nextFloat() * 6.28f) } }
    val clouds = remember { List(7) { CloudPuff(Random(5000 + it).nextFloat(), 0.04f + Random(6000 + it).nextFloat() * 0.30f, 0.7f + Random(7000 + it).nextFloat() * 0.9f, 0.004f + Random(8000 + it).nextFloat() * 0.008f) } }
    val drops = remember { List(130) { Drop(Random(9000 + it).nextFloat(), 0.55f + Random(10000 + it).nextFloat() * 0.55f, 12f + Random(11000 + it).nextFloat() * 18f, 0.25f + Random(12000 + it).nextFloat() * 0.35f, Random(13000 + it).nextFloat()) } }
    val flakes = remember { List(70) { Flake(Random(14000 + it).nextFloat(), Random(15000 + it).nextFloat(), 1.5f + Random(16000 + it).nextFloat() * 2.5f, 0.03f + Random(17000 + it).nextFloat() * 0.04f, Random(18000 + it).nextFloat() * 6.28f) } }
    val mists = remember { List(5) { MistBlob(Random(21000 + it).nextFloat(), 0.10f + Random(22000 + it).nextFloat() * 0.65f, 0.34f + Random(23000 + it).nextFloat() * 0.30f, 0.006f + Random(24000 + it).nextFloat() * 0.008f, Random(25000 + it).nextFloat() * 6.28f) } }
    val specks = remember { List(38) { Speck(Random(26000 + it).nextFloat(), Random(27000 + it).nextFloat(), 0.9f + Random(28000 + it).nextFloat() * 1.5f, 0.008f + Random(29000 + it).nextFloat() * 0.016f, Random(30000 + it).nextFloat() * 6.28f) } }

    val isNight = condition == SkyCondition.CLEAR_NIGHT || condition == SkyCondition.PARTLY_NIGHT ||
        (localHour < 6 || localHour >= 19) && condition != SkyCondition.CLEAR_DAY && condition != SkyCondition.PARTLY_DAY
    val greyDay = localHour in 6..17

    // ---- Scene targets: how present each element group is in this scene.
    val sunTarget = when (condition) {
        SkyCondition.CLEAR_DAY -> 1f
        SkyCondition.PARTLY_DAY -> 0.9f
        SkyCondition.OVERCAST -> if (greyDay) 0.32f else 0f
        SkyCondition.RAIN, SkyCondition.DRIZZLE -> if (greyDay) 0.15f else 0f
        SkyCondition.THUNDER -> if (greyDay) 0.08f else 0f
        SkyCondition.FOG -> if (greyDay) 0.20f else 0f
        SkyCondition.SNOW -> if (greyDay) 0.25f else 0f
        else -> 0f
    }
    val moonTarget = when (condition) {
        SkyCondition.CLEAR_NIGHT -> 1f
        SkyCondition.PARTLY_NIGHT -> 0.9f
        SkyCondition.OVERCAST -> if (!greyDay) 0.30f else 0f
        SkyCondition.RAIN, SkyCondition.DRIZZLE -> if (!greyDay) 0.10f else 0f
        SkyCondition.FOG -> if (!greyDay) 0.15f else 0f
        SkyCondition.SNOW -> if (!greyDay) 0.20f else 0f
        SkyCondition.THUNDER -> if (!greyDay) 0.05f else 0f
        else -> 0f
    }
    val cloudTarget = cloudCoverageFor(condition)
    val rainTarget = when (condition) {
        SkyCondition.DRIZZLE -> 0.6f
        SkyCondition.RAIN, SkyCondition.THUNDER -> 1f
        else -> 0f
    }
    val snowTarget = if (condition == SkyCondition.SNOW) 1f else 0f
    val fogTarget = if (condition == SkyCondition.FOG) 1f else 0f
    val auroraTarget = when (condition) {
        SkyCondition.CLEAR_DAY, SkyCondition.CLEAR_NIGHT,
        SkyCondition.PARTLY_DAY, SkyCondition.PARTLY_NIGHT -> 1f
        SkyCondition.OVERCAST -> 0.35f
        SkyCondition.SNOW -> 0.30f
        else -> 0f
    }

    // ---- Per-group crossfade animatables (~1.2 s scene crossfade).
    val sunA = remember { Animatable(sunTarget) }
    LaunchedEffect(sunTarget) { sunA.animateTo(sunTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val moonA = remember { Animatable(moonTarget) }
    LaunchedEffect(moonTarget) { moonA.animateTo(moonTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val cloudA = remember { Animatable(cloudTarget) }
    LaunchedEffect(cloudTarget) { cloudA.animateTo(cloudTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val rainA = remember { Animatable(rainTarget) }
    LaunchedEffect(rainTarget) { rainA.animateTo(rainTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val snowA = remember { Animatable(snowTarget) }
    LaunchedEffect(snowTarget) { snowA.animateTo(snowTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val fogA = remember { Animatable(fogTarget) }
    LaunchedEffect(fogTarget) { fogA.animateTo(fogTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }
    val auroraA = remember { Animatable(auroraTarget) }
    LaunchedEffect(auroraTarget) { auroraA.animateTo(auroraTarget, tween(durationMillis = 1200, easing = FastOutSlowInEasing)) }

    // Palette crossfade (kept from v2.0, retimed to the 1.2 s scene fade).
    val targetPalette = skyPalette(condition, localHour)
    var fromPalette by remember { mutableStateOf(targetPalette) }
    var toPalette by remember { mutableStateOf(targetPalette) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(targetPalette) {
        if (targetPalette != toPalette) {
            val f = fade.value
            fromPalette = fromPalette.zip(toPalette) { a, b -> lerp(a, b, f) }
            toPalette = targetPalette
            fade.snapTo(0f)
            fade.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        }
    }
    val palette = fromPalette.zip(toPalette) { a, b -> lerp(a, b, fade.value) }

    // ---- Dynamic sunlight (v2.3): elevation + warmth from the day's sun
    // progress (0 = sunrise, 0.5 = solar noon, 1 = sunset — the same data
    // the Sun Path card uses). Elevation is a smooth sine arc; warmth is
    // its inverse, so mornings read warm and low, noon bright and neutral,
    // late afternoon golden, and the approach to sunset deep amber. Both
    // move at real-world pace and every consumer below crossfades through
    // the palette/scene fades — there is never a visible jump.
    val sunP = sunProgress.coerceIn(0f, 1f)
    val sunElev = sin(sunP * PI.toFloat()).coerceIn(0f, 1f)
    val sunWarmth = (1f - sunElev).pow(1.5f)

    Canvas(modifier = modifier.fillMaxSize()) {
        // 1) Sky gradient (crossfaded palette)
        drawRect(brush = Brush.verticalGradient(palette))

        val t = timeSec
        // Particle counts scale with screen width (capped on small screens).
        val widthFactor = (size.width / 1080f).coerceIn(0.55f, 1f)

        // 1a) Warm daylight wash — by day the top of the sky feels sunlit;
        // v2.3: its colour and strength follow the sunlight warmth (pale
        // gold at noon, deep amber near sunrise/sunset).
        if (sunA.value > 0.01f) {
            val wash = lerp(Color(0xFFFFE9B8), Color(0xFFFF9E57), sunWarmth)
            val washA = (0.10f + 0.07f * sunWarmth) * sunA.value
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(wash.copy(alpha = washA), wash.copy(alpha = 0f)),
                    startY = 0f, endY = size.height * 0.5f,
                ),
            )
        }

        // 1b) Aurora veils — two huge blurred colour washes in the upper sky
        // cross-fading over ~40 s. Suppressed in rain/fog/thunder (auroraA).
        if (auroraA.value > 0.01f) {
            val cycle = t * (2f * PI.toFloat() / 40f)
            val nightBoost = if (isNight) 1.6f else 1f
            val sup = auroraA.value
            val aTeal = (0.045f + 0.05f * (0.5f + 0.5f * sin(cycle))) * nightBoost * sup
            val aViolet = (0.045f + 0.05f * (0.5f + 0.5f * sin(cycle + PI.toFloat()))) * nightBoost * sup
            val cTeal = Offset(
                size.width * (0.26f + 0.05f * sin(t * 0.021f)),
                size.height * (0.15f + 0.02f * sin(t * 0.013f + 1f)),
            )
            val rTeal = size.width * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AURORA_TEAL.copy(alpha = aTeal), AURORA_TEAL.copy(alpha = 0f)),
                    center = cTeal, radius = rTeal,
                ),
                radius = rTeal, center = cTeal,
            )
            val cViolet = Offset(
                size.width * (0.76f + 0.05f * sin(t * 0.017f + 2f)),
                size.height * (0.23f + 0.02f * sin(t * 0.011f + 4f)),
            )
            val rViolet = size.width * 0.80f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AURORA_VIOLET.copy(alpha = aViolet), AURORA_VIOLET.copy(alpha = 0f)),
                    center = cViolet, radius = rViolet,
                ),
                radius = rViolet, center = cViolet,
            )
        }

        // 1c) Light sweep — one very soft glow travelling slowly (day scenes).
        if (sunA.value > 0.05f) {
            val sx = (((t * 0.008f) % 1.7f) - 0.35f) * size.width
            val sy = size.height * 0.30f
            val r = size.width * 0.75f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.05f * sunA.value), Color.White.copy(alpha = 0f)),
                    center = Offset(sx, sy), radius = r,
                ),
                radius = r, center = Offset(sx, sy),
            )
        }

        // 2) Stars + moon (night group, alpha = moonA). Stars twinkle with
        // per-star speed/phase; the moon is the premium shaded disc with a
        // breathing halo and a crescent shadow carved in the sky's own top
        // colour.
        if (moonA.value > 0.01f) {
            val starCount = (stars.size * widthFactor).toInt()
            for (i in 0 until starCount) {
                val s = stars[i]
                val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (1.1f + (s.phase % 1f) * 0.9f) + s.phase))
                drawCircle(Color.White.copy(alpha = 0.75f * tw * moonA.value), s.r, Offset(s.x * size.width, s.y * size.height))
            }
            // v2.2: a bigger, premium moon that FLOATS gently (slow bob +
            // drift), with its centre CLAMPED so the disc + halo always sit
            // fully inside the sky — never clipped by a screen edge.
            val moonR = size.width * 0.072f
            val moonHalo = moonR * 2.6f * 1.02f
            val moonCX = (size.width * 0.78f + sin(t * 0.05f) * 6f)
                .coerceIn(moonHalo, size.width - moonHalo)
            val moonCY = (size.height * 0.145f + sin(t * 0.23f) * 5f)
                .coerceIn(moonHalo * 0.8f, size.height * 0.4f)
            val moonBreathe = 0.5f + 0.5f * sin(t * 0.4f)
            drawPremiumMoon(
                center = Offset(moonCX, moonCY), radius = moonR, alpha = moonA.value,
                breathe = moonBreathe,
            )
        }

        // 3) Sun (day group, alpha = sunA) — premium gradient sun; behind
        // cloud when overcast it collapses to a diffused glow (no core).
        // Centre clamped like the moon's: disc + outer halo fully on-screen.
        if (sunA.value > 0.01f) {
            val sunR = size.width * 0.052f
            val sunHalo = sunR * 5.2f * 1.02f
            // v2.3: the sun rides its real arc — lower and further left in
            // the morning, high at noon, lower and right toward evening —
            // still clamped so disc + halo never leave the screen.
            val sunCX = (size.width * (0.60f + 0.24f * sunP) + sin(t * 0.04f + 2f) * 5f)
                .coerceIn(sunHalo, size.width - sunHalo)
            val sunCY = (size.height * (0.105f + (1f - sunElev) * 0.085f) + sin(t * 0.19f + 1f) * 3f)
                .coerceIn(sunHalo * 0.75f, size.height * 0.4f)
            val sunCenter = Offset(sunCX, sunCY)
            // Warm halo wash — the sunlight's colour cast around the sun,
            // screened over the sky; deepens with the warmth.
            val haloColor = lerp(Color(0xFFFFC46B), Color(0xFFFF7A2F), sunWarmth)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        haloColor.copy(alpha = (0.10f + 0.10f * sunWarmth) * sunA.value),
                        haloColor.copy(alpha = 0f),
                    ),
                    center = sunCenter, radius = sunR * 6.5f,
                ),
                radius = sunR * 6.5f, center = sunCenter,
                blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
            )
            // Subtle light rays — ultra-soft wide beams (light haze, not
            // triangles): five gradient wedges at ~4% alpha, rotating a
            // full turn in ~5 minutes and tilting with the sun's progress.
            // Only in clear/partly scenes; under cloud the glow above
            // diffuses instead (drawPremiumSun's diffused mode).
            val rayFactor = when (condition) {
                SkyCondition.CLEAR_DAY -> 1f
                SkyCondition.PARTLY_DAY -> 0.65f
                else -> 0f
            }
            if (rayFactor > 0f && sunTarget >= 0.5f) {
                drawSunRays(
                    center = sunCenter,
                    length = size.width * 0.95f,
                    alpha = 0.05f * sunA.value * rayFactor * (0.35f + 0.65f * sunWarmth),
                    angleDeg = t * 1.2f + sunP * 30f,
                    warmth = sunWarmth,
                )
            }
            val sunBreathe = 0.5f + 0.5f * sin(t * 0.35f + 1.3f)
            drawPremiumSun(
                center = sunCenter, radius = sunR, alpha = sunA.value,
                breathe = sunBreathe, diffused = sunTarget < 0.5f,
            )
        }

        // 4) Clouds — REAL sky texture (v2.2): two fractal-noise AGSL
        // layers (API 33+) drifting at different speeds/scales, drawn after
        // the sun/moon so cloud genuinely passes IN FRONT of them. Below
        // API 33 (or no shader): wide gradient washes on the same drift
        // paths. No solid shapes anywhere — the v2.1 ellipse clusters that
        // read as balloons are gone.
        if (cloudA.value > 0.01f) {
            val cloudTint = when (condition) {
                SkyCondition.OVERCAST, SkyCondition.RAIN, SkyCondition.THUNDER -> Color(0xFF9DB2C4)
                SkyCondition.SNOW -> Color(0xFFEDF2F7)
                else -> if (isNight) Color(0xFFC9D6EE) else Color.White
            }
            val cover = (0.30f + cloudTarget * 0.95f).coerceIn(0.30f, 1f)
            val bandH = size.height * 0.60f
            // v2.2.1 HOTFIX — kill-switch: ALL shader uniform-setting and
            // shader drawing runs inside this try/catch. ANY Throwable
            // permanently disables the shader path for the session and the
            // wash fallback below takes over in this same frame.
            var shaderDrew = false
            if (cloudShader != null && cloudBrush != null && !CloudShaderGate.disabled) {
                try {
                    val speedMul = when (condition) {
                        SkyCondition.RAIN, SkyCondition.THUNDER -> 1.7f
                        SkyCondition.OVERCAST -> 1.15f
                        else -> 1f
                    }
                    // Layer A — the main cloud deck.
                    cloudShader.setFloatUniform("iResolution", size.width, bandH)
                    cloudShader.setFloatUniform("iTime", t * speedMul)
                    cloudShader.setFloatUniform("iCover", cover)
                    cloudShader.setFloatUniform("iSeed", 0f)
                    cloudShader.setFloatUniform("iScale", 3.2f, 1.7f)
                    // v2.3: reduced from 0.62 — the Lottie cloud layer
                    // (app root) now carries the visible cloud forms and
                    // this deck is the texture underneath them.
                    cloudShader.setFloatUniform("iAlpha", 0.44f * cloudA.value)
                    // iTint is a plain `uniform float4` in the AGSL (no
                    // layout(color)) → it MUST go through the float API.
                    // v2.2 used setColorUniform here → IllegalArgument-
                    // Exception on first draw → crash.
                    cloudShader.setFloatUniform(
                        "iTint", cloudTint.red, cloudTint.green, cloudTint.blue, 1f,
                    )
                    drawRect(brush = cloudBrush, size = Size(size.width, bandH))
                    // Layer B — finer, slower detail above the deck.
                    cloudShader.setFloatUniform("iTime", t * speedMul * 0.55f)
                    cloudShader.setFloatUniform("iSeed", 3.7f)
                    cloudShader.setFloatUniform("iScale", 5.2f, 2.8f)
                    cloudShader.setFloatUniform("iAlpha", 0.26f * cloudA.value)
                    drawRect(brush = cloudBrush, size = Size(size.width, bandH))
                    shaderDrew = true
                } catch (th: Throwable) {
                    CloudShaderGate.disabled = true
                }
            }
            if (!shaderDrew) {
                val speedMul = when (condition) {
                    SkyCondition.RAIN, SkyCondition.THUNDER -> 1.7f
                    SkyCondition.OVERCAST -> 1.15f
                    else -> 1f
                }
                clouds.forEachIndexed { i, c ->
                    val layer = i % 3
                    val lSpeed = when (layer) { 0 -> 0.55f; 1 -> 0.9f; else -> 1.35f }
                    val lAlpha = when (layer) { 0 -> 0.10f; 1 -> 0.15f; else -> 0.20f }
                    val cx = (((c.x + t * c.speed * speedMul * lSpeed) % 1.3f) - 0.15f) * size.width
                    val cy = c.y * size.height + sin(t * 0.3f + c.x * 9f) * 6f
                    drawCloudWash(cx, cy, 150f * c.scale, cloudTint.copy(alpha = cloudA.value * lAlpha))
                }
            }
        }

        // 5) Mist blobs — large soft radial gradients on smooth SINE paths
        // (no wrap jumps); denser for fog/overcast.
        run {
            val mistAlpha = when (condition) {
                SkyCondition.FOG -> 0.17f
                SkyCondition.OVERCAST, SkyCondition.RAIN, SkyCondition.THUNDER -> 0.11f
                else -> 0.06f
            }
            val mistTint = if (isNight) Color(0xFFB0C4DE) else Color.White
            for (m in mists) {
                val cx = (m.x + 0.17f * sin(t * m.speed * 6f + m.phase)) * size.width
                val cy = m.y * size.height + sin(t * 0.05f + m.phase) * 30f
                val r = m.r * size.width
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(mistTint.copy(alpha = mistAlpha), mistTint.copy(alpha = 0f)),
                        center = Offset(cx, cy), radius = r,
                    ),
                    radius = r, center = Offset(cx, cy),
                )
            }
        }

        // 6) Fog bands — low mist as feathered gradient bands (v2.2: the
        // old solid rounded rectangles had visible edges; these fade in
        // and out vertically, so they read as mist, not shapes).
        if (fogA.value > 0.01f) {
            for (i in 0 until 5) {
                val y = size.height * (0.25f + i * 0.14f) + sin(t * 0.12f + i * 1.7f) * 10f
                val bandH = 56f
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0f),
                            Color.White.copy(alpha = 0.11f * fogA.value),
                            Color.White.copy(alpha = 0f),
                        ),
                        startY = y, endY = y + bandH,
                    ),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, bandH),
                )
            }
        }

        // 7) Floating specks — tiny dust motes drifting upward, twinkling.
        run {
            val speckAlpha = if (isNight) 0.50f else 0.22f
            for (s in specks) {
                val yy = (1f - ((s.y + t * s.speed) % 1f)) * size.height
                val xx = s.x * size.width + sin(t * 0.5f + s.phase) * 12f
                val tw = 0.30f + 0.70f * (0.5f + 0.5f * sin(t * (0.6f + (s.phase % 1f) * 0.7f) + s.phase * 3f))
                drawCircle(Color.White.copy(alpha = speckAlpha * tw), s.r, Offset(xx, yy))
            }
        }

        // 8) Rain — many thin streaks, each with its own length, speed and
        // opacity, falling at a slight wind angle. Drizzle: sparse, short,
        // slow. Rain: dense. Thunder: densest and fastest.
        if (rainA.value > 0.01f) {
            val baseCount = when (condition) {
                SkyCondition.DRIZZLE -> 48
                SkyCondition.RAIN -> 96
                SkyCondition.THUNDER -> 128
                else -> 96
            }
            val count = (baseCount * widthFactor).toInt().coerceAtMost(drops.size)
            val speedMul = when (condition) {
                SkyCondition.DRIZZLE -> 0.55f
                SkyCondition.THUNDER -> 1.15f
                else -> 1f
            }
            val lenMul = if (condition == SkyCondition.DRIZZLE) 0.7f else 1f
            for (i in 0 until count) {
                val d = drops[i]
                val yy = ((d.phase + t * d.speed * speedMul) % 1f) * size.height
                val xx = d.x * size.width + yy * 0.06f
                val len = d.len * lenMul
                drawLine(
                    Color(0xFFB3E5FC).copy(alpha = d.alpha * rainA.value),
                    Offset(xx, yy), Offset(xx - len * 0.22f, yy + len),
                    strokeWidth = 1.8f,
                )
            }
        }

        // 9) Snow — gentle flakes with a sideways sway (alpha = snowA).
        if (snowA.value > 0.01f) {
            val count = (flakes.size * widthFactor).toInt()
            for (i in 0 until count) {
                val f = flakes[i]
                val yy = ((f.y + t * f.speed) % 1f) * size.height
                val xx = f.x * size.width + sin(t * 0.8f + f.phase) * 18f
                drawCircle(Color.White.copy(alpha = 0.85f * snowA.value), f.r, Offset(xx, yy))
            }
        }

        // 10) Thunderstorm — distant lightning as a SOFT full-sky brightness
        // pulse only (double pulse every ~8.5 s, peak alpha 0.14). No bolt,
        // no hard flash.
        if (condition == SkyCondition.THUNDER) {
            val cyc = t % 8.5f
            val glow = when {
                cyc < 0.10f -> 0.14f * (cyc / 0.10f)
                cyc < 0.22f -> 0.14f * (1f - (cyc - 0.10f) / 0.12f)
                cyc in 0.30f..0.38f -> 0.09f
                cyc in 0.38f..0.48f -> 0.09f * (1f - (cyc - 0.38f) / 0.10f)
                else -> 0f
            }
            if (glow > 0f) drawRect(Color(0xFFDCE9FF).copy(alpha = glow))
        }

        // 11) Meteors — a real presence on clear/partly nights: two slots per
        // ~23 s cycle land one every ~6–12 s, and ~35% of cycles add a close
        // companion. Hidden behind cloud/rain/fog by the moonA gate.
        if ((condition == SkyCondition.CLEAR_NIGHT || condition == SkyCondition.PARTLY_NIGHT) && moonA.value > 0.5f) {
            val period = 23f
            val n = (t / period).toInt()
            val local = t - n * period
            val startA = 1.5f + skyHash(n, 1) * 8f
            val startB = 11f + skyHash(n, 2) * 8f
            drawMeteor(local - startA, n, 1, size.width, size.height, moonA.value)
            drawMeteor(local - startB, n, 2, size.width, size.height, moonA.value)
            if (skyHash(n, 5) < 0.35f) {
                drawMeteor(local - startA - 0.5f, n, 7, size.width, size.height, moonA.value)
            }
        }
    }
}

private fun skyPalette(condition: SkyCondition, hour: Int): List<Color> {
    val night = listOf(Color(0xFF0B1026), Color(0xFF1B2A4A), Color(0xFF2C3E63))
    val dawn = listOf(Color(0xFF3A4A7A), Color(0xFFB0657A), Color(0xFFF2A56B))
    val day = listOf(Color(0xFF2196F3), Color(0xFF64B5F6), Color(0xFFBBDEFB))
    val dusk = listOf(Color(0xFF2E3A67), Color(0xFF8E5B7F), Color(0xFFF2994A))
    val greyDay = listOf(Color(0xFF546E7A), Color(0xFF78909C), Color(0xFFB0BEC5))
    val greyNight = listOf(Color(0xFF10141F), Color(0xFF232B3A), Color(0xFF37474F))
    val storm = listOf(Color(0xFF263238), Color(0xFF37474F), Color(0xFF607D8B))

    return when (condition) {
        SkyCondition.THUNDER -> storm
        SkyCondition.RAIN, SkyCondition.DRIZZLE, SkyCondition.OVERCAST, SkyCondition.FOG, SkyCondition.SNOW ->
            if (hour in 6..17) greyDay else greyNight
        SkyCondition.CLEAR_NIGHT, SkyCondition.PARTLY_NIGHT -> night
        SkyCondition.CLEAR_DAY, SkyCondition.PARTLY_DAY -> when (hour) {
            in 5..7 -> dawn
            in 17..18 -> dusk
            in 8..16 -> day
            else -> night
        }
    }
}
