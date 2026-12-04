package com.shadhinkhan.aqiweather.data

/** A selectable city — the six thesis study cities (v2.1: GPS removed). */
data class City(
    val name: String,
    val lat: Double,
    val lon: Double,
)

val STUDY_CITIES = listOf(
    City("Dhaka", 23.8103, 90.4125),
    City("Chattogram", 22.3569, 91.7832),
    City("Sylhet", 24.9045, 91.8611),
    City("Khulna", 22.8456, 89.5403),
    City("Rajshahi", 24.3745, 88.6042),
    City("Barishal", 22.7010, 90.3535),
)

/** Coarse sky condition used by the living-sky renderer + labels. */
enum class SkyCondition {
    CLEAR_DAY, CLEAR_NIGHT, PARTLY_DAY, PARTLY_NIGHT,
    OVERCAST, FOG, DRIZZLE, RAIN, SNOW, THUNDER,
}

fun skyCondition(weatherCode: Int, isDay: Boolean): SkyCondition = when (weatherCode) {
    0 -> if (isDay) SkyCondition.CLEAR_DAY else SkyCondition.CLEAR_NIGHT
    1, 2 -> if (isDay) SkyCondition.PARTLY_DAY else SkyCondition.PARTLY_NIGHT
    3 -> SkyCondition.OVERCAST
    45, 48 -> SkyCondition.FOG
    51, 53, 55, 56, 57 -> SkyCondition.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> SkyCondition.RAIN
    71, 73, 75, 77, 85, 86 -> SkyCondition.SNOW
    95, 96, 99 -> SkyCondition.THUNDER
    else -> if (isDay) SkyCondition.PARTLY_DAY else SkyCondition.PARTLY_NIGHT
}

fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear Sky"
    1 -> "Mostly Clear"
    2 -> "Partly Cloudy"
    3 -> "Overcast"
    45, 48 -> "Foggy"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing Drizzle"
    61 -> "Light Rain"
    63 -> "Rain"
    65 -> "Heavy Rain"
    66, 67 -> "Freezing Rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain Showers"
    85, 86 -> "Snow Showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm & Hail"
    else -> "—"
}

data class CurrentWeather(
    val temp: Double,
    val feelsLike: Double,
    val humidity: Int,
    val weatherCode: Int,
    val windSpeed: Double,
    val windDir: Double,
    val pressure: Double,
    val uvIndex: Double,
    val isDay: Boolean,
    val localHour: Int,
)

data class HourPoint(
    val timeLabel: String,   // "14:00"
    val temp: Double,
    val precipProb: Int,
    val weatherCode: Int,
)

data class DayForecast(
    val dateLabel: String,   // "Sat 28"
    val code: Int,
    val max: Double,
    val min: Double,
    val sunrise: String,
    val sunset: String,
    val uvMax: Double,
)

data class WeatherBundle(
    val current: CurrentWeather,
    val hourly: List<HourPoint>,
    val daily: List<DayForecast>,
    val sunrise: String,
    val sunset: String,
)

/** One day of air quality (daily means computed from CAMS hourly data). */
data class AqiDay(
    val date: String,        // yyyy-MM-dd (local)
    val pm25Mean: Double,
    val aqiMean: Double,
)

data class AqiBundle(
    val yesterday: AqiDay?,
    val today: AqiDay?,
    /** CAMS model forecast means for the next 3 days (labelled CAMS in UI). */
    val camsNext3: List<AqiDay>,
    /** Last 14 days of daily PM2.5 means (oldest → newest), input to AqiForecaster. */
    val last14Pm25: List<Double>,
)
