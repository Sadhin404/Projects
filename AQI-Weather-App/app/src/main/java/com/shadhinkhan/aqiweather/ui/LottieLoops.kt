package com.shadhinkhan.aqiweather.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.model.KeyPath
import com.airbnb.lottie.value.LottieValueCallback
import com.shadhinkhan.aqiweather.data.SkyCondition

/**
 * Shared Lottie loop driver (v2.3) — the same direct-[LottieDrawable]
 * route as the v2.2 wind loader (no lottie-compose, no View): parse an
 * embedded JSON string, then advance a progress value on the frame clock
 * and draw the drawable into a Compose Canvas. Any failure (parse, tint
 * callback, draw setup) flips [failed] and the caller's [fallback] takes
 * over permanently — an animation can never break a screen.
 *
 * [tintLayers]: layer names whose fill colours are overridden with
 * [tint] via dynamic-property callbacks (the clouds are authored white;
 * the scene tints them). [alphaProvider] is read in the DRAW phase, so
 * callers can feed an animated alpha (cloud coverage) without
 * recomposing every frame.
 */
@Composable
fun LottieLoop(
    json: String,
    cacheKey: String,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    tintLayers: List<String> = emptyList(),
    alphaProvider: () -> Float = { 1f },
    fallback: @Composable () -> Unit,
) {
    var composition by remember { mutableStateOf<LottieComposition?>(null) }
    var failed by remember { mutableStateOf(false) }
    val drawable = remember { LottieDrawable() }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(json) {
        try {
            LottieCompositionFactory.fromJsonString(json, cacheKey)
                .addListener { c -> composition = c }
                .addFailureListener { failed = true }
        } catch (t: Throwable) {
            failed = true
        }
    }

    LaunchedEffect(composition) {
        val comp = composition ?: return@LaunchedEffect
        try {
            drawable.composition = comp
        } catch (t: Throwable) {
            failed = true
            return@LaunchedEffect
        }
        val durationSec = (comp.duration / 1000f).coerceAtLeast(0.5f)
        var last = -1L
        while (true) {
            withFrameMillis { frame ->
                if (last < 0L) last = frame
                val dt = (frame - last) / 1000f
                last = frame
                progress = (progress + dt / durationSec) % 1f
            }
        }
    }

    // Scene tint via dynamic colour callbacks (best-effort: if the
    // callback API misbehaves, the artwork simply stays white).
    LaunchedEffect(composition, tint) {
        val comp = composition ?: return@LaunchedEffect
        val t = tint ?: return@LaunchedEffect
        try {
            val argb = t.toArgb()
            for (layer in tintLayers) {
                drawable.addValueCallback(
                    KeyPath(layer, "**"),
                    LottieProperty.COLOR,
                    LottieValueCallback(argb),
                )
            }
        } catch (th: Throwable) {
            // Tinting is decorative — never fail the layer over it.
        }
    }

    if (failed) {
        fallback()
        return
    }
    val comp = composition
    if (comp == null) {
        // Still parsing (a few ms) — draw nothing this frame; the caller's
        // backdrop (AGSL sky / glass disc) shows through meanwhile.
        return
    }
    Canvas(modifier = modifier) {
        val p = progress
        val a = alphaProvider().coerceIn(0f, 1f)
        if (a > 0.01f) {
            drawable.progress = p
            drawable.alpha = (a * 255f).toInt().coerceIn(0, 255)
            drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
            with(drawContext.canvas.nativeCanvas) {
                drawable.draw(this)
            }
        }
    }
}

/**
 * Lottie CLOUD layer (v2.3, user's Canvas+Lottie+Haze split): three
 * hand-authored cloud clusters (near / mid / far) built from stacked
 * low-opacity ellipses — a large faint halo copy under tighter, brighter
 * cores — drifting slowly in opposite directions with a gentle bob and
 * scale breathing, ping-pong keyframed so the 8 s loop is seamless.
 * Tinted by scene (bright white by day, blue-grey at night, grey-blue in
 * overcast/rain) and faded by the scene's cloud coverage. It layers OVER
 * the AGSL noise deck (kept at reduced alpha as texture) — the Lottie
 * forms give the sky readable moving clouds, the shader keeps the
 * texture from looking flat. If the composition fails, nothing draws
 * here and the AGSL deck alone carries the sky (the v2.2 look).
 */
