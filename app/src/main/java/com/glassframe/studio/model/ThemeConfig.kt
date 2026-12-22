package com.glassframe.studio.model

import androidx.compose.ui.graphics.Color
import org.json.JSONObject

enum class ClockPosition(val label: String) { LEFT("Left"), CENTER("Mid"), RIGHT("Right") }
enum class BatteryStyle(val label: String) { PILL("Pill"), ICON("Icon"), RING("Ring") }
enum class NavBarStyle(val label: String) { PILL("Pill"), BUTTONS("3-Btn"), DOCK("Dock"), HIDDEN("Hidden") }
enum class PreviewScreen(val label: String) { SHADE("Control"), QS("Quick Set"), LOCK("Lock"), APP("App") }
enum class WallpaperStyle(val label: String, val isLight: Boolean) {
    AURORA("iOS Mesh", false),
    OBSIDIAN("Titanium", false),
    DAYLIGHT("Daylight", true),
    SUNSET("Sunset", false),
    EMERALD("Emerald", false),
    CHECKER("Alpha", false)
}

/**
 * Authentic iPhone (iOS) glass material presets using layered translucency,
 * specular hairline rim highlights, and background blur.
 */
enum class GlassMaterial(
    val label: String,
    val defaultOpacity: Float,
    val defaultBlurDp: Float,
    val defaultSpecularRim: Float,
    val defaultSheen: Float,
    val defaultCornerDp: Float,
    val defaultTintHex: String,
    val defaultBorderWidthDp: Float
) {
    IOS_LIQUID_CLEAR(
        label = "iOS Liquid",
        defaultOpacity = 10f,
        defaultBlurDp = 24f,
        defaultSpecularRim = 68f,
        defaultSheen = 34f,
        defaultCornerDp = 26f,
        defaultTintHex = "#FFFFFF",
        defaultBorderWidthDp = 1.0f
    ),
    IOS_FROSTED_LIGHT(
        label = "iOS Frost",
        defaultOpacity = 26f,
        defaultBlurDp = 28f,
        defaultSpecularRim = 58f,
        defaultSheen = 28f,
        defaultCornerDp = 24f,
        defaultTintHex = "#F5F7FF",
        defaultBorderWidthDp = 0.8f
    ),
    IOS_FROSTED_DARK(
        label = "iOS Dark",
        defaultOpacity = 42f,
        defaultBlurDp = 28f,
        defaultSpecularRim = 38f,
        defaultSheen = 18f,
        defaultCornerDp = 24f,
        defaultTintHex = "#1C1C1E",
        defaultBorderWidthDp = 0.8f
    ),
    IOS_THIN(
        label = "iOS Thin",
        defaultOpacity = 16f,
        defaultBlurDp = 18f,
        defaultSpecularRim = 48f,
        defaultSheen = 22f,
        defaultCornerDp = 22f,
        defaultTintHex = "#FFFFFF",
        defaultBorderWidthDp = 0.7f
    ),
    CUSTOM(
        label = "Custom",
        defaultOpacity = 18f,
        defaultBlurDp = 20f,
        defaultSpecularRim = 50f,
        defaultSheen = 24f,
        defaultCornerDp = 24f,
        defaultTintHex = "#FFFFFF",
        defaultBorderWidthDp = 1.0f
    )
}

enum class BuiltinFontOption(val id: String, val label: String, val sample: String) {
    SANS("sans", "SF-Style Sans", "Clean modern iOS UI"),
    SERIF("serif", "Editorial Serif", "Classic luxury clock"),
    MONO("mono", "Technical Mono", "HUD 14:26 [94%]"),
    CURSIVE("cursive", "Display Script", "Expressive lock style"),
    DEFAULT("default", "System Default", "Device native font")
}

data class SystemUiConfig(
    val previewScreen: PreviewScreen = PreviewScreen.SHADE,
    val wallpaper: WallpaperStyle = WallpaperStyle.AURORA,
    val clockPosition: ClockPosition = ClockPosition.LEFT,
    val batteryStyle: BatteryStyle = BatteryStyle.PILL,
    val navBarStyle: NavBarStyle = NavBarStyle.PILL,
    val qsColumns: Int = 2,
    val statusBarHeightDp: Float = 34f,
    val accentHex: String = "#0A84FF"
)

data class TypographyConfig(
    val fontId: String = BuiltinFontOption.SANS.id,
    val customFontName: String? = null,
    val customFontPath: String? = null,
    val fontScalePercent: Float = 100f,
    val fontWeight: Int = 500,
    val letterSpacingEm: Float = -0.01f,
    val lineHeightRatio: Float = 1.32f
)

