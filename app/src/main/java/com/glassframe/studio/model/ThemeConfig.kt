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

enum class SystemThemeStyle(val styleKey: String, val label: String) {
    MONOCHROMATIC("MONOCHROMATIC", "Glass Mono"),
    SPRITZ("SPRITZ", "Soft Frost"),
    TONAL_SPOT("TONAL_SPOT", "iOS Blue"),
    VIBRANT("VIBRANT", "Liquid Vivid"),
    EXPRESSIVE("EXPRESSIVE", "Prism")
}

enum class IconStyle(val label: String, val description: String) {
    LIQUID_GLASS("Liquid Glass", "Squircle glass frame with specular rim over icon"),
    MONOCHROME_FROST("Mono Frost", "iOS 18-style frosted monochrome glass tile"),
    TINTED_GLASS("Tinted Dark", "Obsidian glass tile tinted with your accent color"),
    WIREFRAME_CLEAR("Clear Rim", "100% transparent glass border around icon"),
    ORIGINAL("Original", "Unmodified icon pack or system icon")
}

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
    val accentHex: String = "#0A84FF",
    val animationScale: Float = 0.85f,
    val systemThemeStyle: SystemThemeStyle = SystemThemeStyle.SPRITZ,
    val systemDarkMode: Boolean = true
)

data class IconPackConfig(
    val iconPackPackage: String? = null,
    val iconPackName: String = "System Icons",
    val iconStyle: IconStyle = IconStyle.LIQUID_GLASS,
    val iconCornerDp: Float = 16f,
    val iconSizeDp: Float = 56f,
    val gridColumns: Int = 4,
    val showLabels: Boolean = true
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
    val edgeHandleEnabled: Boolean = true,
    val edgeHandleRightSide: Boolean = true,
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
    val icons: IconPackConfig = IconPackConfig(),
    val typography: TypographyConfig = TypographyConfig(),
    val frame: TransparencyFrameConfig = TransparencyFrameConfig()
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("schema", "glassframe.theme.v3")
            put("systemUi", JSONObject().apply {
                put("previewScreen", systemUi.previewScreen.name)
                put("wallpaper", systemUi.wallpaper.name)
                put("clockPosition", systemUi.clockPosition.name)
                put("batteryStyle", systemUi.batteryStyle.name)
                put("navBarStyle", systemUi.navBarStyle.name)
                put("qsColumns", systemUi.qsColumns)
                put("statusBarHeightDp", systemUi.statusBarHeightDp.toDouble())
                put("accentHex", systemUi.accentHex)
                put("animationScale", systemUi.animationScale.toDouble())
                put("systemThemeStyle", systemUi.systemThemeStyle.name)
                put("systemDarkMode", systemUi.systemDarkMode)
            })
            put("icons", JSONObject().apply {
                put("iconPackPackage", icons.iconPackPackage ?: JSONObject.NULL)
                put("iconPackName", icons.iconPackName)
                put("iconStyle", icons.iconStyle.name)
                put("iconCornerDp", icons.iconCornerDp.toDouble())
                put("iconSizeDp", icons.iconSizeDp.toDouble())
                put("gridColumns", icons.gridColumns)
                put("showLabels", icons.showLabels)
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
                put("edgeHandleEnabled", frame.edgeHandleEnabled)
                put("edgeHandleRightSide", frame.edgeHandleRightSide)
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
            val ic = root.optJSONObject("icons") ?: JSONObject()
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
                    accentHex = s.optString("accentHex", "#0A84FF"),
                    animationScale = s.optDouble("animationScale", 0.85).toFloat().coerceIn(0.0f, 1.5f),
                    systemThemeStyle = enumOrDefault(s.optString("systemThemeStyle"), SystemThemeStyle.SPRITZ),
                    systemDarkMode = s.optBoolean("systemDarkMode", true)
                ),
                icons = IconPackConfig(
                    iconPackPackage = ic.optString("iconPackPackage").takeIf { it.isNotBlank() && it != "null" },
                    iconPackName = ic.optString("iconPackName", "System Icons"),
                    iconStyle = enumOrDefault(ic.optString("iconStyle"), IconStyle.LIQUID_GLASS),
                    iconCornerDp = ic.optDouble("iconCornerDp", 16.0).toFloat().coerceIn(4f, 30f),
                    iconSizeDp = ic.optDouble("iconSizeDp", 56.0).toFloat().coerceIn(42f, 70f),
                    gridColumns = ic.optInt("gridColumns", 4).coerceIn(3, 5),
                    showLabels = ic.optBoolean("showLabels", true)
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
                    edgeHandleEnabled = f.optBoolean("edgeHandleEnabled", true),
                    edgeHandleRightSide = f.optBoolean("edgeHandleRightSide", true),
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
            systemUi = SystemUiConfig(previewScreen = PreviewScreen.QS, wallpaper = WallpaperStyle.AURORA, accentHex = "#0A84FF"),
            icons = IconPackConfig(iconStyle = IconStyle.LIQUID_GLASS),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_FROSTED_LIGHT)
        )
    ),
    ThemePreset(
        id = "ios_dark",
        name = "iOS Dark Tinted",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(previewScreen = PreviewScreen.SHADE, wallpaper = WallpaperStyle.OBSIDIAN, batteryStyle = BatteryStyle.ICON, accentHex = "#64D2FF"),
            icons = IconPackConfig(iconStyle = IconStyle.TINTED_GLASS),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_FROSTED_DARK)
        )
    ),
    ThemePreset(
        id = "mono_frost",
        name = "iOS Mono Clear",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(wallpaper = WallpaperStyle.OBSIDIAN, accentHex = "#FFFFFF"),
            icons = IconPackConfig(iconStyle = IconStyle.MONOCHROME_FROST),
            frame = TransparencyFrameConfig().withMaterial(GlassMaterial.IOS_LIQUID_CLEAR)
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
            icons = IconPackConfig(iconStyle = IconStyle.WIREFRAME_CLEAR),
            typography = TypographyConfig(fontId = BuiltinFontOption.MONO.id, fontScalePercent = 94f, letterSpacingEm = 0.04f),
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
    )
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF0A84FF)): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
