package com.autoaim

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat

class AimService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, notif)
        }
        try {
            if (intent != null && intent.hasExtra("resultCode")) {
                val code = intent.getIntExtra("resultCode", 0)
                @Suppress("DEPRECATION")
                val data = intent.getParcelableExtra<Intent>("data")
                val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                projection = mpm.getMediaProjection(code, data!!)
                startCapture()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return START_STICKY
    }

    private fun startCapture() {
        val dm = resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        projection?.createVirtualDisplay(
            "aim", w, h, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, null
        )
        running = true
        Thread {
            while (running) {
                val img = reader?.acquireLatestImage() ?: continue
                val bmp = imageToBitmap(img, w, h)
                img.close()
                val point = findRedCenter(bmp)
                if (point != null) tap(point.x, point.y)
                Thread.sleep(30)
            }
        }.start()
    }

    private fun imageToBitmap(image: android.media.Image, w: Int, h: Int): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val rowPadding = rowStride - pixelStride * w
        val paddedW = w + rowPadding / pixelStride
        val bmp = Bitmap.createBitmap(paddedW, h, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(buffer)
        return Bitmap.createBitmap(bmp, 0, 0, w, h)
    }

    private fun findRedCenter(bmp: Bitmap): Point? {
        val w = bmp.width
        val h = bmp.height
        var sumX = 0L
        var sumY = 0L
        var count = 0
        val step = 8
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bmp.getPixel(x, y)
                val r = Color.red(p); val g = Color.green(p); val b = Color.blue(p)
                if (r > 200 && g < 80 && b < 80) {
                    sumX += x; sumY += y; count++
                }
                x += step
            }
            y += step
        }
        if (count < 5) return null
        return Point((sumX / count).toInt(), (sumY / count).toInt())
    }

    private fun tap(x: Int, y: Int) {
        val path = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 10))
            .build()
        AimAccessibility.instance?.dispatchGesture(gesture, null, null)
    }

    private fun buildNotification(): Notification {
        val channel = "aim"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(channel) == null)
                nm.createNotificationChannel(
                    NotificationChannel(channel, "Aim", NotificationManager.IMPORTANCE_LOW)
                )
        }
        return NotificationCompat.Builder(this, channel)
            .setContentTitle("AutoAim")
            .setContentText("работает")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
    }
}

class AimAccessibility : AccessibilityService() {
    companion object { var instance: AimAccessibility? = null }
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
