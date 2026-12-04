package com.shadhinkhan.aqiweather

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.BiasAlignment
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.SurfaceProfile
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadhinkhan.aqiweather.aqi.aqiCategory
import com.shadhinkhan.aqiweather.data.AqiDay
import com.shadhinkhan.aqiweather.data.STUDY_CITIES
import com.shadhinkhan.aqiweather.data.SkyCondition
import com.shadhinkhan.aqiweather.data.skyCondition
import com.shadhinkhan.aqiweather.data.weatherLabel
import com.shadhinkhan.aqiweather.ui.MainViewModel
import com.shadhinkhan.aqiweather.ui.LivingSky
import com.shadhinkhan.aqiweather.ui.UiState
import com.shadhinkhan.aqiweather.ui.drawMiniMoon
import com.shadhinkhan.aqiweather.ui.drawMiniSun
import com.shadhinkhan.aqiweather.ui.drawPremiumMoon
import com.shadhinkhan.aqiweather.ui.drawPremiumSun
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // v1.1 crash safety net: install the trace-saving handler BEFORE
        // anything else, and if a previous launch crashed, show the saved
        // trace in a plain native screen instead of the Compose UI.
        CrashGuard.install(this)
        super.onCreate(savedInstanceState)
        val savedCrash = CrashGuard.pendingCrash(this)
        if (savedCrash != null) {
            CrashGuard.showCrashScreen(
                this,
                "AQI Weather crashed last time — here is the report:",
                savedCrash
            )
            return
        }
        try {
            setContent {
                MaterialTheme {
                    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                        AqiWeatherApp()
                    }
                }
            }
        } catch (t: Throwable) {
            // Compose entry failed synchronously: record it and fall back to
            // the native crash screen rather than dying with a black screen.
            CrashGuard.record(this, t)
            val sw = java.io.StringWriter()
            t.printStackTrace(java.io.PrintWriter(sw))
            CrashGuard.showCrashScreen(this, "AQI Weather could not start:", sw.toString())
        }
    }
}

/**
 * Daylight sheen frame (v2.1): one shared animation phase + a scene-driven
 * strength, provided once at the app root. By day it should FEEL like
 * sunlight reflecting on glass — every GlassCard draws the same very soft
 * diagonal sheen band sweeping across its surface on a ~16 s cycle (sweep
 * in the first ~38% of the cycle, then parked off-card), at most 10% white,
 * scaled by [strength]: clear day 1.0, partly 0.7, overcast ~0.35,
 * rain/fog ~0.2, night ~0.05. Never a glare flash.
 */
class SheenFrame(val phase: Float, val strength: Float)

val LocalGlassSheen = staticCompositionLocalOf { SheenFrame(0f, 0f) }

/**
 * The ONE shared Haze glass material (v2.3) — the user's first priority.
 * Real Haze 2.1.0 (dev.chrisbanes.haze:haze + :haze-glass): every
 * GlassCard samples the living sky through [input] (the sky box is the
 * hazeSource) and renders it with the glass shader — real backdrop blur,
 * edge REFRACTION, specular lighting and soft edges, not translucency.
 * The tint/specular/light are derived from the current scene at the app
 * root (dynamic colour: day = sky blue, dusk = amber, night = deep blue;
 * the light position follows the sun's progress), so the glass
 * harmonises with the sky it refracts. Null only in a build without
 * Haze, where GlassCard falls back to the v2.2 translucent fill.
 */
class AppGlass(
    val input: HazeInput,
    val tint: Color,
    val deepTint: Color,
    val specular: Float,
    val lightX: Float,
    val lightY: Float,
)

val LocalHazeGlass = staticCompositionLocalOf<AppGlass?> { null }

/** The shared glass style for a surface of the given shape/blur. */
@Composable
private fun rememberGlassStyle(glass: AppGlass, shape: RoundedCornerShape, blur: Dp): GlassStyle =
    remember(glass.tint, glass.deepTint, glass.specular, glass.lightX, glass.lightY, shape, blur) {
        GlassStyle {
            shape(shape)
            tint(glass.tint)
            backgroundColor(glass.deepTint)
            specularIntensity(glass.specular)
            ambientResponse(0.22f)
            edgeSoftness(1.5.dp)
            surfaceProfile(SurfaceProfile.Squircle)
            lightPosition(BiasAlignment(glass.lightX, glass.lightY))
            optics { copy(blurRadius = OpticalSizeValue.Fixed(blur)) }
        }
    }

/**
 * Liquid-glass card — the app-wide card standard (v2.1):
 * one radius family (28 dp), one inner padding (20 dp). The fill is a deeper
 * translucent SLATE (not plain white) so cards read as frosted glass over the
 * night sky; the 1 dp border is a vertical gradient — bright at the top edge
 * (light catching the top edge), fading down the sides — a soft, wide shadow
 * lifts the card off the sky, and the daylight sheen (see [SheenFrame])
 * drifts across the surface. All cards are built on this primitive so
 * padding, radius, fill and border stay identical everywhere.
 */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val sheen = LocalGlassSheen.current
    val glass = LocalHazeGlass.current
    // v2.3: with Haze provided, the card's surface IS the Haze glass
    // material (real backdrop blur + refraction + specular over the
    // living sky, with a scene-tinted deep base so text keeps the v2.2
    // readability). Without it, the v2.2 translucent slate gradient
    // below remains as the fallback surface.
    val surfaced = modifier
        .shadow(
            elevation = 16.dp, shape = shape, clip = false,
            ambientColor = Color.Black.copy(alpha = 0.26f),
            spotColor = Color.Black.copy(alpha = 0.30f),
        )
        .clip(shape)
        .then(
            if (glass != null) {
                Modifier.hazeGlass(
                    input = glass.input,
                    style = rememberGlassStyle(glass, shape, 24.dp),
                )
            } else {
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF9FB6D9).copy(alpha = 0.52f),
                            Color(0xFF647CA3).copy(alpha = 0.45f),
                            Color(0xFF364863).copy(alpha = 0.42f),
                        )
                    )
                )
            }
        )
    Box(
        modifier = surfaced
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.10f),
                    )
                ),
                shape,
            )
            .drawBehind {
                // Sunlight sheen: a soft diagonal band, clipped to the card
                // shape (clip runs earlier in the chain), drawn over the fill
                // but under the content.
                if (sheen.strength > 0.01f) {
                    val sweep = if (sheen.phase < 0.38f) sheen.phase / 0.38f else 1f
                    val cx = -0.7f * size.width + sweep * 2.4f * size.width
                    val band = size.width * 0.42f
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.07f * sheen.strength),
                                Color.Transparent,
                            ),
                            start = Offset(cx - band, size.height * 1.15f),
                            end = Offset(cx + band, -size.height * 0.15f),
                        ),
                    )
                }
            }
            .padding(20.dp),
    ) { content() }
}

/** Staggered entrance: fade + gentle rise, delayed by [index] — used by every card. */
@Composable
fun Entrance(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        anim.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = anim.value
            translationY = (1f - anim.value) * 42f
        },
    ) { content() }
}

@Composable
fun AqiWeatherApp(vm: MainViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var showAbout by remember { mutableStateOf(false) }

    val weather = state.weather
    val condition = weather?.let { skyCondition(it.current.weatherCode, it.current.isDay) }
        ?: com.shadhinkhan.aqiweather.data.SkyCondition.PARTLY_DAY
    val hour = weather?.current?.localHour ?: 12

    // Daylight sheen: one shared ~16 s sweep phase for every glass card,
    // with a strength driven by the scene (sun reflecting on glass by day,
    // nearly off at night / in rain and fog).
    val sheenTransition = rememberInfiniteTransition(label = "glassSheen")
    val sheenPhase by sheenTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
        label = "glassSheenPhase",
    )
    val sheenStrength = when (condition) {
        SkyCondition.CLEAR_DAY -> 1f
        SkyCondition.PARTLY_DAY -> 0.7f
        SkyCondition.OVERCAST -> if (hour in 6..17) 0.35f else 0.06f
        SkyCondition.RAIN, SkyCondition.DRIZZLE -> 0.22f
        SkyCondition.FOG -> 0.15f
        SkyCondition.SNOW -> 0.30f
        SkyCondition.THUNDER -> 0.12f
        else -> 0.05f
    }

    // Sun progress (0 = sunrise … 1 = sunset) from the SAME Open-Meteo
    // sunrise/sunset the Sun Path card uses — drives the sky's dynamic
    // sunlight (warmth, elevation, rays) and the glass light position.
    val sunProgressF = remember(weather?.sunrise, weather?.sunset, hour) {
        val w = weather
        if (w == null) {
            0.5f
        } else {
            val rise = hhmmToMin(w.sunrise)
            val set = hhmmToMin(w.sunset)
            val nowMin = hour * 60 + LocalTime.now().minute
            if (set > rise) ((nowMin - rise).toFloat() / (set - rise)).coerceIn(0f, 1f) else 0.5f
        }
    }
    val isNightScene = condition == SkyCondition.CLEAR_NIGHT || condition == SkyCondition.PARTLY_NIGHT ||
        (hour < 6 || hour >= 19) && condition != SkyCondition.CLEAR_DAY && condition != SkyCondition.PARTLY_DAY

    // ---- Haze glass (v2.3, the user's FIRST priority): one state at the
    // root, the sky registered as the backdrop source, and ONE shared
    // material whose tint/specular/light track the scene (dynamic
    // colour). The glass cards refract THIS sky through the Haze shader.
    val hazeState = rememberHazeState()
    val glassInput = remember(hazeState) { HazeInput.Backdrop(HazeInput.Sources(hazeState)) }
    val glassPair = when (condition) {
        SkyCondition.CLEAR_NIGHT, SkyCondition.PARTLY_NIGHT ->
            Color(0xFF33507E).copy(alpha = 0.14f) to Color(0xFF0E1E38).copy(alpha = 0.26f)
        SkyCondition.CLEAR_DAY, SkyCondition.PARTLY_DAY ->
            if (hour in 5..7 || hour in 17..18) {
                Color(0xFFF2994A).copy(alpha = 0.13f) to Color(0xFF4A2E17).copy(alpha = 0.24f)
            } else {
                Color(0xFF7FB2F0).copy(alpha = 0.13f) to Color(0xFF1D3A5F).copy(alpha = 0.24f)
            }
        SkyCondition.THUNDER ->
            Color(0xFF546E7A).copy(alpha = 0.12f) to Color(0xFF1B262B).copy(alpha = 0.24f)
        else ->
            if (isNightScene) {
                Color(0xFF33507E).copy(alpha = 0.13f) to Color(0xFF14273F).copy(alpha = 0.25f)
            } else {
                Color(0xFF90A4AE).copy(alpha = 0.12f) to Color(0xFF22303A).copy(alpha = 0.24f)
            }
    }
    val appGlass = AppGlass(
        input = glassInput,
        tint = glassPair.first,
        deepTint = glassPair.second,
        specular = when {
            isNightScene -> 0.38f
            condition == SkyCondition.CLEAR_DAY || condition == SkyCondition.PARTLY_DAY ->
                0.40f + 0.25f * sin(sunProgressF * PI.toFloat()).coerceIn(0f, 1f)
            else -> 0.35f
        },
        lightX = if (isNightScene) 0.45f else (sunProgressF * 2f - 1f) * 0.55f,
        lightY = -0.72f,
    )

    CompositionLocalProvider(
        LocalGlassSheen provides SheenFrame(sheenPhase, sheenStrength),
        LocalHazeGlass provides appGlass,
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // The backdrop stack — the living sky Canvas plus the Lottie cloud
        // layer over it. This whole box is the HAZE SOURCE: the glass
        // cards sample exactly these pixels (blur + refraction).
        Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
            LivingSky(condition = condition, localHour = hour, sunProgress = sunProgressF)
            com.shadhinkhan.aqiweather.ui.LottieCloudLayer(
                condition = condition,
                isNight = isNightScene,
                coverage = { com.shadhinkhan.aqiweather.ui.cloudCoverageFor(condition) },
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.58f).align(Alignment.TopStart),
            )
        }

        when {
            state.loading && weather == null -> {
                // Loading — same glass language as the content cards.
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GlassCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            // v2.2: a hand-authored Lottie wind-streak loader
                            // (LottieDrawable driven directly — see
                            // ui/LottieWind.kt) replaces the stock spinner.
                            com.shadhinkhan.aqiweather.ui.LottieWindLoader(
                                modifier = Modifier.size(width = 132.dp, height = 66.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("Loading live weather & AQI…", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "Open-Meteo · CAMS", color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp, letterSpacing = 0.8.sp,
                            )
                        }
                    }
                }
            }
            state.error != null && weather == null -> {
                // Error + retry — glass card, drawn warning glyph (no emoji),
                // glass pill retry button.
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GlassCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            WarningGlyph()
                            Spacer(Modifier.height(14.dp))
                            Text(
                                state.error ?: "Something went wrong.",
                                color = Color.White, textAlign = TextAlign.Center, fontSize = 14.5.sp,
                            )
                            Spacer(Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                                    .clickable { vm.retry() }
                                    .padding(horizontal = 22.dp, vertical = 10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Refresh, contentDescription = null,
                                        tint = Color.White, modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text("Retry", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            weather != null -> {
                MainContent(
                    state = state,
                    onCity = { vm.selectCity(it) },
                    onAbout = { showAbout = true },
                    onRefresh = { vm.retry() },
                )
            }
        }

        if (showAbout) {
            AlertDialog(
                onDismissRequest = { showAbout = false },
                title = { Text("About AQI Weather") },
                text = {
                    Text(
                        "Live weather from Open-Meteo and air quality (CAMS) forecasts for " +
                            "Dhaka, Chattogram, Sylhet, Khulna, Rajshahi and Barishal.\n\n" +
                            "Part of the thesis: \"Explainable Multi-City Air Quality Forecasting " +
                            "for Bangladesh\"."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showAbout = false }) { Text("Close") }
                },
            )
        }
    }
    }
}

