package com.ABHIXFFLVE.yt

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class FloatingService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var onState = false
    private var offState = false

    override fun onCreate() {
        super.onCreate()
        createNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun createNotification() {
        val channelId = "abhix_floating"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "ABHIX Floating Panel",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
                .setContentTitle("ABHIXFFLIVE")
                .setContentText("Floating panel is running")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("ABHIXFFLIVE")
                .setContentText("Floating panel is running")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }

        startForeground(11, notification)
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            setBackgroundColor(Color.rgb(18, 30, 48))
        }

        val heading = TextView(this).apply {
            text = "ABHIXFFLIVE"
            textSize = 18f
            setTextColor(Color.rgb(25, 217, 139))
            gravity = Gravity.CENTER
        }

        val onButton = Button(this).apply {
            text = "ON"
            setOnClickListener {
                onState = !onState
                writeTestState("on", onState)
                text = if (onState) "ON ✓" else "ON"
            }
        }

        val offButton = Button(this).apply {
            text = "OFF"
            setOnClickListener {
                offState = !offState
                writeTestState("off", offState)
                text = if (offState) "OFF ✓" else "OFF"
            }
        }

        val close = Button(this).apply {
            text = "CLOSE PANEL"
            setOnClickListener { stopSelf() }
        }

        box.addView(heading)
        box.addView(onButton)
        box.addView(offButton)
        box.addView(close)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 180
        }

        panel = box
        windowManager.addView(box, params)
    }

    private fun writeTestState(name: String, enabled: Boolean) {
        val folder = getExternalFilesDir("abhix_test") ?: filesDir
        folder.mkdirs()
        File(folder, "$name.txt").writeText(
            if (enabled) "ON" else "OFF"
        )
    }

    override fun onDestroy() {
        panel?.let {
            if (it.isAttachedToWindow) windowManager.removeView(it)
        }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