@Composable
fun LottieCloudLayer(
    condition: SkyCondition,
    isNight: Boolean,
    coverage: () -> Float,
    modifier: Modifier = Modifier,
) {
    val tint = when (condition) {
        SkyCondition.OVERCAST, SkyCondition.RAIN, SkyCondition.THUNDER,
        SkyCondition.DRIZZLE -> Color(0xFF9DB2C4)
        SkyCondition.SNOW -> Color(0xFFEDF2F7)
        else -> if (isNight) Color(0xFFC9D6EE) else Color.White
    }
    LottieLoop(
        json = CLOUDS_JSON,
        cacheKey = "aqi_clouds_v1",
        modifier = modifier,
        tint = tint,
        tintLayers = listOf("cloudA", "cloudB", "cloudC"),
        alphaProvider = coverage,
        fallback = { /* AGSL deck behind carries the sky on its own. */ },
    )
}

/**
 * The AQI hero panel's sun-behind-cloud illustration (v2.3) as a small
 * looping Lottie: a breathing radial-glow sun, a warm gradient core, and
 * a soft white cloud easing side to side in front of its lower third.
 * Fallback (parse failure): the app's drawn premium sun + a simple
 * ellipse cloud on Canvas — same family, no Lottie involved.
 */
@Composable
fun LottieHeroDisc(modifier: Modifier = Modifier) {
    LottieLoop(
        json = HERO_DISC_JSON,
        cacheKey = "aqi_hero_disc_v1",
        modifier = modifier,
        fallback = {
            Canvas(modifier = modifier) {
                val c = Offset(size.width * 0.44f, size.height * 0.42f)
                drawPremiumSun(c, radius = size.minDimension * 0.20f, alpha = 0.95f)
                // Soft cloud in front of the sun's lower third.
                val cy = size.height * 0.62f
                val tint = Color.White
                drawEllipse(tint.copy(alpha = 0.92f), Offset(size.width * 0.30f, cy), size.minDimension * 0.20f)
                drawEllipse(tint.copy(alpha = 0.95f), Offset(size.width * 0.50f, cy - size.minDimension * 0.05f), size.minDimension * 0.24f)
                drawEllipse(tint.copy(alpha = 0.92f), Offset(size.width * 0.68f, cy), size.minDimension * 0.19f)
            }
        },
    )
}

