package com.glassframe.studio.util

import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.ThemeConfig
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports a real installable Magisk / KernelSU / APatch module (.zip) for ROOTED devices
 * that applies the user's Liquid Glass palette, font scale, dark mode, animations, and
 * SystemUI/Settings theming at boot via Monet/theme_customization_overlay_packages.
 */
object MagiskModuleExporter {

    fun writeModuleZip(
        output: OutputStream,
        config: ThemeConfig,
        densityDpi: Int? = null
    ) {
        val accentHex = config.systemUi.accentHex.removePrefix("#").uppercase(Locale.US).padStart(6, '0').takeLast(6)
        val paletteJson = """{"android.theme.customization.color_source":"preset","android.theme.customization.system_palette":"$accentHex","android.theme.customization.accent_color":"$accentHex","android.theme.customization.theme_style":"${config.systemUi.systemThemeStyle.styleKey}"}"""
        val fontScale = String.format(Locale.US, "%.2f", (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.3f))
        val animScale = String.format(Locale.US, "%.2f", config.systemUi.animationScale.coerceIn(0f, 1.5f))
        val nightMode = if (config.systemUi.systemDarkMode) "yes" else "no"
        val immersiveValue = when (config.systemUi.navBarStyle) {
            NavBarStyle.HIDDEN -> "immersive.full=*"
            NavBarStyle.DOCK -> "immersive.navigation=*"
            NavBarStyle.PILL, NavBarStyle.BUTTONS -> "null"
        }

        val moduleProp = """
            id=glassframe_liquid_os
            name=GlassFrame Liquid Glass OS Theme
            version=v0.3.0
            versionCode=3
            author=GlassFrame Studio
            description=System-wide iPhone Liquid Glass palette (${config.systemUi.systemThemeStyle.label}), accent #$accentHex, font scale ${config.typography.fontScalePercent.toInt()}%, dark mode, and animation speed for Magisk/KernelSU/APatch.
        """.trimIndent() + "\n"

        val customizeSh = """
            #!/system/bin/sh
            ui_print "********************************************"
            ui_print "  GlassFrame Liquid Glass OS Theme v0.3.0"
            ui_print "  Palette: ${config.systemUi.systemThemeStyle.label} (#$accentHex)"
            ui_print "  Material: ${config.frame.material.label}"
            ui_print "********************************************"
        """.trimIndent() + "\n"

        val serviceSh = buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# Wait until Android boot completes")
            appendLine("while [ \"\$(getprop sys.boot_completed)\" != \"1\" ]; do sleep 2; done")
            appendLine("sleep 3")
            appendLine()
            appendLine("# Apply real system-wide Settings & SystemUI Monet palette (Android 12+)")
            appendLine("settings put secure theme_customization_overlay_packages '$paletteJson'")
            appendLine()
            appendLine("# Apply dark mode, font scale, and animation speeds")
            appendLine("cmd uimode night $nightMode")
            appendLine("settings put system font_scale $fontScale")
            appendLine("settings put global window_animation_scale $animScale")
            appendLine("settings put global transition_animation_scale $animScale")
            appendLine("settings put global animator_duration_scale $animScale")
            if (densityDpi != null) {
                appendLine("wm density $densityDpi")
            }
            if (immersiveValue == "null") {
                appendLine("settings delete global policy_control")
            } else {
                appendLine("settings put global policy_control \"$immersiveValue\"")
            }
            appendLine()
            appendLine("# Keep GlassFrame OS Home launcher and permissions active")
            appendLine("pm grant com.glassframe.studio android.permission.WRITE_SECURE_SETTINGS 2>/dev/null || true")
            appendLine("appops set com.glassframe.studio SYSTEM_ALERT_WINDOW allow 2>/dev/null || true")
        }

        val guideMd = """
            # GlassFrame Liquid Glass Magisk / KernelSU Module

            This module automatically applies your chosen GlassFrame theme system-wide on every boot:
            - **SystemUI & Settings Palette:** `theme_customization_overlay_packages` (`${config.systemUi.systemThemeStyle.styleKey}`, `#$accentHex`)
            - **Dark Mode:** `$nightMode`
            - **Global Font Scale:** `$fontScale`
            - **Animation Speed:** `$animScale`

            ## Adding Compiled SystemUI / Settings RRO Overlays (Optional, Advanced)
            Compiled `.apk` RRO overlays depend on your exact OEM Android version (`ro.build.version.release`).
            To add translucent XML overlays for `com.android.systemui` or `com.android.settings`:
            1. Place your signed RRO APK inside `system/product/overlay/` in this zip.
            2. Reflash via **Magisk / KernelSU / APatch** and reboot.
        """.trimIndent() + "\n"

        ZipOutputStream(output).use { zip ->
            fun addText(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addText("module.prop", moduleProp)
            addText("customize.sh", customizeSh)
            addText("service.sh", serviceSh)
            addText("theme-spec.json", config.toJsonString() + "\n")
            addText("RRO_GUIDE.md", guideMd)
        }
    }
}
