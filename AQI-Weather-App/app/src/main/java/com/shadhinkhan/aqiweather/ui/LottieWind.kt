package com.shadhinkhan.aqiweather.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable

/**
 * Loading animation (v2.2) — a hand-authored LOTTIE wind-streak loop
 * (three flowing strokes drawn by animated trim paths + two drifting
 * dots), played by driving [LottieDrawable] directly into a Compose
 * Canvas. Why this route: the manual build has the Lottie 6.7.1 core AAR
 * but NOT lottie-compose and NOT AppCompat — `LottieAnimationView` (the
 * only AppCompat-dependent class in the AAR) is never loaded, and the
 * drawable needs no View at all. The JSON is embedded as a string and
 * parsed with `fromJsonString` (its parser uses okio, which is on the
 * classpath; no network classes are touched). If anything fails, the
 * loader falls back to the stock spinner — the loading screen can never
 * break because of an animation.
 */
@Composable
fun LottieWindLoader(modifier: Modifier = Modifier) {
    var composition by remember { mutableStateOf<LottieComposition?>(null) }
    var failed by remember { mutableStateOf(false) }
    val drawable = remember { LottieDrawable() }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        try {
            LottieCompositionFactory.fromJsonString(WIND_LOADER_JSON, "aqi_wind_loader_v1")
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

    if (failed) {
        CircularProgressIndicator(color = Color.White)
        return
    }
    val comp = composition
    if (comp == null) {
        // Composition parses asynchronously (a few ms for this tiny JSON);
        // show the spinner until the first frame is ready.
        CircularProgressIndicator(color = Color.White)
        return
    }
    Canvas(modifier = modifier) {
        // Reading `progress` in the draw phase re-runs this block per frame.
        val p = progress
        drawable.progress = p
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        with(drawContext.canvas.nativeCanvas) {
            drawable.draw(this)
        }
    }
}

// Three wind streaks (trim-path draw-on, staggered) + two drifting dots.
// Canvas 240×120, 30 fps, 90 frames (3 s) seamless loop. White strokes.
private const val WIND_LOADER_JSON = """
{
  "v": "5.7.4",
  "fr": 30,
  "ip": 0,
  "op": 90,
  "w": 240,
  "h": 120,
  "nm": "aqi-wind-loader",
  "ddd": 0,
  "assets": [],
  "layers": [
    {
      "ddd": 0, "ind": 1, "ty": 4, "nm": "wind1",
      "ks": {
        "o": {"a": 0, "k": 100},
        "r": {"a": 0, "k": 0},
        "p": {"a": 0, "k": [120, 60, 0]},
        "a": {"a": 0, "k": [120, 60, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "sh", "ks": {"a": 0, "k": {"i": [[0, 0], [-16, 3], [-18, -4], [-16, 3]], "o": [[16, -3], [18, 4], [16, -3], [0, 0]], "v": [[15, 40], [70, 32], [130, 48], [185, 38]], "c": false}}},
          {"ty": "st", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 92}, "w": {"a": 0, "k": 6}, "lc": 2, "lj": 2},
          {"ty": "tm",
            "s": {"a": 1, "k": [
              {"t": 0, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 22, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 58, "s": [100]}
            ]},
            "e": {"a": 1, "k": [
              {"t": 0, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 36, "s": [100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 58, "s": [100]}
            ]},
            "o": {"a": 0, "k": 0}, "m": 1},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 90, "st": 0
    },
    {
      "ddd": 0, "ind": 2, "ty": 4, "nm": "wind2",
      "ks": {
        "o": {"a": 0, "k": 100},
        "r": {"a": 0, "k": 0},
        "p": {"a": 0, "k": [120, 60, 0]},
        "a": {"a": 0, "k": [120, 60, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "sh", "ks": {"a": 0, "k": {"i": [[0, 0], [-17, 3], [-17, -4], [-15, 2]], "o": [[17, -3], [17, 4], [15, -2], [0, 0]], "v": [[30, 63], [85, 56], [140, 70], [205, 61]], "c": false}}},
          {"ty": "st", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 70}, "w": {"a": 0, "k": 5}, "lc": 2, "lj": 2},
          {"ty": "tm",
            "s": {"a": 1, "k": [
              {"t": 10, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 32, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 68, "s": [100]}
            ]},
            "e": {"a": 1, "k": [
              {"t": 10, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 46, "s": [100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 68, "s": [100]}
            ]},
            "o": {"a": 0, "k": 0}, "m": 1},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 90, "st": 0
    },
    {
      "ddd": 0, "ind": 3, "ty": 4, "nm": "wind3",
      "ks": {
        "o": {"a": 0, "k": 100},
        "r": {"a": 0, "k": 0},
        "p": {"a": 0, "k": [120, 60, 0]},
        "a": {"a": 0, "k": [120, 60, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "sh", "ks": {"a": 0, "k": {"i": [[0, 0], [-15, 3], [-16, -3], [-14, 2]], "o": [[15, -3], [16, 3], [14, -2], [0, 0]], "v": [[15, 86], [65, 79], [120, 91], [170, 83]], "c": false}}},
          {"ty": "st", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 50}, "w": {"a": 0, "k": 4}, "lc": 2, "lj": 2},
          {"ty": "tm",
            "s": {"a": 1, "k": [
              {"t": 20, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 42, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 78, "s": [100]}
            ]},
            "e": {"a": 1, "k": [
              {"t": 20, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 56, "s": [100], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
              {"t": 78, "s": [100]}
            ]},
            "o": {"a": 0, "k": 0}, "m": 1},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 90, "st": 0
    },
    {
      "ddd": 0, "ind": 4, "ty": 4, "nm": "dot1",
      "ks": {
        "o": {"a": 1, "k": [
          {"t": 6, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 14, "s": [85], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 40, "s": [85], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 48, "s": [0]}
        ]},
        "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 6, "s": [22, 40, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 48, "s": [214, 38, 0]}
        ]},
        "a": {"a": 0, "k": [0, 0, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [8, 8]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 100}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 90, "st": 0
    },
    {
      "ddd": 0, "ind": 5, "ty": 4, "nm": "dot2",
      "ks": {
        "o": {"a": 1, "k": [
          {"t": 30, "s": [0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 38, "s": [70], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 62, "s": [70], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 70, "s": [0]}
        ]},
        "r": {"a": 0, "k": 0},
        "p": {"a": 1, "k": [
          {"t": 30, "s": [36, 63, 0], "i": {"x": [0.42], "y": [1]}, "o": {"x": [0.58], "y": [0]}},
          {"t": 70, "s": [200, 61, 0]}
        ]},
        "a": {"a": 0, "k": [0, 0, 0]},
        "s": {"a": 0, "k": [100, 100, 100]}
      },
      "ao": 0,
      "shapes": [
        {"ty": "gr", "it": [
          {"ty": "el", "p": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [6, 6]}},
          {"ty": "fl", "c": {"a": 0, "k": [1, 1, 1, 1]}, "o": {"a": 0, "k": 100}},
          {"ty": "tr", "p": {"a": 0, "k": [0, 0]}, "a": {"a": 0, "k": [0, 0]}, "s": {"a": 0, "k": [100, 100]}, "r": {"a": 0, "k": 0}, "o": {"a": 0, "k": 100}}
        ]}
      ],
      "ip": 0, "op": 90, "st": 0
    }
  ],
  "markers": []
}
"""
