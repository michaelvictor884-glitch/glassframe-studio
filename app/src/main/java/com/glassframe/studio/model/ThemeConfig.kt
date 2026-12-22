package com.glassframe.studio.model

import androidx.compose.ui.graphics.Color
import org.json.JSONObject

enum class ClockPosition(val label: String) { LEFT("Left"), CENTER("Mid"), RIGHT("Right") }
enum class BatteryStyle(val label: String) { PILL("Pill"), ICON("Icon"), RING("Ring") }
enum class NavBarStyle(val label: String) { PILL("Pill"), BUTTONS("3-Btn"), DOCK("Dock"), HIDDEN("Hidden") }
enum class PreviewScreen(val label: String) { SHADE("Shade"), QS("Quick Set"), LOCK("Lock"), APP("App") }
enum class WallpaperStyle(val label: String, val isLight: Boolean) {
    AURORA("Aurora", false),
    OBSIDIAN("Obsidian", false),
    DAYLIGHT("Daylight", true),
    SUNSET("Sunset", false),
    EMERALD("Emerald", false),
    CHECKER("Alpha", false)
}

enum class BuiltinFontOption(val id: String, val label: String, val sample: String) {
    SANS("sans", "Geometric Sans", "Clean Android UI"),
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
    val accentHex: String = "#38BDF8"
)

data class TypographyConfig(
    val fontId: String = BuiltinFontOption.SANS.id,
    val customFontName: String? = null,
    val customFontPath: String? = null,
    val fontScalePercent: Float = 100f,
    val fontWeight: Int = 500,
    val letterSpacingEm: Float = 0f,
    val lineHeightRatio: Float = 1.35f
)

data class TransparencyFrameConfig(
    val fullTransparencyMode: Boolean = false,
    val overlayEdgeEnabled: Boolean = true,
    val panelOpacityPercent: Float = 18f,
    val blurRadiusDp: Float = 14f,
    val borderOpacityPercent: Float = 38f,
    val borderWidthDp: Float = 1f,
    val cornerRadiusDp: Float = 20f,
    val edgeInsetDp: Float = 6f,
    val tintHex: String = "#FFFFFF"
)

data class ThemeConfig(
    val systemUi: SystemUiConfig = SystemUiConfig(),
    val typography: TypographyConfig = TypographyConfig(),
    val frame: TransparencyFrameConfig = TransparencyFrameConfig()
) {
    fun toJsonString(): String {
        return JSONObject().apply {
            put("schema", "glassframe.theme.v1")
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
                put("fullTransparencyMode", frame.fullTransparencyMode)
                put("overlayEdgeEnabled", frame.overlayEdgeEnabled)
                put("panelOpacityPercent", frame.panelOpacityPercent.toDouble())
                put("blurRadiusDp", frame.blurRadiusDp.toDouble())
                put("borderOpacityPercent", frame.borderOpacityPercent.toDouble())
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

            return ThemeConfig(
                systemUi = SystemUiConfig(
                    previewScreen = enumOrDefault(s.optString("previewScreen"), PreviewScreen.SHADE),
                    wallpaper = enumOrDefault(s.optString("wallpaper"), WallpaperStyle.AURORA),
                    clockPosition = enumOrDefault(s.optString("clockPosition"), ClockPosition.LEFT),
                    batteryStyle = enumOrDefault(s.optString("batteryStyle"), BatteryStyle.PILL),
                    navBarStyle = enumOrDefault(s.optString("navBarStyle"), NavBarStyle.PILL),
                    qsColumns = s.optInt("qsColumns", 2).coerceIn(2, 3),
                    statusBarHeightDp = s.optDouble("statusBarHeightDp", 34.0).toFloat(),
                    accentHex = s.optString("accentHex", "#38BDF8")
                ),
                typography = TypographyConfig(
                    fontId = t.optString("fontId", BuiltinFontOption.SANS.id),
                    customFontName = t.optString("customFontName").takeIf { it.isNotBlank() && it != "null" },
                    customFontPath = t.optString("customFontPath").takeIf { it.isNotBlank() && it != "null" },
                    fontScalePercent = t.optDouble("fontScalePercent", 100.0).toFloat(),
                    fontWeight = t.optInt("fontWeight", 500),
                    letterSpacingEm = t.optDouble("letterSpacingEm", 0.0).toFloat(),
                    lineHeightRatio = t.optDouble("lineHeightRatio", 1.35).toFloat()
                ),
                frame = TransparencyFrameConfig(
                    fullTransparencyMode = f.optBoolean("fullTransparencyMode", false),
                    overlayEdgeEnabled = f.optBoolean("overlayEdgeEnabled", true),
                    panelOpacityPercent = f.optDouble("panelOpacityPercent", 18.0).toFloat(),
                    blurRadiusDp = f.optDouble("blurRadiusDp", 14.0).toFloat(),
                    borderOpacityPercent = f.optDouble("borderOpacityPercent", 38.0).toFloat(),
                    borderWidthDp = f.optDouble("borderWidthDp", 1.0).toFloat(),
                    cornerRadiusDp = f.optDouble("cornerRadiusDp", 20.0).toFloat(),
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
        id = "crystal",
        name = "Crystal Glass",
        isBuiltIn = true,
        config = ThemeConfig()
    ),
    ThemePreset(
        id = "wireframe",
        name = "Full Wireframe",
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
                fullTransparencyMode = true,
                overlayEdgeEnabled = true,
                panelOpacityPercent = 0f,
                blurRadiusDp = 0f,
                borderOpacityPercent = 88f,
                borderWidthDp = 1.2f,
                cornerRadiusDp = 14f,
                tintHex = "#38BDF8"
            )
        )
    ),
    ThemePreset(
        id = "obsidian",
        name = "Obsidian Frost",
        isBuiltIn = true,
        config = ThemeConfig(
            systemUi = SystemUiConfig(
                previewScreen = PreviewScreen.QS,
                wallpaper = WallpaperStyle.OBSIDIAN,
                batteryStyle = BatteryStyle.ICON,
                accentHex = "#A78BFA"
            ),
            frame = TransparencyFrameConfig(
                fullTransparencyMode = false,
                panelOpacityPercent = 44f,
                blurRadiusDp = 22f,
                borderOpacityPercent = 24f,
                cornerRadiusDp = 24f,
                tintHex = "#090D16"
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
                accentHex = "#7C3AED"
            ),
            typography = TypographyConfig(
                fontId = BuiltinFontOption.SERIF.id,
                fontScalePercent = 106f
            ),
            frame = TransparencyFrameConfig(
                fullTransparencyMode = false,
                overlayEdgeEnabled = false,
                panelOpacityPercent = 36f,
                blurRadiusDp = 16f,
                borderOpacityPercent = 58f,
                cornerRadiusDp = 22f,
                tintHex = "#FFFFFF"
            )
        )
    )
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF38BDF8)): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}
