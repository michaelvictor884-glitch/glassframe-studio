package com.glassframe.studio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassframe.studio.model.BatteryStyle
import com.glassframe.studio.model.ClockPosition
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.PreviewScreen
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.WallpaperStyle
import com.glassframe.studio.model.parseHexColor

/**
 * Multi-layer iPhone (iOS Liquid Glass & Vibrancy) surface:
 *  - Base translucent milky/obsidian tint
 *  - Top-to-bottom specular refraction sheen gradient
 *  - Diagonal specular hairline rim border (bright top-left, soft sides, subtle bounce bottom-right)
 */
@Composable
fun GlassSurface(
    config: ThemeConfig,
    modifier: Modifier = Modifier,
    overrideFill: Color? = null,
    overrideBorderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val frame = config.frame
    val tint = parseHexColor(frame.tintHex, Color.White)
    val fillAlpha = if (frame.fullTransparencyMode) 0f else (frame.panelOpacityPercent / 100f).coerceIn(0f, 0.92f)
    val rimAlpha = (frame.specularRimPercent / 100f).coerceIn(0f, 1f)
    val sheenAlpha = (frame.refractionSheenPercent / 100f).coerceIn(0f, 0.65f)
    val shape = RoundedCornerShape(frame.cornerRadiusDp.dp)

    val sheenBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = sheenAlpha * 0.42f),
            Color.White.copy(alpha = sheenAlpha * 0.10f),
            Color.Transparent
        ),
        start = Offset(0f, 0f),
        end = Offset(0f, 240f)
    )

    val specularBorderBrush = if (overrideBorderColor != null) {
        Brush.linearGradient(listOf(overrideBorderColor, overrideBorderColor.copy(alpha = 0.45f), overrideBorderColor.copy(alpha = 0.7f)))
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (rimAlpha * 0.92f).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (rimAlpha * 0.18f).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (rimAlpha * 0.08f).coerceIn(0f, 1f)),
                Color.White.copy(alpha = (rimAlpha * 0.44f).coerceIn(0f, 1f))
            ),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    Surface(
        modifier = modifier
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (sheenAlpha > 0f && overrideFill == null) {
                    drawRoundRect(
                        brush = sheenBrush,
                        cornerRadius = CornerRadius(frame.cornerRadiusDp.dp.toPx(), frame.cornerRadiusDp.dp.toPx())
                    )
                }
            },
        shape = shape,
        color = overrideFill ?: tint.copy(alpha = fillAlpha),
        border = if (frame.borderWidthDp > 0f) BorderStroke(frame.borderWidthDp.dp, specularBorderBrush) else null
    ) {
        content()
    }
}

