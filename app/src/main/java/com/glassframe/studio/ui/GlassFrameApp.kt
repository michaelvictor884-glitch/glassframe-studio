package com.glassframe.studio.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassframe.studio.control.GlassControlCenterActivity
import com.glassframe.studio.data.ThemeRepository
import com.glassframe.studio.icons.IconPackManager
import com.glassframe.studio.icons.InstalledIconPack
import com.glassframe.studio.icons.LaunchableApp
import com.glassframe.studio.launcher.HomeAppIconItem
import com.glassframe.studio.launcher.HomeRoleHelper
import com.glassframe.studio.model.BatteryStyle
import com.glassframe.studio.model.BuiltInPresets
import com.glassframe.studio.model.BuiltinFontOption
import com.glassframe.studio.model.ClockPosition
import com.glassframe.studio.model.GlassMaterial
import com.glassframe.studio.model.IconStyle
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.PreviewScreen
import com.glassframe.studio.model.SystemThemeStyle
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.ThemePreset
import com.glassframe.studio.model.WallpaperStyle
import com.glassframe.studio.model.parseHexColor
import com.glassframe.studio.overlay.FrameOverlayService
import com.glassframe.studio.shizuku.ShizukuManager
import com.glassframe.studio.shizuku.ShizukuStatus
import com.glassframe.studio.ui.components.PhonePreviewStage
import com.glassframe.studio.ui.theme.rememberActiveFontFamily
import com.glassframe.studio.util.AdbHelperGenerator
import com.glassframe.studio.util.MagiskModuleExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GlassFrameApp(
    config: ThemeConfig,
    repository: ThemeRepository,
    onConfigChange: (ThemeConfig) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val overlayRunning by FrameOverlayService.isRunning.collectAsState()
    val shizukuStatus by ShizukuManager.status.collectAsState()
    val shizukuLog by ShizukuManager.log.collectAsState()
    val fontFamily = rememberActiveFontFamily(config.typography)

    var selectedTab by remember { mutableIntStateOf(0) }
    var savedPresets by remember { mutableStateOf(repository.loadSavedPresets()) }
    var presetNameInput by remember { mutableStateOf("") }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteJsonText by remember { mutableStateOf("") }
    var useDensityOverride by remember { mutableStateOf(false) }
    var densityDpi by remember { mutableFloatStateOf(420f) }
    var isDefaultHome by remember { mutableStateOf(HomeRoleHelper.isDefaultHome(context)) }
    var installedPacks by remember { mutableStateOf<List<InstalledIconPack>>(emptyList()) }
    var previewApps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var iconScanTick by remember { mutableIntStateOf(0) }
    var isRunningShizuku by remember { mutableStateOf(false) }

    LaunchedEffect(iconScanTick, config.icons.iconPackPackage) {
        installedPacks = withContext(Dispatchers.IO) { IconPackManager.discoverIconPacks(context) }
        previewApps = withContext(Dispatchers.IO) {
            IconPackManager.loadLaunchableApps(context, config.icons.iconPackPackage, iconSizePx = 128).take(4)
        }
        isDefaultHome = HomeRoleHelper.isDefaultHome(context)
    }

    fun applyImportedJson(raw: String, sourceLabel: String) {
        runCatching { ThemeConfig.fromJsonString(raw) }
            .onSuccess { imported ->
                onConfigChange(imported)
                if (overlayRunning) FrameOverlayService.startOrUpdate(context, imported)
                scope.launch { snackbarHostState.showSnackbar("Imported theme from $sourceLabel") }
            }
            .onFailure {
                scope.launch { snackbarHostState.showSnackbar("Invalid GlassFrame JSON theme") }
            }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            repository.importFontFromUri(uri)
                .onSuccess { (label, path) ->
                    onConfigChange(
                        config.copy(
                            typography = config.typography.copy(
                                fontId = "custom",
                                customFontName = label,
                                customFontPath = path
                            )
                        )
                    )
                    scope.launch { snackbarHostState.showSnackbar("Imported font: $label") }
                }
                .onFailure { err ->
                    scope.launch { snackbarHostState.showSnackbar(err.message ?: "Font import failed") }
                }
        }
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                scope.launch { snackbarHostState.showSnackbar("Unable to read selected JSON file") }
            } else {
                applyImportedJson(content, "file")
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(config.toJsonString().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Saved glassframe-theme.json") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not write JSON file") }
            }
        }
    }

    val installScriptExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(AdbHelperGenerator.buildInstallScript().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Saved install-glassframe.sh") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not write install script") }
            }
        }
    }

    val magiskExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    MagiskModuleExporter.writeModuleZip(
                        output = out,
                        config = config,
                        densityDpi = if (useDensityOverride) densityDpi.toInt() else null
                    )
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Exported Magisk/KernelSU module ZIP") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not export Magisk ZIP") }
            }
        }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Import Theme JSON") },
            text = {
                OutlinedTextField(
                    value = pasteJsonText,
                    onValueChange = { pasteJsonText = it },
                    placeholder = { Text("Paste glassframe.theme JSON here...") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showPasteDialog = false
                    applyImportedJson(pasteJsonText, "clipboard")
                    pasteJsonText = ""
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Home OS", fontSize = 10.5.sp, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Apps, null) },
                    label = { Text("Icons", fontSize = 10.5.sp, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.FontDownload, null) },
                    label = { Text("Fonts", fontSize = 10.5.sp, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Layers, null) },
                    label = { Text("Glass", fontSize = 10.5.sp, maxLines = 1) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Terminal, null) },
                    label = { Text("Shizuku", fontSize = 10.5.sp, maxLines = 1) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GlassFrame OS", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Default Launcher • Icon Packs • Liquid Glass • Shizuku",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = {
                    onConfigChange(ThemeConfig())
                    scope.launch { snackbarHostState.showSnackbar("Reset to iPhone Liquid Glass") }
                }) { Text("Reset", fontSize = 12.sp) }
            }

            // Live Preview Stage
            PhonePreviewStage(
                config = config,
                fontFamily = fontFamily,
                onToggleFullTrans = {
                    onConfigChange(
                        config.copy(frame = config.frame.copy(fullTransparencyMode = !config.frame.fullTransparencyMode))
                    )
                },
                onToggleOverlayEdge = {
                    onConfigChange(
                        config.copy(frame = config.frame.copy(overlayEdgeEnabled = !config.frame.overlayEdgeEnabled))
                    )
                }
            )

            // Built-in Preset Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuiltInPresets.forEach { preset ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            onConfigChange(preset.config)
                            if (overlayRunning) FrameOverlayService.startOrUpdate(context, preset.config)
                            scope.launch { snackbarHostState.showSnackbar("Applied ${preset.name}") }
                        },
                        label = { Text(preset.name, fontSize = 12.sp) }
                    )
                }
            }

            when (selectedTab) {
                0 -> HomeOsTab(
                    config = config,
                    isDefaultHome = isDefaultHome,
                    onSetDefaultHome = {
                        if (activity != null) {
                            HomeRoleHelper.requestDefaultHome(activity)
                            isDefaultHome = HomeRoleHelper.isDefaultHome(context)
                        }
                    },
                    onOpenHomeNow = { HomeRoleHelper.openGlassHomePreview(context) },
                    onOpenControlCenter = { GlassControlCenterActivity.launch(context, 0) },
                    onOpenGlassSettings = { GlassControlCenterActivity.launch(context, 2) },
                    onUpdate = { updated ->
                        onConfigChange(updated)
                        if (overlayRunning) FrameOverlayService.startOrUpdate(context, updated)
                    }
                )
                1 -> IconsTab(
                    config = config,
                    installedPacks = installedPacks,
                    previewApps = previewApps,
                    fontFamily = fontFamily,
                    onRefreshPacks = { iconScanTick++ },
                    onUpdate = onConfigChange
                )
                2 -> FontsTab(
                    config = config,
                    fontFamily = fontFamily,
                    onPickFontFile = {
                        fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream"))
                    },
                    onUpdate = onConfigChange
                )
                3 -> GlassTab(
                    config = config,
                    overlayRunning = overlayRunning,
                    onUpdate = { updated ->
                        onConfigChange(updated)
                        if (overlayRunning) FrameOverlayService.startOrUpdate(context, updated)
                    },
                    onToggleOverlay = {
                        if (overlayRunning) {
                            FrameOverlayService.stop(context)
                        } else if (!Settings.canDrawOverlays(context)) {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                            )
                            scope.launch { snackbarHostState.showSnackbar("Grant 'Display over other apps', then tap Start again.") }
                        } else {
                            FrameOverlayService.startOrUpdate(context, config)
                        }
                    }
                )
                4 -> ShizukuAndInstallTab(
                    config = config,
                    shizukuStatus = shizukuStatus,
                    shizukuLog = shizukuLog,
                    isBusy = isRunningShizuku,
                    savedPresets = savedPresets,
                    presetName = presetNameInput,
                    useDensityOverride = useDensityOverride,
                    densityDpi = densityDpi,
                    onConnectShizuku = { ShizukuManager.requestPermission(context) },
                    onApplyFullOs = {
                        scope.launch {
                            isRunningShizuku = true
                            ShizukuManager.applyFullOsShellSetup(
                                context = context,
                                config = config,
                                densityDpi = if (useDensityOverride) densityDpi.toInt() else null
                            )
                            isDefaultHome = HomeRoleHelper.isDefaultHome(context)
                            isRunningShizuku = false
                        }
                    },
                    onResetOs = {
                        scope.launch {
                            isRunningShizuku = true
                            ShizukuManager.resetOsDefaults()
                            isRunningShizuku = false
                        }
                    },
                    onExportMagisk = { magiskExportLauncher.launch("GlassFrame-LiquidOS-Magisk.zip") },
                    onToggleDensity = { useDensityOverride = it },
                    onDensityChange = { densityDpi = it },
                    onNameChange = { presetNameInput = it },
                    onSavePreset = {
                        savedPresets = repository.savePreset(presetNameInput, config)
                        presetNameInput = ""
                        scope.launch { snackbarHostState.showSnackbar("Preset saved offline") }
                    },
                    onLoadPreset = { preset ->
                        onConfigChange(preset.config)
                        if (overlayRunning) FrameOverlayService.startOrUpdate(context, preset.config)
                        scope.launch { snackbarHostState.showSnackbar("Loaded ${preset.name}") }
                    },
                    onDeletePreset = { id -> savedPresets = repository.deletePreset(id) },
                    onImportFile = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain")) },
                    onPasteImport = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        pasteJsonText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        showPasteDialog = true
                    },
                    onSaveJsonFile = { jsonExportLauncher.launch("glassframe-theme.json") },
                    onCopyJson = {
                        copyText(context, "GlassFrame Theme", config.toJsonString())
                        scope.launch { snackbarHostState.showSnackbar("Copied JSON theme pack") }
                    },
                    onShareJson = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "GlassFrame Studio Theme Pack")
                            putExtra(Intent.EXTRA_TEXT, config.toJsonString())
                        }
                        context.startActivity(Intent.createChooser(send, "Share Theme JSON"))
                    },
                    onCopyAdbInstall = {
                        copyText(context, "ADB Install Command", AdbHelperGenerator.buildAdbInstallCommand())
                        scope.launch { snackbarHostState.showSnackbar("Copied PC/Mac ADB install command") }
                    },
                    onCopyPhoneInstall = {
                        copyText(context, "Phone Install Command", AdbHelperGenerator.buildPhoneShellInstallCommand())
                        scope.launch { snackbarHostState.showSnackbar("Copied Shizuku/Termux install command") }
                    },
                    onSaveInstallScript = { installScriptExportLauncher.launch("install-glassframe.sh") },
                    onOpenDownloadLink = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AdbHelperGenerator.DRIVE_DOWNLOAD_URL)))
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun HomeOsTab(
    config: ThemeConfig,
    isDefaultHome: Boolean,
    onSetDefaultHome: () -> Unit,
    onOpenHomeNow: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenGlassSettings: () -> Unit,
    onUpdate: (ThemeConfig) -> Unit
) {
    val s = config.systemUi
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ControlCard("Register OS Home Launcher") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Default Home Screen Role",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isDefaultHome) Color(0xFF065F46) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isDefaultHome) "Active OS Home" else "Not Default",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDefaultHome) Color(0xFFA7F3D0) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                "Setting GlassFrame Home OS as your default launcher replaces your phone's home screen, app grid, search, dock, and icons with iPhone Liquid Glass every time you press Home.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSetDefaultHome, modifier = Modifier.weight(1f)) {
                    Text(if (isDefaultHome) "Change Default" else "Set as Home OS", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onOpenHomeNow, modifier = Modifier.weight(1f)) {
                    Text("Open Home OS", fontSize = 12.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenControlCenter, modifier = Modifier.weight(1f)) {
                    Text("Control Center", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onOpenGlassSettings, modifier = Modifier.weight(1f)) {
                    Text("Glass Settings", fontSize = 12.sp)
                }
            }
        }

        ControlCard("System-Wide Android Theme (Shizuku)") {
            LabelText("Android 12–16 SystemUI & Settings Palette")
            ChipRow(SystemThemeStyle.entries, s.systemThemeStyle, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(systemThemeStyle = it)))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Force System Dark Mode (cmd uimode)", fontSize = 12.5.sp)
                Switch(
                    checked = s.systemDarkMode,
                    onCheckedChange = { onUpdate(config.copy(systemUi = s.copy(systemDarkMode = it))) }
                )
            }
            Text(
                "When applied in the Shizuku tab, Android updates the accent palette inside the real Settings app, Notification Shade, Quick Settings, volume bar, and Material You apps without root.",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ControlCard("System UI Layout") {
            LabelText("Preview Screen")
            ChipRow(PreviewScreen.entries, s.previewScreen, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(previewScreen = it)))
            }
            LabelText("Wallpaper Backdrop")
            ChipRow(WallpaperStyle.entries, s.wallpaper, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(wallpaper = it)))
            }
            LabelText("Clock Position")
            ChipRow(ClockPosition.entries, s.clockPosition, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(clockPosition = it)))
            }
            LabelText("Battery Indicator")
            ChipRow(BatteryStyle.entries, s.batteryStyle, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(batteryStyle = it)))
            }
            LabelText("Navigation Bar")
            ChipRow(NavBarStyle.entries, s.navBarStyle, { it.label }) {
                onUpdate(config.copy(systemUi = s.copy(navBarStyle = it)))
            }
            SliderRow("OS Animation Speed (Shizuku)", s.animationScale, 0f..1.5f, "%.2fx".format(s.animationScale)) {
                onUpdate(config.copy(systemUi = s.copy(animationScale = it)))
            }
            LabelText("Accent Color")
            ColorSwatchRow(
                options = listOf("#0A84FF", "#64D2FF", "#BF5AF2", "#30D158", "#FF453A", "#FFD60A"),
                selectedHex = s.accentHex
            ) { hex ->
                onUpdate(config.copy(systemUi = s.copy(accentHex = hex)))
            }
        }
    }
}

