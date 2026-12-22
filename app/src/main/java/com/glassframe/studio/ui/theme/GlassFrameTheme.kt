package com.glassframe.studio.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.glassframe.studio.model.BuiltinFontOption
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.TypographyConfig
import com.glassframe.studio.model.parseHexColor
import java.io.File

@Composable
fun rememberActiveFontFamily(typography: TypographyConfig): FontFamily {
    return remember(typography.fontId, typography.customFontPath) {
        if (typography.fontId == "custom" && !typography.customFontPath.isNullOrBlank()) {
            val file = File(typography.customFontPath)
            if (file.exists()) {
                return@remember runCatching { FontFamily(Typeface.createFromFile(file)) }
                    .getOrDefault(FontFamily.SansSerif)
            }
        }
        when (typography.fontId) {
            BuiltinFontOption.SERIF.id -> FontFamily.Serif
            BuiltinFontOption.MONO.id -> FontFamily.Monospace
            BuiltinFontOption.CURSIVE.id -> FontFamily.Cursive
            BuiltinFontOption.DEFAULT.id -> FontFamily.Default
            else -> FontFamily.SansSerif
        }
    }
}

@Composable
fun GlassFrameTheme(
    config: ThemeConfig,
    content: @Composable () -> Unit
) {
    val accent = parseHexColor(config.systemUi.accentHex)
    val fontFamily = rememberActiveFontFamily(config.typography)
    val scale = (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.25f)
    val weight = FontWeight(config.typography.fontWeight.coerceIn(300, 800))
    val letterSpacing = config.typography.letterSpacingEm.em

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF090D16),
        secondary = Color(0xFF1E293B),
        onSecondary = Color(0xFFF8FAFC),
        background = Color(0xFF090D16),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF111827),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1F2937),
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = Color(0xFF334155)
    )

    val appTypography = Typography(
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (20f * scale).sp,
            letterSpacing = letterSpacing
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (15f * scale).sp,
            letterSpacing = letterSpacing
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = weight,
            fontSize = (13.5f * scale).sp,
            letterSpacing = letterSpacing,
            lineHeight = (13.5f * scale * config.typography.lineHeightRatio).sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (11.5f * scale).sp,
            letterSpacing = letterSpacing
        )
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = appTypography,
        content = content
    )
}
