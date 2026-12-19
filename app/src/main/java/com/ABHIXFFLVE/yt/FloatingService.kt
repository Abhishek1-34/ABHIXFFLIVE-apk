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
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import java.util.zip.ZipInputStream

class FloatingService : Service() {

    private lateinit var wm: WindowManager
    private var logo: TextView? = null
    private var panel: LinearLayout? = null
    private var locationOn = false

    override fun onCreate() {
        super.onCreate()
        createNotification()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showLogo()
    }

    private fun createNotification() {
        val id = "abhix_float"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                id, "ABHIXFFLIVE Floating Panel",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, id)
                .setContentTitle("ABHIXFFLIVE")
                .setContentText("Floating panel active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("ABHIXFFLIVE")
                .setContentText("Floating panel active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }
        startForeground(11, notification)
    }

    private fun showLogo() {
        val icon = TextView(this).apply {
            text = "A"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(110, 35, 190))
                setStroke(3, Color.rgb(205, 120, 255))
            }
            setOnClickListener {
                if (panel == null) showPanel() else closePanel()
            }
        }

        val params = WindowManager.LayoutParams(
            58, 58,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 25
            y = 220
        }

        icon.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var downX = 0f
            var downY = 0f
            var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        downX = event.rawX
                        downY = event.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downX).toInt()
                        val dy = (event.rawY - downY).toInt()
                        if (kotlin.math.abs(dx) > 5 || kotlin.math.abs(dy) > 5) moved = true
                        params.x = startX + dx
                        params.y = startY + dy
                        wm.updateViewLayout(icon, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            if (panel == null) showPanel() else closePanel()
                        }
                        return true
                    }
                }
                return true
            }
        })

        logo = icon
        wm.addView(icon, params)
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 10, 12, 10)
            background = GradientDrawable().apply {
                setColor(Color.rgb(20, 12, 32))
                cornerRadius = 18f
                setStroke(2, Color.rgb(170, 75, 255))
            }
        }

        val heading = TextView(this).apply {
            text = "ABHIXFFLIVE"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(205, 135, 255))
        }

        val toggle = Button(this).apply {
            text = if (locationOn) "LOCATION  ON" else "LOCATION  OFF"
            isAllCaps = false
            setOnClickListener {
                locationOn = !locationOn
                text = if (locationOn) "LOCATION  ON" else "LOCATION  OFF"
                extractArchive(if (locationOn) "on.zip" else "off.zip")
            }
        }

        box.addView(heading)
        box.addView(toggle)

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
            gravity = Gravity.TOP or Gravity.START
            x = 90
            y = 220
        }

        panel = box
        wm.addView(box, params)
    }

    private fun closePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
    }

    private fun extractArchive(assetName: String) {
        try {
            val folderUri = getSharedPreferences("abhix", MODE_PRIVATE)
                .getString("folder", null)
                ?: throw Exception("Select destination folder again")

            val root = DocumentFile.fromTreeUri(this, android.net.Uri.parse(folderUri))
                ?: throw Exception("Destination folder unavailable")

            assets.open(assetName).use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val path = entry.name.replace('\\', '/')
                        val parts = path.split('/')
                        if (path.startsWith("/") || parts.any {
                                it == ".." || it.isEmpty()
                            }) {
                            zip.closeEntry()
                            entry = zip.nextEntry
                            continue
                        }

                        var current = root
                        val dirs = parts.dropLast(1)
                        for (dir in dirs) {
                            current = current.findFile(dir)
                                ?: current.createDirectory(dir)
                                ?: throw Exception("Cannot create folder")
                        }

                        if (entry.isDirectory) {
                            current.findFile(parts.last())
                                ?: current.createDirectory(parts.last())
                        } else {
                            val name = parts.last()
                            current.findFile(name)?.delete()
                            val output = current.createFile(
                                "application/octet-stream", name
                            ) ?: throw Exception("Cannot create file: $name")

                            contentResolver.openOutputStream(output.uri, "w").use { out ->
                                if (out == null) throw Exception("Cannot write file")
                                zip.copyTo(out)
                            }
                        }

                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            toast("$assetName extracted")
        } catch (e: Exception) {
            toast(e.message ?: "Extraction failed")
        }
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        closePanel()
        logo?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        logo = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
