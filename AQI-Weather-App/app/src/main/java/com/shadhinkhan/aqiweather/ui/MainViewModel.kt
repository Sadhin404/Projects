package com.shadhinkhan.aqiweather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadhinkhan.aqiweather.aqi.AqiForecaster
import com.shadhinkhan.aqiweather.aqi.TrendForecaster
import com.shadhinkhan.aqiweather.aqi.pm25ToUsAqi
import com.shadhinkhan.aqiweather.data.AqiBundle
import com.shadhinkhan.aqiweather.data.City
import com.shadhinkhan.aqiweather.data.OpenMeteoApi
import com.shadhinkhan.aqiweather.data.STUDY_CITIES
import com.shadhinkhan.aqiweather.data.WeatherBundle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class UiState(
    val loading: Boolean = true,
    val error: String? = null,
    val city: City = STUDY_CITIES[0],
    val weather: WeatherBundle? = null,
    val aqi: AqiBundle? = null,
    /** Tomorrow's PM2.5 from the AqiForecaster seam (see AqiForecaster.kt). */
    val tomorrowPm25: Double? = null,
    val forecasterName: String = "",
    /** Small caption note (e.g. when the AQI feed alone failed). */
    val locationNote: String? = null,
    /**
     * AQI Comparison chart data (v2.1): city name → today's US AQI, computed
     * by the SAME fetchAqi daily-mean basis as the main card's "Today" value.
     * The selected city's entry is pinned to the main bundle's value, so the
     * chart always matches the main card exactly. Null value = fetch failed
     * for that city (the chart shows "—" for its column).
     */
    val comparison: Map<String, Double?> = emptyMap(),
)

class MainViewModel : ViewModel() {

    // === AI FORECAST SEAM: swap TrendForecaster -> OnnxAqiForecaster later. ===
    private val forecaster: AqiForecaster = TrendForecaster()

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    init {
        load(STUDY_CITIES[0])
    }

    fun selectCity(city: City) {
        load(city)
    }

    fun retry() = load(_state.value.city)

    /**
     * Await a deferred without ever letting its failure escape: the result is
     * delivered as a [Result]. Cancellation is NOT swallowed — it is rethrown
     * so structured concurrency keeps working.
     */
    private suspend fun <T> awaitCatching(deferred: Deferred<T>): Result<T> =
        try {
            Result.success(deferred.await())
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }

    fun load(city: City, note: String? = null) {
        _state.value = _state.value.copy(loading = true, error = null, city = city, locationNote = note)
        viewModelScope.launch {
            // Bulletproof: NO network/API/parse failure may ever crash the app.
            // v1.1 crashed here — the two async children sat under this launch's
            // (non-supervisor) job, so a failing child cancelled the parent and
            // its exception also completed the launch exceptionally, escaping
            // the old try/catch. Now the fetches run in a supervisorScope and
            // each await is wrapped, and the whole body is guarded.
            try {
                supervisorScope {
                    val w = async { OpenMeteoApi.fetchWeather(city.lat, city.lon) }
                    val a = async { OpenMeteoApi.fetchAqi(city.lat, city.lon) }
                    val weatherResult = awaitCatching(w)
                    val aqiResult = awaitCatching(a)

                    val weather = weatherResult.getOrNull()
                    if (weather == null) {
                        // Weather is essential: show the error + Retry screen.
                        val e = weatherResult.exceptionOrNull()
                        _state.value = _state.value.copy(
                            loading = false,
                            error = e?.message
                                ?: "Network error — check your internet connection.",
                        )
                        return@supervisorScope
                    }

                    // AQI is optional: if it alone failed, still show the
                    // weather, with aqi = null and a note in the UI.
                    val aqi = aqiResult.getOrNull()
                    val tomorrow = aqi?.let {
                        runCatching { forecaster.forecastTomorrowPm25(it.last14Pm25) }
                            .getOrNull()
                    }
                    val aqiNote =
                        if (aqi == null) "Air quality data unavailable right now." else null
                    _state.value = _state.value.copy(
                        loading = false,
                        weather = weather,
                        aqi = aqi,
                        tomorrowPm25 = tomorrow,
                        forecasterName = if (aqi != null) forecaster.methodName else "",
                        locationNote = listOfNotNull(note, aqiNote)
                            .joinToString(" ")
                            .ifBlank { null },
                        // Pin the selected city in the comparison chart to
                        // THIS bundle's Today value — an exact match with the
                        // main AQI card by construction.
                        comparison = _state.value.comparison +
                            (city.name to aqi?.today?.aqiMean),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = t.message ?: "Something went wrong — please try again.",
                )
            }
        }
        // Refresh the comparison chart alongside the main data (same cycle).
        loadComparison(city)
    }

    /**
     * AQI Comparison data (v2.1): fetch today's AQI for the OTHER five cities
     * in parallel, using the exact same fetchAqi daily-mean basis as the main
     * card. Best-effort — a failed city lands as null ("—" in the chart) and
     * never blocks anything. A generation counter keeps a slow earlier load
     * from overwriting a newer city's merge.
     */
    private var comparisonGen = 0

    private fun loadComparison(selected: City) {
        val gen = ++comparisonGen
        viewModelScope.launch {
            supervisorScope {
                val fetched = STUDY_CITIES
                    .filter { it.name != selected.name }
                    .map { c -> c.name to async { OpenMeteoApi.fetchAqi(c.lat, c.lon) } }
                    .map { (name, d) -> name to awaitCatching(d).getOrNull()?.today?.aqiMean }
                if (gen != comparisonGen) return@supervisorScope
                val cur = _state.value
                val merged = cur.comparison.toMutableMap()
                fetched.forEach { (n, v) -> merged[n] = v }
                // Re-pin the selected city to the main card's exact value.
                merged[cur.city.name] = cur.aqi?.today?.aqiMean
                _state.value = cur.copy(comparison = merged)
            }
        }
    }

    companion object {
        fun tomorrowAqi(tomorrowPm25: Double?): Double? = tomorrowPm25?.let { pm25ToUsAqi(it) }
    }
}