@Composable
private fun MainContent(
    state: UiState,
    onCity: (com.shadhinkhan.aqiweather.data.City) -> Unit,
    onAbout: () -> Unit,
    onRefresh: () -> Unit,
) {
    val weather = state.weather!!
    val cur = weather.current
    val scroll = rememberScrollState()

    // Responsiveness (v2.1): the content column is capped at 600 dp and
    // centred on tablets/foldables; the hero numeral scales with screen
    // width; vertical rhythm compresses on short screens (< 640 dp tall)
    // so the first screen still shows hero + the start of the AQI card.
    val config = LocalConfiguration.current
    val tight = config.screenHeightDp < 640
    val numeralSize = when {
        config.screenWidthDp < 340 -> 92
        config.screenWidthDp < 380 -> 104
        else -> 118
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .padding(top = 40.dp, bottom = 28.dp),
    ) {
        // ===== Top section (v2.1 redesign — minimal, clean, one left axis).
        // City chips: ONE calm glass system — uniform 36 dp pills, no icons.
        // Selected = soft white-14% fill + full-white semibold text + light
        // border; unselected = transparent, 65% text, hairline border. The
        // row scrolls inside a weighted box with a soft right-edge fade;
        // refresh/about sit OUTSIDE the scroll area, fixed at the right.
        // (GPS chip removed entirely in v2.1 — just the six cities.)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f).rightEdgeFade()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    STUDY_CITIES.forEach { city ->
                        CityChip(
                            name = city.name,
                            selected = state.city.name == city.name,
                            onClick = { onCity(city) },
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            GlassIconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(onClick = onAbout) {
                // v2.2: outline info glyph — the filled one rendered as a
                // solid white ball that fought the calm chip system.
                Icon(Icons.Outlined.Info, contentDescription = "About", tint = Color.White, modifier = Modifier.size(17.dp))
            }
        }

        state.locationNote?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it, color = Color.White.copy(alpha = 0.7f), fontSize = 11.5.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(if (tight) 18.dp else 26.dp))

        // Hero block — CENTRED (v2.2, user's order): city name, the
        // date/condition sub-line, the "Updating" indicator, the AQI chip,
        // the big temperature and "Feels like" all sit on the screen's
        // centre axis. The cards below keep their own left axis — the hero
        // is the open-sky showcase and reads as one centred composition.
        val today = weather.daily.firstOrNull()
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                state.city.name, color = Color.White, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "${today?.dateLabel ?: ""} · ${weatherLabel(cur.weatherCode)} · " +
                    "${today?.min?.roundToInt() ?: "—"} ~ ${today?.max?.roundToInt() ?: "—"}°C",
                color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1,
                textAlign = TextAlign.Center,
            )
            // Fixed-height slot: the layout never jumps when a refresh starts.
            Box(modifier = Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                if (state.loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulsingDot()
                        Spacer(Modifier.width(6.dp))
                        Text("Updating", color = Color.White.copy(alpha = 0.65f), fontSize = 11.5.sp)
                    }
                }
            }
            HeroChip(state)
        }

        Spacer(Modifier.height(if (tight) 14.dp else 20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Top,
        ) {
            Text("${cur.temp.roundToInt()}", color = Color.White, fontSize = numeralSize.sp, fontWeight = FontWeight.Thin)
            Text(
                "°C", color = Color.White.copy(alpha = 0.9f),
                fontSize = (numeralSize * 0.25f).sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(top = (numeralSize * 0.17f).dp),
            )
        }
        Text(
            "Feels like ${cur.feelsLike.roundToInt()}°C",
            color = Color.White.copy(alpha = 0.85f), fontSize = 13.5.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(6.dp))

        // ===== Hourly section (v2.1 rebuild): the temperature curve and the
        // hour strip share ONE horizontal scroll, so every curve point sits
        // exactly above its hour column — the shape always matches the
        // numbers. See HourlySection. =====
        if (weather.hourly.size >= 2) {
            HourlySection(weather = weather)
        }

        Spacer(Modifier.height(if (tight) 14.dp else 22.dp))

        // AI AQI card — prominent, directly under the hero.
        Entrance(1) { AqiCard(state) }

        Spacer(Modifier.height(16.dp))

        // AQI Comparison — animated vertical bar chart of all six cities.
        Entrance(2) { ComparisonCard(state = state, onCity = onCity) }

        Spacer(Modifier.height(16.dp))

        // 7-day forecast — one big frosted card, glyph per row (reference style)
        Entrance(3) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("7-Day Forecast", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    weather.daily.forEachIndexed { i, d ->
                        if (i > 0) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(0.7.dp)
                                    .background(Color.White.copy(alpha = 0.08f)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(d.dateLabel, color = Color.White, fontSize = 14.sp, modifier = Modifier.width(60.dp))
                            WeatherGlyph(d.code, isDay = true)
                            Spacer(Modifier.width(9.dp))
                            Text(weatherLabel(d.code), color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("${d.min.roundToInt()}°", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${d.max.roundToInt()}°", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Details — 2-column grid of big individual glass cards (reference style)
        DetailsGrid(state)

        // Visit the Website — glass pill button at the very bottom of the
        // scroll content; opens the live project site for full details (v2.1).
        Spacer(Modifier.height(16.dp))
        Entrance(11) { WebsiteButton() }

        Spacer(Modifier.height(18.dp))
        Text(
            "Weather: Open-Meteo • Air quality: CAMS via Open-Meteo",
            color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    }
}

/**
 * "Visit the Website" — a full-width glass pill button (globe line icon +
 * label) that opens the project's live site, https://is.gd/AQIForecastBD,
 * in the browser via ACTION_VIEW. Press feedback: the fill brightens and
 * the pill settles a fraction smaller while touched.
 */
@Composable
private fun WebsiteButton() {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val glass = LocalHazeGlass.current
    val pillShape = RoundedCornerShape(50)
    // v2.3: the pill wears the same Haze glass as the cards; a press adds
    // a white state layer over the glass (M3-style) instead of swapping
    // the fill.
    val surfaced = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .graphicsLayer {
            val s = if (pressed) 0.985f else 1f
            scaleX = s
            scaleY = s
        }
        .clip(pillShape)
        .then(
            if (glass != null) {
                Modifier
                    .hazeGlass(
                        input = glass.input,
                        style = rememberGlassStyle(glass, pillShape, 20.dp),
                    )
                    .background(Color.White.copy(alpha = if (pressed) 0.16f else 0.03f))
            } else {
                Modifier.background(Color.White.copy(alpha = if (pressed) 0.30f else 0.16f))
            }
        )
    Box(
        modifier = surfaced
            .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(50))
            .clickable(interactionSource = interaction, indication = null) {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://is.gd/AQIForecastBD"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    // No browser on the device — stay silent, the app keeps working.
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlobeIcon()
            Spacer(Modifier.width(9.dp))
            Text("Visit the Website", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Minimal globe LINE icon (circle + meridian ellipse + equator) — no emoji. */
@Composable
private fun GlobeIcon() {
    Canvas(modifier = Modifier.size(19.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.46f
        drawCircle(IconTint, r, c, style = Stroke(width = 1.6f))
        drawOval(
            IconTint,
            topLeft = Offset(c.x - r * 0.45f, c.y - r),
            size = Size(r * 0.9f, r * 2f),
            style = Stroke(width = 1.3f),
        )
        drawLine(IconTint, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 1.3f)
        drawLine(
            IconTint.copy(alpha = 0.7f),
            Offset(c.x - r * 0.82f, c.y - r * 0.52f), Offset(c.x + r * 0.82f, c.y - r * 0.52f),
            strokeWidth = 1.1f,
        )
        drawLine(
            IconTint.copy(alpha = 0.7f),
            Offset(c.x - r * 0.82f, c.y + r * 0.52f), Offset(c.x + r * 0.82f, c.y + r * 0.52f),
            strokeWidth = 1.1f,
        )
    }
}

/**
 * Layered inner glass panel for the AQI card (v2.3): frosted translucent
 * fill, a 1 dp gradient border (bright at the top edge), a soft shadow and
 * an inner top highlight. [bright] panels (the Tomorrow hero) use a lighter
 * icy fill; the default panels sit slightly DEEPER than the card around
 * them — the layered depth of the reference layout.
 */
@Composable
private fun GlassBox(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    bright: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val top = if (bright) Color(0xFFD6E6FA).copy(alpha = 0.30f) else Color(0xFF33507C).copy(alpha = 0.30f)
    val bottom = if (bright) Color(0xFF8FB0DC).copy(alpha = 0.20f) else Color(0xFF1D2F4D).copy(alpha = 0.34f)
    Box(
        modifier = modifier
            .shadow(
                elevation = 5.dp, shape = shape, clip = false,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.20f),
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.09f),
                    )
                ),
                shape,
            )
            .drawBehind {
                // Inner top highlight — light pooling on the panel's top edge.
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                        startY = 0f, endY = size.height * 0.45f,
                    ),
                )
            },
        content = content,
    )
}

/** Drawn calendar line icon (rounded body, hangers, dot grid) — no emoji. */
@Composable
private fun CalendarGlyph(boxSize: Dp = 18.dp, tint: Color = Color(0xFF9FD8F0)) {
    Canvas(modifier = Modifier.size(boxSize)) {
        val w = size.width
        val h = size.height
        val stroke = 1.5.dp.toPx()
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.06f, h * 0.16f),
            size = Size(w * 0.88f, h * 0.78f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(stroke),
        )
        drawLine(tint, Offset(w * 0.06f, h * 0.38f), Offset(w * 0.94f, h * 0.38f), strokeWidth = stroke)
        drawLine(tint, Offset(w * 0.28f, h * 0.06f), Offset(w * 0.28f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.72f, h * 0.06f), Offset(w * 0.72f, h * 0.26f), strokeWidth = stroke, cap = StrokeCap.Round)
        val dotR = 1.5.dp.toPx()
        for (row in 0..1) for (col in 0..2) {
            drawCircle(
                tint.copy(alpha = 0.85f), dotR,
                Offset(w * (0.28f + 0.22f * col), h * (0.58f + 0.20f * row)),
            )
        }
    }
}

/** Tiny chevron-down for the "US AQI" pill (drawn, no font glyph). */
@Composable
private fun ChevronDownGlyph() {
    Canvas(modifier = Modifier.size(10.dp)) {
        val w = size.width
        val h = size.height
        val c = Color.White.copy(alpha = 0.85f)
        val sw = 1.6.dp.toPx()
        drawLine(c, Offset(w * 0.15f, h * 0.32f), Offset(w * 0.5f, h * 0.68f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(c, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.85f, h * 0.32f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Small right arrow for the "Daily Forecast →" section link (drawn). */
@Composable
private fun ArrowRightGlyph() {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width
        val h = size.height
        val c = Color.White.copy(alpha = 0.55f)
        val sw = 1.5.dp.toPx()
        drawLine(c, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.9f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(c, Offset(w * 0.62f, h * 0.24f), Offset(w * 0.9f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(c, Offset(w * 0.62f, h * 0.76f), Offset(w * 0.9f, h * 0.5f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Mini warning triangle for the hero warning pill (drawn, no emoji). */
@Composable
private fun MiniWarningGlyph(boxSize: Dp, color: Color) {
    Canvas(modifier = Modifier.size(boxSize)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w / 2f, h * 0.12f)
            lineTo(w * 0.92f, h * 0.86f)
            lineTo(w * 0.08f, h * 0.86f)
            close()
        }
        drawPath(p, color, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
        drawLine(color, Offset(w / 2f, h * 0.44f), Offset(w / 2f, h * 0.62f), strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color, 1.3.dp.toPx(), Offset(w / 2f, h * 0.74f))
    }
}

/**
 * The hero panel's circular glass disc holding the sun-behind-cloud
 * illustration (a looping Lottie — see LottieHeroDisc; the reference's
 * hero artwork, animated).
 */
@Composable
private fun HeroDisc(boxSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f)),
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.15f)),
                    start = Offset(0f, 0f), end = Offset(140f, 180f),
                ),
                RoundedCornerShape(50),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // v2.3 (Canvas + Lottie + Haze split): the illustration is a small
        // looping Lottie — breathing sun glow + cloud easing side to side —
        // drawn inside the glass disc. Its built-in fallback is the app's
        // drawn premium-sun family on Canvas if the JSON ever fails.
        com.shadhinkhan.aqiweather.ui.LottieHeroDisc(
            modifier = Modifier.fillMaxSize().padding(4.dp),
        )
    }
}

/** "Nov 30" tile label from an ISO yyyy-MM-dd date (falls back to MM-DD). */
private fun tileDateLabel(iso: String): String = try {
    java.time.LocalDate.parse(iso)
        .format(java.time.format.DateTimeFormatter.ofPattern("MMM dd", java.util.Locale.ENGLISH))
} catch (e: Exception) {
    iso.substring(5)
}

/** Tiny AQI trend sparkline for the footer pill (drawn line, no chart lib). */
@Composable
private fun Sparkline(values: List<Double>, wide: Dp, high: Dp) {
    Canvas(modifier = Modifier.size(width = wide, height = high)) {
        if (values.size < 2) {
            drawLine(
                Color.White.copy(alpha = 0.3f),
                Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f),
                strokeWidth = 1.4.dp.toPx(),
            )
            return@Canvas
        }
        val min = values.min()
        val max = values.max()
        val range = (max - min).coerceAtLeast(1.0)
        val pad = 3.dp.toPx()
        val pts = values.mapIndexed { i, v ->
            Offset(
                pad + (size.width - 2 * pad) * i / (values.size - 1),
                size.height - pad - (size.height - 2 * pad) * ((v - min) / range).toFloat(),
            )
        }
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val p = pts[i - 1]
                val c = pts[i]
                quadraticBezierTo(p.x, p.y, (p.x + c.x) / 2f, (p.y + c.y) / 2f)
            }
            lineTo(pts.last().x, pts.last().y)
        }
        drawPath(
            path,
            brush = Brush.horizontalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF5EEAD4))),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(Color(0xFF5EEAD4), 2.dp.toPx(), pts.last())
    }
}

/**
 * AI AQI Forecast card — v2.3 REFERENCE LAYOUT (the user's mockup),
 * glassmorphism kept strong. Structure, top → bottom:
 *   1. Header: wind icon in a circular glass badge · "AI AQI Forecast" +
 *      "CLEANER AIR. HEALTHIER YOU." tagline · glass "US AQI ⌄" pill.
 *   2. HERO panel (brighter inner glass): "Tomorrow's Forecast" + two-tone
 *      accent underline, the HUGE Tomorrow AQI value, a circular glass disc
 *      with the drawn sun-behind-cloud, a category WARNING PILL (full
 *      category name), and the Bangla advice info line.
 *   3. Yesterday / Today as two side-by-side glass mini-cards.
 *   4. "Next 3 Days" section header with a "Daily Forecast →" link.
 *   5. Three day tiles with a category-colour ARC GLOW at the bottom edge.
 *   6. Footer glass pill: AI chip + the honest method label + a sparkline.
 * Data is IDENTICAL to v2.2.1 (same bundle, same forecaster seam) — only
 * the layout changed. Weighted/flexible zones throughout: nothing clips
 * at 320 dp (see the compact metrics).
 */
@Composable
private fun AqiCard(state: UiState) {
    val aqi = state.aqi
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val compact = maxWidth < 400.dp
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                // ── 1. Header ──────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 38.dp else 42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.07f))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Air, contentDescription = null, tint = Color.White,
                            modifier = Modifier.size(if (compact) 19.dp else 21.dp),
                        )
                    }
                    Spacer(Modifier.width(if (compact) 9.dp else 11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AI AQI Forecast", color = Color.White, fontWeight = FontWeight.SemiBold,
                            fontSize = if (compact) 15.5.sp else 17.sp, maxLines = 1,
                        )
                        if (!compact) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "CLEANER AIR. HEALTHIER YOU.", color = Color.White.copy(alpha = 0.5f),
                                fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.5.sp, maxLines = 1,
                            )
                        }
                    }
                    // "US AQI ⌄" glass pill (display-only, as in the reference).
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                            .padding(horizontal = if (compact) 9.dp else 11.dp, vertical = 6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "US AQI", color = Color.White.copy(alpha = 0.92f),
                                fontSize = if (compact) 10.sp else 11.sp,
                                fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp,
                            )
                            Spacer(Modifier.width(5.dp))
                            ChevronDownGlyph()
                        }
                    }
                }
                if (compact) {
                    // Compact: the letter-spaced tagline gets its own full-width
                    // line so it can never clip against the badge/pill.
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "CLEANER AIR. HEALTHIER YOU.", color = Color.White.copy(alpha = 0.5f),
                        fontSize = 7.5.sp, fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp, maxLines = 1,
                        modifier = Modifier.padding(start = 47.dp),
                    )
                }

                if (aqi == null) {
                    Spacer(Modifier.height(16.dp))
                    Text("AQI data unavailable right now.", color = Color.White)
                } else {
                    val tAqi = MainViewModel.tomorrowAqi(state.tomorrowPm25)
                    val tomorrowDay = if (tAqi != null && state.tomorrowPm25 != null) {
                        AqiDay(date = "", pm25Mean = state.tomorrowPm25!!, aqiMean = tAqi)
                    } else null

                    Spacer(Modifier.height(16.dp))
                    // ── 2. Hero panel ──
                    TomorrowHeroPanel(tomorrowDay, compact)

                    Spacer(Modifier.height(12.dp))
                    // ── 3. Yesterday / Today mini-cards ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DayMiniCard("Yesterday", aqi.yesterday, Modifier.weight(1f))
                        DayMiniCard("Today", aqi.today, Modifier.weight(1f))
                    }

                    // ── 4 + 5. Next 3 days ──
                    if (aqi.camsNext3.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CalendarGlyph(19.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Next 3 Days", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("Daily Forecast", color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp)
                            Spacer(Modifier.width(5.dp))
                            ArrowRightGlyph()
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            aqi.camsNext3.forEach { d ->
                                NextDayTile(d, compact, Modifier.weight(1f))
                            }
                        }
                    }

                    // ── 6. Footer pill ──
                    Spacer(Modifier.height(14.dp))
                    val spark = buildList {
                        aqi.yesterday?.let { add(it.aqiMean) }
                        aqi.today?.let { add(it.aqiMean) }
                        tAqi?.let { add(it) }
                        aqi.camsNext3.forEach { add(it.aqiMean) }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 22.dp else 24.dp)
                                    .border(
                                        1.4.dp, Color(0xFF8FD8F2).copy(alpha = 0.8f),
                                        RoundedCornerShape(6.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "AI", color = Color(0xFFBFE9FA),
                                    fontSize = if (compact) 8.sp else 9.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                if (state.forecasterName.startsWith("Trend")) "AI forecast · trend method"
                                else "AI forecast · ${state.forecasterName}",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = if (compact) 9.5.sp else 11.sp,
                                maxLines = 1, modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Sparkline(spark, if (compact) 38.dp else 62.dp, if (compact) 15.dp else 20.dp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The Tomorrow HERO panel (v2.3): brighter inner glass. Title + two-tone
 * accent underline at the top-left, the glass sun/cloud disc at the
 * top-right (the text column is padded clear of it), the HUGE value, the
 * category warning pill, a hairline, and the Bangla advice info line —
 * the advice follows TOMORROW's category (it lives in Tomorrow's panel,
 * as in the reference), falling back to today's when no forecast exists.
 */
@Composable
private fun TomorrowHeroPanel(day: AqiDay?, compact: Boolean) {
    val cat = day?.let { aqiCategory(it.aqiMean) }
    GlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        bright = true,
    ) {
        Column(modifier = Modifier.padding(if (compact) 14.dp else 16.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(end = if (compact) 76.dp else 98.dp)) {
                    Text(
                        "Tomorrow's Forecast", color = Color.White,
                        fontSize = if (compact) 14.5.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1,
                    )
                    Spacer(Modifier.height(6.dp))
                    // Two-tone accent underline: cyan segment + faint segment.
                    Row {
                        Box(
                            modifier = Modifier.width(34.dp).height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF6FE3F7)),
                        )
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier.width(26.dp).height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.28f)),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    // HUGE value + baseline-aligned "AQI".
                    Row {
                        Text(
                            if (day != null) "${day.aqiMean.roundToInt()}" else "—",
                            color = Color.White,
                            fontSize = if (compact) 50.sp else 56.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "AQI", color = Color.White.copy(alpha = 0.65f),
                            fontSize = if (compact) 15.sp else 17.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
                HeroDisc(
                    boxSize = if (compact) 66.dp else 88.dp,
                    // align the disc to the top-right of the panel's head zone
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }

            if (cat != null) {
                Spacer(Modifier.height(12.dp))
                // Warning pill — tinted by the category (amber for USG, as in
                // the reference), full category name, wraps instead of clips.
                val base = calmTint(cat.color)
                val pillText = lerp(base, Color.White, 0.35f)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(base.copy(alpha = 0.18f))
                        .border(1.dp, base.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiniWarningGlyph(15.dp, pillText)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            cat.label, color = pillText,
                            fontSize = if (compact) 12.sp else 12.5.sp,
                            fontWeight = FontWeight.Medium, maxLines = 2,
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                Hairline()
                Spacer(Modifier.height(9.dp))
                // Info line: ⓘ + the app's Bangla advice for this category.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Info, contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(cat.adviceBn, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** Small category pill for the mini-cards: coloured dot + short label. */
@Composable
private fun CategoryPill(day: AqiDay) {
    val cat = aqiCategory(day.aqiMean)
    val base = calmTint(cat.color)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(base.copy(alpha = 0.16f))
            .border(1.dp, base.copy(alpha = 0.40f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(base),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                shortCategoryLabel(day.aqiMean),
                color = lerp(base, Color.White, 0.30f),
                fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
        }
    }
}

/**
 * Yesterday / Today mini-card (v2.3): deeper inner glass, calendar glyph +
 * label on top, big value below, category pill beside the value when the
 * card's own width allows (≥ 150 dp) and underneath it when it doesn't —
 * measured per card, so the pill never squeezes the value at 320 dp.
 */
@Composable
private fun DayMiniCard(label: String, day: AqiDay?, modifier: Modifier = Modifier) {
    GlassBox(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val pillBeside = maxWidth >= 150.dp
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CalendarGlyph(16.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 1)
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    Text(
                        if (day != null) "${day.aqiMean.roundToInt()}" else "—",
                        color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "AQI", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp,
                        fontWeight = FontWeight.Medium, modifier = Modifier.alignByBaseline(),
                    )
                    if (pillBeside && day != null) {
                        Spacer(Modifier.weight(1f))
                        Box(modifier = Modifier.alignByBaseline()) { CategoryPill(day) }
                    }
                }
                if (!pillBeside && day != null) {
                    Spacer(Modifier.height(7.dp))
                    CategoryPill(day)
                }
            }
        }
    }
}

/**
 * One NEXT-3-DAYS tile (v2.3): "Nov 30" date, big value, "AQI" — and at
 * the bottom edge a soft ARC GLOW in the day's category colour (a radial
 * glow rising from below the edge + a thin bright arc line), clipped to
 * the tile's rounded shape like the reference.
 */
@Composable
private fun NextDayTile(day: AqiDay, compact: Boolean, modifier: Modifier = Modifier) {
    val cat = aqiCategory(day.aqiMean)
    val glow = calmTint(cat.color)
    GlassBox(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(11.dp))
            Text(tileDateLabel(day.date), color = Color.White.copy(alpha = 0.80f), fontSize = 11.5.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                "${day.aqiMean.roundToInt()}", color = Color.White,
                fontSize = if (compact) 21.sp else 24.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(1.dp))
            Text("AQI", color = Color.White.copy(alpha = 0.55f), fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(12.dp))
        }
        // Bottom arc glow — drawn last, clipped by the tile's own shape.
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(26.dp),
        ) {
            val cx = size.width / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = 0.55f), glow.copy(alpha = 0f)),
                    center = Offset(cx, size.height * 1.30f),
                    radius = size.width * 0.55f,
                ),
                radius = size.width * 0.55f,
                center = Offset(cx, size.height * 1.30f),
            )
            drawArc(
                color = glow.copy(alpha = 0.80f),
                startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(size.width * 0.14f, size.height * 0.30f),
                size = Size(size.width * 0.72f, size.height * 1.45f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun Hairline() {
    Box(
        modifier = Modifier.fillMaxWidth().height(0.7.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    )
}

/** Short category word for the mini-card / tile pills. */
private fun shortCategoryLabel(aqi: Double): String = when (aqiCategory(aqi)) {
    com.shadhinkhan.aqiweather.aqi.AqiCategory.GOOD -> "Good"
    com.shadhinkhan.aqiweather.aqi.AqiCategory.MODERATE -> "Moderate"
    com.shadhinkhan.aqiweather.aqi.AqiCategory.USG -> "Sensitive"
    com.shadhinkhan.aqiweather.aqi.AqiCategory.UNHEALTHY -> "Unhealthy"
    com.shadhinkhan.aqiweather.aqi.AqiCategory.VERY_UNHEALTHY -> "Very Unhealthy"
    com.shadhinkhan.aqiweather.aqi.AqiCategory.HAZARDOUS -> "Hazardous"
}

/**
 * Category tint, calmed for the glass (v2.1): saturation scaled to 85% so the
 * AQI colours sit quietly on the frosted cards instead of shouting. Applied
 * at the UI layer only — the forecaster's own colours are untouched.
 */
private fun calmTint(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.85f).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}


// ============================================================================
//  AQI COMPARISON — animated vertical bar chart of all six cities (v2.1).
//  Data: today's US AQI per city from the SAME Open-Meteo Air Quality
//  fetchAqi daily-mean basis as the main card's "Today" value; the selected
//  city's value is pinned to the main bundle, so it always matches the main
//  card exactly. A failed city shows "—" and an empty column — it never
//  blocks the card. Tapping a column switches the app to that city.
// ============================================================================

@Composable
private fun ComparisonCard(state: UiState, onCity: (com.shadhinkhan.aqiweather.data.City) -> Unit) {
    val comp = state.comparison
    val maxAqi = STUDY_CITIES.mapNotNull { comp[it.name] }.maxOrNull() ?: 100.0
    val scaleMax = maxOf(100.0, maxAqi * 1.15)
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BarsGlyph()
                Spacer(Modifier.width(8.dp))
                Text("AQI Comparison", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    "TODAY · US AQI", color = Color.White.copy(alpha = 0.5f),
                    fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(172.dp)) {
                // Dashed gridlines + baseline behind the columns.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val valueArea = 30.dp.toPx()
                    val nameArea = 30.dp.toPx()
                    val plotBottom = size.height - nameArea
                    val plotH = plotBottom - valueArea
                    for (f in listOf(1f / 3f, 2f / 3f)) {
                        val y = valueArea + plotH * f
                        drawLine(
                            Color.White.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y),
                            strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                        )
                    }
                    drawLine(
                        Color.White.copy(alpha = 0.28f), Offset(0f, plotBottom), Offset(size.width, plotBottom),
                        strokeWidth = 1.2f,
                    )
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    STUDY_CITIES.forEachIndexed { i, city ->
                        ComparisonColumn(
                            modifier = Modifier.weight(1f),
                            cityName = city.name,
                            value = comp[city.name],
                            scaleMax = scaleMax,
                            selected = state.city.name == city.name,
                            index = i,
                            onClick = { onCity(city) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonColumn(
    modifier: Modifier = Modifier,
    cityName: String,
    value: Double?,
    scaleMax: Double,
    selected: Boolean,
    index: Int,
    onClick: () -> Unit,
) {
    val target = (value ?: 0.0).toFloat()
    val shown = remember { Animatable(0f) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(target) {
        shown.animateTo(
            target,
            tween(durationMillis = 750, delayMillis = if (appeared) 0 else index * 70, easing = FastOutSlowInEasing),
        )
        appeared = true
    }
    val catColor = value?.let { calmTint(aqiCategory(it).color) }
    val barBase = catColor ?: Color.White.copy(alpha = 0.30f)
    val barShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    Column(
        modifier = modifier.fillMaxHeight().clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Value zone: selected marker dot + the value counting up with the bar.
        Box(modifier = Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (selected) {
                    Box(
                        modifier = Modifier.size(5.dp).clip(RoundedCornerShape(50))
                            .background(barBase),
                    )
                    Spacer(Modifier.height(3.dp))
                }
                Text(
                    if (value == null) "—" else "${shown.value.roundToInt()}",
                    color = when {
                        value == null -> Color.White.copy(alpha = 0.5f)
                        selected -> Color.White
                        else -> barBase
                    },
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                )
            }
        }
        // Bar zone: vertical gradient column (brighter at the top), rounded
        // top corners; the selected column glows softly in its category tint.
        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val frac = (shown.value / scaleMax.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .width(if (selected) 28.dp else 24.dp)
                    .height((maxHeight * frac).coerceAtLeast(3.dp))
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 12.dp, shape = barShape, clip = false,
                                ambientColor = barBase, spotColor = barBase,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(barShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                lerp(barBase, Color.White, 0.30f),
                                barBase,
                                lerp(barBase, Color.Black, 0.15f),
                            )
                        )
                    ),
            )
        }
        // Name zone: full city names, two lines before they'd ever clip.
        Box(modifier = Modifier.height(30.dp).padding(top = 6.dp)) {
            Text(
                cityName,
                color = Color.White.copy(alpha = if (selected) 1f else 0.65f),
                fontSize = 10.5.sp, lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center, maxLines = 2,
            )
        }
    }
}

/** Small bars-chart glyph for the comparison card header (drawn, no emoji). */
@Composable
private fun BarsGlyph() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val tint = Color.White.copy(alpha = 0.85f)
        val bw = size.width * 0.18f
        val gap = size.width * 0.13f
        val base = size.height * 0.92f
        listOf(0.45f, 0.78f, 0.58f).forEachIndexed { i, hf ->
            val x = size.width * 0.08f + i * (bw + gap)
            drawRoundRect(
                tint,
                topLeft = Offset(x, base - size.height * hf),
                size = Size(bw, size.height * hf),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
        drawLine(tint, Offset(0f, base), Offset(size.width, base), strokeWidth = 1.4f)
    }
}

// ============================================================================
//  HERO EXTRAS — glass pill chip, gradient temperature curve, hourly glyphs.
// ============================================================================

/** Small frosted pill button used in the header row (refresh / about). */
@Composable
private fun GlassIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * One calm city chip (v2.1 top-section system): uniform 36 dp glass pill,
 * no icon, text never wraps. Selected = white-14% fill + full-white
 * semibold + light border; unselected = transparent + 65% text + hairline.
 */
@Composable
private fun CityChip(name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                1.dp,
                Color.White.copy(alpha = if (selected) 0.45f else 0.22f),
                RoundedCornerShape(50),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name,
            color = Color.White.copy(alpha = if (selected) 1f else 0.65f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** Tiny breathing dot for the inline "Updating" indicator in the header. */
@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "updatingDot")
    val a by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "updatingDotAlpha",
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = a)),
    )
}

