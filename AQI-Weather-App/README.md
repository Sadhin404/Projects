<div align="center">

<img src="banner.svg" alt="AQI Weather — AI Air Quality Forecast for Bangladesh" width="100%"/>

<p align="center"><a href="https://github.com/Sadhin404/Projects/releases/download/aqi-weather-v2.3/AQI_Weather_v2.3.apk"><img src="button.svg" alt="Download APK" width="320"></a></p>

# 🌤️ AQI Weather

**AI-powered air quality forecasts and live weather for six Bangladeshi cities — wrapped in a living, animated sky and real glass UI.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Version](https://img.shields.io/badge/Version-2.3-1565a8?style=for-the-badge)](https://github.com/Sadhin404/Projects/releases/tag/aqi-weather-v2.3)

</div>

---

## 📖 About

**AQI Weather** tells you how the air will be *tomorrow* — not just how it is now. It combines live weather from Open-Meteo with PM2.5 air-quality data from CAMS (Copernicus Atmosphere Monitoring Service) and turns them into an easy-to-read US AQI forecast for **Dhaka, Chattogram, Sylhet, Khulna, Rajshahi and Barishal**.

The whole app lives under a **living animated sky** that follows the real weather and time of day — sun and moon on their true arcs, drifting clouds, rain, twinkling stars and falling meteors — while every card floats on **real glass**: true backdrop blur, refraction and specular light powered by the Haze 2.1 glass engine.

## ✨ Features

- 🤖 **AI AQI Forecast** — Yesterday, Today and an AI forecast for Tomorrow, plus the next 3 days, each with its US AQI category and health advice in Bangla
- 🏙️ **6-City AQI Comparison** — an animated bar chart comparing today's AQI across all six cities; tap any column to jump to that city (its value always matches the main card)
- 🌡️ **Full live weather** — temperature, feels-like, an animated hourly temperature curve, wind compass, humidity, UV index, pressure, PM2.5 and a Sun Path card with real sunrise & sunset times
- 🌌 **Living sky background** — condition-driven scenes (clear day/night, clouds, rain, fog, thunder) with a premium drawn sun and crescent moon, dynamic sunlight that warms toward sunset, and meteors at night
- 🪟 **Real glassmorphism** — Haze 2.1 `hazeGlass` on every card: real backdrop blur, glass refraction, scene-tied specular lighting and smooth squircle edges
- 🎞️ **Lottie motion** — realistic drifting cloud layers and a breathing sun-behind-cloud illustration, alongside Canvas/AGSL atmospheric effects
- 🃏 **Flip detail cards** — tap the Humidity or UV card and it flips in 3D to show advice matched to the current value
- 📱 **Fully responsive** — one layout that adapts from small phones to foldables and tablets, with nothing clipped at any size
- 🔒 **Private by design** — the app's only permission is **INTERNET**. No accounts, no tracking, no location access

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3 design language) |
| Glass engine | **Haze 2.1** (`haze` + `haze-glass`) — backdrop blur, refraction, specular |
| Animation | Lottie, Compose animation, Canvas + AGSL (`RuntimeShader`) scenes |
| Data | Open-Meteo Weather & Air Quality APIs · CAMS PM2.5 |
| Architecture | Single-activity Compose app, MVVM-style ViewModel, supervisor-scope fetching with per-source results |
| Build | Manual aapt2 + kotlinc + d8 pipeline (no Gradle daemon needed) — see `manual/` |

## 📲 Install

1. Download the latest APK from the release page:
   👉 **[AQI Weather v2.3 — Download APK](https://github.com/Sadhin404/Projects/releases/tag/aqi-weather-v2.3)**
2. Open the downloaded file on your Android phone and allow "Install unknown apps" for your browser/file manager if asked.
3. Done — pick a city and breathe easy. Requires Android 8.0 (API 26) or newer.

## 🔨 Build from source

The app is built with a self-contained manual pipeline (scripts in [`manual/`](manual/)):

```bash
# 1) fetch the library dependencies (Compose, Haze, Lottie, ...)
python3 manual/download_deps.py

# 2) compile resources + Kotlin, dex, align and sign
bash manual/build_manual.sh
```

> 🔑 Signing needs a local release keystore (`aqiweather-release.jks`) and `keystore_pass.txt` in the project root. **Neither is included in this repository** — create your own keystore to produce a signed build.

## 📁 Project structure

```
AQI-Weather-App/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/shadhinkhan/aqiweather/
│   │   ├── MainActivity.kt        # UI: cards, charts, flip cards, hero
│   │   ├── CrashGuard.kt          # on-screen crash reporter
│   │   ├── aqi/AqiForecaster.kt   # PM2.5 → US AQI + trend forecast
│   │   ├── data/                  # models + Open-Meteo / CAMS client
│   │   └── ui/                    # living sky, Lottie loops, ViewModel
│   └── res/                       # launcher icon, strings, themes
└── manual/                        # build script + dependency & audit tools
```

<div align="center">

*Cleaner air. Healthier you.* 🌿

</div>
