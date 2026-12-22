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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    val borderAlpha = (frame.borderOpacityPercent / 100f).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(frame.cornerRadiusDp.dp)
    val borderColor = overrideBorderColor ?: (if (frame.tintHex.equals("#090D16", true)) Color.White else tint).copy(alpha = borderAlpha)

    Surface(
        modifier = modifier,
        shape = shape,
        color = overrideFill ?: tint.copy(alpha = fillAlpha),
        border = if (frame.borderWidthDp > 0f) BorderStroke(frame.borderWidthDp.dp, borderColor) else null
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
    val subInk = ink.copy(alpha = 0.72f)
    val scale = (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.25f)

    var wifiOn by remember { mutableStateOf(true) }
    var btOn by remember { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF05070B))
            .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
        ) {
            WallpaperCanvas(config.systemUi.wallpaper)

            // Simulated SYSTEM_ALERT_WINDOW edge frame
            if (config.frame.overlayEdgeEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(config.frame.edgeInsetDp.dp)
                        .border(
                            width = config.frame.borderWidthDp.coerceAtLeast(1.2f).dp,
                            color = accent.copy(alpha = 0.78f),
                            shape = RoundedCornerShape((config.frame.cornerRadiusDp + 4f).coerceAtMost(24f).dp)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(config.systemUi.statusBarHeightDp.coerceIn(24f, 40f).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (config.systemUi.clockPosition == ClockPosition.LEFT) {
                            Text("14:26", color = ink, fontFamily = fontFamily, fontSize = (11f * scale).sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("5G", color = subInk, fontFamily = fontFamily, fontSize = 10.sp)
                        }
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (config.systemUi.clockPosition == ClockPosition.CENTER) {
                            Text("14:26", color = ink, fontFamily = fontFamily, fontSize = (11f * scale).sp, fontWeight = FontWeight.SemiBold)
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

                // Body content by screen mode
                when (config.systemUi.previewScreen) {
                    PreviewScreen.LOCK -> {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Tue, Dec 22", color = subInk, fontFamily = fontFamily, fontSize = (11f * scale).sp)
                            Text("14:26", color = ink, fontFamily = fontFamily, fontSize = (40f * scale).sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("GlassFrame Engine", color = ink, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    Text(
                                        if (config.frame.fullTransparencyMode) "Full transparency wireframe active"
                                        else "${config.frame.panelOpacityPercent.toInt()}% glass fill • ${config.frame.blurRadiusDp.toInt()}dp blur",
                                        color = subInk,
                                        fontFamily = fontFamily,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Clock/Header Card
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("14:26", color = ink, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (19f * scale).sp)
                                        Text("24°C • Local Studio", color = subInk, fontFamily = fontFamily, fontSize = 11.sp)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = if (config.frame.fullTransparencyMode) "CLEAR FRAME" else "GLASS UI",
                                            color = ink,
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Interactive QS Tile Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PreviewTile("Wi-Fi", if (wifiOn) "On" else "Off", wifiOn, config, accent, ink, fontFamily, Modifier.weight(1f)) { wifiOn = !wifiOn }
                                PreviewTile("Overlay", if (config.frame.overlayEdgeEnabled) "Active" else "Off", config.frame.overlayEdgeEnabled, config, accent, ink, fontFamily, Modifier.weight(1f), onToggleOverlayEdge)
                                if (config.systemUi.qsColumns >= 3) {
                                    PreviewTile("Clear", if (config.frame.fullTransparencyMode) "On" else "Off", config.frame.fullTransparencyMode, config, accent, ink, fontFamily, Modifier.weight(1f), onToggleFullTrans)
                                }
                            }

                            // Notice card
                            GlassSurface(config, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Layers, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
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

                // Nav Bar
                Box(
                    modifier = Modifier.fillMaxWidth().height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (config.systemUi.navBarStyle) {
                        NavBarStyle.PILL -> Box(
                            Modifier.width(92.dp).height(4.dp).clip(CircleShape).background(ink.copy(alpha = 0.85f))
                        )
                        NavBarStyle.DOCK -> GlassSurface(config, modifier = Modifier.width(120.dp).height(16.dp)) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                                Box(Modifier.width(42.dp).height(3.dp).clip(CircleShape).background(ink.copy(0.8f)))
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
    val textColor = if (active && !config.frame.fullTransparencyMode) Color(0xFF090D16) else ink

    GlassSurface(
        config = config,
        overrideFill = fill,
        overrideBorderColor = if (active) accent else null,
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(title, color = textColor, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
            Text(subtitle, color = textColor.copy(alpha = 0.8f), fontFamily = fontFamily, fontSize = 10.sp)
        }
    }
}

@Composable
private fun BatteryPreview(style: BatteryStyle, accent: Color, ink: Color) {
    when (style) {
        BatteryStyle.PILL -> Surface(shape = CircleShape, color = accent) {
            Text(
                "94%",
                color = Color(0xFF090D16),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        BatteryStyle.RING -> Canvas(modifier = Modifier.size(14.dp)) {
            drawCircle(ink.copy(alpha = 0.28f), style = Stroke(width = 2.dp.toPx()))
            drawArc(accent, startAngle = -90f, sweepAngle = 330f, useCenter = false, style = Stroke(width = 2.dp.toPx()))
        }
        BatteryStyle.ICON -> Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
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
            val colors = when (style) {
                WallpaperStyle.AURORA -> listOf(Color(0xFF0B1120), Color(0xFF1E1B4B), Color(0xFF0E7490))
                WallpaperStyle.OBSIDIAN -> listOf(Color(0xFF05070B), Color(0xFF111827), Color(0xFF1E293B))
                WallpaperStyle.DAYLIGHT -> listOf(Color(0xFFE0F2FE), Color(0xFFF5F3FF), Color(0xFFFEF3C7))
                WallpaperStyle.SUNSET -> listOf(Color(0xFF431407), Color(0xFFBE123C), Color(0xFF5B21B6))
                WallpaperStyle.EMERALD -> listOf(Color(0xFF022C22), Color(0xFF065F46), Color(0xFF0F172A))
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