/**
 * Soft right-edge fade for horizontally scrolling rows (chips, hourly):
 * content dissolves into the sky instead of being cut mid-element.
 *
 * v2.2 BUG FIX — the v2.1 version drew the DstIn gradient in a plain
 * drawWithContent, i.e. directly on the shared canvas: DstIn erased
 * EVERYTHING already drawn beneath the row — including the living sky —
 * so the app's black Surface showed through as a solid BLACK BAR at the
 * right edge of the chips row and the hourly strip. The offscreen
 * compositing layer confines DstIn to the row's own content: the row
 * fades to true transparency and the sky shows through, as intended.
 */
private fun Modifier.rightEdgeFade(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(0.86f to Color.Black, 1f to Color.Transparent),
                startX = 0f, endX = size.width,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/** Drawn warning triangle for the error screen (no emoji). */
@Composable
private fun WarningGlyph() {
    Canvas(modifier = Modifier.size(46.dp)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w / 2f, h * 0.10f)
            lineTo(w * 0.92f, h * 0.86f)
            lineTo(w * 0.08f, h * 0.86f)
            close()
        }
        drawPath(p, Color(0xFFFFD54F), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
        drawLine(Color(0xFFFFD54F), Offset(w / 2f, h * 0.42f), Offset(w / 2f, h * 0.63f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFFFD54F), 2.1f, Offset(w / 2f, h * 0.75f))
    }
}

