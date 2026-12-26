package com.glassframe.studio.control

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassframe.studio.MainActivity
import com.glassframe.studio.data.ThemeRepository
import com.glassframe.studio.launcher.HomeRoleHelper
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.parseHexColor
import com.glassframe.studio.shizuku.ShizukuManager
import com.glassframe.studio.ui.components.GlassSurface
import com.glassframe.studio.ui.theme.GlassFrameTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Translucent iPhone Liquid Glass Control Center, Notification Shade & Settings Hub.
 * Opens smoothly over ANY app via the floating edge handle, Home OS header, or Studio.
 */
class GlassControlCenterActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 48 }
            }
        }

        val initialPage = intent?.getIntExtra(EXTRA_INITIAL_PAGE, 0) ?: 0
        val config = ThemeRepository(applicationContext).loadActiveConfig()
        ShizukuManager.init(applicationContext)

        setContent {
            GlassFrameTheme(config = config) {
                GlassControlCenterScreen(
                    config = config,
                    initialPage = initialPage,
                    onDismiss = { finish() },
                    onOpenStudio = {
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_INITIAL_PAGE = "extra_initial_page"

        fun launch(context: Context, page: Int = 0) {
            val intent = Intent(context, GlassControlCenterActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_INITIAL_PAGE, page)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun GlassControlCenterScreen(
    config: ThemeConfig,
    initialPage: Int,
    onDismiss: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = parseHexColor(config.systemUi.accentHex)
    val ink = Color.White
    val subInk = Color.White.copy(alpha = 0.74f)

    var page by remember { mutableIntStateOf(initialPage.coerceIn(0, 2)) }
    val shizukuStatus by ShizukuManager.status.collectAsState()
    val liveNotifications by GlassNotificationListener.notifications.collectAsState()

    var canWriteSettings by remember { mutableStateOf(SystemControlsHelper.canWriteSystemSettings(context)) }
    var notifAccess by remember { mutableStateOf(GlassNotificationListener.isAccessEnabled(context)) }
    var brightness by remember { mutableFloatStateOf(SystemControlsHelper.getBrightnessPercent(context).toFloat()) }
    var mediaVol by remember { mutableFloatStateOf(SystemControlsHelper.getVolumeFraction(context, AudioManager.STREAM_MUSIC)) }
    var ringVol by remember { mutableFloatStateOf(SystemControlsHelper.getVolumeFraction(context, AudioManager.STREAM_RING)) }
    var torchOn by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(SystemControlsHelper.getAutoRotate(context)) }
    var timeoutSec by remember { mutableIntStateOf(SystemControlsHelper.getScreenTimeoutSeconds(context)) }
    var wifiOn by remember { mutableStateOf(SystemControlsHelper.isWifiConnected(context)) }
    var cellOn by remember { mutableStateOf(SystemControlsHelper.isCellularConnected(context)) }
    var darkOn by remember { mutableStateOf(config.systemUi.systemDarkMode) }
    val batteryPct = remember { SystemControlsHelper.getBatteryPercent(context) }

    LaunchedEffect(Unit) {
        canWriteSettings = SystemControlsHelper.canWriteSystemSettings(context)
        notifAccess = GlassNotificationListener.isAccessEnabled(context)
        GlassNotificationListener.refresh()
    }

    val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val date = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    // Semi-transparent Liquid Glass backdrop; tapping outside dismisses smoothly.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.34f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("$clock  •  $batteryPct%", color = ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text(date, color = subInk, fontSize = 11.5.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenStudio) {
                            Icon(Icons.Default.Tune, contentDescription = "Open Studio", tint = ink)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = ink)
                        }
                    }
                }
            }

            // Liquid Glass Pill Switcher: Control | Notifications | Settings
            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Control", "Alerts (${liveNotifications.size})", "Settings").forEachIndexed { idx, label ->
                        val active = page == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { page = idx },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f),
                            border = if (active) BorderStroke(0.8.dp, Color.White.copy(0.6f)) else null
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Active Page Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    0 -> {
                        // Connectivity Module + Quick Toggles
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassSurface(config = config, modifier = Modifier.weight(1f)) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircleToggle(Icons.Default.Wifi, wifiOn, accent, Modifier.weight(1f)) {
                                            if (shizukuStatus.serviceBound) {
                                                val next = !wifiOn
                                                wifiOn = next
                                                scope.launch {
                                                    ShizukuManager.runCommand("svc wifi ${if (next) "enable" else "disable"}")
                                                }
                                            } else {
                                                SystemControlsHelper.openInternetPanel(context)
                                            }
                                        }
                                        CircleToggle(Icons.Default.CellTower, cellOn, Color(0xFF30D158), Modifier.weight(1f)) {
                                            if (shizukuStatus.serviceBound) {
                                                val next = !cellOn
                                                cellOn = next
                                                scope.launch {
                                                    ShizukuManager.runCommand("svc data ${if (next) "enable" else "disable"}")
                                                }
                                            } else {
                                                SystemControlsHelper.openInternetPanel(context)
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircleToggle(Icons.Default.Bluetooth, true, Color(0xFF0A84FF), Modifier.weight(1f)) {
                                            if (shizukuStatus.serviceBound) {
                                                scope.launch { ShizukuManager.runCommand("svc bluetooth enable") }
                                            } else {
                                                SystemControlsHelper.openBluetoothSettings(context)
                                            }
                                        }
                                        CircleToggle(Icons.Default.AirplanemodeActive, false, Color(0xFFFF9F0A), Modifier.weight(1f)) {
                                            SystemControlsHelper.openAirplaneSettings(context)
                                        }
                                    }
                                }
                            }

                            GlassSurface(config = config, modifier = Modifier.weight(1f)) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircleToggle(Icons.Default.FlashlightOn, torchOn, Color(0xFFFFD60A), Modifier.weight(1f)) {
                                            val next = !torchOn
                                            if (SystemControlsHelper.setTorch(context, next)) torchOn = next
                                        }
                                        CircleToggle(Icons.Default.ScreenRotation, autoRotate, Color(0xFFBF5AF2), Modifier.weight(1f)) {
                                            if (!canWriteSettings) {
                                                SystemControlsHelper.openWriteSettingsPermission(context)
                                            } else {
                                                val next = !autoRotate
                                                if (SystemControlsHelper.setAutoRotate(context, next)) autoRotate = next
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircleToggle(Icons.Default.DarkMode, darkOn, Color(0xFF5E5CE6), Modifier.weight(1f)) {
                                            if (shizukuStatus.serviceBound) {
                                                val next = !darkOn
                                                darkOn = next
                                                scope.launch {
                                                    ShizukuManager.runCommand("cmd uimode night ${if (next) "yes" else "no"}")
                                                }
                                            } else {
                                                SystemControlsHelper.openDisplaySettings(context)
                                            }
                                        }
                                        CircleToggle(Icons.Default.Settings, false, accent, Modifier.weight(1f)) {
                                            page = 2
                                        }
                                    }
                                }
                            }
                        }

                        // Real Brightness Slider
                        GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.BrightnessHigh, null, tint = ink, modifier = Modifier.size(18.dp))
                                        Text("Display Brightness", color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text("${brightness.toInt()}%", color = subInk, fontSize = 12.sp)
                                }
                                Slider(
                                    value = brightness,
                                    onValueChange = {
                                        brightness = it
                                        if (canWriteSettings) {
                                            SystemControlsHelper.setBrightnessPercent(context, it.toInt())
                                        }
                                    },
                                    valueRange = 1f..100f
                                )
                                if (!canWriteSettings) {
                                    TextButton(onClick = { SystemControlsHelper.openWriteSettingsPermission(context) }) {
                                        Text("Grant Modify System Settings for live brightness", color = accent, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Real Media & Ring Volume Sliders
                        GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.VolumeUp, null, tint = ink, modifier = Modifier.size(18.dp))
                                    Text("Media Volume (${(mediaVol * 100).toInt()}%)", color = ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = mediaVol,
                                    onValueChange = {
                                        mediaVol = it
                                        SystemControlsHelper.setVolumeFraction(context, AudioManager.STREAM_MUSIC, it)
                                    }
                                )
                                Text("Ring Volume (${(ringVol * 100).toInt()}%)", color = subInk, fontSize = 11.5.sp)
                                Slider(
                                    value = ringVol,
                                    onValueChange = {
                                        ringVol = it
                                        SystemControlsHelper.setVolumeFraction(context, AudioManager.STREAM_RING, it)
                                    }
                                )
                            }
                        }
                    }

                    1 -> {
                        // Live Notification Shade
                        if (!notifAccess) {
                            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Notifications, null, tint = accent)
                                        Text("Enable Live Notifications", color = ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    }
                                    Text(
                                        "Allow Notification Access so your phone's real alerts appear inside this iPhone Liquid Glass shade with tap-to-open and dismiss.",
                                        color = subInk,
                                        fontSize = 12.sp
                                    )
                                    Button(onClick = { GlassNotificationListener.openAccessSettings(context) }) {
                                        Text("Open Notification Access")
                                    }
                                }
                            }
                        } else if (liveNotifications.isEmpty()) {
                            GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No active notifications right now.",
                                    color = subInk,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { GlassNotificationListener.clearAll() }) {
                                    Text("Clear All", color = ink, fontSize = 12.sp)
                                }
                            }
                            liveNotifications.forEach { notif ->
                                GlassSurface(
                                    config = config,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching { notif.contentIntent?.send() }
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(notif.appLabel.uppercase(Locale.getDefault()), color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text(notif.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (notif.text.isNotBlank()) {
                                                Text(notif.text, color = subInk, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (notif.clearable) {
                                            IconButton(onClick = { GlassNotificationListener.dismiss(notif.key) }) {
                                                Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = subInk, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        // Full iPhone Liquid Glass Settings Hub
                        GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Screen Timeout", color = ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, label) ->
                                        FilterChip(
                                            selected = timeoutSec == sec,
                                            onClick = {
                                                if (!canWriteSettings) {
                                                    SystemControlsHelper.openWriteSettingsPermission(context)
                                                } else if (SystemControlsHelper.setScreenTimeoutSeconds(context, sec)) {
                                                    timeoutSec = sec
                                                }
                                            },
                                            label = { Text(label, fontSize = 11.5.sp) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Auto-Rotate Screen", color = ink, fontSize = 12.5.sp)
                                    Switch(checked = autoRotate, onCheckedChange = {
                                        if (!canWriteSettings) {
                                            SystemControlsHelper.openWriteSettingsPermission(context)
                                        } else if (SystemControlsHelper.setAutoRotate(context, it)) {
                                            autoRotate = it
                                        }
                                    })
                                }
                            }
                        }

                        GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Liquid Glass OS Permissions", color = ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                PermissionRow("Default Home OS", HomeRoleHelper.isDefaultHome(context)) {
                                    HomeRoleHelper.requestDefaultHome(context as ComponentActivity)
                                }
                                PermissionRow("Overlay & Edge Handle", Settings.canDrawOverlays(context)) {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}")))
                                }
                                PermissionRow("Modify System Settings", canWriteSettings) {
                                    SystemControlsHelper.openWriteSettingsPermission(context)
                                }
                                PermissionRow("Live Notification Access", notifAccess) {
                                    GlassNotificationListener.openAccessSettings(context)
                                }
                                PermissionRow("Shizuku (${shizukuStatus.label})", shizukuStatus.serviceBound) {
                                    ShizukuManager.requestPermission(context)
                                }
                            }
                        }

                        GlassSurface(config = config, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("System Settings Shortcuts", color = ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { SystemControlsHelper.openDisplaySettings(context) }, modifier = Modifier.weight(1f)) {
                                        Text("Display", color = ink, fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = { SystemControlsHelper.openSoundSettings(context) }, modifier = Modifier.weight(1f)) {
                                        Text("Sound", color = ink, fontSize = 12.sp)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { SystemControlsHelper.openBatterySettings(context) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.BatteryStd, null, tint = ink, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Battery", color = ink, fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = { SystemControlsHelper.openSystemSettings(context) }, modifier = Modifier.weight(1f)) {
                                        Text("Android Settings", color = ink, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircleToggle(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = if (active) 0.72f else 0.34f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAction)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Surface(
            shape = CircleShape,
            color = if (granted) Color(0xFF065F46) else Color(0xFF78350F)
        ) {
            Text(
                if (granted) "Enabled" else "Enable",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
