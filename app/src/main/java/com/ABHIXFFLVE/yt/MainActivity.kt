package com.ABHIXFFLVE.yt

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

class MainActivity : Activity() {

    private lateinit var status: TextView
    private val requestCode = 1001

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code == requestCode) updateStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Shizuku.addRequestPermissionResultListener(permissionListener)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(25, 35, 25, 25)
            setBackgroundColor(Color.rgb(13, 20, 34))
        }

        val title = TextView(this).apply {
            text = "ABHIXFFLIVE"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 217, 139))
        }

        val version = TextView(this).apply {
            text = "CONTROL PANEL  •  VERSION 2.0"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        status = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(10, 25, 10, 25)
        }

        val shizukuButton = button("GRANT SHIZUKU PERMISSION") {
            try {
                if (!Shizuku.pingBinder()) {
                    toast("Please start Shizuku first")
                } else if (Shizuku.checkSelfPermission() ==
                    PackageManager.PERMISSION_GRANTED) {
                    toast("Shizuku already granted")
                } else {
                    Shizuku.requestPermission(requestCode)
                }
            } catch (e: Exception) {
                toast("Shizuku is not ready")
            }
        }

        val overlayButton = button("ALLOW DISPLAY OVER OTHER APPS") {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                toast("Overlay permission already granted")
            }
        }

        val floatingButton = button("START FLOATING PANEL") {
            if (!Settings.canDrawOverlays(this)) {
                toast("Allow overlay permission first")
                return@button
            }
            val intent = Intent(this, FloatingService::class.java)
            startService(intent)
            toast("Floating panel started")
        }

        root.addView(title)
        root.addView(version)
        root.addView(status)
        root.addView(shizukuButton)
        root.addView(overlayButton)
        root.addView(floatingButton)

        setContentView(root)
        updateStatus()
    }

    private fun button(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }
    }

    private fun updateStatus() {
        val ready = try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }

        val granted = try {
            ready && Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }

        val overlay = Settings.canDrawOverlays(this)

        status.text =
            "SHIZUKU: ${if (ready) "● ON" else "● OFF"}\n" +
            "PERMISSION: ${if (granted) "● GRANTED" else "● NOT GRANTED"}\n" +
            "OVERLAY: ${if (overlay) "● ALLOWED" else "● NOT ALLOWED"}"

        status.setTextColor(
            if (ready && granted && overlay)
                Color.rgb(25, 217, 139) else Color.YELLOW
        )
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
