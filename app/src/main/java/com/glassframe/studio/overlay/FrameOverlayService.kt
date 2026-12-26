package com.glassframe.studio.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.service.quicksettings.TileService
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
 * Draws a real non-touch-blocking iPhone-style Liquid Glass transparent frame over other apps
 * using SYSTEM_ALERT_WINDOW ("Display over other apps") and optional Android 12+ cross-window blur.
 */
class FrameOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: FrameOverlayView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var edgeHandleView: View? = null
    private var edgeHandleParams: WindowManager.LayoutParams? = null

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
            TileService.requestListeningState(
                this,
                ComponentName(this, FrameOverlayTileService::class.java)
            )
        }
    }

    private fun attachOrUpdateOverlay(config: ThemeConfig) {
        val wm = windowManager ?: return
        val blurPx = computeBlurRadiusPx(config, wm)

        val view = overlayView ?: FrameOverlayView(this).also { created ->
            val flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                (if (blurPx > 0) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    blurBehindRadius = blurPx
                }
            }
            wm.addView(created, params)
            overlayView = created
            overlayParams = params
        }

        overlayParams?.let { params ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val wantBlur = blurPx > 0
                val hasBlurFlag = (params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND) != 0
                if (wantBlur != hasBlurFlag || params.blurBehindRadius != blurPx) {
                    params.flags = if (wantBlur) {
                        params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                    } else {
                        params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                    }
                    params.blurBehindRadius = blurPx
                    runCatching { wm.updateViewLayout(view, params) }
                }
            }
        }

        view.applyConfig(config)
        syncEdgeHandle(wm, config)
    }

    private fun syncEdgeHandle(wm: WindowManager, config: ThemeConfig) {
        if (!config.frame.edgeHandleEnabled) {
            edgeHandleView?.let { runCatching { wm.removeView(it) } }
            edgeHandleView = null
            edgeHandleParams = null
            return
        }

        val handleW = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12f, resources.displayMetrics).toInt()
        val handleH = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 92f, resources.displayMetrics).toInt()
        val sideGravity = if (config.frame.edgeHandleRightSide) Gravity.END else Gravity.START

        val existing = edgeHandleView
        if (existing == null) {
            val pill = EdgeHandleView(this).apply {
                setOnClickListener {
                    com.glassframe.studio.control.GlassControlCenterActivity.launch(this@FrameOverlayService, 0)
                }
            }
            val params = WindowManager.LayoutParams(
                handleW,
                handleH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = sideGravity or Gravity.CENTER_VERTICAL
                x = 0
                y = -TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 60f, resources.displayMetrics).toInt()
            }
            runCatching {
                wm.addView(pill, params)
                edgeHandleView = pill
                edgeHandleParams = params
            }
        } else {
            edgeHandleParams?.let { params ->
                val targetGravity = sideGravity or Gravity.CENTER_VERTICAL
                if (params.gravity != targetGravity) {
                    params.gravity = targetGravity
                    runCatching { wm.updateViewLayout(existing, params) }
                }
            }
        }
    }

    private fun computeBlurRadiusPx(config: ThemeConfig, wm: WindowManager): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
        if (!config.frame.overlayBlurEnabled || config.frame.fullTransparencyMode) return 0
        val supportsBlur = runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)
        if (!supportsBlur) return 0
        val dpVal = config.frame.blurRadiusDp.coerceIn(0f, 32f)
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dpVal * 0.65f,
            resources.displayMetrics
        ).toInt()
    }

    override fun onDestroy() {
        edgeHandleView?.let { runCatching { windowManager?.removeView(it) } }
        edgeHandleView = null
        edgeHandleParams = null
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        overlayParams = null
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
            .setContentTitle("iOS Liquid Glass Frame Active")
            .setContentText("Tap Stop to dismiss your floating glass frame.")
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

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private var insetPx = dp(6f)
    private var radiusPx = dp(32f)
    private var strokePx = dp(1.2f)
    private var rimAlpha = 0.68f
    private var sheenAlpha = 0.30f
    private var tintColor = Color.WHITE
    private var fillAlpha = 0

    fun applyConfig(config: ThemeConfig) {
        val f = config.frame
        tintColor = runCatching { Color.parseColor(f.tintHex) }.getOrDefault(Color.WHITE)

        insetPx = dp(f.edgeInsetDp.coerceIn(2f, 24f))
        radiusPx = dp((f.cornerRadiusDp + 10f).coerceIn(10f, 44f))
        strokePx = dp(f.borderWidthDp.coerceAtLeast(0.8f))
        rimAlpha = (f.specularRimPercent / 100f).coerceIn(0.10f, 0.95f)
        sheenAlpha = (f.refractionSheenPercent / 100f).coerceIn(0f, 0.55f)
        fillAlpha = if (f.fullTransparencyMode) 0 else ((f.panelOpacityPercent / 100f) * 32f).toInt()
        updateShaders(width, height)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateShaders(w, h)
    }

    private fun updateShaders(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return

        // Signature iPhone specular hairline rim: bright white top-left, soft mid, subtle bottom-right bounce.
        val topLeftAlpha = (rimAlpha * 255f).toInt().coerceIn(20, 245)
        val midAlpha = (rimAlpha * 0.18f * 255f).toInt().coerceIn(8, 80)
        val bottomRightAlpha = (rimAlpha * 0.52f * 255f).toInt().coerceIn(16, 170)
        borderPaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(
                Color.argb(topLeftAlpha, 255, 255, 255),
                Color.argb(midAlpha, 255, 255, 255),
                Color.argb(midAlpha / 2, 255, 255, 255),
                Color.argb(bottomRightAlpha, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.34f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )

        // Subtle glass refraction sheen fading downward from the top edge.
        val sheenTop = (sheenAlpha * 0.45f * 255f).toInt().coerceIn(0, 75)
        sheenPaint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.24f,
            intArrayOf(
                Color.argb(sheenTop, 255, 255, 255),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val half = strokePx / 2f
        rect.set(insetPx + half, insetPx + half, width - insetPx - half, height - insetPx - half)
        innerRect.set(rect.left + dp(1.5f), rect.top + dp(1.5f), rect.right - dp(1.5f), rect.bottom - dp(1.5f))

        if (fillAlpha > 0) {
            fillPaint.color = Color.argb(fillAlpha, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))
            canvas.drawRoundRect(rect, radiusPx, radiusPx, fillPaint)
        }

        if (sheenAlpha > 0f) {
            canvas.drawRoundRect(rect, radiusPx, radiusPx, sheenPaint)
        }

        borderPaint.strokeWidth = strokePx
        canvas.drawRoundRect(rect, radiusPx, radiusPx, borderPaint)

        // Subtle inner shadow/highlight bevel for authentic liquid glass depth
        innerRimPaint.strokeWidth = dp(0.6f)
        innerRimPaint.color = Color.argb((rimAlpha * 0.24f * 255f).toInt().coerceIn(0, 80), 255, 255, 255)
        canvas.drawRoundRect(innerRect, (radiusPx - dp(1.5f)).coerceAtLeast(6f), (radiusPx - dp(1.5f)).coerceAtLeast(6f), innerRimPaint)
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
}

private class EdgeHandleView(context: Context) : View(context) {
    private val pillRect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(128, 255, 255, 255)
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(0.9f)
        color = Color.argb(215, 255, 255, 255)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val padX = dp(3f)
        val padY = dp(6f)
        pillRect.set(padX, padY, width - padX, height - padY)
        val r = pillRect.width() / 2f
        canvas.drawRoundRect(pillRect, r, r, fillPaint)
        canvas.drawRoundRect(pillRect, r, r, rimPaint)
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
}

