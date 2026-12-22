package com.glassframe.studio.util

import android.content.Context
import android.content.pm.PackageManager
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.ThemeConfig
import java.util.Locale

/**
 * Generates safe, reviewable ADB / Shizuku shell scripts for optional OS-wide tweaks
 * that stock Android restricts for ordinary apps.
 */
object AdbHelperGenerator {

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun isShizukuInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.GET_ACTIVITIES)
            true
        }.getOrDefault(false)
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
            appendLine("appops set com.glassframe.studio SYSTEM_ALERT_WINDOW allow")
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