data class TransparencyFrameConfig(
    val material: GlassMaterial = GlassMaterial.IOS_LIQUID_CLEAR,
    val fullTransparencyMode: Boolean = false,
    val overlayEdgeEnabled: Boolean = true,
    val overlayBlurEnabled: Boolean = true,
    val panelOpacityPercent: Float = 10f,
    val blurRadiusDp: Float = 24f,
    val borderOpacityPercent: Float = 68f,
    val specularRimPercent: Float = 68f,
    val refractionSheenPercent: Float = 34f,
    val borderWidthDp: Float = 1.0f,
    val cornerRadiusDp: Float = 26f,
    val edgeInsetDp: Float = 6f,
    val tintHex: String = "#FFFFFF"
) {
    fun withMaterial(next: GlassMaterial): TransparencyFrameConfig {
        if (next == GlassMaterial.CUSTOM) return copy(material = next)
        return copy(
            material = next,
            fullTransparencyMode = false,
            panelOpacityPercent = next.defaultOpacity,
            blurRadiusDp = next.defaultBlurDp,
            borderOpacityPercent = next.defaultSpecularRim,
            specularRimPercent = next.defaultSpecularRim,
            refractionSheenPercent = next.defaultSheen,
            cornerRadiusDp = next.defaultCornerDp,
            tintHex = next.defaultTintHex,
            borderWidthDp = next.defaultBorderWidthDp
        )
    }
}

