package com.glassframe.studio.ui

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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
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
import com.glassframe.studio.data.ThemeRepository
import com.glassframe.studio.model.BatteryStyle
import com.glassframe.studio.model.BuiltInPresets
import com.glassframe.studio.model.BuiltinFontOption
import com.glassframe.studio.model.ClockPosition
import com.glassframe.studio.model.GlassMaterial
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.PreviewScreen
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.model.ThemePreset
import com.glassframe.studio.model.WallpaperStyle
import com.glassframe.studio.model.parseHexColor
import com.glassframe.studio.overlay.FrameOverlayService
import com.glassframe.studio.ui.components.PhonePreviewStage
import com.glassframe.studio.ui.theme.rememberActiveFontFamily
import com.glassframe.studio.util.AdbHelperGenerator
import kotlinx.coroutines.launch

@Composable
fun GlassFrameApp(
    config: ThemeConfig,
    repository: ThemeRepository,
    onConfigChange: (ThemeConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val overlayRunning by FrameOverlayService.isRunning.collectAsState()
    val fontFamily = rememberActiveFontFamily(config.typography)

    var selectedTab by remember { mutableIntStateOf(2) }
    var savedPresets by remember { mutableStateOf(repository.loadSavedPresets()) }
    var presetNameInput by remember { mutableStateOf("") }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteJsonText by remember { mutableStateOf("") }
    var useDensityOverride by remember { mutableStateOf(false) }
    var densityDpi by remember { mutableFloatStateOf(420f) }

    val shizukuInstalled = remember(context) { AdbHelperGenerator.isShizukuInstalled(context) }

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

    val scriptExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript")
    ) { uri: Uri? ->
        if (uri != null) {
            val script = AdbHelperGenerator.buildApplyScript(
                config = config,
                displayDensityOverride = if (useDensityOverride) densityDpi.toInt() else null
            )
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(script.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("Saved ADB/Shizuku script") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Could not write shell script") }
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
                }) {
                    Text("Apply")
                }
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
                    icon = { Icon(Icons.Default.Palette, null) },
                    label = { Text("System UI") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.FontDownload, null) },
                    label = { Text("Fonts") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Layers, null) },
                    label = { Text("iOS Glass") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Bookmark, null) },
                    label = { Text("Install") }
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
                    Text("GlassFrame Studio", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "iPhone Liquid Glass • Fonts • System UI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = {
                    onConfigChange(ThemeConfig())
                    scope.launch { snackbarHostState.showSnackbar("Reset to iPhone Liquid Glass") }
                }) {
                    Text("Reset", fontSize = 12.sp)
                }
            }

            // Live Phone Preview
            PhonePreviewStage(
                config = config,
                fontFamily = fontFamily,
                onToggleFullTrans = {
                    onConfigChange(
                        config.copy(
                            frame = config.frame.copy(fullTransparencyMode = !config.frame.fullTransparencyMode)
                        )
                    )
                },
                onToggleOverlayEdge = {
                    onConfigChange(
                        config.copy(
                            frame = config.frame.copy(overlayEdgeEnabled = !config.frame.overlayEdgeEnabled)
                        )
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
                0 -> SystemUiTab(config) { updated ->
                    onConfigChange(updated)
                    if (overlayRunning) FrameOverlayService.startOrUpdate(context, updated)
                }
                1 -> FontsTab(
                    config = config,
                    fontFamily = fontFamily,
                    onPickFontFile = {
                        fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream"))
                    },
                    onUpdate = onConfigChange
                )
                2 -> FramesTab(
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
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                            scope.launch {
                                snackbarHostState.showSnackbar("Grant 'Display over other apps', then tap Start again.")
                            }
                        } else {
                            FrameOverlayService.startOrUpdate(context, config)
                        }
                    }
                )
                3 -> PresetsAndInstallTab(
                    config = config,
                    savedPresets = savedPresets,
                    presetName = presetNameInput,
                    shizukuInstalled = shizukuInstalled,
                    useDensityOverride = useDensityOverride,
                    densityDpi = densityDpi,
                    onNameChange = { presetNameInput = it },
                    onSave = {
                        savedPresets = repository.savePreset(presetNameInput, config)
                        presetNameInput = ""
                        scope.launch { snackbarHostState.showSnackbar("Preset saved offline") }
                    },
                    onLoad = { preset ->
                        onConfigChange(preset.config)
                        if (overlayRunning) FrameOverlayService.startOrUpdate(context, preset.config)
                        scope.launch { snackbarHostState.showSnackbar("Loaded ${preset.name}") }
                    },
                    onDelete = { id -> savedPresets = repository.deletePreset(id) },
                    onImportFile = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain")) },
                    onPasteImport = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        pasteJsonText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        showPasteDialog = true
                    },
                    onSaveFile = { jsonExportLauncher.launch("glassframe-theme.json") },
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
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Could not open browser") }
                        }
                    },
                    onToggleDensity = { useDensityOverride = it },
                    onDensityChange = { densityDpi = it },
                    onCopyAdbApply = {
                        val script = AdbHelperGenerator.buildApplyScript(config, if (useDensityOverride) densityDpi.toInt() else null)
                        copyText(context, "GlassFrame ADB Script", script)
                        scope.launch { snackbarHostState.showSnackbar("Copied ADB / Shizuku apply script") }
                    },
                    onCopyAdbReset = {
                        copyText(context, "GlassFrame Reset Script", AdbHelperGenerator.buildResetScript())
                        scope.launch { snackbarHostState.showSnackbar("Copied ADB reset script") }
                    },
                    onExportScriptFile = { scriptExportLauncher.launch("apply-glassframe.sh") }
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
private fun SystemUiTab(config: ThemeConfig, onUpdate: (ThemeConfig) -> Unit) {
    val s = config.systemUi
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

        LabelText("Quick Settings Grid")
        ChipRow(listOf(2, 3), s.qsColumns, { "$it Columns" }) {
            onUpdate(config.copy(systemUi = s.copy(qsColumns = it)))
        }

        SliderRow("Status Bar Height", s.statusBarHeightDp, 24f..42f, "${s.statusBarHeightDp.toInt()} dp") {
            onUpdate(config.copy(systemUi = s.copy(statusBarHeightDp = it)))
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

        SliderRow("Font Scale", t.fontScalePercent, 80f..125f, "${t.fontScalePercent.toInt()}%") {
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
private fun FramesTab(
    config: ThemeConfig,
    overlayRunning: Boolean,
    onUpdate: (ThemeConfig) -> Unit,
    onToggleOverlay: () -> Unit
) {
    val f = config.frame
    ControlCard("iPhone Liquid Glass & Frames") {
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
                Text("Floating Glass Overlay", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                Text("Draws live specular rim & blur over apps.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text("Enables native cross-window blur behind frame.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = f.overlayBlurEnabled,
                onCheckedChange = { onUpdate(config.copy(frame = f.copy(overlayBlurEnabled = it))) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Ultra-Clear Rim Only (0% Fill)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Pure transparent center with bright iOS rim.", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = f.fullTransparencyMode,
                onCheckedChange = { onUpdate(config.copy(frame = f.copy(fullTransparencyMode = it))) }
            )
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
private fun PresetsAndInstallTab(
    config: ThemeConfig,
    savedPresets: List<ThemePreset>,
    presetName: String,
    shizukuInstalled: Boolean,
    useDensityOverride: Boolean,
    densityDpi: Float,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onLoad: (ThemePreset) -> Unit,
    onDelete: (String) -> Unit,
    onImportFile: () -> Unit,
    onPasteImport: () -> Unit,
    onSaveFile: () -> Unit,
    onCopyJson: () -> Unit,
    onShareJson: () -> Unit,
    onCopyAdbInstall: () -> Unit,
    onCopyPhoneInstall: () -> Unit,
    onSaveInstallScript: () -> Unit,
    onOpenDownloadLink: () -> Unit,
    onToggleDensity: (Boolean) -> Unit,
    onDensityChange: (Float) -> Unit,
    onCopyAdbApply: () -> Unit,
    onCopyAdbReset: () -> Unit,
    onExportScriptFile: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // NEW: Install to Phone Command Card
        ControlCard("Install to Phone Command") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.InstallMobile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Installs APK, grants overlay permission, and launches.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            LabelText("PC / Mac (USB or Wireless ADB)")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Text(
                    text = AdbHelperGenerator.buildAdbInstallCommand(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            LabelText("On-Phone (Shizuku rish / Termux)")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Text(
                    text = AdbHelperGenerator.buildPhoneShellInstallCommand(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCopyAdbInstall, modifier = Modifier.weight(1f)) {
                    Text("Copy ADB", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onCopyPhoneInstall, modifier = Modifier.weight(1f)) {
                    Text("Copy Phone", fontSize = 12.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaveInstallScript, modifier = Modifier.weight(1f)) {
                    Text("Save install.sh", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onOpenDownloadLink, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Get APK", fontSize = 12.sp)
                }
            }
        }

        // Local Presets & Theme Packs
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
                Button(onClick = onSave) { Text("Save") }
            }

            if (savedPresets.isEmpty()) {
                Text(
                    "No custom presets saved yet. Save your current configuration offline above.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                savedPresets.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { onLoad(preset) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(preset.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                "${preset.config.frame.material.label} • ${preset.config.frame.specularRimPercent.toInt()}% rim",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDelete(preset.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            LabelText("Import Theme Pack")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onImportFile, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import .JSON", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onPasteImport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ContentPaste, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste JSON", fontSize = 12.sp)
                }
            }

            LabelText("Export / Share Theme Pack")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCopyJson, modifier = Modifier.weight(1f)) {
                    Text("Copy", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onSaveFile, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save File", fontSize = 12.sp)
                }
                Button(onClick = onShareJson, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", fontSize = 12.sp)
                }
            }
        }

        // Shizuku / ADB System Tweak Helper
        ControlCard("Shizuku / ADB System Tweaks") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Terminal, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("System-Wide Commands", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (shizukuInstalled) Color(0xFF065F46) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (shizukuInstalled) "Shizuku Detected" else "ADB Ready",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (shizukuInstalled) Color(0xFFA7F3D0) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Include display density (wm density)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Switch(checked = useDensityOverride, onCheckedChange = onToggleDensity)
            }
            if (useDensityOverride) {
                SliderRow("Display Density Override", densityDpi, 320f..560f, "${densityDpi.toInt()} dpi") {
                    onDensityChange(it)
                }
            }

            val scriptPreview = AdbHelperGenerator.buildApplyScript(
                config = config,
                displayDensityOverride = if (useDensityOverride) densityDpi.toInt() else null
            )
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)) {
                Text(
                    text = scriptPreview,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCopyAdbApply, modifier = Modifier.weight(1f)) {
                    Text("Copy Apply", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onCopyAdbReset, modifier = Modifier.weight(1f)) {
                    Text("Copy Reset", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onExportScriptFile) {
                    Text(".sh", fontSize = 12.sp)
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun LabelText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun <T> ChipRow(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(label(item), fontSize = 12.sp) }
            )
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
private fun ColorSwatchRow(
    options: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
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
