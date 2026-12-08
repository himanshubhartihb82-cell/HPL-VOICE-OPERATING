package com.hpl.voiceoperating.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

/**
 * Visible camera screen: takes a photo after a short pause, or records video until
 * "recording बंद करो" or the button. Video has no sound so voice commands keep working.
 */
class CameraActivity : ComponentActivity() {
    private lateinit var preview: PreviewView
    private lateinit var button: Button
    private var recording: Recording? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preview = PreviewView(this)
        button = Button(this).apply {
            text = "बंद करें"
            setOnClickListener { if (!stopRecording()) finish() }
        }
        val root = FrameLayout(this)
        root.addView(preview)
        root.addView(button, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply { bottomMargin = 120 })
        setContentView(root)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            finish()
            return
        }
        active = this
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({ bind(future.get()) }, ContextCompat.getMainExecutor(this))
    }

    private fun bind(provider: ProcessCameraProvider) {
        val view = Preview.Builder().build()
        view.setSurfaceProvider(preview.surfaceProvider)
        val video = intent.getBooleanExtra(EXTRA_VIDEO, false)
        try {
            provider.unbindAll()
            if (video) {
                val capture = VideoCapture.withOutput(
                    Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HIGHEST)).build()
                )
                bindUseCase(provider, view, capture)
                record(capture)
            } else {
                val capture = ImageCapture.Builder().build()
                bindUseCase(provider, view, capture)
                preview.postDelayed({ if (!isFinishing) photo(capture) }, 2000)
            }
        } catch (e: Exception) {
            toast("Camera शुरू नहीं हो पाया: ${e.message}")
            finish()
        }
    }

    private fun bindUseCase(provider: ProcessCameraProvider, view: Preview, capture: UseCase) {
        provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, view, capture)
    }

    private fun values(mime: String, folder: String) = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "HPL_${System.currentTimeMillis()}")
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, "$folder/HPL")
    }

    private fun photo(capture: ImageCapture) {
        val options = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values("image/jpeg", "Pictures")
        ).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                toast("Photo Gallery में save हो गई")
                finish()
            }

            override fun onError(exception: ImageCaptureException) {
                toast("Photo save नहीं हुई: ${exception.message}")
                finish()
            }
        })
    }

    private fun record(capture: VideoCapture<Recorder>) {
        val options = MediaStoreOutputOptions.Builder(contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(values("video/mp4", "Movies"))
            .build()
        button.text = "● Recording रोकें"
        recording = capture.output.prepareRecording(this, options)
            .start(ContextCompat.getMainExecutor(this)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    toast(if (event.hasError()) "Video save करने में समस्या हुई" else "Video Gallery में save हो गई")
                    finish()
                }
            }
    }

    private fun toast(message: String) = Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()

    /** The camera is never left running once this screen is hidden. */
    override fun onStop() {
        recording?.stop()
        recording = null
        super.onStop()
    }

    override fun onDestroy() {
        if (active === this) active = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_VIDEO = "video"
        private var active: CameraActivity? = null

        fun stopRecording(): Boolean {
            val screen = active ?: return false
            val current = screen.recording ?: return false
            screen.recording = null
            current.stop()
            return true
        }
    }
}
