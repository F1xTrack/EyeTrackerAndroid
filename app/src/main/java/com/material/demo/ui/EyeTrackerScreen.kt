package com.material.demo.ui

import android.Manifest
import android.app.Activity
import android.util.Log
import android.view.WindowManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.material.demo.tracking.FaceLandmarkerHelper
import java.util.concurrent.Executors

// Material Expressive Colors
val DeepDark = Color(0xFF121212)
val ElectricBlue = Color(0xFF2979FF)
val SafetyOrange = Color(0xFFFF6D00)
val WarningRed = Color(0xFFFF1744)
val ElectricBlueAlpha = Color(0x332979FF)

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun EyeTrackerScreen(viewModel: EyeTrackingViewModel) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val originalBrightness = window?.attributes?.screenBrightness
        
        window?.attributes = window?.attributes?.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        }
        
        onDispose {
            window?.attributes = window?.attributes?.apply {
                screenBrightness = originalBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepDark)
    ) {
        if (cameraPermissionState.status.isGranted) {
            TrackingContent(viewModel)
        } else {
            PermissionRequestScreen(
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() }
            )
        }
    }
}

@Composable
fun PermissionRequestScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Eye Tracker",
            color = ElectricBlue,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Camera access is required.",
            color = Color.White.copy(alpha = 0.7f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
        ) {
            Text("Enable Camera", color = Color.White)
        }
    }
}

@Composable
fun TrackingContent(viewModel: EyeTrackingViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isTrackingLost by viewModel.isTrackingLost.collectAsState()
    
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraExecutor = Executors.newSingleThreadExecutor()
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()

                    val helper = FaceLandmarkerHelper(
                        context = ctx,
                        onResult = { result -> viewModel.onLandmarksDetected(result) },
                        onError = { error -> Log.e("EyeTracker", error) }
                    )

                    imageAnalysis.setAnalyzer(cameraExecutor, helper)

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (exc: Exception) {
                        Log.e("EyeTracker", "Use case binding failed", exc)
                    }
                }, ContextCompat.getMainExecutor(ctx))
                
                previewView
            },
            modifier = Modifier
                .size(150.dp)
                .align(Alignment.BottomEnd)
                .alpha(0.5f)
        )
        
        EyeOverlay(viewModel)
        
        // Tracking Lost Warning
        AnimatedVisibility(
            visible = isTrackingLost,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("TRACKING LOST", color = WarningRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EyeOverlay(viewModel: EyeTrackingViewModel) {
    val cursorPosition by viewModel.cursorPosition.collectAsState()
    val calibrationStep by viewModel.calibrationStep.collectAsState()
    
    Box(modifier = Modifier.fillMaxSize()) {
        if (calibrationStep != CalibrationStep.DONE) {
            CalibrationOverlay(step = calibrationStep) {
                viewModel.captureCalibrationPoint()
            }
        } else {
            EyeCursor(position = cursorPosition)
        }
    }
}

@Composable
fun CalibrationOverlay(step: CalibrationStep, onCapture: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onCapture() }
    ) {
        Text(
            text = "Look at circle & TAP",
            color = Color.White,
            modifier = Modifier.align(Alignment.Center).offset(y = (-50).dp)
        )
        
        val align = when(step) {
            CalibrationStep.TOP_LEFT -> Alignment.TopStart
            CalibrationStep.TOP_RIGHT -> Alignment.TopEnd
            CalibrationStep.BOTTOM_LEFT -> Alignment.BottomStart
            CalibrationStep.BOTTOM_RIGHT -> Alignment.BottomEnd
            CalibrationStep.CENTER -> Alignment.Center
            else -> Alignment.Center
        }
        
        Box(
            modifier = Modifier
                .align(align)
                .padding(32.dp)
                .size(40.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .background(SafetyOrange, CircleShape)
        )
    }
}

@Composable
fun EyeCursor(position: Offset) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val targetX = position.x * size.width
        val targetY = position.y * size.height
        
        drawCircle(
            color = ElectricBlue,
            radius = 20f,
            center = Offset(targetX, targetY)
        )
        drawCircle(
            color = ElectricBlue,
            radius = 50f,
            center = Offset(targetX, targetY),
            style = Stroke(width = 4f)
        )
    }
}
