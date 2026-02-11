package com.example.personalnotes.fragments

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import androidx.exifinterface.media.ExifInterface
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.personalnotes.R
import com.example.personalnotes.databinding.FragmentCameraBinding
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import androidx.core.graphics.scale

class CameraFragment : Fragment() {

    private var isMoustacheEnabled = false

    private var mBinding: FragmentCameraBinding? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null
    private lateinit var cameraExecutor: ExecutorService
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private lateinit var cameraProvider: ProcessCameraProvider

    private val activityResultLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        var permissionGranted = true
        permissions.entries.forEach {
            if (it.key in REQUIRED_PERMISSIONS && !it.value) {
                permissionGranted = false
            }
        }
        if (!permissionGranted) {
            Toast.makeText(requireContext(), "Permission request denied", Toast.LENGTH_SHORT).show()
        } else {
            setupCamera()
        }
    }

    private val faceDetector by lazy {
        val faceDetectorOptions = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)
            .enableTracking()
            .build()
        FaceDetection.getClient(faceDetectorOptions)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        mBinding = FragmentCameraBinding.inflate(inflater, container, false)
        return mBinding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()
        if (allPermissionsGranted()) {
            setupCamera()
        } else {
            requestPermissions()
        }

        mBinding?.altercam?.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            bindCameraUseCases()
        }

        mBinding?.imageCaptureButton?.setOnClickListener {
            takePhoto()
            // Animation logic
            mBinding?.imageCaptureButton?.post {
                mBinding?.imageCaptureButton?.setBackgroundResource(R.drawable.circlef)
                mBinding?.imageCaptureButton?.postDelayed({
                    mBinding?.imageCaptureButton?.setBackgroundResource(R.drawable.circlenf)
                    mBinding?.root?.post {
                        mBinding?.root?.foreground = ColorDrawable(Color.WHITE)
                        mBinding?.root?.postDelayed({ mBinding?.root?.foreground = null }, 50L)
                    }
                }, 20L)
            }
        }

        mBinding?.moustachefilter?.setOnClickListener {
            isMoustacheEnabled = !isMoustacheEnabled
            mBinding?.faceOverlay?.moustache =
                BitmapFactory.decodeResource(resources, R.drawable.moustache_medium)


            Toast.makeText(
                requireContext(),
                if (isMoustacheEnabled) "Moustache ON" else "Moustache OFF",
                Toast.LENGTH_SHORT
            ).show()
        }

    }

    private fun setupCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
            bindCameraUseCases()
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun getRotationDegrees(uri: Uri): Int {
        val inputStream = requireContext().contentResolver.openInputStream(uri) ?: return 0
        val exif = ExifInterface(inputStream)

        return when (
            exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private fun rotateBitmapIfRequired(bitmap: Bitmap, uri: Uri): Bitmap {
        val inputStream = requireContext().contentResolver.openInputStream(uri) ?: return bitmap
        val exif = ExifInterface(inputStream)

        val rotation = when (
            exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

        if (rotation == 0) return bitmap

        val matrix = android.graphics.Matrix()
        matrix.postRotate(rotation.toFloat())

        return Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )
    }

    @OptIn(ExperimentalGetImage::class)
    private fun bindCameraUseCases() {
        val binding = mBinding ?: return
        if (!::cameraProvider.isInitialized) return

        preview = Preview.Builder().build().also {
            it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
        }
        val imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->

            if (lensFacing != CameraSelector.LENS_FACING_FRONT || !isMoustacheEnabled) {
                imageProxy.close()
                return@setAnalyzer
            }

            val mediaImage = imageProxy.image ?: run {
                imageProxy.close()
                return@setAnalyzer
            }

            val image =
                InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.imageInfo.rotationDegrees
                )

            faceDetector.process(image)
                .addOnSuccessListener { faces ->
                    if (faces.isNotEmpty()) {
                        mBinding?.faceOverlay?.face = faces[0]
                        mBinding?.faceOverlay?.invalidate()
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        }



        imageCapture = ImageCapture.Builder().build()

        val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(viewLifecycleOwner, cameraSelector, preview, imageCapture,imageAnalysis)
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
        }
    }


    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        val name = SimpleDateFormat(FILENAME_FORMAT, Locale.US).format(System.currentTimeMillis())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CameraX-Image")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            requireContext().contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed: ${exc.message}", exc)
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri = output.savedUri ?: return

                    val rawBitmap: Bitmap
                    try {
                        rawBitmap = MediaStore.Images.Media.getBitmap(
                            requireContext().contentResolver,
                            uri
                        )
                    } catch (e: IOException) {
                        Log.e(TAG, "Could not load bitmap from URI", e)
                        return
                    }

                    // 🔧 FIX: Rotate bitmap pixels based on EXIF
                    val originalBitmap = rotateBitmapIfRequired(rawBitmap, uri)

                    // Run face detection ONLY if selfie + moustache enabled
                    if (lensFacing == CameraSelector.LENS_FACING_FRONT && isMoustacheEnabled) {

                        // Bitmap is already correctly oriented → rotation = 0
                        val image = InputImage.fromBitmap(originalBitmap, 0)

                        faceDetector.process(image)
                            .addOnSuccessListener { faces ->
                                val finalBitmap = if (faces.isNotEmpty()) {
                                    applyMoustache(originalBitmap, faces[0])
                                } else {
                                    originalBitmap
                                }

                                saveBitmap(uri, finalBitmap)
                                sendResultBack(uri)
                            }
                            .addOnFailureListener {
                                Log.e(TAG, "Face detection failed", it)
                                sendResultBack(uri)
                            }

                    } else {
                        // No face detection → return original image
                        saveBitmap(uri, originalBitmap)
                        sendResultBack(uri)
                    }
                }

            }
        )
    }

    private fun saveBitmap(uri: Uri, bitmap: Bitmap) {
        try {
            requireContext().contentResolver.openOutputStream(uri)?.use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
            }
        } catch (e: IOException) {
            Log.e(TAG, "Could not save bitmap", e)
        }
    }

    private fun sendResultBack(uri: Uri) {
        parentFragmentManager.setFragmentResult(
            "camera_result",
            Bundle().apply { putString("image_uri", uri.toString()) }
        )
        Toast.makeText(requireContext(), "Photo processed", Toast.LENGTH_SHORT).show()
        parentFragmentManager.popBackStack()
    }

    private fun applyMoustache(original: Bitmap, face: Face): Bitmap {

        val nose = face.getLandmark(FaceLandmark.NOSE_BASE) ?: return original
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT) ?: return original
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT) ?: return original
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM) ?: return original

        val result = original.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        val moustache = BitmapFactory.decodeResource(resources, R.drawable.moustache_light)

        // ---- X position (center of mouth)
        val centerX =
            (mouthLeft.position.x + mouthRight.position.x) / 2f

        // ---- Y position (between nose & mouth, biased upwards)
        val centerY =
            nose.position.y + (mouthBottom.position.y - nose.position.y) * 0.45f

        // ---- Scale relative to mouth width
        val faceWidth = face.boundingBox.width()
        val targetWidth = faceWidth * 0.5f   // try 0.55–0.7
        val scale = targetWidth / moustache.width

        val scaledMoustache = moustache.scale(
            (moustache.width * scale).toInt(),
            (moustache.height * scale).toInt()
        )

        val x = centerX - scaledMoustache.width / 2f
        val y = centerY - scaledMoustache.height / 2f

        canvas.save()
        canvas.rotate(face.headEulerAngleZ, centerX, centerY)
        canvas.drawBitmap(scaledMoustache, x, y, null)
        canvas.restore()

        return result
    }



    private fun requestPermissions() {
        activityResultLauncher.launch(REQUIRED_PERMISSIONS)
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(requireContext(), it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mBinding = null
        cameraExecutor.shutdown()
        faceDetector.close()
    }

    companion object {
        private const val TAG = "PersonalNotes"
        private const val FILENAME_FORMAT = "yyyy-MM-dd-HH-mm-ss-SSS"
        private val REQUIRED_PERMISSIONS = mutableListOf(
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }
}
