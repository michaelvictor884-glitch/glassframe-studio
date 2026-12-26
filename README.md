# GlassFrame OS (Android v0.2.0)

An offline-first **Android Default Home Screen / Launcher (`CATEGORY_HOME`)**, **Icon Pack Engine**, **iPhone Liquid Glass Studio**, **Custom Font Importer**, and **Shizuku OS Shell Controller** built with **Kotlin + Jetpack Compose (Material 3)**.

## Features

- **Registered Default Home Launcher (`GlassHomeActivity`)**: Appears in Android **Settings → Default Apps → Home App** (`RoleManager.ROLE_HOME`). Every time you press Home, your phone launches GlassFrame's full-screen iPhone Liquid Glass shell with live clock/battery header, instant Spotlight search across all installed apps, customizable app grid, and floating glass dock.
- **Real Icon Pack Engine (`IconPackManager`)**: Automatically detects installed third-party Android icon packs (ADW / Nova / Apex / Go Launcher formats), parses `res/xml/appfilter.xml`, and renders real app icons with your selected pack — plus built-in **Liquid Glass**, **Mono Frost**, **Tinted Dark**, and **Clear Rim** icon masks.
- **Direct Shizuku 13.1.5 Integration (`ShizukuManager` + `ShellUserService`)**: Connects via Shizuku's official AIDL `UserService` API to run OS shell commands right inside the app:
  - Set `GlassHomeActivity` as default Home OS launcher (`cmd package set-home-activity`)
  - Grant `WRITE_SECURE_SETTINGS` and `SYSTEM_ALERT_WINDOW`
  - Apply system-wide `font_scale`, optional `wm density`, `policy_control` immersive bars, and animation scales
  - 1-tap rollback to stock Android defaults
- **iPhone Liquid Glass Transparency**: `iOS Liquid`, `iOS Frost`, `iOS Dark`, `iOS Thin`, and `Custom` materials with diagonal specular hairline rims, top-edge refraction sheen, squircle radii, and optional Android 12+ hardware cross-window blur (`FLAG_BLUR_BEHIND`).
- **Quick Settings Tile (`FrameOverlayTileService`)** & **Install to Phone Commands**.

## Honest Android Security Scope

- **Supported without Root (`Role` + Shizuku `uid 2000`):** Full replacement of your **Home Screen OS Launcher**, **all app icons** (third-party icon packs + Liquid Glass styling), floating glass overlay, global `font_scale`, display density, immersive bar flags, and animation speeds.
- **Requires True Root (Magisk / KernelSU):** Overwriting read-only `/system/priv-app/SystemUI` APK firmware files. Shizuku provides `shell` (`uid 2000`) privileges, not `root` (`uid 0`) — unless your phone is already rooted and Shizuku was started with root.

## Build

```bash
gradle assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
