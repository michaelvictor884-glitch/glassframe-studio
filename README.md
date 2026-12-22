# GlassFrame Studio (Android)

A 100% offline-first native Android app built with **Kotlin + Jetpack Compose (Material 3)** featuring **iPhone-style Liquid Glass transparency**, **System UI layout studio**, **custom font importing**, a **Quick Settings Tile**, **JSON theme pack import/export**, and **one-line phone install & ADB/Shizuku commands**.

## Features

- **iPhone Liquid Glass & Vibrancy Engine**:
  - Material presets: `iOS Liquid`, `iOS Frost`, `iOS Dark`, `iOS Thin`, and `Custom`.
  - Layered translucency: milky/obsidian tint, diagonal **specular hairline rim** (`LinearGradient`), **top-edge refraction sheen**, squircle radii (`24–28dp`), and optional **Android 12+ hardware cross-window blur** (`FLAG_BLUR_BEHIND` + `blurBehindRadius`) inside `FrameOverlayService`.
- **System UI Studio**: Live preview stage with Dynamic Island pill, screen modes (`Control`, `Quick Set`, `Lock`, `App`), wallpapers (`iOS Mesh`, `Titanium`, `Daylight`, `Sunset`, `Emerald`, `Alpha`), clock position, battery style, Quick Settings grid, nav bar style, and iOS-tuned accent colors.
- **Font Studio**: Built-in font families (`SF-Style Sans`, `Editorial Serif`, `Technical Mono`, `Display Script`, `System Default`) plus local `.ttf`/`.otf` import via `OpenDocument`.
- **Quick Settings Tile (`FrameOverlayTileService`)**: Pull down Quick Settings → Edit → drag **Glass Frame** to toggle the floating transparent overlay from anywhere.
- **Install to Phone Command Card**: Built-in 1-tap copy/export commands for installing the APK via PC/Mac ADB or on-phone Shizuku (`rish`)/Termux, auto-granting `SYSTEM_ALERT_WINDOW`, and launching the app.
- **Local Presets & Theme Packs**: Save/load/delete presets offline, import `.json` files or pasted JSON, and copy/save/share theme packs.

## Quick Install Command

**PC / Mac (USB or Wireless ADB):**
```bash
adb install -r -g "GlassFrame-Studio-v0.1.0-debug.apk" && adb shell appops set com.glassframe.studio SYSTEM_ALERT_WINDOW allow && adb shell am start -n com.glassframe.studio/.MainActivity
```

**On-Phone (Shizuku `rish` / Termux):**
```bash
pm install -r -g "/sdcard/Download/GlassFrame-Studio-v0.1.0-debug.apk" && appops set com.glassframe.studio SYSTEM_ALERT_WINDOW allow && am start -n com.glassframe.studio/.MainActivity
```

## Build

```bash
gradle assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
