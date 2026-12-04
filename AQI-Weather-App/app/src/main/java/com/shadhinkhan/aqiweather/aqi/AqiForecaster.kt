package com.shadhinkhan.aqiweather.aqi

import androidx.compose.ui.graphics.Color
import kotlin.math.max

/**
 * ============================================================================
 *  AI AQI FORECAST SEAM
 * ============================================================================
 *  The thesis model (XGBoost trained on 2023–2026 multi-city CAMS + weather
 *  data, exported to ONNX) will plug in HERE. To swap it in later:
 *
 *    1. Add the ONNX model file to assets and onnxruntime-android dependency.
 *    2. Write `class OnnxAqiForecaster : AqiForecaster` implementing
 *       [forecastTomorrowPm25] with the model's real feature vector.
 *    3. Change ONE line in MainViewModel: `private val forecaster: AqiForecaster = OnnxAqiForecaster(...)`.
 *
 *  Nothing else in the app needs to change. Until then, [TrendForecaster]
 *  below is used and the UI labels its output honestly as a trend-based
 *  forecast on the "AI AQI Forecast" card (the card where the thesis model
 *  will live).
 * ============================================================================
 */
interface AqiForecaster {
    /**
     * Forecast tomorrow's daily-mean PM2.5 (µg/m³).
     * @param last14DailyPm25 daily PM2.5 means for the last up-to-14 days,
     *                        oldest first, newest (today) last.
     * @return predicted PM2.5 for tomorrow, or null if there is not enough data.
     */
    fun forecastTomorrowPm25(last14DailyPm25: List<Double>): Double?

    /** Human-readable method name shown in the UI footnote. */
    val methodName: String
}

/**
 * Transparent trend method (documented, no black box):
 *
 *   mean3  = mean of the last 3 days   (recent level)
 *   mean7  = mean of the last 7 days   (weekly level)
 *   trend  = mean3 − mean7             (is pollution rising or falling?)
 *
 *   forecast = 0.45·mean7 + 0.35·mean3 + 0.20·(today + trend)
 *
 * The weekly mean anchors the forecast (PM2.5 is strongly persistent and
 * seasonal), the 3-day mean reacts to recent changes, and the final term
 * nudges the forecast in the direction of the current trend. The result is
 * clamped to [2, 500] µg/m³.
 */
class TrendForecaster : AqiForecaster {
    override val methodName: String = "Trend method (thesis ONNX model coming soon)"

    override fun forecastTomorrowPm25(last14DailyPm25: List<Double>): Double? {
        if (last14DailyPm25.size < 4) return null
        val last3 = last14DailyPm25.takeLast(3)
        val last7 = last14DailyPm25.takeLast(7)
        val mean3 = last3.average()
        val mean7 = last7.average()
        val trend = mean3 - mean7
        val raw = 0.45 * mean7 + 0.35 * mean3 + 0.20 * (last14DailyPm25.last() + trend)
        return raw.coerceIn(2.0, 500.0)
    }
}

/** Convert a PM2.5 concentration (µg/m³) to a US AQI value (EPA breakpoints). */
fun pm25ToUsAqi(pm25: Double): Double {
    val bp = listOf(
        0.0 to 0.0, 12.0 to 50.0, 35.4 to 100.0, 55.4 to 150.0,
        150.4 to 200.0, 250.4 to 300.0, 350.4 to 400.0, 500.4 to 500.0,
    )
    val c = max(0.0, pm25)
    for (i in 1 until bp.size) {
        val (cHi, aHi) = bp[i]
        val (cLo, aLo) = bp[i - 1]
        if (c <= cHi) return aLo + (aHi - aLo) * (c - cLo) / (cHi - cLo)
    }
    return 500.0
}

enum class AqiCategory(val label: String, val color: Color, val adviceBn: String) {
    GOOD("Good", Color(0xFF4CAF50), "বাইরে যাওয়া নিরাপদ"),
    MODERATE("Moderate", Color(0xFFF9A825), "সংবেদনশীলরা সতর্ক থাকুন"),
    USG("Unhealthy for Sensitive Groups", Color(0xFFFB8C00), "সংবেদনশীলদের বাইরের কাজ কমানো উচিত"),
    UNHEALTHY("Unhealthy", Color(0xFFE53935), "মাস্ক পরুন, বাইরের কাজ কমান"),
    VERY_UNHEALTHY("Very Unhealthy", Color(0xFF8E24AA), "মাস্ক ছাড়া বের হবেন না"),
    HAZARDOUS("Hazardous", Color(0xFF6D1B2E), "জরুরি প্রয়োজন ছাড়া বাইরে যাবেন না"),
}

fun aqiCategory(aqi: Double): AqiCategory = when {
    aqi <= 50 -> AqiCategory.GOOD
    aqi <= 100 -> AqiCategory.MODERATE
    aqi <= 150 -> AqiCategory.USG
    aqi <= 200 -> AqiCategory.UNHEALTHY
    aqi <= 300 -> AqiCategory.VERY_UNHEALTHY
    else -> AqiCategory.HAZARDOUS
}