/** One soft ellipse of the fallback cloud (squashed vertically). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEllipse(
    color: Color,
    center: Offset,
    radius: Float,
) {
    drawOval(
        color = color,
        topLeft = Offset(center.x - radius, center.y - radius * 0.55f),
        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 1.1f),
    )
}

// ---------------------------------------------------------------------------
//  Hand-authored Lottie JSON — clouds. Canvas 800×360, 30 fps, 240 frames
//  (8 s seamless ping-pong loop). Every cloud is ONE layer of stacked
//  ellipses: a wide faint halo + progressively tighter/brighter cores.
//  Fills are white; per-fill opacity carries the softness; the scene tint
//  is applied at runtime via colour callbacks on the layer names.
// ---------------------------------------------------------------------------
private const val CLOUDS_JSON = """
{
  "v": "5.7.4", "fr": 30, "ip": 0, "op": 240, "w": 800, "h": 360,
  "nm": "aqi-clouds", "ddd": 0, "assets": [],
  "layers": [
    {
      "ddd": 0, "ind": 1, "ty": 4, "nm": "cloudA",
      "ks": {
        "o": {"a": 0, "k": 85}, "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 0, "s": [0, 0, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 120, "s": [55, 5, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 240, "s": [0, 0, 0]}
        ]},
        "a": {"a": 0, "k": [0, 0, 0]},
        "s": {"a": 1, "k": [
          {"t": 0, "s": [100, 100, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 120, "s": [103, 103, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 240, "s": [100, 100, 100]}
        ]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [300, 155]}, "s": {"a": 0, "k": [340, 120]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 16}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [215, 160]}, "s": {"a": 0, "k": [150, 78]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 38}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [300, 138]}, "s": {"a": 0, "k": [190, 95]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 48}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [390, 158]}, "s": {"a": 0, "k": [160, 80]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 38}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [255, 170]}, "s": {"a": 0, "k": [170, 70]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 55}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [345, 172]}, "s": {"a": 0, "k": [175, 72]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 55}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [300, 160]}, "s": {"a": 0, "k": [150, 66]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 65}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 240, "st": 0
    },
    {
      "ddd": 0, "ind": 2, "ty": 4, "nm": "cloudB",
      "ks": {
        "o": {"a": 0, "k": 65}, "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 0, "s": [0, 0, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 120, "s": [-40, -4, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 240, "s": [0, 0, 0]}
        ]},
        "a": {"a": 0, "k": [0, 0, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [620, 108]}, "s": {"a": 0, "k": [240, 86]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 14}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [560, 112]}, "s": {"a": 0, "k": [110, 56]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 34}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [620, 95]}, "s": {"a": 0, "k": [135, 66]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 44}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [680, 110]}, "s": {"a": 0, "k": [115, 58]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 34}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [620, 116]}, "s": {"a": 0, "k": [120, 50]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 52}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 240, "st": 0
    },
    {
      "ddd": 0, "ind": 3, "ty": 4, "nm": "cloudC",
      "ks": {
        "o": {"a": 0, "k": 50}, "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 0, "s": [0, 0, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 120, "s": [30, 3, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 240, "s": [0, 0, 0]}
        ]},
        "a": {"a": 0, "k": [0, 0, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [120, 72]}, "s": {"a": 0, "k": [170, 60]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 12}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [85, 74]}, "s": {"a": 0, "k": [80, 40]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 28}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [125, 64]}, "s": {"a": 0, "k": [95, 46]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 36}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [165, 73]}, "s": {"a": 0, "k": [82, 42]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 28}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [125, 78]}, "s": {"a": 0, "k": [88, 38]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 42}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 240, "st": 0
    }
  ],
  "markers": []
}
"""

// ---------------------------------------------------------------------------
//  Hand-authored Lottie JSON — hero disc. Canvas 120×120, 30 fps, 180
//  frames (6 s loop). Back→front: sunGlow (breathing radial gradient),
//  sunCore (warm gradient disc), cloud (white ellipse cluster easing
//  side to side across the sun's lower third).
// ---------------------------------------------------------------------------
private const val HERO_DISC_JSON = """
{
  "v": "5.7.4", "fr": 30, "ip": 0, "op": 180, "w": 120, "h": 120,
  "nm": "aqi-hero-disc", "ddd": 0, "assets": [],
  "layers": [
    {
      "ddd": 0, "ind": 1, "ty": 4, "nm": "cloud",
      "ks": {
        "o": {"a": 0, "k": 100}, "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 0, "s": [60, 74, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 60, "s": [66, 72, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 120, "s": [54, 74, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 180, "s": [60, 74, 0]}
        ]},
        "a": {"a": 0, "k": [60, 74, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [40, 78]}, "s": {"a": 0, "k": [52, 24]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 96}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [60, 70]}, "s": {"a": 0, "k": [58, 30]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 96}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [82, 79]}, "s": {"a": 0, "k": [48, 22]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 96}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]},
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [60, 82]}, "s": {"a": 0, "k": [64, 20]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 96}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 180, "st": 0
    },
    {
      "ddd": 0, "ind": 2, "ty": 4, "nm": "sunCore",
      "ks": {
        "o": {"a": 0, "k": 100}, "r": {"a": 0, "k": 0},
        "p": {"a": 0, "k": [60, 58, 0]},
        "a": {"a": 0, "k": [60, 58, 0]},
        "s": {"a": 1, "k": [
          {"t": 0, "s": [100, 100, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 90, "s": [104, 104, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 180, "s": [100, 100, 100]}
        ]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [60, 58]}, "s": {"a": 0, "k": [46, 46]}},
          {"ty": "gf", "o": {"a": 0, "k": 100}, "r": 1, "bm": 0,
            "g": {"p": 3, "k": {"a": 0, "k": [0, 1, 0.99, 0.90, 0.7, 1, 0.85, 0.50, 1, 1, 0.68, 0.30, 0, 1, 0.7, 1, 1, 1]}},
            "s": {"a": 0, "k": [60, 58]}, "e": {"a": 0, "k": [83, 58]}, "t": 2},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 180, "st": 0
    },
    {
      "ddd": 0, "ind": 3, "ty": 4, "nm": "sunGlow",
      "ks": {
        "o": {"a": 0, "k": 100}, "r": {"a": 0, "k": 0},
        "p": {"a": 0, "k": [60, 58, 0]},
        "a": {"a": 0, "k": [60, 58, 0]},
        "s": {"a": 1, "k": [
          {"t": 0, "s": [100, 100, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 90, "s": [110, 110, 100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 180, "s": [100, 100, 100]}
        ]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [60, 58]}, "s": {"a": 0, "k": [100, 100]}},
          {"ty": "gf", "o": {"a": 0, "k": 100}, "r": 1, "bm": 0,
            "g": {"p": 2, "k": {"a": 0, "k": [0, 1, 0.86, 0.50, 1, 1, 0.72, 0.35, 0, 0.55, 1, 0]}},
            "s": {"a": 0, "k": [60, 58]}, "e": {"a": 0, "k": [110, 58]}, "t": 2},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 180, "st": 0
    }
  ],
  "markers": []
}
"""