/**
 * The AQI summary chip under the header sub-line (v2.1 redesign): a QUIET
 * glass chip — hairline border, plain glass fill, and the category colour
 * used ONLY for a small dot and the number itself. ("AQI " in white
 * semibold, the number in the calmed category tint, " · Moderate" in
 * regular 75% white.) Falls back to a UV chip in the same quiet style when
 * AQI data is unavailable. The v2.0 loud category-outline pill is gone.
 */
@Composable
private fun HeroChip(state: UiState) {
    val todayAqi = state.aqi?.today
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (todayAqi != null) {
                val catColor = calmTint(aqiCategory(todayAqi.aqiMean).color)
                Box(
                    modifier = Modifier.size(8.dp).clip(RoundedCornerShape(50))
                        .background(catColor),
                )
                Spacer(Modifier.width(8.dp))
                Text("AQI ", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${todayAqi.aqiMean.roundToInt()}", color = catColor,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    " · ${shortCategoryLabel(todayAqi.aqiMean)}",
                    color = Color.White.copy(alpha = 0.75f), fontSize = 12.5.sp,
                )
            } else {
                val uv = state.weather?.current?.uvIndex ?: 0.0
                val word = when {
                    uv < 3 -> "Weakest"
                    uv < 6 -> "Moderate"
                    uv < 8 -> "High"
                    uv < 11 -> "Very High"
                    else -> "Extreme"
                }
                Box(
                    modifier = Modifier.size(8.dp).clip(RoundedCornerShape(50))
                        .background(calmTint(Color(0xFFFFD54F))),
                )
                Spacer(Modifier.width(8.dp))
                Text("UV ", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${uv.roundToInt()}", color = calmTint(Color(0xFFFFD54F)),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(" · $word", color = Color.White.copy(alpha = 0.75f), fontSize = 12.5.sp)
            }
        }
    }
}

