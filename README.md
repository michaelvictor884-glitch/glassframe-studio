# GlassFrame OS (Android v0.3.0-liquid-os)

A complete **iPhone Liquid Glass Android replacement suite** built with **Kotlin + Jetpack Compose (Material 3)** — combining a registered **Default Home OS Launcher**, **Icon Pack Engine**, **Liquid Glass Control Center & Live Notification Shade**, **Liquid Glass Settings Hub**, **Android 12–16 system-wide Monet palette injection via Shizuku**, and a **Magisk / KernelSU module `.zip` exporter** for rooted devices.

## What's Inside

1. **Liquid Glass Control Center, Notification Shade & Settings Hub (`GlassControlCenterActivity` + `GlassNotificationListener`)**:
   - Opens over **any app** via the sleek translucent **Edge Handle Trigger** (`FrameOverlayService`), the Home OS header, or Studio.
   - **Real device controls:** Brightness slider (`WRITE_SETTINGS`), Media & Ring volume sliders (`AudioManager`), Flashlight / Torch (`CameraManager`), Auto-Rotate, Screen Timeout, Dark Mode (`cmd uimode night`), and Shizuku `svc wifi/data/bluetooth` toggles.
   - **Live real notifications:** Streams active Android notifications (`NotificationListenerService`) with tap-to-open, dismiss, and Clear All.
2. **Registered Default Home Launcher (`GlassHomeActivity`)**:
   - Registers under Android **Settings → Default Apps → Home App** (`RoleManager.ROLE_HOME`).
   - Full-screen iPhone Liquid Glass home screen with live clock/battery header, Spotlight search, customizable app grid, and floating glass dock.
3. **Real Icon Pack Engine (`IconPackManager`)**:
   - Discovers installed ADW / Nova / Apex / Go Launcher icon packs (`appfilter.xml`) and applies them across your phone's launcher plus built-in **Liquid Glass**, **Mono Frost**, **Tinted Dark**, and **Clear Rim** icon masks.
4. **System-Wide Android 12–16 Palette Injection (`ShizukuManager`)**:
   - Applies `theme_customization_overlay_packages` (`MONOCHROMATIC`, `SPRITZ`, `TONAL_SPOT`, `VIBRANT`, `EXPRESSIVE`) + dark mode + `font_scale` + `wm density` + immersive bars + animation speed across Android's **real Settings app, Quick Settings, Notification Shade, and Material You apps**.
5. **Root Magisk / KernelSU Module Exporter (`MagiskModuleExporter`)**:
   - Exports `GlassFrame-LiquidOS-Magisk.zip` (`module.prop`, `customize.sh`, `service.sh`, `theme-spec.json`, `RRO_GUIDE.md`) to apply the theme on boot and serve as a base for custom signed `SystemUI`/`Settings` RRO overlays on rooted phones.

## Honest Android Security Scope

- **Non-rooted Android (Role + Permissions + Shizuku `uid 2000`):** Replaces your Home OS Launcher, all launcher app icons/packs, Control Center + live notifications, Settings hub, edge handle & glass overlay, **and** applies Android 12–16's system-wide Monet palette/font/density/dark mode inside the real Settings & SystemUI apps.
- **Rooted Android (Magisk / KernelSU / APatch):** Required to modify read-only `/system/priv-app/SystemUI` or `/system_ext/priv-app/Settings` APKs with custom compiled RRO blur XML overlays. No standard APK or Shizuku `uid 2000` shell can rewrite verified system partitions or arbitrary third-party apps' internal windows.

## Build

```bash
gradle assembleDebug
```
