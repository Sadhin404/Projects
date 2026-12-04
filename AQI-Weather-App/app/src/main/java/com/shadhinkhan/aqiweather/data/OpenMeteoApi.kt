package com.shadhinkhan.aqiweather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * All live data comes from Open-Meteo (free, no API key):
 *  - Weather:  api.open-meteo.com/v1/forecast
 *  - Air quality (CAMS): air-quality-api.open-meteo.com/v1/air-quality
 * Plain HttpURLConnection + org.json keeps the dependency list tiny.
 */
object OpenMeteoApi {

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "AQIWeather/1.0 (Android)")
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                // Open-Meteo explains rejections in the error body:
                // {"error":true,"reason":"..."}. Surface that reason so any
                // future API rejection is self-explaining on the error screen.
                val reason = runCatching {
                    val errText = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                    JSONObject(errText).optString("reason").takeIf { it.isNotBlank() }
                }.getOrNull()
                throw IllegalStateException(
                    if (reason != null) "HTTP $code from Open-Meteo: $reason"
                    else "HTTP $code from Open-Meteo"
                )
            }
            JSONObject(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchWeather(lat: Double, lon: Double): WeatherBundle {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code," +
            "wind_speed_10m,wind_direction_10m,pressure_msl,uv_index,is_day" +
            "&hourly=temperature_2m,precipitation_probability,weather_code" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
            "&timezone=auto&forecast_days=7"
        val root = getJson(url)
        val cur = root.getJSONObject("current")
        val curTime = cur.getString("time") // e.g. 2026-11-27T14:30 (local)
        val localHour = runCatching {
            LocalDateTime.parse(curTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME).hour
        }.getOrDefault(12)

        val current = CurrentWeather(
            temp = cur.getDouble("temperature_2m"),
            feelsLike = cur.getDouble("apparent_temperature"),
            humidity = cur.getInt("relative_humidity_2m"),
            weatherCode = cur.getInt("weather_code"),
            windSpeed = cur.getDouble("wind_speed_10m"),
            windDir = cur.getDouble("wind_direction_10m"),
            pressure = cur.getDouble("pressure_msl"),
            uvIndex = cur.optDouble("uv_index", 0.0),
            isDay = cur.optInt("is_day", if (localHour in 6..17) 1 else 0) == 1,
            localHour = localHour,
        )

        // Hourly: find the index of the current hour, take the next 24 entries.
        val hourly = root.getJSONObject("hourly")
        val hTimes = hourly.getJSONArray("time")
        val hTemps = hourly.getJSONArray("temperature_2m")
        val hPop = hourly.getJSONArray("precipitation_probability")
        val hCodes = hourly.getJSONArray("weather_code")
        var startIdx = 0
        val hourPrefix = curTime.substring(0, 13) // yyyy-MM-ddTHH
        for (i in 0 until hTimes.length()) {
            if (hTimes.getString(i).startsWith(hourPrefix)) { startIdx = i; break }
        }
        val hours = ArrayList<HourPoint>()
        for (i in startIdx until minOf(startIdx + 24, hTimes.length())) {
            val t = hTimes.getString(i)
            hours.add(
                HourPoint(
                    timeLabel = t.substring(11, 16),
                    temp = hTemps.getDouble(i),
                    precipProb = if (hPop.isNull(i)) 0 else hPop.getInt(i),
                    weatherCode = hCodes.getInt(i),
                )
            )
        }

        val daily = root.getJSONObject("daily")
        val dTimes = daily.getJSONArray("time")
        val dCodes = daily.getJSONArray("weather_code")
        val dMax = daily.getJSONArray("temperature_2m_max")
        val dMin = daily.getJSONArray("temperature_2m_min")
        val dSunrise = daily.getJSONArray("sunrise")
        val dSunset = daily.getJSONArray("sunset")
        val dUv = daily.getJSONArray("uv_index_max")
        val dayFmtIn = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val dayFmtOut = DateTimeFormatter.ofPattern("EEE d")
        val days = ArrayList<DayForecast>()
        for (i in 0 until dTimes.length()) {
            val label = runCatching {
                LocalDate.parse(dTimes.getString(i), dayFmtIn).format(dayFmtOut)
            }.getOrDefault(dTimes.getString(i))
            days.add(
                DayForecast(
                    dateLabel = label,
                    code = dCodes.getInt(i),
                    max = dMax.getDouble(i),
                    min = dMin.getDouble(i),
                    sunrise = dSunrise.getString(i).substring(11, 16),
                    sunset = dSunset.getString(i).substring(11, 16),
                    uvMax = dUv.optDouble(i, 0.0),
                )
            )
        }

        return WeatherBundle(
            current = current,
            hourly = hours,
            daily = days,
            sunrise = days.firstOrNull()?.sunrise ?: "—",
            sunset = days.firstOrNull()?.sunset ?: "—",
        )
    }

    suspend fun fetchAqi(lat: Double, lon: Double): AqiBundle {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon" +
            "&hourly=pm2_5,us_aqi&past_days=14&forecast_days=4&timezone=auto"
        val root = getJson(url)
        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val pm = hourly.getJSONArray("pm2_5")
        val aqi = hourly.getJSONArray("us_aqi")

        // Group hourly values into local calendar days.
        val byDay = LinkedHashMap<String, MutableList<Pair<Double, Double>>>()
        for (i in 0 until times.length()) {
            if (pm.isNull(i) || aqi.isNull(i)) continue
            val day = times.getString(i).substring(0, 10)
            byDay.getOrPut(day) { ArrayList() }
                .add(pm.getDouble(i) to aqi.getDouble(i))
        }
        val days = byDay.entries.map { (date, vals) ->
            AqiDay(
                date = date,
                pm25Mean = vals.map { it.first }.average(),
                aqiMean = vals.map { it.second }.average(),
            )
        }.sortedBy { it.date }

        val todayStr = LocalDate.now().toString()
        val todayIdx = days.indexOfLast { it.date <= todayStr }
        val today = if (todayIdx >= 0) days[todayIdx] else null
        val yesterday = if (todayIdx >= 1) days[todayIdx - 1] else null
        val next3 = if (todayIdx >= 0) days.drop(todayIdx + 1).take(3) else emptyList()
        val last14 = days.take(todayIdx + 1).takeLast(14).map { it.pm25Mean }

        return AqiBundle(
            yesterday = yesterday,
            today = today,
            camsNext3 = next3,
            last14Pm25 = last14,
        )
    }
}
