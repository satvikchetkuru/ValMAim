package com.valmaim.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import com.valmaim.app.MainActivity
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.Holder

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var boxView: BoxView? = null
    private var bubbleView: BubbleView? = null

    private var boxParams: WindowManager.LayoutParams? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        createChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
        showBoxes()
        showBubble()
        running = true
    }

    private fun baseParams(width: Int, height: Int, touchable: Boolean): WindowManager.LayoutParams {
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (!touchable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        return WindowManager.LayoutParams(
            width,
            height,
            type,
            flags,
            PixelFormat.TRANSLUCENT
        )
    }

    private fun showBoxes() {
        if (boxView != null) return
        val view = BoxView(this)
        val params = baseParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            touchable = false
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        runCatching { windowManager.addView(view, params) }
        boxView = view
        boxParams = params
    }

    private fun showBubble() {
        if (bubbleView != null) return
        val settings = ValMAimApp.store
        val view = BubbleView(this)
        view.onToggle = { Holder.toggle() }
        view.onPanic = { Holder.panic() }
        view.onMoved = { x, y -> settings.setBubble(x, y) }

        val size = BubbleView.SIZE
        val params = baseParams(size, size, touchable = true).apply {
            gravity = Gravity.TOP or Gravity.START
            x = settings.state.value.bubbleX
            y = settings.state.value.bubbleY
        }
        runCatching { windowManager.addView(view, params) }
        bubbleView = view
        bubbleParams = params
    }

    fun updateBubblePosition(x: Int, y: Int) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        params.x = x
        params.y = y
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        running = false
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        boxView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        boxView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "ValMAim overlay", NotificationManager.IMPORTANCE_MIN)
        )
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setContentTitle("ValMAim overlay")
            .setContentText("Bubble active. Tap to arm.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "valmaim_overlay"
        private const val NOTIFICATION_ID = 1002

        @Volatile
        var running: Boolean = false
            private set

        fun start(context: Context) {
            context.startForegroundService(Intent(context, OverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