/**
 * Hourly section (v2.1 rebuild). BEFORE: the curve plotted all 24 hours
 * compressed across the card width while the strip below scrolled at
 * 62 dp/hour — so tomorrow afternoon's peak appeared as a huge hump above
 * the falling night temperatures (the user's "onek weird" screenshot), the
 * Now value sat in a giant detached white circle badge, the moon glyph was
 * two overlapping discs, and the last hour column was cut mid-digit.
 * NOW: curve and strip live in ONE horizontal scroll — every curve point
 * sits exactly above its hour column (56 dp pitch), so the shape honestly
 * matches the numbers at every scroll position. The badge is gone: a small
 * breathing glow dot ON the curve at Now + a compact glass pill label just
 * above it. A soft right-edge fade replaces the hard clip, with an end
 * spacer so the last column scrolls fully into view. Animations: ~900 ms
 * draw-in on appear/data change, the curve MORPHS from the previous shape
 * on city switch (points interpolated, sizes guarded), hour columns
 * stagger in ~40 ms apart.
 */
@Composable
private fun HourlySection(weather: com.shadhinkhan.aqiweather.data.WeatherBundle) {
    val colW = 56.dp
    val totalW = colW * weather.hourly.size
    Box(modifier = Modifier.fillMaxWidth().rightEdgeFade()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Column {
                TempCurve(temps = weather.hourly.map { it.temp }, totalWidth = totalW)
                Spacer(Modifier.height(6.dp))
                Row {
                    weather.hourly.forEachIndexed { i, h ->
                        HourEntrance(index = i, dataKey = weather.hourly) {
                            HourColumn(h = h, isNow = i == 0, width = colW)
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
        }
    }
}

/** Staggered fade/slide entrance for one hour column (~40 ms steps). */
@Composable
private fun HourEntrance(index: Int, dataKey: Any, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(dataKey) {
        a.snapTo(0f)
        delay(index * 40L)
        a.animateTo(1f, tween(durationMillis = 350, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = a.value
            translationY = (1f - a.value) * 16f
        },
    ) { content() }
}

/** One hour column: time · drawn glyph · temp · precip %, shared baselines. */
@Composable
private fun HourColumn(h: com.shadhinkhan.aqiweather.data.HourPoint, isNow: Boolean, width: Dp) {
    val hr = h.timeLabel.substring(0, 2).toIntOrNull() ?: 12
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(width)) {
        Text(
            if (isNow) "Now" else h.timeLabel,
            color = if (isNow) Color.White else Color.White.copy(alpha = 0.75f),
            fontSize = 12.sp,
            fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(7.dp))
        WeatherGlyph(h.weatherCode, isDay = hr in 6..18)
        Spacer(Modifier.height(7.dp))
        Text("${h.temp.roundToInt()}°", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Box(modifier = Modifier.height(15.dp), contentAlignment = Alignment.Center) {
            if (h.precipProb > 0) {
                Text("${h.precipProb}%", color = Color(0xFFB3E5FC), fontSize = 10.5.sp)
            }
        }
    }
}

/**
 * The temperature curve, drawn from the SAME hourly list as the strip, with
 * points centred on the strip's columns. Smoothing is a Catmull-Rom →
 * cubic conversion with control-point Y CLAMPED to each segment's range,
 * so the line can never overshoot into a hump the numbers don't have.
 * A very subtle gradient fill sits under the curve; the dashed mean line
 * is faint (alpha 0.18).
 */
@Composable
private fun TempCurve(temps: List<Double>, totalWidth: Dp) {
    val prevTemps = remember { mutableStateOf<List<Double>?>(null) }
    val anim = remember { Animatable(0f) }
    LaunchedEffect(temps) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        prevTemps.value = temps
    }
    val pulse = rememberInfiniteTransition(label = "markerPulse")
    val pulseV by pulse.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "markerPulseValue",
    )

    // Morph: while anim runs, displayed temps interpolate old → new.
    val from = prevTemps.value
    val shown: List<Double> =
        if (from != null && from.size == temps.size && anim.value < 1f) {
            val f = anim.value
            temps.indices.map { i -> from[i] + (temps[i] - from[i]) * f }
        } else {
            temps
        }

    val minT = temps.min()
    val maxT = temps.max()
    val meanT = temps.average()
    val pad = maxOf(1.0, (maxT - minT) * 0.3)
    val lo = minT - pad
    val span = (maxT + pad) - lo
    fun yFrac(v: Double): Float = 0.92f - 0.60f * ((v - lo) / span).toFloat()

    Box(modifier = Modifier.width(totalWidth).height(96.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colW = size.width / temps.size
            val pts = shown.indices.map { i ->
                Offset((i + 0.5f) * colW, yFrac(shown[i]) * size.height)
            }
            fun traceCurve(path: Path) {
                path.moveTo(pts[0].x, pts[0].y)
                for (i in 0 until pts.size - 1) {
                    val p0 = pts[maxOf(0, i - 1)]
                    val p1 = pts[i]
                    val p2 = pts[i + 1]
                    val p3 = pts[minOf(pts.size - 1, i + 2)]
                    val loY = minOf(p1.y, p2.y)
                    val hiY = maxOf(p1.y, p2.y)
                    val c1 = Offset(
                        p1.x + (p2.x - p0.x) / 6f,
                        (p1.y + (p2.y - p0.y) / 6f).coerceIn(loY, hiY),
                    )
                    val c2 = Offset(
                        p2.x - (p3.x - p1.x) / 6f,
                        (p2.y - (p3.y - p1.y) / 6f).coerceIn(loY, hiY),
                    )
                    path.cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
                }
            }
            // Faint dashed mean line
            val meanY = yFrac(meanT) * size.height
            drawLine(
                Color.White.copy(alpha = 0.18f), Offset(0f, meanY), Offset(size.width, meanY),
                strokeWidth = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            clipRect(right = size.width * anim.value) {
                // Subtle gradient fill under the curve, fading in with it
                val fill = Path()
                traceCurve(fill)
                fill.lineTo(pts.last().x, size.height)
                fill.lineTo(pts.first().x, size.height)
                fill.close()
                drawPath(
                    fill,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF69F0AE).copy(alpha = 0.16f), Color(0xFF69F0AE).copy(alpha = 0f)),
                        startY = 0f, endY = size.height,
                    ),
                )
                val line = Path()
                traceCurve(line)
                drawPath(
                    line,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFD54F), Color(0xFF69F0AE), Color(0xFF1DE9B6), Color(0xFF40C4FF)),
                    ),
                    style = Stroke(width = 3.4f, cap = StrokeCap.Round),
                )
            }
            // Now marker: a small breathing glow dot ON the curve (the giant
            // white badge is gone).
            if (anim.value > 0.05f) {
                val mp = pts[0]
                val glowR = 13f + 6f * pulseV
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.32f * (1f - pulseV * 0.4f)),
                            Color.White.copy(alpha = 0f),
                        ),
                        center = mp, radius = glowR,
                    ),
                    radius = glowR, center = mp,
                )
                drawCircle(Color.White, 4.5f, mp)
            }
        }
        // Compact glass pill label floating just above the Now point,
        // fading in as the draw-in completes — never covering the line.
        if (anim.value > 0.85f) {
            val pillY = (96f * yFrac(temps[0]) - 31f).dp.coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .offset(x = 5.dp, y = pillY)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0E2233).copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    "${temps[0].roundToInt()}°", color = Color.White,
                    fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Custom minimal LINE glyph for a weather code — no emoji, no stock icons. */
