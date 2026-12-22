package com.pulseroutines.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.pulseroutines.app.engine.MediaVaultRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream

/**
 * Transparent video capture launcher saving the resulting clip privately into the
 * encrypted app vault (filesDir/recordings) while respecting Android camera indicators.
 */
class VideoCaptureActivity : ComponentActivity() {

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == RESULT_OK && uri != null) {
            lifecycleScope.launch {
                val savedName = withContext(Dispatchers.IO) {
                    val outFile = MediaVaultRecorder.newVideoFile(this@VideoCaptureActivity)
                    runCatching {
                        contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(outFile).use { output -> input.copyTo(output) }
                        }
                        outFile.name
                    }.getOrNull()
                }
                if (savedName != null) {
                    Toast.makeText(
                        this@VideoCaptureActivity,
                        "Saved private video clip: $savedName",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                finish()
            }
        } else {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val durationSec = intent.getIntExtra(EXTRA_DURATION_SEC, 20).coerceIn(5, 60)
        val videoIntent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, durationSec)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
        }
        try {
            captureLauncher.launch(videoIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "No camera app available for video capture.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        private const val EXTRA_DURATION_SEC = "extra_duration_sec"

        fun createIntent(context: Context, durationSeconds: Int): Intent =
            Intent(context, VideoCaptureActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(EXTRA_DURATION_SEC, durationSeconds)
            }
    }
}
