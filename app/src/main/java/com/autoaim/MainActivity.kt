package com.autoaim

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var mpm: MediaProjectionManager
    private lateinit var logView: TextView

    private val launcher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val svc = Intent(this, AimService::class.java)
            svc.putExtra("resultCode", result.resultCode)
            svc.putExtra("data", result.data)
            startForegroundService(svc)
            appendLog("AimService запущен")
        } else {
            appendLog("захват не разрешён")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val btnOverlay = Button(this).apply {
            text = "1. Разрешить поверх окон"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }
        val btnAccess = Button(this).apply {
            text = "2. Включить Accessibility"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val btnStart = Button(this).apply {
            text = "3. Запустить автонаводку"
            setOnClickListener {
                launcher.launch(mpm.createScreenCaptureIntent())
            }
        }
        logView = TextView(this).apply { text = "лог:\n"; textSize = 12f }

        root.addView(btnOverlay)
        root.addView(btnAccess)
        root.addView(btnStart)
        root.addView(ScrollView(this).apply { addView(logView) })
        setContentView(root)
    }

    private fun appendLog(s: String) { logView.append("\n$s") }
}