@Composable
private fun WeatherGlyph(code: Int, isDay: Boolean) {
    val cond = skyCondition(code, isDay)
    Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val lineTint = Color.White.copy(alpha = 0.92f)

        // v2.2: glyphs use the CONTAINED mini family — a crescent-path
        // moon (v2.1's full shaded disc read as a plain yellow ball in the
        // hourly strip) and a mini sun whose halo fits the 23 dp canvas.
        fun sun(cx: Float, cy: Float, r: Float) {
            drawMiniSun(Offset(cx, cy), radius = r * 0.62f, alpha = 1f)
        }
        fun moon(cx: Float, cy: Float, r: Float) {
            drawMiniMoon(Offset(cx, cy), radius = r * 1.05f, alpha = 1f)
        }
        fun cloud(topF: Float, scale: Float, tint: Color) {
            val cx = w / 2f
            val cy = h * topF + h * 0.30f * scale
            val r = h * 0.30f * scale
            val p = Path().apply {
                moveTo(cx - r * 1.15f, cy + r * 0.55f)
                cubicTo(cx - r * 1.25f, cy - r * 0.25f, cx - r * 0.55f, cy - r * 0.45f, cx - r * 0.28f, cy - r * 0.72f)
                cubicTo(cx - r * 0.05f, cy - r * 1.25f, cx + r * 0.75f, cy - r * 1.05f, cx + r * 0.88f, cy - r * 0.38f)
                cubicTo(cx + r * 1.30f, cy - r * 0.15f, cx + r * 1.25f, cy + r * 0.55f, cx + r * 1.05f, cy + r * 0.55f)
                close()
            }
            drawPath(p, tint, style = Stroke(width = 1.7f))
        }
        fun drops(n: Int, snowMode: Boolean) {
            for (i in 0 until n) {
                val x = w * (0.32f + i * 0.18f)
                if (snowMode) {
                    drawCircle(Color.White.copy(alpha = 0.9f), 1.6f, Offset(x, h * 0.90f))
                } else {
                    drawLine(Color(0xFF81D4FA), Offset(x, h * 0.78f), Offset(x - 2.5f, h * 0.96f), strokeWidth = 1.7f, cap = StrokeCap.Round)
                }
            }
        }

        when (cond) {
            SkyCondition.CLEAR_DAY -> sun(w / 2f, h / 2f, h * 0.19f)
            SkyCondition.CLEAR_NIGHT -> moon(w * 0.50f, h * 0.46f, h * 0.34f)
            SkyCondition.PARTLY_DAY -> {
                sun(w * 0.33f, h * 0.30f, h * 0.115f)
                cloud(0.34f, 0.82f, lineTint)
            }
            SkyCondition.PARTLY_NIGHT -> {
                moon(w * 0.34f, h * 0.28f, h * 0.17f)
                cloud(0.34f, 0.82f, lineTint)
            }
            SkyCondition.OVERCAST -> {
                cloud(0.16f, 0.9f, lineTint.copy(alpha = 0.55f))
                cloud(0.34f, 0.95f, lineTint)
            }
            SkyCondition.FOG -> {
                cloud(0.10f, 0.8f, lineTint)
                drawLine(lineTint.copy(alpha = 0.8f), Offset(w * 0.22f, h * 0.80f), Offset(w * 0.78f, h * 0.80f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(lineTint.copy(alpha = 0.6f), Offset(w * 0.30f, h * 0.93f), Offset(w * 0.70f, h * 0.93f), strokeWidth = 1.6f, cap = StrokeCap.Round)
            }
            SkyCondition.DRIZZLE -> { cloud(0.08f, 0.88f, lineTint); drops(2, snowMode = false) }
            SkyCondition.RAIN -> { cloud(0.08f, 0.88f, lineTint); drops(3, snowMode = false) }
            SkyCondition.SNOW -> { cloud(0.08f, 0.88f, lineTint); drops(3, snowMode = true) }
            SkyCondition.THUNDER -> {
                cloud(0.08f, 0.85f, lineTint)
                val bx = w * 0.52f
                val bolt = Path().apply {
                    moveTo(bx + 3f, h * 0.70f)
                    lineTo(bx - 3.5f, h * 0.90f)
                    lineTo(bx + 0.5f, h * 0.90f)
                    lineTo(bx - 2.5f, h * 1.0f)
                    lineTo(bx + 4.5f, h * 0.86f)
                    lineTo(bx + 1f, h * 0.86f)
                    close()
                }
                drawPath(bolt, Color(0xFFFFEB3B))
            }
        }
    }
}

// ============================================================================
//  DETAILS — 2-column grid of BIG individual glass cards (reference style).
//  One metric per card: small label top-left, tiny custom LINE icon top-right
//  (drawn with Canvas — no emoji anywhere), one visual device, a big numeral
//  and a one-word status where natural. Cards are tall / square-ish and share
//  the GlassCard radius + padding family, with staggered entrances.
// ============================================================================

@Composable
private fun DetailCard(
    modifier: Modifier = Modifier,
    label: String,
    icon: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // v2.3: the height comes from the CONTENT. The v2.1/v2.2 fixed box
    // (178 dp × fontScale) still sliced content at the user's settings —
    // his screenshot shows the Wind card's direction line cut at the
    // card's bottom edge and the flip cards' "Tap for advice" hints
    // half-clipped. Paired cards in a grid row equalise through the
    // row's IntrinsicSize.Max (see DetailsGrid); the weight spacers
    // inside the cards then align their bottom elements (bars, hints)
    // to the taller card instead of being crushed by a fixed box.
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label.uppercase(), color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp,
                )
                icon()
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun DetailsGrid(state: UiState) {
    val weather = state.weather!!
    val cur = weather.current
    val todayPm25 = state.aqi?.today?.pm25Mean

    // Responsiveness (v2.1): under 340 dp grid width the cards go SINGLE
    // column at full width (a 96 dp compass dial + labels would crowd a
    // ~140 dp half-column); otherwise the standard 2-column grid.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 340.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Entrance(4) { FeelsLikeCard(cur.feelsLike, Modifier.fillMaxWidth()) }
                Entrance(5) { WindCard(cur.windSpeed, cur.windDir, Modifier.fillMaxWidth()) }
                Entrance(6) { HumidityCard(cur.humidity, Modifier.fillMaxWidth()) }
                Entrance(7) { UvCard(cur.uvIndex, Modifier.fillMaxWidth()) }
                Entrance(8) { PressureCard(cur.pressure, Modifier.fillMaxWidth()) }
                Entrance(9) { Pm25Card(todayPm25, Modifier.fillMaxWidth()) }
                Entrance(10) { SunArcCard(weather.sunrise, weather.sunset, cur.localHour, Modifier.fillMaxWidth()) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // v2.3: each row takes the height of its taller card
                // (IntrinsicSize.Max) and both cards fill it — content
                // decides the height, pairs stay level, nothing clips.
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                    Entrance(4, Modifier.weight(1f).fillMaxHeight()) { FeelsLikeCard(cur.feelsLike, Modifier.fillMaxSize()) }
                    Entrance(5, Modifier.weight(1f).fillMaxHeight()) { WindCard(cur.windSpeed, cur.windDir, Modifier.fillMaxSize()) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                    Entrance(6, Modifier.weight(1f).fillMaxHeight()) { HumidityCard(cur.humidity, Modifier.fillMaxSize()) }
                    Entrance(7, Modifier.weight(1f).fillMaxHeight()) { UvCard(cur.uvIndex, Modifier.fillMaxSize()) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                    Entrance(8, Modifier.weight(1f).fillMaxHeight()) { PressureCard(cur.pressure, Modifier.fillMaxSize()) }
                    Entrance(9, Modifier.weight(1f).fillMaxHeight()) { Pm25Card(todayPm25, Modifier.fillMaxSize()) }
                }
                Entrance(10) { SunArcCard(weather.sunrise, weather.sunset, cur.localHour, Modifier.fillMaxWidth()) }
            }
        }
    }
}

// ---- Feels Like: big value + word + rainbow gradient slider ----------------

@Composable
private fun FeelsLikeCard(feels: Double, modifier: Modifier = Modifier) {
    val word = when {
        feels < 8 -> "Cold"
        feels < 17 -> "Cool"
        feels < 26 -> "Comfortable"
        feels < 32 -> "Warm"
        feels < 38 -> "Hot"
        else -> "Very Hot"
    }
    DetailCard(modifier = modifier, label = "Feels Like", icon = { ThermoIcon() }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${feels.roundToInt()}", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
            Text("°C", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(word, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        GradientBar(
            fraction = ((feels - 0.0) / 45.0).toFloat().coerceIn(0f, 1f),
            colors = listOf(Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFFFEE58), Color(0xFFFFA726), Color(0xFFEF5350)),
        )
    }
}

// ---- Wind: compass dial with needle, speed in the centre -------------------

@Composable
private fun WindCard(speed: Double, dirDeg: Double, modifier: Modifier = Modifier) {
    val points = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val point = points[(((dirDeg + 22.5) % 360) / 45).toInt() % 8]
    DetailCard(modifier = modifier, label = "Wind", icon = { WindIcon() }) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CompassDial(dirDeg = dirDeg, speed = speed)
        }
        Spacer(Modifier.weight(1f))
        Text(
            "$point · ${speed.roundToInt()} km/h", color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CompassDial(dirDeg: Double, speed: Double) {
    Box(modifier = Modifier.size(96.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 6f
            // v2.3: the dial sits in a cleaner GLASS DISC — a soft radial
            // fill (brighter at the top, like light on glass) inside a
            // crisper double ring, so the compass reads as an instrument
            // set into the card rather than lines floating on it.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.04f)),
                    center = Offset(c.x, c.y - r * 0.35f), radius = r * 1.25f,
                ),
                radius = r, center = c,
            )
            drawCircle(Color.White.copy(alpha = 0.55f), r, c, style = Stroke(width = 1.6f))
            drawCircle(Color.White.copy(alpha = 0.16f), r - 4.5f, c, style = Stroke(width = 1f))
            // Tick marks — bolder and longer at the cardinals.
            for (i in 0 until 12) {
                val a = (i * 30f) * PI.toFloat() / 180f
                val cardinal = i % 3 == 0
                val len = if (cardinal) 11f else 6f
                drawLine(
                    Color.White.copy(alpha = if (cardinal) 0.85f else 0.5f),
                    Offset(c.x + cos(a) * (r - len), c.y + sin(a) * (r - len)),
                    Offset(c.x + cos(a) * (r - 2f), c.y + sin(a) * (r - 2f)),
                    strokeWidth = if (cardinal) 2f else 1.3f,
                    cap = StrokeCap.Round,
                )
            }
            // Needle points where the wind blows TO (from-direction + 180°),
            // with a short counter-tail and a solid hub.
            val a = ((dirDeg + 180.0 - 90.0) * PI / 180.0).toFloat()
            val tip = Offset(c.x + cos(a) * (r - 16f), c.y + sin(a) * (r - 16f))
            val tail = Offset(c.x - cos(a) * (r * 0.34f), c.y - sin(a) * (r * 0.34f))
            drawLine(Color(0xFF80D8FF).copy(alpha = 0.45f), c, tail, strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF80D8FF), c, tip, strokeWidth = 2.8f, cap = StrokeCap.Round)
            val ha = 0.42f
            drawLine(Color(0xFF80D8FF), tip, Offset(tip.x - cos(a - ha) * 9f, tip.y - sin(a - ha) * 9f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF80D8FF), tip, Offset(tip.x - cos(a + ha) * 9f, tip.y - sin(a + ha) * 9f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = 0.16f), r * 0.52f, c)
            drawCircle(Color.White.copy(alpha = 0.4f), r * 0.52f, c, style = Stroke(width = 1f))
            drawCircle(Color.White, 2.4f, c)
        }
        // Cardinal letters
        Text("N", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter))
        Text("S", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter))
        Text("W", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterStart))
        Text("E", color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterEnd))
        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${speed.roundToInt()}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("km/h", color = Color.White.copy(alpha = 0.6f), fontSize = 8.sp)
        }
    }
}

// ---- Humidity: big % + status word; FLIPS to Bangla advice (v2.1) ----------

