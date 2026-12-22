package com.glassframe.studio.overlay

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.glassframe.studio.data.ThemeRepository

/**
 * Quick Settings tile allowing users to toggle the floating transparent screen frame
 * straight from the Android notification shade.
 */
class FrameOverlayTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val running = FrameOverlayService.isRunning.value
        if (running) {
            FrameOverlayService.stop(this)
            setTileState(Tile.STATE_INACTIVE, "Off")
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    android.app.PendingIntent.getActivity(
                        this,
                        101,
                        intent,
                        android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }

        val config = ThemeRepository(applicationContext).loadActiveConfig()
        FrameOverlayService.startOrUpdate(this, config)
        setTileState(Tile.STATE_ACTIVE, if (config.frame.fullTransparencyMode) "Clear Frame" else "Glass Frame")
    }

    private fun refreshTileState() {
        val active = FrameOverlayService.isRunning.value
        if (active) {
            val config = ThemeRepository(applicationContext).loadActiveConfig()
            setTileState(Tile.STATE_ACTIVE, if (config.frame.fullTransparencyMode) "Clear Frame" else "Glass Frame")
        } else {
            setTileState(Tile.STATE_INACTIVE, "Off")
        }
    }

    private fun setTileState(state: Int, subtitle: String) {
        val tile = qsTile ?: return
        tile.state = state
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.updateTile()
    }
}
