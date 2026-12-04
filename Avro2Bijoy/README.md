# Avro2Bijoy — Floating Avro → Bijoy Converter for Android

Select Bangla text in **any app**, tap one small floating button, and the selected text is converted **in place** from Unicode (Avro) to **Bijoy ANSI** — no copy-paste, no switching apps.

<p>
  <img alt="Platform" src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84">
  <img alt="Version" src="https://img.shields.io/badge/Version-1.0-7C3AED">
  <img alt="Size" src="https://img.shields.io/badge/APK%20size-29%20KB-7C3AED">
  <img alt="Language" src="https://img.shields.io/badge/Language-Java-ED8B00">
</p>

## 📥 Download

**[⬇ Download Avro2Bijoy v1.0 APK](https://github.com/Sadhin404/Projects/releases/tag/avro2bijoy-v1.0)** — from the Releases section of this repository.

## ✨ Features

- **Floating বি button** — a small draggable button that floats over every app
- **One-tap in-place conversion** — select a Bangla line, tap the button, the text changes right where it was
- **Clipboard mode** — long-press the button to convert whatever Bangla text is on the clipboard (for apps that don't allow in-place editing)
- **Built-in test converter** — a two-box converter inside the app, just like a web converter, to try text before using it anywhere
- **Works offline, no internet, no ads** — everything happens on the device
- **Tiny** — the whole app is only 29 KB, pure Java with zero external libraries

## 🚀 How to use

1. Install and open the app
2. **Step 1** — grant the *Overlay* permission ("display over other apps")
3. **Step 2** — open Accessibility settings and turn **Avro2Bijoy** ON
4. **Step 3** — tap **"Floating button চালু করো"** — the violet **বি** button appears
5. Go to any app (Notes, Messenger, WhatsApp, browser…), **select** a Bangla line, tap the floating button — done, the line is now Bijoy

> The Accessibility service is required because Android only allows an accessibility service (or your own keyboard) to read and replace a selection inside another app. The service does nothing else — it never reads, stores or sends any text anywhere.

## 🔤 Conversion examples

| Unicode (Avro) | Bijoy (ANSI) |
|---|---|
| আমার সোনার বাংলা | `Avgvi ‡mvbvi evsjv` |
| কেমন আছেন | `‡Kgb Av‡Qb` |
| কর্মকর্তা | `Kg©KZ©vi` |
| বিস্তারিত | `we¯ÍvwiZ` |
| জাতীয় ফুল শাপলা | `RvZxq dyj kvcjv` |

> Bijoy text looks like Latin characters in most apps — that is normal. Paste it into Word or any Bijoy software and select the **SutonnyMJ** font to see the real Bangla.

## 🛠 How it works

- The floating button is an overlay window (`TYPE_APPLICATION_OVERLAY`) hosted by a lightweight foreground service; it can be dragged anywhere on screen.
- On tap, the Accessibility service reads the focused editable field, takes the current selection, converts it and writes the converted text back with `ACTION_SET_TEXT`, then re-selects the converted part.
- If an editor refuses in-place editing, the converted text is placed on the clipboard instead, with a toast explaining what happened.
- The conversion engine (`BijoyConverter.java`) is a faithful Java port of the open-source **Uni2Bijoy** reference algorithm — the same conversion logic used by popular web converters — including its full conjunct (যুক্তাক্ষর) table, pre-kar and reph reordering. Its output was verified byte-for-byte identical to the reference on 38 test sentences.

## 📂 Project structure

```
Avro2Bijoy/
├── README.md
├── build.sh                     ← manual build script (aapt2 → javac → d8 → apksigner)
└── app/src/main/
    ├── AndroidManifest.xml
    ├── java/com/shadhinkhan/avro2bijoy/
    │   ├── MainActivity.java            ← setup screen + built-in test converter
    │   ├── FloatingService.java         ← the draggable floating বি button
    │   ├── BijoyAccessibilityService.java ← reads/replaces the selection in place
    │   ├── BijoyConverter.java          ← Unicode → Bijoy conversion engine
    │   └── BijoyData.java               ← conversion tables (auto-generated)
    └── res/…                            ← icon, strings, accessibility config
```

## 🔨 Build from source

No Gradle needed — the project builds with a single script (JDK 17 + Android SDK platform 35 / build-tools 34):

```bash
cd Avro2Bijoy
./build.sh
```

The script expects a signing keystore named `avro2bijoy.jks` in the project root with its password in `keystore_pass.txt` — create your own; the author's keystore is intentionally not in this repo.

## 📱 Requirements

- Android 8.0 (API 26) or higher
- Permissions: Display over other apps · Accessibility (user-enabled) · Notifications (for the floating-button status notification)

## 👨‍💻 Developer

**MD. Shadhin Khan**
Department of Computer Science & Engineering
First Capital University of Bangladesh, Chuadanga

## 🙏 Credits

Conversion tables and algorithm ported from the open-source [unicode2bijoy](https://github.com/MS-Jahan/unicode2bijoy) project (Uni2Bijoy lineage).
