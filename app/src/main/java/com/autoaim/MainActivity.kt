package com.autoaim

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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var mpm: MediaProjectionManager
    private lateinit var logView: TextView

    private val launcher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            if (result.resultCode == RESULT_OK && result.data != null) {
                val svc = Intent(this, AimService::class.java)
                svc.putExtra("resultCode", result.resultCode)
                svc.putExtra("data", result.data)
                startForegroundService(svc)
                appendLog("Запущен AimService")
            } else {
                appendLog("Захват экрана не разрешён")
            }
        } catch (e: Throwable) {
            appendLog("ОШИБКА (launcher): " + e.toString())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 48, 48, 48)
            }

            val btnOverlay = Button(this).apply {
                text = "1. Разрешить поверх окон"
                setOnClickListener {
                    try {
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")))
                    } catch (e: Throwable) { appendLog("ОШИБКА overlay: " + e.toString()) }
                }
            }
            val btnAccess = Button(this).apply {
                text = "2. Включить Accessibility"
                setOnClickListener {
                    try {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    } catch (e: Throwable) { appendLog("ОШИБКА acc: " + e.toString()) }
                }
            }
            val btnStart = Button(this).apply {
                text = "3. Запустить автонаводку"
                setOnClickListener {
                    try {
                        launcher.launch(mpm.createScreenCaptureIntent())
                    } catch (e: Throwable) { appendLog("ОШИБКА start: " + e.toString()) }
                }
            }

            logView = TextView(this).apply {
                text = "лог:\n"
                textSize = 12f
            }

            root.addView(btnOverlay)
            root.addView(btnAccess)
            root.addView(btnStart)
            root.addView(ScrollView(this).apply { addView(logView) })

            setContentView(root)
        } catch (e: Throwable) {
            val tv = TextView(this)
            tv.text = "КРАШ при старте:\n" + e.stackTraceToString()
            tv.textSize = 12f
            setContentView(tv)
        }
    }

    private fun appendLog(s: String) {
        logView.append("\n$s")
    }
}
