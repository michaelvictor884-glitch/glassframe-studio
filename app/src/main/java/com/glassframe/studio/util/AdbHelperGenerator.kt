package com.glassframe.studio.util

import android.content.Context
import android.content.pm.PackageManager
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.ThemeConfig
import java.util.Locale

/**
 * Generates safe, reviewable ADB / Shizuku commands for:
 *  1) Installing GlassFrame Studio onto a phone with permissions granted.
 *  2) Applying optional OS-wide font scale, display density, and immersive bars.
 */
object AdbHelperGenerator {

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val PACKAGE_NAME = "com.glassframe.studio"
    const val APK_FILE_NAME = "GlassFrame-Studio-v0.1.0-debug.apk"
    const val DRIVE_DOWNLOAD_URL = "https://drive.google.com/uc?export=download&id=1O0FjV0cZBNFBq4Z79kHfEnNLuQzNqupy"

    fun isShizukuInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.GET_ACTIVITIES)
            true
        }.getOrDefault(false)
    }

    /**
     * One-line PC/Mac ADB command: installs APK, grants overlay permission, and launches app.
     */
    fun buildAdbInstallCommand(apkPath: String = APK_FILE_NAME): String {
        return "adb install -r -g \"$apkPath\" && adb shell appops set $PACKAGE_NAME SYSTEM_ALERT_WINDOW allow && adb shell am start -n $PACKAGE_NAME/.MainActivity"
    }

    /**
     * On-phone Shizuku / Termux (rish) install command using the APK inside Downloads.
     */
    fun buildPhoneShellInstallCommand(apkPath: String = "/sdcard/Download/$APK_FILE_NAME"): String {
        return "pm install -r -g \"$apkPath\" && appops set $PACKAGE_NAME SYSTEM_ALERT_WINDOW allow && am start -n $PACKAGE_NAME/.MainActivity"
    }

    fun buildInstallScript(): String {
        return """
            #!/usr/bin/env sh
            # GlassFrame Studio — Phone Install Script (PC/Mac via USB or Wireless ADB)
            APK="${'$'}{1:-$APK_FILE_NAME}"
            echo "Installing ${'$'}APK onto connected Android device..."
            adb install -r -g "${'$'}APK" || exit 1
            echo "Granting overlay permission (Display over other apps)..."
            adb shell appops set $PACKAGE_NAME SYSTEM_ALERT_WINDOW allow
            echo "Launching GlassFrame Studio..."
            adb shell am start -n $PACKAGE_NAME/.MainActivity
        """.trimIndent()
    }

    fun buildApplyScript(
        config: ThemeConfig,
        displayDensityOverride: Int? = null
    ): String {
        val fontScale = String.format(Locale.US, "%.2f", (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.3f))
        val immersiveValue = when (config.systemUi.navBarStyle) {
            NavBarStyle.HIDDEN -> "immersive.full=*"
            NavBarStyle.DOCK -> "immersive.navigation=*"
            NavBarStyle.PILL, NavBarStyle.BUTTONS -> "null"
        }

        return buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# GlassFrame Studio — ADB / Shizuku Helper Script")
            appendLine("# Review each line before running. No root required (works via adb shell or Shizuku/rish).")
            appendLine()
            appendLine("# 1. System-wide font scale (${config.typography.fontScalePercent.toInt()}%)")
            appendLine("settings put system font_scale $fontScale")
            appendLine()
            if (displayDensityOverride != null) {
                appendLine("# 2. Optional display density override (dpi)")
                appendLine("wm density $displayDensityOverride")
                appendLine()
            } else {
                appendLine("# 2. Optional display density override (uncomment & adjust if desired)")
                appendLine("# wm density 420")
                appendLine()
            }
            appendLine("# 3. Immersive bar mode (matches nav style: ${config.systemUi.navBarStyle.label})")
            if (immersiveValue == "null") {
                appendLine("settings delete global policy_control")
            } else {
                appendLine("settings put global policy_control \"$immersiveValue\"")
            }
            appendLine()
            appendLine("# 4. Keep GlassFrame Studio overlay permission granted")
            appendLine("appops set $PACKAGE_NAME SYSTEM_ALERT_WINDOW allow")
        }.trimEnd()
    }

    fun buildResetScript(): String {
        return """
            #!/system/bin/sh
            # GlassFrame Studio — Reset System UI Tweaks to Android Defaults
            settings put system font_scale 1.0
            wm density reset
            settings delete global policy_control
        """.trimIndent()
    }
}
