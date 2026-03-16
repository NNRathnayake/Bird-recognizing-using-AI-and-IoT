package com.example.birdy

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var confidenceText: TextView
    private lateinit var classifier: BirdClassifier
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private val CHANNEL_ID = "chik_channel"
    private val NOTIFICATION_ID = 1001

    private val THRESHOLD = 0.5f
    private val NOTIFICATION_INTERVAL = 5 * 60 * 1000L // 5 min after burst
    private val REPEAT_INTERVAL = 10 * 1000L // 10 sec between repeated notifications
    private val MAX_REPEAT = 3 // number of repeated notifications per burst

    private var chikAboveThreshold = false
    private var lastNotificationTime = 0L
    private var repeatCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        previewView = findViewById(R.id.previewView)
        confidenceText = findViewById(R.id.confidenceText)
        classifier = BirdClassifier(this)
        Log.d("DEBUG", "Classifier initialized")

        requestNotificationPermission()
        createNotificationChannel()

        sendNotification("System Check", "CameraActivity started successfully!")
        Log.d("DEBUG", "System check notification sent")

        startCamera()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            Log.d("DEBUG", "Notification permission granted=$granted")
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
                Log.d("DEBUG", "Requesting notification permission")
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            val granted = grantResults.isNotEmpty() &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED
            Log.d("DEBUG", "Notification permission result=$granted")
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            Log.d("DEBUG", "CameraProvider obtained")

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            Log.d("DEBUG", "Preview built")

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                Log.d("DEBUG", "ImageProxy received: width=${imageProxy.width}, height=${imageProxy.height}")

                val bitmap = imageProxy.toBitmap()
                if (bitmap != null) {
                    Log.d("DEBUG", "Bitmap conversion successful")

                    val results = classifier.classify(bitmap)
                    Log.d("DEBUG", "Classifier results: $results")

                    val sb = StringBuilder()
                    results.forEach { (label, confidence) ->
                        sb.append("$label: ${(confidence * 100).toInt()}%\n")
                    }
                    runOnUiThread {
                        confidenceText.text = sb.toString()
                    }

                    val chikConfidence = results.entries
                        .firstOrNull { it.key.equals("chik", ignoreCase = true) }
                        ?.value ?: 0f
                    Log.d("DEBUG", "Chik confidence: $chikConfidence")

                    val currentTime = System.currentTimeMillis()
                    val permissionGranted =
                        Build.VERSION.SDK_INT < 33 ||
                                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                                PackageManager.PERMISSION_GRANTED

                    if (permissionGranted) {
                        if (chikConfidence > THRESHOLD) {
                            if (!chikAboveThreshold) {
                                // First detection
                                chikAboveThreshold = true
                                lastNotificationTime = currentTime
                                repeatCount = 1
                                sendNotification(
                                    "Chik detected",
                                    "Confidence ${(chikConfidence * 100).toInt()}%"
                                )
                                Log.d("DEBUG", "FIRST chik trigger")
                            } else if (repeatCount < MAX_REPEAT &&
                                currentTime - lastNotificationTime >= REPEAT_INTERVAL
                            ) {
                                // Repeated notifications
                                lastNotificationTime = currentTime
                                repeatCount++
                                sendNotification(
                                    "Chik still present",
                                    "Chik still detected at feeder"
                                )
                                Log.d("DEBUG", "REPEAT chik trigger #$repeatCount")
                            }
                        } else {
                            // Reset after chik disappears
                            chikAboveThreshold = false
                            repeatCount = 0
                            Log.d("DEBUG", "Chik below threshold, flag reset")
                        }
                    } else {
                        Log.d("DEBUG", "Notification permission not granted")
                    }
                } else {
                    Log.d("DEBUG", "Bitmap conversion failed")
                }

                imageProxy.close()
            }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
            Log.d("DEBUG", "Camera bound to lifecycle")
        }, ContextCompat.getMainExecutor(this))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chik Detection",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
            Log.d("DEBUG", "Notification channel created")
        }
    }

    private fun sendNotification(title: String, message: String) {
        Log.d("DEBUG", "Attempting notification: $title / $message")
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
        Log.d("DEBUG", "Notification sent")
    }

    override fun onDestroy() {
        super.onDestroy()
        classifier.close()
        cameraExecutor.shutdown()
        Log.d("DEBUG", "CameraActivity destroyed")
    }
}

fun ImageProxy.toBitmap(): Bitmap? {
    return try {
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 100, out)
        val imageBytes = out.toByteArray()
        Log.d("DEBUG", "ImageProxy converted to JPEG byte array, size=${imageBytes.size}")

        android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            .also { if (it == null) Log.d("DEBUG", "BitmapFactory returned null") }
    } catch (e: Exception) {
        Log.e("DEBUG", "Failed to convert ImageProxy to Bitmap", e)
        null
    }
}
