package com.valmaim.app.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import com.valmaim.app.MainActivity
import com.valmaim.app.ValMAimApp
import com.valmaim.app.aim.Engine
import com.valmaim.app.data.FrameBus
import com.valmaim.app.data.Holder
import com.valmaim.app.data.HudState
import com.valmaim.app.data.SettingsStore
import com.valmaim.app.overlay.OverlayService
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.roundToInt

class CaptureService : Service() {

    private lateinit var projectionManager: MediaProjectionManager
    private lateinit var powerManager: PowerManager
    private lateinit var windowManager: WindowManager
    private lateinit var settings: SettingsStore

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null

    private var capWidth = 720
    private var capHeight = 1600
    private var intervalMs = 16L
    private var lastGrab = 0L
    private var throttled = false
    private var engine: Engine? = null

    private val bus = FrameBus()

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onCreate() {
        super.onCreate()
        projectionManager = getSystemService(MediaProjectionManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        windowManager = getSystemService(WindowManager::class.java)
        settings = ValMAimApp.store
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_DATA)
        }

        startForeground(
            NOTIFICATION_ID,
            buildNotification("Capture running"),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        )

        if (data == null || code != Activity.RESULT_OK) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (projection != null) return START_STICKY

        val metrics = windowManager.currentWindowMetrics.bounds
        val nativeWidth = metrics.width()
        val nativeHeight = metrics.height()
        val targetWidth = settings.state.value.captureWidth
        capWidth = targetWidth
        capHeight = max(1, (nativeHeight.toFloat() * targetWidth / nativeWidth).roundToInt())
        intervalMs = 1000L / settings.state.value.captureRate.coerceAtLeast(30)

        thread = HandlerThread("valmaim-capture").also { it.start() }
        handler = Handler(thread!!.looper)

        val p = projectionManager.getMediaProjection(code, data)
        if (p == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        projection = p
        p.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))

        reader = ImageReader.newInstance(capWidth, capHeight, PixelFormat.RGBA_8888, 3)
        reader!!.setOnImageAvailableListener({ r -> onImageAvailable(r) }, handler)

        display = p.createVirtualDisplay(
            "valmaim-display",
            capWidth,
            capHeight,
            resources.displayMetrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface,
            null,
            handler
        )

        running = true
        engine = Engine(this, bus).also { e ->
            Holder.engine = e
            e.start()
        }

        OverlayService.start(this)
        handler?.post(thermalLoop)

        return START_STICKY
    }

    private val thermalLoop = object : Runnable {
        override fun run() {
            applyThermalPolicy()
            handler?.postDelayed(this, 1500L)
        }
    }

    private fun applyThermalPolicy() {
        val s = settings.state.value
        val status = powerManager.currentThermalStatus
        val hot = s.thermalGuard && status >= PowerManager.THERMAL_STATUS_LIGHT
        if (hot && !throttled) {
            throttled = true
            rebuild(480, 1000L / 30L)
            notify("Thermal guard: 30 fps @ 480 px")
        } else if (!hot && throttled) {
            throttled = false
            rebuild(s.captureWidth, 1000L / s.captureRate.coerceAtLeast(30))
            notify("Thermal guard released")
        }
    }

    private fun rebuild(width: Int, interval: Long) {
        val d = display ?: return
        val metrics = windowManager.currentWindowMetrics.bounds
        val nativeWidth = metrics.width()
        val nativeHeight = metrics.height()
        capWidth = width
        capHeight = max(1, (nativeHeight.toFloat() * width / nativeWidth).roundToInt())
        intervalMs = interval
        d.resize(capWidth, capHeight, resources.displayMetrics.densityDpi)
        val old = reader
        reader = ImageReader.newInstance(capWidth, capHeight, PixelFormat.RGBA_8888, 3)
        reader!!.setOnImageAvailableListener({ r -> onImageAvailable(r) }, handler)
        d.surface = reader!!.surface
        runCatching { old?.close() }
        engine?.onGeometryChanged(capWidth, capHeight)
    }

    fun applyLiveSettings() {
        val s = settings.state.value
        if (throttled) return
        val interval = 1000L / s.captureRate.coerceAtLeast(30)
        if (interval != intervalMs || s.captureWidth != capWidth) {
            rebuild(s.captureWidth, interval)
        }
        engine?.onGeometryChanged(capWidth, capHeight)
    }

    private fun onImageAvailable(r: ImageReader) {
        val image = r.acquireLatestImage() ?: return
        try {
            val now = SystemClock.elapsedRealtime()
            if (now - lastGrab < intervalMs) return
            lastGrab = now
            val frame = toBitmap(image) ?: return
            if (frame.width != capWidth || frame.height != capHeight) {
                val scaled = Bitmap.createScaledBitmap(frame, capWidth, capHeight, true)
                if (scaled !== frame) frame.recycle()
                bus.publish(scaled)
            } else {
                bus.publish(frame)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "grab failed", t)
        } finally {
            runCatching { image.close() }
        }
    }

    private fun toBitmap(image: Image): Bitmap? {
        val plane: Image.Plane = image.planes.firstOrNull() ?: return null
        val buffer: ByteBuffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val widthWithPadding = image.width + rowPadding / pixelStride
        if (widthWithPadding <= 0 || image.height <= 0) return null

        val padded = bus.obtain(widthWithPadding, image.height)
        padded.copyPixelsFromBuffer(buffer)
        if (widthWithPadding == image.width) return padded

        val cropped = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
        bus.release(padded)
        return cropped
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val channel = NotificationChannel(CHANNEL, "ValMAim capture", NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setContentTitle("ValMAim")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    private fun notify(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(text))
    }

    override fun onDestroy() {
        running = false
        handler?.removeCallbacksAndMessages(null)
        engine?.stop()
        Holder.engine = null
        engine = null
        runCatching { display?.release() }
        runCatching { reader?.close() }
        runCatching { projection?.unregisterCallback(projectionCallback) }
        runCatching { projection?.stop() }
        bus.clear()
        HudState.clear()
        thread?.quitSafely()
        display = null
        reader = null
        projection = null
        OverlayService.stop(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "CaptureService"
        private const val CHANNEL = "valmaim_capture"
        private const val NOTIFICATION_ID = 1001
        private const val EXTRA_CODE = "result_code"
        private const val EXTRA_DATA = "result_data"

        @Volatile
        var running = false
            private set

        fun start(context: Context, code: Int, data: Intent) {
            val intent = Intent(context, CaptureService::class.java).apply {
                putExtra(EXTRA_CODE, code)
                putExtra(EXTRA_DATA, data)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CaptureService::class.java))
        }
    }
}
