package com.ABHIXFFLVE.yt

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.os.Environment
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import rikka.shizuku.Shizuku

class MainActivity : Activity() {

    private lateinit var status: TextView
    private val requestCode = 1001
    private val folderRequest = 2001

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, _ -> updateStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 30, 28, 30)
            background = GradientDrawable().apply {
                setColor(Color.rgb(9, 9, 15))
            }
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 30, 24, 30)
            background = GradientDrawable().apply {
                setColor(Color.rgb(22, 17, 35))
                cornerRadius = 28f
                setStroke(2, Color.rgb(150, 65, 255))
            }
        }

        val title = TextView(this).apply {
            text = "ABHIXFFLIVE"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(190, 100, 255))
        }

        val subtitle = TextView(this).apply {
            text = "CONTROL PANEL"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        status = TextView(this).apply {
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(10, 30, 10, 30)
        }

        val open = Button(this).apply {
            text = "OPEN FLOATING PANEL"
            isAllCaps = false
            setOnClickListener { openPanel() }
        }

        val permission = Button(this).apply {
            text = "GRANT SHIZUKU PERMISSION"
            isAllCaps = false
            setOnClickListener {
                try {
                    if (!Shizuku.pingBinder()) {
                        toast("Start Shizuku first")
                    } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                        toast("Permission already granted")
                    } else {
                        Shizuku.requestPermission(requestCode)
                    }
                } catch (_: Exception) {
                    toast("Shizuku is not ready")
                }
            }
        }

        val overlay = Button(this).apply {
            text = "ALLOW FLOATING WINDOW"
            isAllCaps = false
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ))
                } else toast("Overlay already allowed")
            }
        }

        card.addView(title)
        card.addView(subtitle)
        card.addView(status)
        card.addView(open)
        card.addView(permission)
        card.addView(overlay)
        root.addView(card)
        setContentView(root)
        updateStatus()
        showAllFilesAccessPrompt()
    }


    private fun showAllFilesAccessPrompt() {
        if (Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()) return

        android.app.AlertDialog.Builder(this)
            .setTitle("ABHIXFFLIVE Permission")
            .setMessage("Allow All Files Access to continue using ABHIXFFLIVE.")
            .setCancelable(false)
            .setPositiveButton("ALLOW") { _, _ ->
                try {
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    ))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            }
            .setNegativeButton("EXIT") { _, _ -> finish() }
            .show()
    }


    private fun showOverlayPermissionPrompt() {
        if (Settings.canDrawOverlays(this)) return

        android.app.AlertDialog.Builder(this)
            .setTitle("Floating Panel Permission")
            .setMessage("Allow Display Over Other Apps to use the ABHIXFFLIVE floating panel.")
            .setCancelable(false)
            .setPositiveButton("ALLOW") { _, _ ->
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
            }
            .setNegativeButton("EXIT") { _, _ -> finish() }
            .show()
    }

    private fun openPanel() {
        if (!Settings.canDrawOverlays(this)) {
            toast("Allow floating window permission first")
            startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ))
            return
        }

        val prefs = getSharedPreferences("abhix", MODE_PRIVATE)
        if (prefs.getString("folder", null) == null) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            startActivityForResult(intent, folderRequest)
        } else {
            startFloating()
        }
    }

    @Deprecated("Legacy activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == folderRequest && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            getSharedPreferences("abhix", MODE_PRIVATE)
                .edit().putString("folder", uri.toString()).apply()
            startFloating()
        }
    }

    private fun startFloating() {
        val intent = Intent(this, FloatingService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent)
        else startService(intent)
    }

    private fun updateStatus() {
        val ready = try { Shizuku.pingBinder() } catch (_: Exception) { false }
        val granted = try {
            ready && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) { false }

        status.text = if (granted) "💚 SHIZUKU PERMISSION GRANTED"
                      else "❤️ SHIZUKU PERMISSION NOT GRANTED"
        status.setTextColor(if (granted) Color.GREEN else Color.RED)
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            updateStatus()
            if (!Settings.canDrawOverlays(this)) showOverlayPermissionPrompt()
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun toast(s: String) =
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