@Composable
private fun IconsTab(
    config: ThemeConfig,
    installedPacks: List<InstalledIconPack>,
    previewApps: List<LaunchableApp>,
    fontFamily: FontFamily,
    onRefreshPacks: () -> Unit,
    onUpdate: (ThemeConfig) -> Unit
) {
    val ic = config.icons
    val accent = parseHexColor(config.systemUi.accentHex)

    ControlCard("Icon Packs & Glass Icons") {
        // Live preview of real installed apps with current Icon Pack + Glass Style
        if (previewApps.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    previewApps.forEach { app ->
                        HomeAppIconItem(
                            app = app,
                            config = config,
                            ink = Color.White,
                            fontFamily = fontFamily,
                            accent = accent,
                            showLabel = ic.showLabels,
                            onLaunch = {},
                            onOpenInfo = {}
                        )
                    }
                }
            }
        }

        LabelText("Built-In Icon Glass Style (Works on ALL Apps)")
        IconStyle.entries.forEach { style ->
            val active = ic.iconStyle == style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdate(config.copy(icons = ic.copy(iconStyle = style))) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(style.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(style.description, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (active) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LabelText("Installed Icon Packs (${installedPacks.size})")
            IconButton(onClick = onRefreshPacks) {
                Icon(Icons.Default.Refresh, contentDescription = "Rescan icon packs", modifier = Modifier.size(18.dp))
            }
        }

        // System default option
        IconPackChoiceRow(
            label = "System Default Icons",
            sub = "Uses each app's original icon + Glass mask above",
            selected = ic.iconPackPackage == null
        ) {
            onUpdate(config.copy(icons = ic.copy(iconPackPackage = null, iconPackName = "System Icons")))
        }

        if (installedPacks.isEmpty()) {
            Text(
                "No third-party Icon Packs detected yet. Install any ADW/Nova/Apex icon pack from the Play Store, then tap Refresh — GlassFrame Home OS will apply it automatically!",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            installedPacks.forEach { pack ->
                IconPackChoiceRow(
                    label = pack.label,
                    sub = pack.packageName,
                    selected = ic.iconPackPackage == pack.packageName
                ) {
                    onUpdate(config.copy(icons = ic.copy(iconPackPackage = pack.packageName, iconPackName = pack.label)))
                }
            }
        }

        SliderRow("Icon Size", ic.iconSizeDp, 44f..68f, "${ic.iconSizeDp.toInt()} dp") {
            onUpdate(config.copy(icons = ic.copy(iconSizeDp = it)))
        }
        SliderRow("Icon Corner Radius", ic.iconCornerDp, 4f..28f, "${ic.iconCornerDp.toInt()} dp") {
            onUpdate(config.copy(icons = ic.copy(iconCornerDp = it)))
        }
        LabelText("Home Grid Columns")
        ChipRow(listOf(3, 4, 5), ic.gridColumns, { "$it Cols" }) {
            onUpdate(config.copy(icons = ic.copy(gridColumns = it)))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Show App Labels", fontSize = 12.5.sp)
            Switch(checked = ic.showLabels, onCheckedChange = { onUpdate(config.copy(icons = ic.copy(showLabels = it))) })
        }
    }
}

@Composable
private fun IconPackChoiceRow(
    label: String,
    sub: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
            Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun FontsTab(
    config: ThemeConfig,
    fontFamily: FontFamily,
    onPickFontFile: () -> Unit,
    onUpdate: (ThemeConfig) -> Unit
) {
    val t = config.typography
    ControlCard("Font Studio") {
        Button(onClick = onPickFontFile, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Import Local .TTF / .OTF Font")
        }

        if (!t.customFontName.isNullOrBlank()) {
            FilterChip(
                selected = t.fontId == "custom",
                onClick = { onUpdate(config.copy(typography = t.copy(fontId = "custom"))) },
                label = { Text("Imported: ${t.customFontName}") },
                leadingIcon = if (t.fontId == "custom") ({ Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }) else null
            )
        }

        BuiltinFontOption.entries.forEach { option ->
            val active = t.fontId == option.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdate(config.copy(typography = t.copy(fontId = option.id))) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(option.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(option.sample, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                if (active) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }

        SliderRow("Font Scale (Applies via Shizuku too)", t.fontScalePercent, 80f..125f, "${t.fontScalePercent.toInt()}%") {
            onUpdate(config.copy(typography = t.copy(fontScalePercent = it)))
        }
        SliderRow("Font Weight", t.fontWeight.toFloat(), 300f..800f, "${t.fontWeight}") {
            onUpdate(config.copy(typography = t.copy(fontWeight = (it / 100f).toInt() * 100)))
        }
        SliderRow("Letter Spacing", t.letterSpacingEm, -0.04f..0.12f, "%.2fem".format(t.letterSpacingEm)) {
            onUpdate(config.copy(typography = t.copy(letterSpacingEm = it)))
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
            Column(Modifier.padding(12.dp)) {
                Text("LIVE SPECIMEN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("14:26 • Liquid Glass", fontFamily = fontFamily, fontSize = 22.sp, fontWeight = FontWeight(t.fontWeight))
                Text("0123456789 Aa Bb Cc iOS Frost", fontFamily = fontFamily, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GlassTab(
    config: ThemeConfig,
    overlayRunning: Boolean,
    onUpdate: (ThemeConfig) -> Unit,
    onToggleOverlay: () -> Unit
) {
    val f = config.frame
    ControlCard("iPhone Liquid Glass & Overlay") {
        LabelText("iOS Glass Material")
        ChipRow(GlassMaterial.entries, f.material, { it.label }) { mat ->
            onUpdate(config.copy(frame = f.withMaterial(mat)))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Floating Glass Frame Overlay", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                Text("Draws live iOS specular rim & blur over other apps.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onToggleOverlay) {
                Text(if (overlayRunning) "Stop" else "Start", fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Hardware Blur (Android 12+)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Uses native cross-window blur behind frame.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = f.overlayBlurEnabled, onCheckedChange = { onUpdate(config.copy(frame = f.copy(overlayBlurEnabled = it))) })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Control Center Edge Handle", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Tap glass pill on screen edge over any app to open Controls, Alerts & Settings.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = f.edgeHandleEnabled, onCheckedChange = { onUpdate(config.copy(frame = f.copy(edgeHandleEnabled = it))) })
        }

        if (f.edgeHandleEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = f.edgeHandleRightSide,
                    onClick = { onUpdate(config.copy(frame = f.copy(edgeHandleRightSide = true))) },
                    label = { Text("Right Edge", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = !f.edgeHandleRightSide,
                    onClick = { onUpdate(config.copy(frame = f.copy(edgeHandleRightSide = false))) },
                    label = { Text("Left Edge", fontSize = 12.sp) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Ultra-Clear Rim Only (0% Fill)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Pure transparent center with crisp specular rim.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = f.fullTransparencyMode, onCheckedChange = { onUpdate(config.copy(frame = f.copy(fullTransparencyMode = it))) })
        }

        SliderRow("Glass Fill Opacity", f.panelOpacityPercent, 0f..92f, if (f.fullTransparencyMode) "0% (Clear)" else "${f.panelOpacityPercent.toInt()}%") {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, panelOpacityPercent = it, fullTransparencyMode = false)))
        }
        SliderRow("Blur Depth", f.blurRadiusDp, 0f..32f, "${f.blurRadiusDp.toInt()} dp") {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, blurRadiusDp = it)))
        }
        SliderRow("Specular Rim Highlight", f.specularRimPercent, 0f..100f, "${f.specularRimPercent.toInt()}%") {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, specularRimPercent = it, borderOpacityPercent = it)))
        }
        SliderRow("Refraction Top Sheen", f.refractionSheenPercent, 0f..65f, "${f.refractionSheenPercent.toInt()}%") {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, refractionSheenPercent = it)))
        }
        SliderRow("Border Thickness", f.borderWidthDp, 0f..2.5f, "%.1f dp".format(f.borderWidthDp)) {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, borderWidthDp = it)))
        }
        SliderRow("Squircle Corner Radius", f.cornerRadiusDp, 8f..34f, "${f.cornerRadiusDp.toInt()} dp") {
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, cornerRadiusDp = it)))
        }

        LabelText("Glass Tint Color")
        ColorSwatchRow(
            options = listOf("#FFFFFF", "#F5F7FF", "#1C1C1E", "#64D2FF", "#BF5AF2", "#30D158"),
            selectedHex = f.tintHex
        ) { hex ->
            onUpdate(config.copy(frame = f.copy(material = GlassMaterial.CUSTOM, tintHex = hex)))
        }
    }
}