data class ThemeConfig(
    val systemUi: SystemUiConfig = SystemUiConfig(),
    val typography: TypographyConfig = TypographyConfig(),
    val frame: TransparencyFrameConfig = TransparencyFrameConfig()
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("schema", "glassframe.theme.v2")
            put("systemUi", JSONObject().apply {
                put("previewScreen", systemUi.previewScreen.name)
                put("wallpaper", systemUi.wallpaper.name)
                put("clockPosition", systemUi.clockPosition.name)
                put("batteryStyle", systemUi.batteryStyle.name)
                put("navBarStyle", systemUi.navBarStyle.name)
                put("qsColumns", systemUi.qsColumns)
                put("statusBarHeightDp", systemUi.statusBarHeightDp.toDouble())
                put("accentHex", systemUi.accentHex)
            })
            put("typography", JSONObject().apply {
                put("fontId", typography.fontId)
                put("customFontName", typography.customFontName ?: JSONObject.NULL)
                put("customFontPath", typography.customFontPath ?: JSONObject.NULL)
                put("fontScalePercent", typography.fontScalePercent.toDouble())
                put("fontWeight", typography.fontWeight)
                put("letterSpacingEm", typography.letterSpacingEm.toDouble())
                put("lineHeightRatio", typography.lineHeightRatio.toDouble())
            })
            put("transparencyFrame", JSONObject().apply {
                put("material", frame.material.name)
                put("fullTransparencyMode", frame.fullTransparencyMode)
                put("overlayEdgeEnabled", frame.overlayEdgeEnabled)
                put("overlayBlurEnabled", frame.overlayBlurEnabled)
                put("panelOpacityPercent", frame.panelOpacityPercent.toDouble())
                put("blurRadiusDp", frame.blurRadiusDp.toDouble())
                put("borderOpacityPercent", frame.borderOpacityPercent.toDouble())
                put("specularRimPercent", frame.specularRimPercent.toDouble())
                put("refractionSheenPercent", frame.refractionSheenPercent.toDouble())
                put("borderWidthDp", frame.borderWidthDp.toDouble())
                put("cornerRadiusDp", frame.cornerRadiusDp.toDouble())
                put("edgeInsetDp", frame.edgeInsetDp.toDouble())
                put("tintHex", frame.tintHex)
            })
        }.toString(2)
    }

    companion object {
        fun fromJsonString(raw: String): ThemeConfig {
            val root = JSONObject(raw)
            val s = root.optJSONObject("systemUi") ?: JSONObject()
            val t = root.optJSONObject("typography") ?: JSONObject()
            val f = root.optJSONObject("transparencyFrame") ?: JSONObject()

            val borderAlpha = f.optDouble("borderOpacityPercent", 68.0).toFloat()
            return ThemeConfig(
                systemUi = SystemUiConfig(
                    previewScreen = enumOrDefault(s.optString("previewScreen"), PreviewScreen.SHADE),
                    wallpaper = enumOrDefault(s.optString("wallpaper"), WallpaperStyle.AURORA),
                    clockPosition = enumOrDefault(s.optString("clockPosition"), ClockPosition.LEFT),
                    batteryStyle = enumOrDefault(s.optString("batteryStyle"), BatteryStyle.PILL),
                    navBarStyle = enumOrDefault(s.optString("navBarStyle"), NavBarStyle.PILL),
                    qsColumns = s.optInt("qsColumns", 2).coerceIn(2, 3),
                    statusBarHeightDp = s.optDouble("statusBarHeightDp", 34.0).toFloat(),
                    accentHex = s.optString("accentHex", "#0A84FF")
                ),
                typography = TypographyConfig(
                    fontId = t.optString("fontId", BuiltinFontOption.SANS.id),
                    customFontName = t.optString("customFontName").takeIf { it.isNotBlank() && it != "null" },
                    customFontPath = t.optString("customFontPath").takeIf { it.isNotBlank() && it != "null" },
                    fontScalePercent = t.optDouble("fontScalePercent", 100.0).toFloat(),
                    fontWeight = t.optInt("fontWeight", 500),
                    letterSpacingEm = t.optDouble("letterSpacingEm", -0.01).toFloat(),
                    lineHeightRatio = t.optDouble("lineHeightRatio", 1.32).toFloat()
                ),
                frame = TransparencyFrameConfig(
                    material = enumOrDefault(f.optString("material"), GlassMaterial.IOS_LIQUID_CLEAR),
                    fullTransparencyMode = f.optBoolean("fullTransparencyMode", false),
                    overlayEdgeEnabled = f.optBoolean("overlayEdgeEnabled", true),
                    overlayBlurEnabled = f.optBoolean("overlayBlurEnabled", true),
                    panelOpacityPercent = f.optDouble("panelOpacityPercent", 10.0).toFloat(),
                    blurRadiusDp = f.optDouble("blurRadiusDp", 24.0).toFloat(),
                    borderOpacityPercent = borderAlpha,
                    specularRimPercent = f.optDouble("specularRimPercent", borderAlpha.toDouble()).toFloat(),
                    refractionSheenPercent = f.optDouble("refractionSheenPercent", 34.0).toFloat(),
                    borderWidthDp = f.optDouble("borderWidthDp", 1.0).toFloat(),
                    cornerRadiusDp = f.optDouble("cornerRadiusDp", 26.0).toFloat(),
                    edgeInsetDp = f.optDouble("edgeInsetDp", 6.0).toFloat(),
                    tintHex = f.optString("tintHex", "#FFFFFF")
                )
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T {
            return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
        }
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val config: ThemeConfig,
    val isBuiltIn: Boolean = false
)

val BuiltInPresets: List<ThemePreset> = listOf(
    ThemePreset(
        id = "ios_liquid",
        name = "iPhone Liquid Glass",
        isBuiltIn = true,
        config = ThemeConfig()
    ),
    ThemePreset(
        id = "ios_control",
        name = "iOS Control Frost",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(
                previewScreen = PreviewScreen.QS,
                wallpaper = WallpaperStyle.AURORA,
                accentHex = "#0A84FF"
            ),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_FROSTED_LIGHT)
        )
    ),
    ThemePreset(
        id = "ios_dark",
        name = "iOS Dark Vibrancy",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(
                previewScreen = PreviewScreen.SHADE,
                wallpaper = WallpaperStyle.OBSIDIAN,
                batteryStyle = BatteryStyle.ICON,
                accentHex = "#64D2FF"
            ),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_FROSTED_DARK)
        )
    ),
    ThemePreset(
        id = "wireframe",
        name = "Full Clear Rim",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(
                wallpaper = WallpaperStyle.CHECKER,
                clockPosition = ClockPosition.CENTER,
                batteryStyle = BatteryStyle.RING,
                navBarStyle = NavBarStyle.DOCK,
                qsColumns = 3,
                accentHex = "#38BDF8"
            ),
            typography = TypographyConfig(
                fontId = BuiltinFontOption.MONO.id,
                fontScalePercent = 94f,
                letterSpacingEm = 0.04f
            ),
            frame = TransparencyFrameConfig(
                material = GlassMaterial.CUSTOM,
                fullTransparencyMode = true,
                overlayEdgeEnabled = true,
                overlayBlurEnabled = false,
                panelOpacityPercent = 0f,
                blurRadiusDp = 0f,
                borderOpacityPercent = 88f,
                specularRimPercent = 88f,
                refractionSheenPercent = 20f,
                borderWidthDp = 1.2f,
                cornerRadiusDp = 24f,
                tintHex = "#FFFFFF"
            )
        )
    ),
    ThemePreset(
        id = "daylight",
        name = "Daylight Serif",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(
                previewScreen = PreviewScreen.LOCK,
                wallpaper = WallpaperStyle.DAYLIGHT,
                clockPosition = ClockPosition.CENTER,
                navBarStyle = NavBarStyle.HIDDEN,
                accentHex = "#007AFF"
            ),
            typography = TypographyConfig(
                fontId = BuiltinFontOption.SERIF.id,
                fontScalePercent = 106f
            ),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_FROSTED_LIGHT)
        )
    )
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF0A84FF)): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
