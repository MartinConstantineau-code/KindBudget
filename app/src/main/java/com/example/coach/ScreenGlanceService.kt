package com.example.coach

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.example.MainActivity
import com.example.R
import com.example.ai.OnDeviceReceiptOcr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

/**
 * Play-policy-compliant, user-consented Live Screen Glance foreground service using
 * Android's official [MediaProjection] API (no AccessibilityService, no system overlay).
 *
 * While active, a calm persistent notification lets the user tap "Glance & Ask Coach"
 * from any other app (shopping cart, checkout, banking app) to run private on-device OCR
 * and bring a downscaled screen snapshot straight into Calm Coach chat.
 */
class ScreenGlanceService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private val frameLock = Any()
    private var rollingBitmap: Bitmap? = null
    private var lastFrameStoredMillis: Long = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.i(TAG, "MediaProjection stopped by system or user")
            stopSessionAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                if (resultCode == Activity.RESULT_OK && resultData != null) {
                    startProjectionSession(resultCode, resultData)
                } else {
                    ScreenGlanceStateHolder.setStatusNotice("Screen Glance wasn't enabled.")
                    stopSelf()
                }
            }

            ACTION_CAPTURE_AND_OPEN -> {
                captureLatestFrame(openCoachAfter = true)
            }

            ACTION_CAPTURE_IN_APP -> {
                captureLatestFrame(openCoachAfter = false)
            }

            ACTION_STOP -> {
                stopSessionAndSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startProjectionSession(resultCode: Int, resultData: Intent) {
        try {
            ensureNotificationChannel()
            val notification = buildPersistentNotification()
            // Android 14+ REQUIRES startForeground with FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            // BEFORE calling MediaProjectionManager.getMediaProjection().
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            releaseProjectionResources()

            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            val projection = manager?.getMediaProjection(resultCode, resultData)
            if (projection == null) {
                ScreenGlanceStateHolder.setStatusNotice("Could not start Screen Glance on this device.")
                stopSessionAndSelf()
                return
            }

            val thread = HandlerThread("KindBudgetScreenGlance").apply { start() }
            val handler = Handler(thread.looper)
            captureThread = thread
            captureHandler = handler

            // Android 14+ REQUIRES registering a callback BEFORE createVirtualDisplay()
            projection.registerCallback(projectionCallback, handler)

            val metrics = resources.displayMetrics
            val rawW = metrics.widthPixels.coerceAtLeast(360)
            val rawH = metrics.heightPixels.coerceAtLeast(640)
            val scaleFactor = if (max(rawW, rawH) > MAX_CAPTURE_DIM) {
                MAX_CAPTURE_DIM.toFloat() / max(rawW, rawH).toFloat()
            } else {
                1f
            }
            val width = (rawW * scaleFactor).toInt().coerceAtLeast(320)
            val height = (rawH * scaleFactor).toInt().coerceAtLeast(480)
            val densityDpi = metrics.densityDpi.coerceAtLeast(160)

            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader.setOnImageAvailableListener({ ir ->
                val image = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val now = System.currentTimeMillis()
                    // Throttle copying to at most once every 1.2s to keep CPU & battery whisper-quiet
                    val shouldStore = synchronized(frameLock) {
                        rollingBitmap == null || (now - lastFrameStoredMillis) >= FRAME_THROTTLE_MS
                    }
                    if (!shouldStore) return@setOnImageAvailableListener

                    val plane = image.planes.firstOrNull() ?: return@setOnImageAvailableListener
                    val buffer = plane.buffer ?: return@setOnImageAvailableListener
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val paddedWidth = width + if (pixelStride > 0) rowPadding / pixelStride else 0
                    if (paddedWidth <= 0) return@setOnImageAvailableListener

                    val padded = createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(buffer)
                    val cropped = if (paddedWidth != width) {
                        Bitmap.createBitmap(padded, 0, 0, width, height).also { padded.recycle() }
                    } else {
                        padded
                    }

                    synchronized(frameLock) {
                        val old = rollingBitmap
                        rollingBitmap = cropped
                        lastFrameStoredMillis = now
                        old?.recycle()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Skipped screen frame read", e)
                } finally {
                    image.close()
                }
            }, handler)

            val display = projection.createVirtualDisplay(
                "KindBudgetScreenGlance",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler
            )

            mediaProjection = projection
            imageReader = reader
            virtualDisplay = display
            ScreenGlanceStateHolder.setSessionActive(true)
            ScreenGlanceStateHolder.setStatusNotice(null)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Live Screen Glance", e)
            ScreenGlanceStateHolder.setStatusNotice(
                "Screen Glance couldn't start: ${e.localizedMessage ?: "try again"}"
            )
            stopSessionAndSelf()
        }
    }

    private fun captureLatestFrame(openCoachAfter: Boolean) {
        if (mediaProjection == null) {
            ScreenGlanceStateHolder.setStatusNotice("Start Live Screen Glance first so Coach can see your screen.")
            return
        }
        ScreenGlanceStateHolder.setCapturing(true)
        serviceScope.launch {
            // Brief wait if session just started and first frame hasn't arrived yet
            var copy: Bitmap? = null
            repeat(6) {
                copy = copyRollingFrameSafe()
                if (copy != null) return@repeat
                delay(200L)
            }
            val captured = copy
            if (captured == null) {
                ScreenGlanceStateHolder.setStatusNotice("Still waiting for a screen frame — scroll slightly and tap Glance again.")
                return@launch
            }

            val downscaled = scaleDownIfNeeded(captured, MAX_COACH_BITMAP_DIM)
            if (downscaled !== captured) {
                captured.recycle()
            }

            val ocrText = runCatching {
                OnDeviceReceiptOcr.recognizeFromBitmap(downscaled).extractedText
            }.getOrDefault("")

            ScreenGlanceStateHolder.updateSnapshot(
                ScreenGlanceSnapshot(
                    bitmap = downscaled,
                    ocrText = ocrText.take(4000),
                    sourceLabel = "Live Screen Glance",
                    capturedAtMillis = System.currentTimeMillis()
                )
            )

            if (openCoachAfter) {
                val openIntent = Intent(this@ScreenGlanceService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_COACH_WITH_SCREEN, true)
                }
                runCatching { startActivity(openIntent) }
            }
        }
    }

    private fun copyRollingFrameSafe(): Bitmap? = synchronized(frameLock) {
        val current = rollingBitmap ?: return null
        if (current.isRecycled) return null
        current.copy(Bitmap.Config.ARGB_8888, false)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return bitmap.scale(
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1)
        )
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Calm Coach Screen Glance",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Active only while you choose to share your screen with Calm Coach."
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun buildPersistentNotification(): Notification {
        val captureIntent = Intent(this, ScreenGlanceService::class.java).apply {
            action = ACTION_CAPTURE_AND_OPEN
        }
        val capturePending = PendingIntent.getService(
            this,
            5101,
            captureIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, ScreenGlanceService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            5102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Calm Coach Screen Glance is ready")
            .setContentText("Tap Glance & Ask Coach from any app whenever you want shame-free advice.")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(capturePending)
            .addAction(0, "Glance & Ask Coach", capturePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun releaseProjectionResources() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching { imageReader?.setOnImageAvailableListener(null, null) }
        runCatching { imageReader?.close() }
        imageReader = null

        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { mediaProjection?.stop() }
        mediaProjection = null

        synchronized(frameLock) {
            rollingBitmap?.recycle()
            rollingBitmap = null
        }

        runCatching { captureThread?.quitSafely() }
        captureThread = null
        captureHandler = null
    }

    private fun stopSessionAndSelf() {
        releaseProjectionResources()
        ScreenGlanceStateHolder.setSessionActive(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseProjectionResources()
        ScreenGlanceStateHolder.setSessionActive(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ScreenGlanceService"
        private const val CHANNEL_ID = "kindbudget_screen_glance"
        private const val NOTIFICATION_ID = 5100
        private const val MAX_CAPTURE_DIM = 960
        private const val MAX_COACH_BITMAP_DIM = 720
        private const val FRAME_THROTTLE_MS = 1_200L

        const val ACTION_START = "com.example.coach.ACTION_START_SCREEN_GLANCE"
        const val ACTION_CAPTURE_AND_OPEN = "com.example.coach.ACTION_CAPTURE_AND_OPEN_COACH"
        const val ACTION_CAPTURE_IN_APP = "com.example.coach.ACTION_CAPTURE_IN_APP"
        const val ACTION_STOP = "com.example.coach.ACTION_STOP_SCREEN_GLANCE"

        const val EXTRA_RESULT_CODE = "extra_projection_result_code"
        const val EXTRA_RESULT_DATA = "extra_projection_result_data"
        const val EXTRA_OPEN_COACH_WITH_SCREEN = "extra_open_coach_with_screen"

        fun start(context: Context, resultCode: Int, resultData: Intent) {
            val intent = Intent(context, ScreenGlanceService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, resultData)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun captureNow(context: Context, openCoachAfter: Boolean = false) {
            val intent = Intent(context, ScreenGlanceService::class.java).apply {
                action = if (openCoachAfter) ACTION_CAPTURE_AND_OPEN else ACTION_CAPTURE_IN_APP
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenGlanceService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