@Composable
private fun ShizukuAndInstallTab(
    config: ThemeConfig,
    shizukuStatus: ShizukuStatus,
    shizukuLog: String,
    isBusy: Boolean,
    savedPresets: List<ThemePreset>,
    presetName: String,
    useDensityOverride: Boolean,
    densityDpi: Float,
    onConnectShizuku: () -> Unit,
    onApplyFullOs: () -> Unit,
    onResetOs: () -> Unit,
    onExportMagisk: () -> Unit,
    onToggleDensity: (Boolean) -> Unit,
    onDensityChange: (Float) -> Unit,
    onNameChange: (String) -> Unit,
    onSavePreset: () -> Unit,
    onLoadPreset: (ThemePreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onImportFile: () -> Unit,
    onPasteImport: () -> Unit,
    onSaveJsonFile: () -> Unit,
    onCopyJson: () -> Unit,
    onShareJson: () -> Unit,
    onCopyAdbInstall: () -> Unit,
    onCopyPhoneInstall: () -> Unit,
    onSaveInstallScript: () -> Unit,
    onOpenDownloadLink: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ControlCard("Direct Shizuku OS Controller") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shizuku Privilege", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        shizukuStatus.serviceBound -> Color(0xFF065F46)
                        shizukuStatus.running -> Color(0xFF78350F)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = shizukuStatus.label,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Include Display Density (wm density)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(checked = useDensityOverride, onCheckedChange = onToggleDensity)
            }
            if (useDensityOverride) {
                SliderRow("Density Override", densityDpi, 320f..560f, "${densityDpi.toInt()} dpi") {
                    onDensityChange(it)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onConnectShizuku, modifier = Modifier.weight(1f)) {
                    Text(if (shizukuStatus.serviceBound) "Reconnect" else "Connect Shizuku", fontSize = 12.sp)
                }
                Button(
                    onClick = onApplyFullOs,
                    enabled = shizukuStatus.serviceBound && !isBusy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isBusy) "Applying..." else "Apply Whole OS", fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = onResetOs,
                enabled = shizukuStatus.serviceBound && !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset OS Settings & Palette to Stock", fontSize = 12.sp)
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Text(
                    text = shizukuLog,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            OutlinedButton(onClick = onExportMagisk, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export Magisk / KernelSU Module (.zip)", fontSize = 12.sp)
            }

            Text(
                "Honest Android scope: Shizuku provides shell access (uid 2000), not root (uid 0). Without root, GlassFrame replaces your Home OS launcher, app icons/packs, Control Center + live notifications, Glass Settings hub, and applies Android 12–16 system-wide Monet palette/font/density/dark mode across Settings & SystemUI. For custom compiled XML/blur inside read-only /system/priv-app/SystemUI & Settings APKs, export the Magisk / KernelSU module ZIP above on a rooted phone.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ControlCard("Install to Phone Command") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.InstallMobile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Installs APK, grants overlay permission, and launches.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Text(
                    text = AdbHelperGenerator.buildAdbInstallCommand(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCopyAdbInstall, modifier = Modifier.weight(1f)) { Text("Copy ADB", fontSize = 12.sp) }
                OutlinedButton(onClick = onCopyPhoneInstall, modifier = Modifier.weight(1f)) { Text("Copy Phone", fontSize = 12.sp) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaveInstallScript, modifier = Modifier.weight(1f)) { Text("Save .sh", fontSize = 12.sp) }
                OutlinedButton(onClick = onOpenDownloadLink, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Get APK", fontSize = 12.sp)
                }
            }
        }

        ControlCard("Local Presets & Theme Packs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = onNameChange,
                    placeholder = { Text("Preset name", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = onSavePreset) { Text("Save") }
            }
            savedPresets.forEach { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { onLoadPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(preset.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("${preset.config.frame.material.label} • ${preset.config.icons.iconPackName}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeletePreset(preset.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImportFile, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onPasteImport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ContentPaste, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Paste", fontSize = 12.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopyJson, modifier = Modifier.weight(1f)) { Text("Copy", fontSize = 12.sp) }
                OutlinedButton(onClick = onSaveJsonFile, modifier = Modifier.weight(1f)) { Text("Save", fontSize = 12.sp) }
                Button(onClick = onShareJson, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ControlCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun LabelText(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> ChipRow(items: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            FilterChip(selected = item == selected, onClick = { onSelect(item) }, label = { Text(label(item), fontSize = 12.sp) })
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(readout, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ColorSwatchRow(options: List<String>, selectedHex: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { hex ->
            val active = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .border(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}
