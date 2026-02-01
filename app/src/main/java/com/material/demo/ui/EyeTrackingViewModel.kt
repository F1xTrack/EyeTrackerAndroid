package com.material.demo.ui

import android.app.Application
import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import com.material.demo.tracking.EyeGeometry
import com.material.demo.tracking.OneEuroFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CalibrationStep {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_RIGHT, BOTTOM_LEFT, CENTER, DONE
}

class EyeTrackingViewModel(application: Application) : AndroidViewModel(application) {

    private val _cursorPosition = MutableStateFlow(Offset(0.5f, 0.5f))
    val cursorPosition = _cursorPosition.asStateFlow()

    private val _calibrationStep = MutableStateFlow(CalibrationStep.NONE)
    val calibrationStep = _calibrationStep.asStateFlow()
    
    private val _isTrackingLost = MutableStateFlow(false)
    val isTrackingLost = _isTrackingLost.asStateFlow()

    private val calibrationPoints = mutableMapOf<CalibrationStep, Offset>()
    
    // Homography Matrix
    private val calibrationMatrix = Matrix()
    private val srcPoints = FloatArray(8) // x,y * 4
    private val dstPoints = FloatArray(8) // x,y * 4
    
    private val filterX = OneEuroFilter(minCutoff = 0.1f, beta = 5.0f) // Tuned for speed
    private val filterY = OneEuroFilter(minCutoff = 0.1f, beta = 5.0f)
    
    private var currentEyeRatio: Offset = Offset(0.5f, 0.5f)

    fun startCalibration() {
        _calibrationStep.value = CalibrationStep.TOP_LEFT
        calibrationPoints.clear()
        _isTrackingLost.value = false
    }

    fun onLandmarksDetected(result: FaceLandmarkerResult) {
        val faces = result.faceLandmarks()
        
        if (faces.isEmpty()) {
            _isTrackingLost.value = true
            return
        }
        _isTrackingLost.value = false
        
        val face = faces[0]
        if (face.size < 478) return

        // 1. Get Eye Ratio (Geometric) - Fast and Reliable
        val leftRatio = EyeGeometry.getEyeRatio(
            iris = face[EyeGeometry.LEFT_IRIS_CENTER],
            inner = face[EyeGeometry.LEFT_EYE_INNER],
            outer = face[EyeGeometry.LEFT_EYE_OUTER],
            top = face[EyeGeometry.LEFT_EYE_TOP],
            bottom = face[EyeGeometry.LEFT_EYE_BOTTOM]
        )
        
        val rightRatio = EyeGeometry.getEyeRatio(
            iris = face[EyeGeometry.RIGHT_IRIS_CENTER],
            inner = face[EyeGeometry.RIGHT_EYE_INNER],
            outer = face[EyeGeometry.RIGHT_EYE_OUTER],
            top = face[EyeGeometry.RIGHT_EYE_TOP],
            bottom = face[EyeGeometry.RIGHT_EYE_BOTTOM]
        )
        
        // Average eyes
        var avgX = (leftRatio.first + rightRatio.first) / 2
        var avgY = (leftRatio.second + rightRatio.second) / 2
        
        currentEyeRatio = Offset(avgX, avgY)

        if (_calibrationStep.value == CalibrationStep.DONE) {
            // 2. Apply Homography
            val mapped = mapPoint(avgX, avgY)
            
            // 3. Filter
            val sx = filterX.filter(mapped.x)
            val sy = filterY.filter(mapped.y)
            
            _cursorPosition.value = Offset(sx, sy)
        }
    }
    
    private fun mapPoint(x: Float, y: Float): Offset {
        val pts = floatArrayOf(x, y)
        calibrationMatrix.mapPoints(pts)
        // Normalize: if using setPolyToPoly, output is in bounds defined by dstPoints
        return Offset(pts[0], pts[1])
    }
    
    fun captureCalibrationPoint() {
        val step = _calibrationStep.value
        calibrationPoints[step] = currentEyeRatio
        
        when (step) {
            CalibrationStep.NONE -> startCalibration()
            CalibrationStep.TOP_LEFT -> _calibrationStep.value = CalibrationStep.TOP_RIGHT
            CalibrationStep.TOP_RIGHT -> _calibrationStep.value = CalibrationStep.BOTTOM_RIGHT
            CalibrationStep.BOTTOM_RIGHT -> _calibrationStep.value = CalibrationStep.BOTTOM_LEFT
            CalibrationStep.BOTTOM_LEFT -> _calibrationStep.value = CalibrationStep.CENTER
            CalibrationStep.CENTER -> {
                finalizeCalibration()
                _calibrationStep.value = CalibrationStep.DONE
            }
            CalibrationStep.DONE -> { startCalibration() }
        }
    }
    
    private fun finalizeCalibration() {
        // Collect 4 corners (ratios)
        val tl = calibrationPoints[CalibrationStep.TOP_LEFT] ?: Offset(0f, 0f)
        val tr = calibrationPoints[CalibrationStep.TOP_RIGHT] ?: Offset(1f, 0f)
        val br = calibrationPoints[CalibrationStep.BOTTOM_RIGHT] ?: Offset(1f, 1f)
        val bl = calibrationPoints[CalibrationStep.BOTTOM_LEFT] ?: Offset(0f, 1f)
        
        // Source: Eye Ratios
        srcPoints[0] = tl.x; srcPoints[1] = tl.y
        srcPoints[2] = tr.x; srcPoints[3] = tr.y
        srcPoints[4] = br.x; srcPoints[5] = br.y
        srcPoints[6] = bl.x; srcPoints[7] = bl.y
        
        // Dest: Screen Coords (Normalized 0..1)
        // We map directly to 0.0 .. 1.0 range
        dstPoints[0] = 0f; dstPoints[1] = 0f
        dstPoints[2] = 1f; dstPoints[3] = 0f
        dstPoints[4] = 1f; dstPoints[5] = 1f
        dstPoints[6] = 0f; dstPoints[7] = 1f
        
        // Calculate Homography
        calibrationMatrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)
    }
}