@Composable
fun PhonePreviewStage(
    config: ThemeConfig,
    fontFamily: FontFamily,
    onToggleFullTrans: () -> Unit,
    onToggleOverlayEdge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = parseHexColor(config.systemUi.accentHex)
    val ink = if (config.systemUi.wallpaper.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val subInk = ink.copy(alpha = 0.76f)
    val scale = (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.25f)

    var wifiOn by remember { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(282.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xFF05070B))
            .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp))
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
        ) {
            WallpaperCanvas(config.systemUi.wallpaper)

            // Simulated iOS Liquid Glass outer edge frame (SYSTEM_ALERT_WINDOW)
            if (config.frame.overlayEdgeEnabled) {
                val rimA = (config.frame.specularRimPercent / 100f).coerceIn(0.15f, 0.95f)
                val edgeBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimA * 0.9f),
                        Color.White.copy(alpha = rimA * 0.16f),
                        Color.White.copy(alpha = rimA * 0.5f)
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(config.frame.edgeInsetDp.dp)
                        .border(
                            width = config.frame.borderWidthDp.coerceAtLeast(1.0f).dp,
                            brush = edgeBrush,
                            shape = RoundedCornerShape((config.frame.cornerRadiusDp + 4f).coerceAtMost(26f).dp)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Bar with subtle iOS Dynamic Island pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(config.systemUi.statusBarHeightDp.coerceIn(24f, 40f).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(17.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.90f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (config.systemUi.clockPosition == ClockPosition.LEFT) {
                                Text("14:26", color = ink, fontFamily = fontFamily, fontSize = (11.5f * scale).sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Text("5G", color = subInk, fontFamily = fontFamily, fontSize = 10.sp)
                            }
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (config.systemUi.clockPosition == ClockPosition.RIGHT) {
                                Text("14:26", color = ink, fontFamily = fontFamily, fontSize = (11f * scale).sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(4.dp))
                            }
                            Icon(Icons.Default.SignalCellular4Bar, contentDescription = null, tint = ink, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = ink, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            BatteryPreview(config.systemUi.batteryStyle, accent, ink)
                        }
                    }
                }

                // Body content by screen mode
                when (config.systemUi.previewScreen) {
                    PreviewScreen.LOCK -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Tuesday, Dec 22", color = subInk, fontFamily = fontFamily, fontSize = (11.5f * scale).sp)
                            Text("14:26", color = ink.copy(alpha = 0.92f), fontFamily = fontFamily, fontSize = (42f * scale).sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(11.dp)) {
                                    Text(config.frame.material.label, color = ink, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text(
                                        if (config.frame.fullTransparencyMode) "Clear rim-only transparency active"
                                        else "Rim ${config.frame.specularRimPercent.toInt()}% • Sheen ${config.frame.refractionSheenPercent.toInt()}% • ${config.frame.blurRadiusDp.toInt()}dp blur",
                                        color = subInk,
                                        fontFamily = fontFamily,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // iOS Control Center style header card
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("14:26", color = ink, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (19f * scale).sp)
                                        Text("${config.frame.material.label} • 24°C", color = subInk, fontFamily = fontFamily, fontSize = 11.sp)
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.22f),
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = if (config.frame.fullTransparencyMode) "CLEAR" else "LIQUID",
                                            color = ink,
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Interactive QS Tile Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PreviewTile("Wi-Fi", if (wifiOn) "Connected" else "Off", wifiOn, config, accent, ink, fontFamily, Modifier.weight(1f)) { wifiOn = !wifiOn }
                                PreviewTile("Edge Glass", if (config.frame.overlayEdgeEnabled) "Active" else "Off", config.frame.overlayEdgeEnabled, config, accent, ink, fontFamily, Modifier.weight(1f), onToggleOverlayEdge)
                                if (config.systemUi.qsColumns >= 3) {
                                    PreviewTile("Clear", if (config.frame.fullTransparencyMode) "On" else "Off", config.frame.fullTransparencyMode, config, accent, ink, fontFamily, Modifier.weight(1f), onToggleFullTrans)
                                }
                            }

                            // Notice card
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Layers, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Font: ${config.typography.customFontName ?: config.typography.fontId.uppercase()} • ${config.typography.fontScalePercent.toInt()}%",
                                        color = ink,
                                        fontFamily = fontFamily,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Nav Bar (iOS Home Indicator style)
                Box(
                    modifier = Modifier.fillMaxWidth().height(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (config.systemUi.navBarStyle) {
                        NavBarStyle.PILL -> Box(
                            Modifier.width(104.dp).height(4.dp).clip(CircleShape).background(ink.copy(alpha = 0.88f))
                        )
                        NavBarStyle.DOCK -> GlassSurface(config, modifier = Modifier.width(126.dp).height(16.dp)) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                                Box(Modifier.width(44.dp).height(3.dp).clip(CircleShape).background(ink.copy(0.82f)))
                                Box(Modifier.size(5.dp).clip(CircleShape).background(ink.copy(0.45f)))
                            }
                        }
                        NavBarStyle.BUTTONS -> Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                            Box(Modifier.size(8.dp).border(1.5.dp, ink, RoundedCornerShape(1.dp)))
                            Box(Modifier.size(8.dp).border(1.5.dp, ink, CircleShape))
                            Box(Modifier.size(8.dp).border(1.5.dp, ink, RoundedCornerShape(2.dp)))
                        }
                        NavBarStyle.HIDDEN -> Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTile(
    title: String,
    subtitle: String,
    active: Boolean,
    config: ThemeConfig,
    accent: Color,
    ink: Color,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val fill = if (active) {
        if (config.frame.fullTransparencyMode) accent.copy(alpha = 0.16f) else accent.copy(alpha = 0.82f)
    } else null
    val textColor = if (active && !config.frame.fullTransparencyMode) Color.White else ink

    GlassSurface(
        config = config,
        overrideFill = fill,
        overrideBorderColor = if (active) Color.White.copy(alpha = 0.65f) else null,
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
            Text(title, color = textColor, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
            Text(subtitle, color = textColor.copy(alpha = 0.82f), fontFamily = fontFamily, fontSize = 10.sp)
        }
    }
}

@Composable
private fun BatteryPreview(style: BatteryStyle, accent: Color, ink: Color) {
    when (style) {
        BatteryStyle.PILL -> Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.25f), border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.5f))) {
            Text(
                "94%",
                color = ink,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
        BatteryStyle.RING -> Canvas(modifier = Modifier.size(14.dp)) {
            drawCircle(ink.copy(alpha = 0.28f), style = Stroke(width = 2.dp.toPx()))
            drawArc(accent, startAngle = -90f, sweepAngle = 330f, useCenter = false, style = Stroke(width = 2.dp.toPx()))
        }
        BatteryStyle.ICON -> Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun WallpaperCanvas(style: WallpaperStyle) {
    when (style) {
        WallpaperStyle.CHECKER -> Canvas(modifier = Modifier.fillMaxSize().background(Color(0xFF1E293B))) {
            val cell = 14.dp.toPx()
            val cols = (size.width / cell).toInt() + 1
            val rows = (size.height / cell).toInt() + 1
            for (r in 0..rows) {
                for (c in 0..cols) {
                    if ((r + c) % 2 == 0) {
                        drawRect(
                            color = Color(0xFF334155),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
        else -> {
            // Soft rich iOS-style mesh gradients so specular glass rims & sheen pop
            val colors = when (style) {
                WallpaperStyle.AURORA -> listOf(Color(0xFF122347), Color(0xFF2E1A5E), Color(0xFF0A6B8A), Color(0xFF1D4ED8))
                WallpaperStyle.OBSIDIAN -> listOf(Color(0xFF05070B), Color(0xFF1C1C24), Color(0xFF2C2C3A))
                WallpaperStyle.DAYLIGHT -> listOf(Color(0xFFDCEEFF), Color(0xFFF3E8FF), Color(0xFFFFF5D6))
                WallpaperStyle.SUNSET -> listOf(Color(0xFF431407), Color(0xFFBE123C), Color(0xFF5B21B6))
                WallpaperStyle.EMERALD -> listOf(Color(0xFF022C22), Color(0xFF047857), Color(0xFF0F172A))
                WallpaperStyle.CHECKER -> emptyList()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(colors))
            )
        }
    }
}
