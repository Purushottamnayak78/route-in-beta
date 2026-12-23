package com.pulseroutines.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.pulseroutines.app.engine.MediaVaultRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * Direct Camera2 capture activity supporting:
 * - Automatic VIDEO recording with Front/Rear camera selector and exact duration limit
 * - Automatic PHOTO capture with Front/Rear camera selector saved privately to vault
 * Works cleanly over lock screen and logs real success/failure to Route-in History.
 */
class VideoCaptureActivity : ComponentActivity() {

    private var mode: String = MODE_VIDEO
    private var frontCamera: Boolean = false
    private var durationSec: Int = 15
    private var routineName: String = "Camera Capture"

    private lateinit var textureView: TextureView
    private lateinit var statusBadge: TextView

    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var mediaRecorder: MediaRecorder? = null
    private var imageReader: ImageReader? = null
    private var outputFile: File? = null
    private var finishedAlready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_VIDEO
        frontCamera = intent.getBooleanExtra(EXTRA_FRONT_CAMERA, false)
        durationSec = intent.getIntExtra(EXTRA_DURATION_SEC, 15).coerceIn(3, 180)
        routineName = intent.getStringExtra(EXTRA_ROUTINE_NAME) ?: "Camera Capture"

        val hasCam = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasCam) {
            logAndFinish(false, "Camera permission not granted")
            return
        }

        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        textureView = TextureView(this)
        root.addView(
            textureView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val lensLabel = if (frontCamera) "Front Cam" else "Rear Cam"
        statusBadge = TextView(this).apply {
            text = if (mode == MODE_PHOTO) "● $lensLabel • Taking photo…" else "● $lensLabel • Recording ${durationSec}s"
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(36, 20, 36, 20)
            setBackgroundColor(Color.argb(175, 220, 38, 38))
        }
        val badgeParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = 120 }
        root.addView(statusBadge, badgeParams)

        setContentView(root)

        startBgThread()
        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                openSelectedCamera()
            }
            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
    }

    private fun startBgThread() {
        bgThread = HandlerThread("RouteInCameraBg").also {
            it.start()
            bgHandler = Handler(it.looper)
        }
    }

    @SuppressLint("MissingPermission")
    private fun openSelectedCamera() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val wantedLens = if (frontCamera) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        val selectedId = cm.cameraIdList.firstOrNull { id ->
            runCatching {
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == wantedLens
            }.getOrDefault(false)
        } ?: cm.cameraIdList.firstOrNull()

        if (selectedId == null) {
            logAndFinish(false, "No camera sensor available")
            return
        }

        val chars = cm.getCameraCharacteristics(selectedId)
        val sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90

        runCatching {
            cm.openCamera(
                selectedId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        if (mode == MODE_PHOTO) {
                            startPhotoCapture(camera, sensorOrientation)
                        } else {
                            startVideoRecording(camera, sensorOrientation)
                        }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        logAndFinish(false, "Camera disconnected")
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        logAndFinish(false, "Camera error ($error)")
                    }
                },
                bgHandler
            )
        }.onFailure { err ->
            logAndFinish(false, "Camera open failed: ${err.message ?: "error"}")
        }
    }

    private fun startPhotoCapture(camera: CameraDevice, sensorOrientation: Int) {
        val file = MediaVaultRecorder.newPhotoFile(this)
        outputFile = file

        val reader = ImageReader.newInstance(1280, 960, ImageFormat.JPEG, 2)
        imageReader = reader
        reader.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val buf = img.planes[0].buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                FileOutputStream(file).use { it.write(bytes) }
                logAndFinish(true, "Saved photo (${if (frontCamera) "Front" else "Rear"}): ${file.name}")
            } catch (e: Exception) {
                file.delete()
                logAndFinish(false, "Photo save failed: ${e.message ?: "error"}")
            } finally {
                img.close()
            }
        }, bgHandler)

        val previewTex = textureView.surfaceTexture ?: run {
            logAndFinish(false, "Preview surface unavailable")
            return
        }
        previewTex.setDefaultBufferSize(1280, 720)
        val previewSurface = Surface(previewTex)
        val captureSurface = reader.surface

        val surfaces = listOf(previewSurface, captureSurface)
        val callback = object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(session: CameraCaptureSession) {
                captureSession = session
                val previewReq = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    addTarget(previewSurface)
                }.build()
                runCatching { session.setRepeatingRequest(previewReq, null, bgHandler) }

                // Give auto-exposure ~850ms so the photo isn't dark or blurry
                bgHandler?.postDelayed({
                    if (finishedAlready) return@postDelayed
                    val stillReq = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                        addTarget(captureSurface)
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                        set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                        set(CaptureRequest.JPEG_ORIENTATION, sensorOrientation)
                    }.build()
                    runCatching { session.capture(stillReq, null, bgHandler) }
                        .onFailure { logAndFinish(false, "Photo capture failed: ${it.message}") }
                }, 850L)
            }

            override fun onConfigureFailed(session: CameraCaptureSession) {
                logAndFinish(false, "Camera session configuration failed")
            }
        }
        createSessionCompat(camera, surfaces, callback)
    }

    private fun startVideoRecording(camera: CameraDevice, sensorOrientation: Int) {
        val file = MediaVaultRecorder.newVideoFile(this)
        outputFile = file

        val hasAudio = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder = recorder

        val previewSize = Size(1280, 720)
        val prepared = runCatching {
            recorder.apply {
                if (hasAudio) setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(file.absolutePath)
                setVideoEncodingBitRate(3_500_000)
                setVideoFrameRate(30)
                setVideoSize(previewSize.width, previewSize.height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (hasAudio) setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOrientationHint(sensorOrientation)
                prepare()
            }
        }
        if (prepared.isFailure) {
            logAndFinish(false, "Video recorder init failed: ${prepared.exceptionOrNull()?.message}")
            return
        }

        val previewTex = textureView.surfaceTexture ?: run {
            logAndFinish(false, "Preview surface unavailable")
            return
        }
        previewTex.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(previewTex)
        val recorderSurface = recorder.surface

        val surfaces = listOf(previewSurface, recorderSurface)
        val callback = object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(session: CameraCaptureSession) {
                captureSession = session
                val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                    addTarget(previewSurface)
                    addTarget(recorderSurface)
                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                }.build()
                runCatching {
                    session.setRepeatingRequest(req, null, bgHandler)
                    recorder.start()
                }.onFailure {
                    file.delete()
                    logAndFinish(false, "Video start failed: ${it.message}")
                    return
                }

                lifecycleScope.launch {
                    val lens = if (frontCamera) "Front" else "Rear"
                    for (left in durationSec downTo 1) {
                        if (finishedAlready) break
                        statusBadge.text = "● $lens Cam • Recording ${left}s"
                        delay(1000L)
                    }
                    stopAndSaveVideo(file, lens)
                }
            }

            override fun onConfigureFailed(session: CameraCaptureSession) {
                file.delete()
                logAndFinish(false, "Camera record session failed")
            }
        }
        createSessionCompat(camera, surfaces, callback)
    }

    @Suppress("DEPRECATION")
    private fun createSessionCompat(
        camera: CameraDevice,
        surfaces: List<Surface>,
        callback: CameraCaptureSession.StateCallback
    ) {
        camera.createCaptureSession(surfaces, callback, bgHandler)
    }

    private fun stopAndSaveVideo(file: File, lens: String) {
        if (finishedAlready) return
        runCatching { mediaRecorder?.stop() }
        if (file.exists() && file.length() > 1000L) {
            logAndFinish(true, "Saved video (${durationSec}s, $lens): ${file.name}")
        } else {
            file.delete()
            logAndFinish(false, "Video file was empty or interrupted")
        }
    }

    private fun logAndFinish(ok: Boolean, message: String) {
        if (finishedAlready) return
        finishedAlready = true
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
        val app = applicationContext as? PulseRoutinesApp
        app?.appScope?.launch(Dispatchers.IO) {
            app.routineRepository.logExecution(
                routineName = routineName,
                triggerLabel = if (mode == MODE_PHOTO) "Camera Photo" else "Camera Video",
                summary = message,
                isSuccess = ok
            )
        }
        releaseCamera()
        runOnUiThread { finish() }
    }

    private fun releaseCamera() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { bgThread?.quitSafely() }
        bgThread = null
        bgHandler = null
    }

    override fun onDestroy() {
        releaseCamera()
        super.onDestroy()
    }

    companion object {
        const val MODE_VIDEO = "VIDEO"
        const val MODE_PHOTO = "PHOTO"

        private const val EXTRA_MODE = "extra_mode"
        private const val EXTRA_FRONT_CAMERA = "extra_front_camera"
        private const val EXTRA_DURATION_SEC = "extra_duration_sec"
        private const val EXTRA_ROUTINE_NAME = "extra_routine_name"

        fun createVideoIntent(
            context: Context,
            durationSeconds: Int,
            frontCamera: Boolean,
            routineName: String
        ): Intent = Intent(context, VideoCaptureActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(EXTRA_MODE, MODE_VIDEO)
            putExtra(EXTRA_DURATION_SEC, durationSeconds)
            putExtra(EXTRA_FRONT_CAMERA, frontCamera)
            putExtra(EXTRA_ROUTINE_NAME, routineName)
        }

        fun createPhotoIntent(
            context: Context,
            frontCamera: Boolean,
            routineName: String
        ): Intent = Intent(context, VideoCaptureActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(EXTRA_MODE, MODE_PHOTO)
            putExtra(EXTRA_FRONT_CAMERA, frontCamera)
            putExtra(EXTRA_ROUTINE_NAME, routineName)
        }
    }
}
