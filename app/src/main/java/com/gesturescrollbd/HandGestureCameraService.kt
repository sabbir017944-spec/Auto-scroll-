package com.gesturescrollbd

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.os.IBinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

class HandGestureCameraService : LifecycleService() {
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var handLandmarker: HandLandmarker? = null
    private var lastPalmY: Float? = null
    private var lastSwipeAt = 0L
    private var cameraStarted = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        if (!cameraStarted) {
            cameraStarted = true
            startCameraAndDetector()
        }
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Gesture Scroll", NotificationManager.IMPORTANCE_LOW))
        }
        val stopIntent = PendingIntent.getService(
            this, 9, Intent(this, HandGestureCameraService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Gesture Scroll BD চালু")
            .setContentText("হাত ওপরে তুললে পরের ভিডিওতে যাবে • বন্ধ করতে Stop চাপুন")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA)
        } else startForeground(NOTIFICATION_ID, notification)
    }

    private fun startCameraAndDetector() {
        try {
            val base = BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.65f)
                .setMinHandPresenceConfidence(0.60f)
                .setMinTrackingConfidence(0.60f)
                .build()
            handLandmarker = HandLandmarker.createFromOptions(this, options)
        } catch (_: Exception) {
            stopSelf()
            return
        }

        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(cameraExecutor) { frame -> analyzeFrame(frame) }
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
            } catch (_: Exception) {
                stopSelf()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyzeFrame(image: ImageProxy) {
        var rotated: Bitmap? = null
        try {
            val source = image.toBitmap()
            rotated = rotateBitmap(source, image.imageInfo.rotationDegrees)
            val result = handLandmarker?.detect(BitmapImageBuilder(rotated).build())
            val points = result?.landmarks()?.firstOrNull()
            if (points == null || points.size < 18) {
                lastPalmY = null
                return
            }
            val palmY = (points[0].y() + points[5].y() + points[9].y() + points[13].y() + points[17].y()) / 5f
            val previous = lastPalmY
            if (previous == null) {
                lastPalmY = palmY
            } else {
                val upwardTravel = previous - palmY
                val now = System.currentTimeMillis()
                if (upwardTravel >= UPWARD_THRESHOLD && now - lastSwipeAt >= SWIPE_COOLDOWN_MS) {
                    GestureAccessibilityService.instance?.swipeToNextVideo()
                    lastSwipeAt = now
                    lastPalmY = palmY
                } else if (palmY > previous + 0.012f) {
                    // Downward movement only resets the reference; it never swipes.
                    lastPalmY = palmY
                }
            }
        } catch (_: Exception) {
            // Ignore a bad frame and continue with the next one.
        } finally {
            rotated?.recycle()
            image.close()
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    override fun onDestroy() {
        try { ProcessCameraProvider.getInstance(this).get().unbindAll() } catch (_: Exception) { }
        handLandmarker?.close()
        cameraExecutor.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? = super.onBind(intent)

    companion object {
        private const val CHANNEL_ID = "gesture_scroll_camera"
        private const val NOTIFICATION_ID = 721
        private const val ACTION_STOP = "com.gesturescrollbd.STOP"
        private const val UPWARD_THRESHOLD = 0.13f
        private const val SWIPE_COOLDOWN_MS = 1400L
    }
}
