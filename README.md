# GlassFrame Studio (Android)

A 100% offline-first native Android app built with **Kotlin + Jetpack Compose (Material 3)** for designing **System UI layouts**, switching & importing **custom fonts**, running **full transparency frames** over other apps, toggling via a **Quick Settings Tile**, importing/exporting **JSON theme packs**, and generating **ADB / Shizuku** system tweak scripts.

## Features

- **System UI Studio**: Live preview stage with screen modes (`Shade`, `Quick Settings`, `Lock`, `App`), wallpapers (including an alpha checkerboard), clock position, battery indicator (`Pill`, `Icon`, `Ring`), Quick Settings grid (`2`/`3` columns), navigation bar style (`Pill`, `3-Btn`, `Dock`, `Hidden`), status bar height, and accent color.
- **Font Studio**: Built-in font families (`Geometric Sans`, `Editorial Serif`, `Technical Mono`, `Display Script`, `System Default`) plus local `.ttf`/`.otf` font import (`OpenDocument`), scale/weight/letter-spacing sliders, and live specimen card.
- **Full Transparency Frames & Overlay**: Master `Full Transparency Mode` toggle (0% panel fill with hairline borders), opacity/blur/border/corner-radius/edge-inset sliders, tint swatches, and **`FrameOverlayService`** (`SYSTEM_ALERT_WINDOW`) to draw a non-touch-blocking transparent bezel frame over other apps.
- **Quick Settings Tile (`FrameOverlayTileService`)**: Pull down Quick Settings → Edit → drag **Glass Frame** to toggle the floating transparent overlay from anywhere.
- **Local Presets & Theme Pack Import/Export**: Save, load, and delete custom presets offline in `SharedPreferences`; import `.json` theme packs via file picker or paste dialog; copy, save as file (`CreateDocument`), or share `glassframe.theme.v1` JSON.
- **Shizuku / ADB Helper**: Detects whether Shizuku is installed and generates safe, reviewable `apply-glassframe.sh` & reset commands for system-wide `font_scale`, optional `wm density`, and `policy_control` immersive bar mode.

## Android Scope Note

- **Works out-of-the-box (no root):** In-app System UI studio, local `.ttf`/`.otf` font import, offline presets, JSON import/export, Quick Settings tile, and floating transparent edge frames via *Display over other apps* (`SYSTEM_ALERT_WINDOW`).
- **Shizuku / ADB:** Optional system-wide font scale, display density, and immersive bar settings via the generated helper script.
- **Root / OEM Theme Engine:** Overwriting the OS-level `SystemUI.apk` or forcing global font overrides across third-party apps.

## Build

```bash
gradle assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
