package com.glassframe.studio.launcher

import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassframe.studio.MainActivity
import com.glassframe.studio.data.ThemeRepository
import com.glassframe.studio.icons.IconPackManager
import com.glassframe.studio.icons.LaunchableApp
import com.glassframe.studio.model.IconStyle
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.WallpaperStyle
import com.glassframe.studio.model.parseHexColor
import com.glassframe.studio.ui.components.GlassSurface
import com.glassframe.studio.ui.theme.GlassFrameTheme
import com.glassframe.studio.ui.theme.rememberActiveFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Real Android Default Home Screen / Launcher (CATEGORY_HOME).
 * Renders the user's actual installed apps using the selected Icon Pack + iPhone Liquid Glass styling.
 */
class GlassHomeActivity : ComponentActivity() {

    private var configState = mutableStateOf(ThemeConfig())
    private var reloadTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = ThemeRepository(applicationContext)
        configState.value = repository.loadActiveConfig()

        setContent {
            val config by configState
            val tick by reloadTick
            GlassFrameTheme(config = config) {
                GlassHomeShell(
                    config = config,
                    reloadKey = tick,
                    onOpenStudio = {
                        startActivity(Intent(this, MainActivity::class.java))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        configState.value = ThemeRepository(applicationContext).loadActiveConfig()
        reloadTick.intValue++
    }
}

@Composable
private fun GlassHomeShell(
    config: ThemeConfig,
    reloadKey: Int,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val fontFamily = rememberActiveFontFamily(config.typography)
    val ink = if (config.systemUi.wallpaper.isLight) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val subInk = ink.copy(alpha = 0.76f)
    val accent = parseHexColor(config.systemUi.accentHex)

    var allApps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var clockText by remember { mutableStateOf(formatClock()) }
    var dateText by remember { mutableStateOf(formatDate()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }

    LaunchedEffect(reloadKey, config.icons.iconPackPackage) {
        allApps = withContext(Dispatchers.IO) {
            IconPackManager.loadLaunchableApps(context, config.icons.iconPackPackage, iconSizePx = 156)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatClock()
            dateText = formatDate()
            batteryPct = readBatteryPercent(context)
            delay(15_000)
        }
    }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val dockApps = remember(allApps) {
        val preferredKeywords = listOf("phone", "dialer", "message", "sms", "chrome", "browser", "camera", "settings")
        val picked = mutableListOf<LaunchableApp>()
        for (kw in preferredKeywords) {
            val match = allApps.firstOrNull { app ->
                app.label.contains(kw, ignoreCase = true) && picked.none { it.packageName == app.packageName }
            }
            if (match != null && picked.size < 4) picked.add(match)
        }
        if (picked.size < 4) {
            for (app in allApps) {
                if (picked.none { it.packageName == app.packageName }) picked.add(app)
                if (picked.size >= 4) break
            }
        }
        picked
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeWallpaperBackdrop(config.systemUi.wallpaper)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top iOS Liquid Glass Clock & Quick Control Header
            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = clockText,
                            color = ink,
                            fontFamily = fontFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 36.sp
                        )
                        Text(
                            text = "$dateText  •  $batteryPct%",
                            color = subInk,
                            fontFamily = fontFamily,
                            fontSize = 12.sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.48f))
                        ) {
                            IconButton(onClick = { com.glassframe.studio.control.GlassControlCenterActivity.launch(context, 0) }) {
                                Icon(Icons.Default.Search, contentDescription = "Control Center", tint = ink)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.48f))
                        ) {
                            IconButton(onClick = onOpenStudio) {
                                Icon(Icons.Default.Tune, contentDescription = "Open GlassFrame Studio", tint = ink)
                            }
                        }
                    }
                }
            }

            // Glass Spotlight Search Bar
            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search ${allApps.size} apps • ${config.icons.iconPackName}",
                            color = subInk,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = subInk, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, null, tint = subInk, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = ink,
                        unfocusedTextColor = ink,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Full App Grid (Real Installed Apps + Selected Icon Pack + Liquid Glass Mask)
            LazyVerticalGrid(
                columns = GridCells.Fixed(config.icons.gridColumns.coerceIn(3, 5)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.componentKey }) { app ->
                    HomeAppIconItem(
                        app = app,
                        config = config,
                        ink = ink,
                        fontFamily = fontFamily,
                        accent = accent,
                        showLabel = config.icons.showLabels,
                        onLaunch = { IconPackManager.launchApp(context, app) },
                        onOpenInfo = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${app.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    )
                }
            }

            // Floating iPhone Liquid Glass Dock
            if (dockApps.isNotEmpty()) {
                GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            HomeAppIconItem(
                                app = app,
                                config = config,
                                ink = ink,
                                fontFamily = fontFamily,
                                accent = accent,
                                showLabel = false,
                                onLaunch = { IconPackManager.launchApp(context, app) },
                                onOpenInfo = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${app.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeAppIconItem(
    app: LaunchableApp,
    config: ThemeConfig,
    ink: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    accent: Color,
    showLabel: Boolean,
    onLaunch: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val iconSize = config.icons.iconSizeDp.dp
    val corner = config.icons.iconCornerDp.dp
    val shape = RoundedCornerShape(corner)
    val style = config.icons.iconStyle

    val colorFilter = remember(style, accent) {
        when (style) {
            IconStyle.MONOCHROME_FROST -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.08f) }
            )
            IconStyle.TINTED_GLASS -> ColorFilter.tint(accent.copy(alpha = 0.85f), androidx.compose.ui.graphics.BlendMode.SrcAtop)
            else -> null
        }
    }

    val tileBackground = when (style) {
        IconStyle.ORIGINAL -> Color.Transparent
        IconStyle.LIQUID_GLASS -> Color.White.copy(alpha = 0.14f)
        IconStyle.MONOCHROME_FROST -> Color.White.copy(alpha = 0.22f)
        IconStyle.TINTED_GLASS -> Color(0xFF141418).copy(alpha = 0.68f)
        IconStyle.WIREFRAME_CLEAR -> Color.Transparent
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (style == IconStyle.ORIGINAL) 0f else 0.78f),
            Color.White.copy(alpha = if (style == IconStyle.ORIGINAL) 0f else 0.16f),
            Color.White.copy(alpha = if (style == IconStyle.ORIGINAL) 0f else 0.42f)
        )
    )

    Column(
        modifier = Modifier
            .combinedClickable(onClick = onLaunch, onLongClick = onOpenInfo)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier.size(iconSize),
            shape = shape,
            color = tileBackground,
            border = if (style != IconStyle.ORIGINAL) BorderStroke(1.dp, borderBrush) else null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (style == IconStyle.ORIGINAL) 0.dp else 7.dp),
                contentAlignment = Alignment.Center
            ) {
                app.iconBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = app.label,
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape((config.icons.iconCornerDp - 3f).coerceAtLeast(4f).dp))
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = app.label,
                color = ink,
                fontFamily = fontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HomeWallpaperBackdrop(style: WallpaperStyle) {
    when (style) {
        WallpaperStyle.CHECKER -> Canvas(modifier = Modifier.fillMaxSize().background(Color(0xFF1E293B))) {
            val cell = 18.dp.toPx()
            for (r in 0..(size.height / cell).toInt() + 1) {
                for (c in 0..(size.width / cell).toInt() + 1) {
                    if ((r + c) % 2 == 0) {
                        drawRect(Color(0xFF334155), Offset(c * cell, r * cell), Size(cell, cell))
                    }
                }
            }
        }
        else -> {
            val colors = when (style) {
                WallpaperStyle.AURORA -> listOf(Color(0xFF0E1D3F), Color(0xFF2B1858), Color(0xFF0A6684), Color(0xFF193C8C))
                WallpaperStyle.OBSIDIAN -> listOf(Color(0xFF04060A), Color(0xFF181820), Color(0xFF262632))
                WallpaperStyle.DAYLIGHT -> listOf(Color(0xFFDCEEFF), Color(0xFFF3E8FF), Color(0xFFFFF5D6))
                WallpaperStyle.SUNSET -> listOf(Color(0xFF431407), Color(0xFFBE123C), Color(0xFF5B21B6))
                WallpaperStyle.EMERALD -> listOf(Color(0xFF022C22), Color(0xFF047857), Color(0xFF0F172A))
                WallpaperStyle.CHECKER -> emptyList()
            }
            Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(colors)))
        }
    }
}

private fun formatClock(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun formatDate(): String = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
private fun readBatteryPercent(context: android.content.Context): Int {
    val bm = context.getSystemService(BatteryManager::class.java) ?: return 100
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
}