@Composable
private fun HumidityCard(humidity: Int, modifier: Modifier = Modifier) {
    val word = when {
        humidity >= 80 -> "Damp"
        humidity >= 65 -> "Humid"
        humidity >= 40 -> "Comfortable"
        humidity >= 30 -> "Dry"
        else -> "Very Dry"
    }
    FlipCard(
        modifier = modifier,
        front = {
            DetailCard(modifier = Modifier.fillMaxSize(), label = "Humidity", icon = { DropletIcon() }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$humidity", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
                    Text("%", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
                Text(word, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                // v2.3 (user's per-card guidance): a THIN fill progress
                // indicator under the big percentage — track + gradient fill.
                ThinProgressBar(
                    fraction = humidity / 100f,
                    colors = listOf(Color(0xFF4FC3F7), Color(0xFF0288D1)),
                )
                FlipHint()
            }
        },
        back = {
            DetailCard(modifier = Modifier.fillMaxSize(), label = "Humidity", icon = { FlipGlyph() }) {
                Text("$humidity%", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(8.dp))
                Text(
                    humidityAdviceBn(humidity), color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp, lineHeight = 19.sp,
                )
                Spacer(Modifier.weight(1f))
                Text("Tap to flip back", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp)
            }
        },
    )
}

/** Bangla humidity advice by range — same voice as the AQI health line. */
private fun humidityAdviceBn(h: Int): String = when {
    h < 30 -> "বাতাস খুব শুষ্ক — ত্বক ও ঠোঁট শুকিয়ে যেতে পারে। বেশি করে পানি পান করুন, গাছপালায় পানি দিন।"
    h <= 60 -> "আর্দ্রতা আরামদায়ক পর্যায়ে আছে — ত্বক ও শ্বাসের জন্য আদর্শ। চিন্তার কিছু নেই।"
    h <= 70 -> "বাতাস কিছুটা ভারী ও আঠালো লাগতে পারে। হালকা পোশাক পরুন, ঘরে বাতাস চলাচলের ব্যবস্থা রাখুন।"
    else -> "বাতাস খুব আর্দ্র — ঘাম বেশি হবে। প্রচুর পানি পান করুন, বাতাস চলাচল রাখুন; স্যাঁতসেঁতে জায়গায় ছত্রাক জন্মাতে পারে, খেয়াল রাখুন।"
}

// ---- UV Index: gradient bar + "Level N · word"; FLIPS to advice (v2.1) ------

@Composable
private fun UvCard(uv: Double, modifier: Modifier = Modifier) {
    val level = uv.roundToInt()
    val word = when {
        uv < 3 -> "Weakest"
        uv < 6 -> "Moderate"
        uv < 8 -> "High"
        uv < 11 -> "Very High"
        else -> "Extreme"
    }
    // WHO band colour for the status pill (v2.3 presentation).
    val bandColor = when {
        uv < 3 -> Color(0xFF66BB6A)
        uv < 6 -> Color(0xFFFFEE58)
        uv < 8 -> Color(0xFFFFA726)
        uv < 11 -> Color(0xFFEF5350)
        else -> Color(0xFFAB47BC)
    }
    FlipCard(
        modifier = modifier,
        front = {
            DetailCard(modifier = Modifier.fillMaxSize(), label = "UV Index", icon = { SunIcon() }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Level ", color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, modifier = Modifier.padding(bottom = 5.dp))
                    Text("$level", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
                }
                // v2.3: status as a glass pill (dot + word), echoing the
                // AQI category pills — over the gradient index bar below.
                val pillBase = calmTint(bandColor)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillBase.copy(alpha = 0.16f))
                        .border(1.dp, pillBase.copy(alpha = 0.40f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(pillBase))
                        Spacer(Modifier.width(5.dp))
                        Text(word, color = lerp(pillBase, Color.White, 0.3f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.weight(1f))
                GradientBar(
                    fraction = (uv / 11.0).toFloat().coerceIn(0f, 1f),
                    colors = listOf(Color(0xFF66BB6A), Color(0xFFFFEE58), Color(0xFFFFA726), Color(0xFFEF5350), Color(0xFFAB47BC)),
                )
                FlipHint()
            }
        },
        back = {
            DetailCard(modifier = Modifier.fillMaxSize(), label = "UV Index", icon = { FlipGlyph() }) {
                Text("Level $level · $word", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Text(
                    uvAdviceBn(uv), color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp, lineHeight = 19.sp,
                )
                Spacer(Modifier.weight(1f))
                Text("Tap to flip back", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp)
            }
        },
    )
}

/** Bangla UV advice by WHO band. */
private fun uvAdviceBn(uv: Double): String = when {
    uv < 3 -> "রোদ কম — বাইরে যাওয়া নিরাপদ, আলাদা সুরক্ষার দরকার নেই।"
    uv < 6 -> "রোদ মাঝারি — দুপুরের দিকে সানস্ক্রিন ব্যবহার করুন, ছায়ায় থাকার চেষ্টা করুন।"
    uv < 8 -> "রোদ প্রখর — সানস্ক্রিন, টুপি ও সানগ্লাস ব্যবহার করুন; বেলা ১১টা–৩টার রোদ এড়িয়ে চলুন।"
    uv < 11 -> "রোদ অতিরিক্ত প্রখর — অবশ্যই সুরক্ষা নিন; দুপুরে বাইরে থাকার সময় যতটা সম্ভব কমান।"
    else -> "রোদ চরম পর্যায়ে — দুপুরে বাইরে যাওয়া এড়িয়ে চলুন; বের হলে পূর্ণ সুরক্ষা নিন।"
}

/**
 * 3D card flip (v2.1, reworked v2.3): the whole card rotates around its
 * vertical axis (~520 ms, FastOutSlowIn, real perspective via
 * cameraDistance) and the face swaps at 90°. Tap toggles.
 * v2.3: the fixed-height DetailCard that used to keep the box stable is
 * gone (it clipped content). Instead BOTH faces are always composed:
 * the hidden one sits in the box as an invisible measurement ghost
 * (alpha 0, semantics cleared), so the box height is always the TALLER
 * face's content height — flipping never resizes the card, and neither
 * face can clip. In grid rows the faces fill the row height instead.
 */
@Composable
private fun FlipCard(
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit,
) {
    var flipped by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "cardFlip",
    )
    val density = LocalDensity.current.density
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 12f * density * 28f
            }
            .clickable { flipped = !flipped },
    ) {
        // Measurement ghost: the hidden face, invisible and silent to
        // accessibility, composed only so the box is as tall as the
        // taller face.
        Box(modifier = Modifier.alpha(0f).clearAndSetSemantics {}) {
            if (angle <= 90f) back() else front()
        }
        // The visible face (counter-rotated past 90° so it isn't mirrored).
        Box(modifier = Modifier.graphicsLayer { rotationY = if (angle > 90f) 180f else 0f }) {
            if (angle <= 90f) front() else back()
        }
    }
}

/** Micro discoverability hint on the front of the two flip cards only. */
@Composable
private fun FlipHint() {
    Spacer(Modifier.height(7.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlipGlyph()
        Spacer(Modifier.width(4.dp))
        Text("Tap for advice", color = Color.White.copy(alpha = 0.45f), fontSize = 9.sp)
    }
}

/** Tiny swap-arrows glyph (two opposing arrows) — the flip affordance. */
@Composable
private fun FlipGlyph() {
    Canvas(modifier = Modifier.size(12.dp)) {
        val w = size.width
        val h = size.height
        val tint = Color.White.copy(alpha = 0.55f)
        drawLine(tint, Offset(w * 0.14f, h * 0.36f), Offset(w * 0.74f, h * 0.36f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.74f, h * 0.36f), Offset(w * 0.58f, h * 0.20f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.74f, h * 0.36f), Offset(w * 0.58f, h * 0.52f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.86f, h * 0.68f), Offset(w * 0.26f, h * 0.68f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.42f, h * 0.52f), strokeWidth = 1.5f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.26f, h * 0.68f), Offset(w * 0.42f, h * 0.84f), strokeWidth = 1.5f, cap = StrokeCap.Round)
    }
}

// ---- Pressure: arc gauge with needle + big value -----------------------------

@Composable
private fun PressureCard(pressure: Double, modifier: Modifier = Modifier) {
    val fraction = ((pressure - 980.0) / 60.0).toFloat().coerceIn(0f, 1f)
    DetailCard(modifier = modifier, label = "Pressure", icon = { GaugeIcon() }) {
        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
            val cx = size.width / 2f
            val cy = size.height - 6f
            val r = minOf(size.width * 0.36f, 74f)
            val arcSize = Size(r * 2, r * 2)
            val topLeft = Offset(cx - r, cy - r)
            drawArc(Color.White.copy(alpha = 0.18f), 180f, 180f, false, topLeft, arcSize, style = Stroke(width = 9f, cap = StrokeCap.Round))
            drawArc(Color.White.copy(alpha = 0.9f), 180f, 180f * fraction, false, topLeft, arcSize, style = Stroke(width = 9f, cap = StrokeCap.Round))
            val a = (180.0 + 180.0 * fraction) * PI / 180.0
            val tip = Offset(cx + (cos(a) * (r - 16f)).toFloat(), cy + (sin(a) * (r - 16f)).toFloat())
            drawLine(Color.White, Offset(cx, cy), tip, strokeWidth = 2.6f, cap = StrokeCap.Round)
            drawCircle(Color.White, 4f, Offset(cx, cy))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${pressure.roundToInt()}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
            Text(" hPa", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

// ---- PM2.5: this app's identity metric ---------------------------------------

@Composable
private fun Pm25Card(pm25: Double?, modifier: Modifier = Modifier) {
    DetailCard(modifier = modifier, label = "PM2.5", icon = { AirDotsIcon() }) {
        if (pm25 == null) {
            Text("—", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
            Text("Unavailable", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${pm25.roundToInt()}", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Light)
                Text("µg/m³", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 7.dp, start = 3.dp))
            }
            val aqiVal = com.shadhinkhan.aqiweather.aqi.pm25ToUsAqi(pm25)
            val cat = aqiCategory(aqiVal)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(calmTint(cat.color)))
                Spacer(Modifier.width(7.dp))
                Text(shortCategoryLabel(aqiVal), color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.weight(1f))
            Text("Today's average", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        }
    }
}

// ---- Sun Path: a living arc scene with real sunrise/sunset TIMES (v2.1) -----

/** "HH:MM" (24 h, from the Open-Meteo daily data) → minutes since midnight. */
private fun hhmmToMin(s: String): Int {
    val p = s.split(":")
    return if (p.size == 2) (p[0].trim().toIntOrNull() ?: 0) * 60 + (p[1].trim().toIntOrNull() ?: 0) else 720
}

/** Minutes since midnight → "6:12 AM" display form. */
private fun formatAmPm(totalMin: Int): String {
    val h24 = ((totalMin / 60) % 24 + 24) % 24
    val m = totalMin % 60
    val ampm = if (h24 < 12) "AM" else "PM"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return "$h12:${m.toString().padStart(2, '0')} $ampm"
}

/** Tiny sunrise/sunset glyph: contained mini sun + an up/down arrow. */
@Composable
private fun SunMoveGlyph(up: Boolean) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val c = Offset(size.width * 0.38f, size.height * 0.55f)
        drawMiniSun(c, radius = size.minDimension * 0.16f, alpha = 1f)
        val ax = size.width * 0.82f
        val y1 = if (up) size.height * 0.74f else size.height * 0.26f
        val y2 = if (up) size.height * 0.26f else size.height * 0.74f
        drawLine(IconTint, Offset(ax, y1), Offset(ax, y2), strokeWidth = 1.6f, cap = StrokeCap.Round)
        val dir = if (up) -1f else 1f
        drawLine(IconTint, Offset(ax, y2), Offset(ax - 3.4f, y2 - dir * 3.6f), strokeWidth = 1.6f, cap = StrokeCap.Round)
        drawLine(IconTint, Offset(ax, y2), Offset(ax + 3.4f, y2 - dir * 3.6f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
}

/**
 * Sun Path (v2.2 redesign). The premium sun TRAVELS the arc in real time
 * by day; at night the crescent MOON rides the same arc (v2.1: a 12 px
 * pale dot — the radii were raw pixels, ≈4 dp on the user's phone).
 * Changes against the user's screenshot of v2.1:
 *  (a) BOTH TIMES ALWAYS VISIBLE — v2.1's bottom row squeezed its
 *      two-line label+time columns out of the fixed-height card, so only
 *      the labels survived. The v2.2 layout has a PROVEN height budget
 *      (blocks sum to 161 dp ≤ the 164 dp content box at fontScale 1.0,
 *      and the card grows ×fontScale exactly like the other detail
 *      cards), a caption slot that exists day AND night (no conditional
 *      spacer), and the times set in 16 sp semibold.
 *  (b) NO GREY BOX — v2.1's flat gradient rectangle behind the arc is
 *      gone; the scene blends into the glass: a dawn-orange glow at the
 *      left horizon, a dusk-rose glow at the right, a soft noon glow at
 *      the top (day), the warm travelled trail, and the traveller itself
 *      at true dp size with its glow.
 *  (c) The header's stray "stuck-on sun" is gone — it was SunIcon
 *      overflowing its canvas (see SunIcon); the header now carries a
 *      contained mini glyph of the CURRENT traveller (sun by day, moon
 *      by night).
 * Times come from the app's Open-Meteo daily data ("HH:MM" strings),
 * displayed as h:mm AM/PM. Position derives from the wall clock every
 * frame — real-world pace, no jump on recomposition; the glow breathes.
 */
@Composable
private fun SunArcCard(sunrise: String, sunset: String, localHour: Int, modifier: Modifier = Modifier) {
    val rise = hhmmToMin(sunrise)
    val set = hhmmToMin(sunset)

    // Frame clock local to this card (drives the breathing glow and the
    // continuously smooth, wall-clock-derived traveller position).
    val tick = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { tick.longValue = it }
        }
    }
    val frame = tick.longValue
    val breathe = 0.5f + 0.5f * sin(frame / 1000f * 0.9f)

    val deviceNow = LocalTime.now()
    val nowMin = localHour * 60 + deviceNow.minute + deviceNow.second / 60f
    val isDay = set > rise && nowMin >= rise && nowMin <= set
    val dayProgress = if (set > rise) ((nowMin - rise) / (set - rise)).coerceIn(0f, 1f) else 0.5f
    val nightSpan = (1440 - set + rise).coerceAtLeast(1)
    val nightProgress = when {
        nowMin > set -> ((nowMin - set) / nightSpan).coerceIn(0f, 1f)
        nowMin < rise -> ((nowMin + 1440 - set) / nightSpan).coerceIn(0f, 1f)
        else -> 0f
    }
    val progress = if (isDay) dayProgress else nightProgress

    val fs = LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    GlassCard(modifier = modifier.height((204f * fs).dp)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("SUN PATH", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
                // Contained mini glyph of the current traveller.
                Canvas(modifier = Modifier.size(17.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    if (isDay) {
                        drawMiniSun(c, radius = size.minDimension * 0.20f, alpha = 0.95f)
                    } else {
                        drawMiniMoon(c, radius = size.minDimension * 0.34f, alpha = 0.95f)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(68.dp)) {
                val cx = size.width / 2f
                val cy = size.height - 6f
                val rx = size.width * 0.40f
                val ry = size.height - 18f
                // Horizon glows — dawn (left) and dusk (right) wash into
                // the glass; no box, no hard edges.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF2994A).copy(alpha = if (isDay) 0.20f else 0.12f), Color(0xFFF2994A).copy(alpha = 0f)),
                        center = Offset(cx - rx, cy), radius = rx * 0.95f,
                    ),
                    radius = rx * 0.95f, center = Offset(cx - rx, cy),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFB0657A).copy(alpha = if (isDay) 0.16f else 0.10f), Color(0xFFB0657A).copy(alpha = 0f)),
                        center = Offset(cx + rx, cy), radius = rx * 0.95f,
                    ),
                    radius = rx * 0.95f, center = Offset(cx + rx, cy),
                )
                if (isDay) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFE082).copy(alpha = 0.12f), Color(0xFFFFE082).copy(alpha = 0f)),
                            center = Offset(cx, cy - ry), radius = rx * 0.8f,
                        ),
                        radius = rx * 0.8f, center = Offset(cx, cy - ry),
                    )
                }
                // Remaining arc — faint.
                drawArc(
                    Color.White.copy(alpha = if (isDay) 0.18f else 0.12f), 180f, 180f, false,
                    Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2),
                    style = Stroke(width = 1.6f),
                )
                // Travelled arc — warm lit gradient + soft glow trail (day).
                if (isDay && progress > 0.005f) {
                    val warm = Brush.horizontalGradient(
                        listOf(Color(0xFFFFB74D), Color(0xFFFFD54F), Color(0xFFFFECB3)),
                        startX = cx - rx, endX = cx + rx,
                    )
                    drawArc(
                        warm, 180f, 180f * progress, false,
                        Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2),
                        style = Stroke(width = 7f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        warm, 180f, 180f * progress, false,
                        Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
                    )
                }
                // Clean horizon line at the base.
                drawLine(Color.White.copy(alpha = 0.30f), Offset(8f, cy), Offset(size.width - 8f, cy), strokeWidth = 1.4f)
                // The traveller ON the arc at TRUE dp size: premium sun by
                // day, crescent moon by night.
                val a = (180.0 + 180.0 * progress) * PI / 180.0
                val sx = cx + (cos(a) * rx).toFloat()
                val sy = cy + (sin(a) * ry).toFloat()
                val bodyR = 12.dp.toPx()
                if (isDay) {
                    drawPremiumSun(Offset(sx, sy), radius = bodyR, alpha = 1f, breathe = breathe)
                } else {
                    drawPremiumMoon(Offset(sx, sy), radius = bodyR, alpha = 0.98f, breathe = breathe)
                }
            }
            Spacer(Modifier.height(6.dp))
            // Caption slot — ALWAYS present (18 dp × fontScale), day and
            // night, so the layout below it can never shift or squeeze.
            Box(modifier = Modifier.height((18f * fs).dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (isDay) "Day · Sunset ${formatAmPm(set)}" else "Night · Sunrise ${formatAmPm(rise)}",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.weight(1f))
            // BOTH times — glyph + label + time, one half per side.
            Row(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    SunMoveGlyph(up = true)
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("Sunrise", color = Color.White.copy(alpha = 0.55f), fontSize = 9.5.sp, letterSpacing = 0.6.sp)
                        Text(formatAmPm(rise), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                ) {
                    SunMoveGlyph(up = false)
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("Sunset", color = Color.White.copy(alpha = 0.55f), fontSize = 9.5.sp, letterSpacing = 0.6.sp)
                        Text(formatAmPm(set), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ---- Shared device: THIN fill progress bar (track + gradient fill) -----------

@Composable
private fun ThinProgressBar(fraction: Float, colors: List<Color>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.15f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(colors)),
        )
    }
}

// ---- Shared device: gradient bar with a white dot marker ----------------------

@Composable
private fun GradientBar(fraction: Float, colors: List<Color>) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(16.dp)) {
        val dotSize = 13.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .align(Alignment.Center)
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(colors)),
        )
        val x = (maxWidth - dotSize) * fraction.coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .offset(x = x)
                .align(Alignment.CenterStart)
                .size(dotSize)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .border(1.5.dp, Color.Black.copy(alpha = 0.18f), RoundedCornerShape(50)),
        )
    }
}

