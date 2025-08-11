package com.example.finalprojectapp

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import com.example.finalprojectapp.databinding.ActivityVideoRecordingBinding
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class VideoRecordingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoRecordingBinding
    private lateinit var cameraExecutor: ExecutorService
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null

    private val storage = Firebase.storage
    private val auth = Firebase.auth
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoRecordingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
        }

        binding.btnStartStop.setOnClickListener { captureVideo() }
        binding.btnBack.setOnClickListener { finish() }

      binding.btnExit.setOnClickListener {
            if (auth.currentUser == null) {
                Toast.makeText(this, "Error: No user is signed in to leave feedback.", Toast.LENGTH_LONG).show()
            } else {
                showFeedbackDialog()
            }
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun uploadVideoToFirebase(videoUri: Uri?, title: String) {
   if (videoUri == null) {
            Toast.makeText(this, "Error: Video file not found.", Toast.LENGTH_SHORT).show()
            return
        }

        val storageRef = storage.reference
        val videoRef = storageRef.child("videos/$title.mp4")

        Toast.makeText(this, "Uploading video...", Toast.LENGTH_LONG).show()

        videoRef.putFile(videoUri)
            .addOnSuccessListener {
                Toast.makeText(this, "Video uploaded successfully!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }


    private fun showFeedbackDialog() {
        val editText = EditText(this)
        editText.hint = "Enter your feedback here"

        AlertDialog.Builder(this)
            .setTitle("Exit & Feedback")
            .setMessage("Please provide your feedback before exiting the app.")
            .setView(editText)
            .setPositiveButton("Send") { _, _ ->
                val feedbackText = editText.text.toString()
                if (feedbackText.isNotEmpty()) {
                    saveFeedbackToFirestore(feedbackText)
                } else {
                    Toast.makeText(this, "Feedback cannot be empty.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveFeedbackToFirestore(feedback: String) {
        val userId = auth.currentUser?.uid
      if (userId == null) return

        val feedbackData = hashMapOf(
            "userId" to userId,
            "feedback" to feedback,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("feedback").add(feedbackData)
            .addOnSuccessListener {
                Toast.makeText(this, "Thank you for your feedback!", Toast.LENGTH_SHORT).show()
                finishAffinity() // Cierra la app completamente
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error sending feedback: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
            }
            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                .build()
            videoCapture = VideoCapture.withOutput(recorder)
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, videoCapture)
            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun captureVideo() {
        val videoCapture = this.videoCapture ?: return
        binding.btnSave.isEnabled = false

        val curRecording = recording
        if (curRecording != null) {
            curRecording.stop()
            recording = null
            return
        }

        val name = SimpleDateFormat(FILENAME_FORMAT, Locale.US).format(System.currentTimeMillis())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/CameraX-Video")
            }
        }

        val mediaStoreOutputOptions = MediaStoreOutputOptions
            .Builder(contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(contentValues)
            .build()

        recording = videoCapture.output
            .prepareRecording(this, mediaStoreOutputOptions)
            .apply {
                if (PermissionChecker.checkSelfPermission(this@VideoRecordingActivity, Manifest.permission.RECORD_AUDIO) == PermissionChecker.PERMISSION_GRANTED) {
                    withAudioEnabled()
                }
            }
            .start(ContextCompat.getMainExecutor(this)) { recordEvent ->
                when (recordEvent) {
                    is VideoRecordEvent.Start -> {
                        binding.btnStartStop.text = "Stop Recording"
                    }
                    is VideoRecordEvent.Finalize -> {
                        binding.btnStartStop.text = "Start Recording"
                        val videoUri = recordEvent.outputResults.outputUri
                        binding.btnSave.isEnabled = true
                        binding.btnSave.setOnClickListener {
                            val videoTitle = binding.etVideoTitle.text.toString()
                            if (videoTitle.isNotEmpty()) {
                                uploadVideoToFirebase(videoUri, videoTitle)
                            } else {
                                Toast.makeText(this, "Please enter a title.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "CameraXApp"
        private const val FILENAME_FORMAT = "yyyy-MM-dd-HH-mm-ss-SSS"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS =
            mutableListOf (
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,

            ).apply {
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }.toTypedArray()
    }
}