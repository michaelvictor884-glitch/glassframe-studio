package com.glassframe.studio.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.glassframe.studio.MainActivity
import com.glassframe.studio.R
import com.glassframe.studio.model.ThemeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Draws a real non-touch-blocking transparent glass bezel frame over other Android apps
 * using SYSTEM_ALERT_WINDOW ("Display over other apps").
 */
class FrameOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: FrameOverlayView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, buildNotification())
                val json = intent?.getStringExtra(EXTRA_CONFIG_JSON)
                val config = json?.let { runCatching { ThemeConfig.fromJsonString(it) }.getOrNull() }
                    ?: ThemeConfig()
                attachOrUpdateOverlay(config)
                _isRunning.value = true
                requestTileRefresh()
            }
        }
        return START_STICKY
    }

    private fun requestTileRefresh() {
        runCatching {
            android.service.quicksettings.TileService.requestListeningState(
                this,
                android.content.ComponentName(this, FrameOverlayTileService::class.java)
            )
        }
    }

    private fun attachOrUpdateOverlay(config: ThemeConfig) {
        val view = overlayView ?: FrameOverlayView(this).also { created ->
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            windowManager?.addView(created, params)
            overlayView = created
        }
        view.applyConfig(config)
    }

    override fun onDestroy() {
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        _isRunning.value = false
        requestTileRefresh()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.overlay_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, FrameOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Transparency Frame Active")
            .setContentText("Tap Stop to dismiss your floating screen frame.")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, "Stop Frame", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "glassframe_overlay_channel"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START_OR_UPDATE = "com.glassframe.studio.action.START_OR_UPDATE"
        const val ACTION_STOP = "com.glassframe.studio.action.STOP"
        const val EXTRA_CONFIG_JSON = "extra_config_json"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun startOrUpdate(context: Context, config: ThemeConfig) {
            val intent = Intent(context, FrameOverlayService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_CONFIG_JSON, config.toJsonString())
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, FrameOverlayService::class.java).apply { action = ACTION_STOP }
            )
        }
    }
}

private class FrameOverlayView(context: Context) : View(context) {
    private val rect = RectF()
    private val innerRect = RectF()

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val subtleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var insetPx = dp(6f)
    private var radiusPx = dp(28f)
    private var strokePx = dp(1.5f)
    private var activeBorderColor = Color.parseColor("#B838BDF8")
    private var activeGlowColor = Color.parseColor("#4438BDF8")
    private var activeFillColor = Color.TRANSPARENT

    fun applyConfig(config: ThemeConfig) {
        val f = config.frame
        val accentRgb = runCatching { Color.parseColor(config.systemUi.accentHex) }
            .getOrDefault(Color.parseColor("#38BDF8"))
        val tintRgb = runCatching { Color.parseColor(f.tintHex) }
            .getOrDefault(Color.WHITE)

        insetPx = dp(f.edgeInsetDp.coerceIn(2f, 24f))
        radiusPx = dp((f.cornerRadiusDp + 10f).coerceIn(8f, 44f))
        strokePx = dp(f.borderWidthDp.coerceAtLeast(1f))

        val borderAlpha = ((f.borderOpacityPercent / 100f) * 255f).toInt().coerceIn(40, 240)
        activeBorderColor = Color.argb(
            borderAlpha,
            Color.red(accentRgb),
            Color.green(accentRgb),
            Color.blue(accentRgb)
        )
        activeGlowColor = Color.argb(
            (borderAlpha * 0.35f).toInt(),
            Color.red(accentRgb),
            Color.green(accentRgb),
            Color.blue(accentRgb)
        )
        val fillAlpha = if (f.fullTransparencyMode) 0 else ((f.panelOpacityPercent / 100f) * 28f).toInt()
        activeFillColor = Color.argb(
            fillAlpha,
            Color.red(tintRgb),
            Color.green(tintRgb),
            Color.blue(tintRgb)
        )
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val half = strokePx / 2f
        rect.set(insetPx + half, insetPx + half, width - insetPx - half, height - insetPx - half)
        innerRect.set(rect.left + dp(2.5f), rect.top + dp(2.5f), rect.right - dp(2.5f), rect.bottom - dp(2.5f))

        if (Color.alpha(activeFillColor) > 0) {
            subtleFillPaint.color = activeFillColor
            canvas.drawRoundRect(rect, radiusPx, radiusPx, subtleFillPaint)
        }

        glowPaint.color = activeGlowColor
        glowPaint.strokeWidth = strokePx * 4f
        canvas.drawRoundRect(rect, radiusPx, radiusPx, glowPaint)

        borderPaint.color = activeBorderColor
        borderPaint.strokeWidth = strokePx
        canvas.drawRoundRect(rect, radiusPx, radiusPx, borderPaint)

        borderPaint.strokeWidth = dp(0.6f)
        borderPaint.alpha = (borderPaint.alpha * 0.45f).toInt()
        canvas.drawRoundRect(innerRect, (radiusPx - dp(2f)).coerceAtLeast(4f), (radiusPx - dp(2f)).coerceAtLeast(4f), borderPaint)
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
}
