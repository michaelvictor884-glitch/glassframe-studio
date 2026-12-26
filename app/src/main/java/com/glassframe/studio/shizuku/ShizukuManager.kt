package com.glassframe.studio.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.glassframe.studio.model.NavBarStyle
import com.glassframe.studio.model.ThemeConfig
import com.glassframe.studio.util.AdbHelperGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.Locale

data class ShizukuStatus(
    val installed: Boolean = false,
    val running: Boolean = false,
    val granted: Boolean = false,
    val serviceBound: Boolean = false,
    val uid: Int = -1
) {
    val label: String
        get() = when {
            !running -> if (installed) "Shizuku Stopped" else "Shizuku Not Installed"
            !granted -> "Tap to Grant Shizuku"
            uid == 0 -> "Root Connected (uid 0)"
            uid == 2000 -> "Shell Active (uid 2000)"
            serviceBound -> "Shizuku Connected"
            else -> "Granted — Connecting..."
        }
}

/**
 * Official Shizuku 13.1.5 manager using UserService AIDL binding (zero private-API hacks).
 * Runs elevated shell commands (uid 2000) for launcher registration, permissions, font scale,
 * display density, immersive bar mode, and animation speed.
 */
object ShizukuManager {

    private const val REQUEST_CODE_SHIZUKU = 8841
    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val _log = MutableStateFlow("Ready. Start Shizuku app and grant access to apply OS shell settings directly.")
    val log: StateFlow<String> = _log.asStateFlow()

    private var shellService: IShellService? = null
    private var listenersRegistered = false
    private var cachedAppContext: Context? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                shellService = IShellService.Stub.asInterface(binder)
                appendLog("Shizuku shell service connected.")
                cachedAppContext?.let { refreshStatus(it) }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            appendLog("Shizuku shell service disconnected.")
            cachedAppContext?.let { refreshStatus(it) }
        }
    }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        cachedAppContext?.let { refreshStatus(it) }
        bindIfReady()
    }

    private val deadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        cachedAppContext?.let { refreshStatus(it) }
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQUEST_CODE_SHIZUKU) {
            val ok = result == PackageManager.PERMISSION_GRANTED
            appendLog(if (ok) "Shizuku permission granted." else "Shizuku permission denied.")
            cachedAppContext?.let { refreshStatus(it) }
            if (ok) bindIfReady()
        }
    }

    fun init(context: Context) {
        cachedAppContext = context.applicationContext
        if (!listenersRegistered) {
            runCatching {
                Shizuku.addBinderReceivedListenerSticky(binderListener)
                Shizuku.addBinderDeadListener(deadListener)
                Shizuku.addRequestPermissionResultListener(permissionListener)
                listenersRegistered = true
            }
        }
        refreshStatus(context)
        bindIfReady()
    }

    fun refreshStatus(context: Context) {
        val installed = AdbHelperGenerator.isShizukuInstalled(context)
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = if (running) {
            runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
        } else false
        val uid = if (running) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1
        _status.value = ShizukuStatus(
            installed = installed,
            running = running,
            granted = granted,
            serviceBound = shellService != null,
            uid = uid
        )
    }

    fun requestPermission(context: Context) {
        refreshStatus(context)
        if (!_status.value.running) {
            appendLog("Shizuku is not running. Open the Shizuku app and start it via Wireless Debugging or ADB first.")
            return
        }
        if (_status.value.granted) {
            bindIfReady()
            appendLog("Already granted. Binding Shizuku shell service...")
            return
        }
        runCatching {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        }.onFailure {
            appendLog("Could not request Shizuku permission: ${it.message}")
        }
    }

    private fun bindIfReady() {
        val s = _status.value
        val ctx = cachedAppContext ?: return
        if (!s.running || !s.granted || shellService != null) return
        runCatching {
            val args = Shizuku.UserServiceArgs(ComponentName(ctx.packageName, ShellUserService::class.java.name))
                .daemon(false)
                .processNameSuffix("shizuku_shell")
                .debuggable(false)
                .version(2)
            Shizuku.bindUserService(args, serviceConnection)
        }.onFailure {
            appendLog("Bind failed: ${it.message}")
        }
    }

    suspend fun runCommand(command: String): String = withContext(Dispatchers.IO) {
        val svc = shellService
        if (svc == null) {
            val msg = "Shizuku shell service not bound yet. Tap 'Connect Shizuku' first."
            appendLog(msg)
            return@withContext msg
        }
        appendLog("$ $command")
        val output = runCatching { svc.exec(command) }.getOrElse { "IPC error: ${it.message}" }
        appendLog(output)
        output
    }

    suspend fun applyFullOsShellSetup(
        context: Context,
        config: ThemeConfig,
        densityDpi: Int? = null
    ) {
        val pkg = context.packageName
        val accentHex = config.systemUi.accentHex.removePrefix("#").uppercase(Locale.US).padStart(6, '0').takeLast(6)
        val paletteJson = """{"android.theme.customization.color_source":"preset","android.theme.customization.system_palette":"$accentHex","android.theme.customization.accent_color":"$accentHex","android.theme.customization.theme_style":"${config.systemUi.systemThemeStyle.styleKey}"}"""
        val fontScale = String.format(Locale.US, "%.2f", (config.typography.fontScalePercent / 100f).coerceIn(0.8f, 1.3f))
        val animScale = String.format(Locale.US, "%.2f", config.systemUi.animationScale.coerceIn(0f, 1.5f))
        val nightMode = if (config.systemUi.systemDarkMode) "yes" else "no"
        val immersiveValue = when (config.systemUi.navBarStyle) {
            NavBarStyle.HIDDEN -> "immersive.full=*"
            NavBarStyle.DOCK -> "immersive.navigation=*"
            NavBarStyle.PILL, NavBarStyle.BUTTONS -> "null"
        }

        val commands = mutableListOf(
            "pm grant $pkg android.permission.WRITE_SECURE_SETTINGS",
            "appops set $pkg SYSTEM_ALERT_WINDOW allow",
            "appops set $pkg WRITE_SETTINGS allow",
            "cmd package set-home-activity $pkg/.launcher.GlassHomeActivity",
            "settings put secure theme_customization_overlay_packages '$paletteJson'",
            "cmd uimode night $nightMode",
            "settings put system font_scale $fontScale",
            "settings put global window_animation_scale $animScale",
            "settings put global transition_animation_scale $animScale",
            "settings put global animator_duration_scale $animScale"
        )
        if (densityDpi != null) {
            commands += "wm density $densityDpi"
        }
        commands += if (immersiveValue == "null") {
            "settings delete global policy_control"
        } else {
            "settings put global policy_control \"$immersiveValue\""
        }

        appendLog("— Applying system-wide Liquid Glass palette, launcher & controls via Shizuku —")
        for (cmd in commands) {
            runCommand(cmd)
        }
        appendLog("— Done! System Settings/SystemUI palette updated + press Home for GlassFrame OS. —")
    }

    suspend fun resetOsDefaults() {
        appendLog("— Resetting OS settings & palette to stock defaults —")
        runCommand("settings delete secure theme_customization_overlay_packages")
        runCommand("settings put system font_scale 1.0")
        runCommand("wm density reset")
        runCommand("settings delete global policy_control")
        runCommand("settings put global window_animation_scale 1.0")
        runCommand("settings put global transition_animation_scale 1.0")
        runCommand("settings put global animator_duration_scale 1.0")
        appendLog("— Reset complete. —")
    }

    private fun appendLog(line: String) {
        val current = _log.value
        val next = (if (current.length > 3500) current.takeLast(2500) else current) + "\n" + line
        _log.value = next.trimStart()
    }
}
