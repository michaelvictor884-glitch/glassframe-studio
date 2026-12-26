package com.glassframe.studio.control

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings

/**
 * Reads and modifies REAL Android system settings directly from GlassFrame's Liquid Glass
 * Control Center and Liquid Glass Settings Hub.
 */
object SystemControlsHelper {

    fun canWriteSystemSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
    }

    fun getBrightnessPercent(context: Context): Int {
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        return ((raw / 255f) * 100f).toInt().coerceIn(1, 100)
    }

    fun setBrightnessPercent(context: Context, percent: Int): Boolean {
        if (!canWriteSystemSettings(context)) return false
        val value = ((percent.coerceIn(1, 100) / 100f) * 255f).toInt().coerceIn(1, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            true
        }.getOrDefault(false)
    }

    fun getAutoRotate(context: Context): Boolean {
        return runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION) == 1
        }.getOrDefault(true)
    }

    fun setAutoRotate(context: Context, enabled: Boolean): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0
            )
            true
        }.getOrDefault(false)
    }

    fun getScreenTimeoutSeconds(context: Context): Int {
        val ms = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        }.getOrDefault(60_000)
        return (ms / 1000).coerceAtLeast(15)
    }

    fun setScreenTimeoutSeconds(context: Context, seconds: Int): Boolean {
        if (!canWriteSystemSettings(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                seconds.coerceIn(15, 1800) * 1000
            )
            true
        }.getOrDefault(false)
    }

    fun getVolumeFraction(context: Context, stream: Int): Float {
        val am = context.getSystemService(AudioManager::class.java) ?: return 0.5f
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        return (am.getStreamVolume(stream).toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setVolumeFraction(context: Context, stream: Int, fraction: Float) {
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).toInt()
        runCatching { am.setStreamVolume(stream, target, 0) }
    }

    fun setTorch(context: Context, enabled: Boolean): Boolean {
        return runCatching {
            val cm = context.getSystemService(CameraManager::class.java) ?: return false
            val torchId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(torchId, enabled)
            true
        }.getOrDefault(false)
    }

    fun isWifiConnected(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun isCellularConnected(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    fun getBatteryPercent(context: Context): Int {
        val bm = context.getSystemService(BatteryManager::class.java) ?: return 100
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    fun openPanel(context: Context, action: String, fallbackAction: String = Settings.ACTION_SETTINGS) {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val fallback = Intent(fallbackAction).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun openInternetPanel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            openPanel(context, Settings.Panel.ACTION_INTERNET_CONNECTIVITY, Settings.ACTION_WIFI_SETTINGS)
        } else {
            openPanel(context, Settings.ACTION_WIFI_SETTINGS)
        }
    }

    fun openBluetoothSettings(context: Context) = openPanel(context, Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openDisplaySettings(context: Context) = openPanel(context, Settings.ACTION_DISPLAY_SETTINGS)
    fun openSoundSettings(context: Context) = openPanel(context, Settings.ACTION_SOUND_SETTINGS)
    fun openBatterySettings(context: Context) = openPanel(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS)
    fun openAirplaneSettings(context: Context) = openPanel(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
    fun openSystemSettings(context: Context) = openPanel(context, Settings.ACTION_SETTINGS)
}