// ---- Custom minimal LINE icons (Canvas strokes, no emoji) ----------------------

@Composable
private fun LineIconCanvas(draw: DrawScope.() -> Unit) {
    Canvas(modifier = Modifier.size(19.dp)) { draw() }
}

private val IconTint = Color.White.copy(alpha = 0.85f)

@Composable
private fun DropletIcon() = LineIconCanvas {
    val cx = size.width / 2f
    val path = Path().apply {
        moveTo(cx, 1.5f)
        cubicTo(size.width * 0.86f, size.height * 0.52f, size.width * 0.80f, size.height * 0.66f, size.width * 0.80f, size.height * 0.76f)
        cubicTo(size.width * 0.80f, size.height * 0.92f, size.width * 0.68f, size.height * 0.98f, cx, size.height * 0.98f)
        cubicTo(size.width * 0.32f, size.height * 0.98f, size.width * 0.20f, size.height * 0.92f, size.width * 0.20f, size.height * 0.76f)
        cubicTo(size.width * 0.20f, size.height * 0.66f, size.width * 0.14f, size.height * 0.52f, cx, 1.5f)
        close()
    }
    drawPath(path, IconTint, style = Stroke(width = 1.6f))
}

@Composable
private fun SunIcon() = LineIconCanvas {
    // v2.2: the CONTAINED mini sun — v2.1 drew the full premium sun here
    // (core 0.30× the canvas, halos to 5.2× the core), so the glow spilled
    // far outside the 19 dp icon box; in the Sun Path header it read as a
    // stray orange sun stuck to the card's corner.
    drawMiniSun(
        Offset(size.width / 2f, size.height / 2f),
        radius = size.minDimension * 0.21f, alpha = 1f,
    )
}

@Composable
private fun ThermoIcon() = LineIconCanvas {
    val cx = size.width / 2f
    drawLine(IconTint, Offset(cx, 2f), Offset(cx, size.height * 0.68f), strokeWidth = 3.2f, cap = StrokeCap.Round)
    drawCircle(IconTint, size.minDimension * 0.21f, Offset(cx, size.height * 0.80f), style = Stroke(width = 1.6f))
    drawCircle(IconTint, size.minDimension * 0.09f, Offset(cx, size.height * 0.80f))
}

@Composable
private fun WindIcon() = LineIconCanvas {
    val w = size.width
    val h = size.height
    drawLine(IconTint, Offset(1.5f, h * 0.36f), Offset(w * 0.62f, h * 0.36f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    drawArc(IconTint, -70f, 150f, false, Offset(w * 0.52f, h * 0.16f), Size(w * 0.34f, h * 0.34f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
    drawLine(IconTint, Offset(1.5f, h * 0.64f), Offset(w * 0.78f, h * 0.64f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    drawArc(IconTint, 110f, -150f, false, Offset(w * 0.66f, h * 0.52f), Size(w * 0.30f, h * 0.30f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
}

@Composable
private fun GaugeIcon() = LineIconCanvas {
    val c = Offset(size.width / 2f, size.height * 0.58f)
    drawArc(IconTint, 180f, 180f, false, Offset(c.x - size.minDimension * 0.42f, c.y - size.minDimension * 0.42f), Size(size.minDimension * 0.84f, size.minDimension * 0.84f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
    val a = (225.0 * PI / 180.0).toFloat()
    drawLine(IconTint, c, Offset(c.x + cos(a) * size.minDimension * 0.30f, c.y + sin(a) * size.minDimension * 0.30f), strokeWidth = 1.8f, cap = StrokeCap.Round)
    drawCircle(IconTint, 1.8f, c)
}

@Composable
private fun AirDotsIcon() = LineIconCanvas {
    val w = size.width
    val h = size.height
    drawCircle(IconTint, 2.2f, Offset(w * 0.28f, h * 0.34f))
    drawCircle(IconTint.copy(alpha = 0.6f), 1.7f, Offset(w * 0.58f, h * 0.24f))
    drawCircle(IconTint.copy(alpha = 0.75f), 1.9f, Offset(w * 0.76f, h * 0.52f))
    drawCircle(IconTint.copy(alpha = 0.5f), 1.5f, Offset(w * 0.42f, h * 0.62f))
    drawCircle(IconTint, 2.0f, Offset(w * 0.66f, h * 0.80f))
    drawCircle(IconTint.copy(alpha = 0.65f), 1.6f, Offset(w * 0.22f, h * 0.82f))
}
