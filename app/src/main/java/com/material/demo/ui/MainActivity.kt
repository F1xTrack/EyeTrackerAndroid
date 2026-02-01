package com.material.demo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.material.demo.ui.theme.ComposeTemplateTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ComposeTemplateTheme {
                // Create ViewModel using standard lifecycle-viewmodel-compose
                val eyeTrackingViewModel: EyeTrackingViewModel = viewModel()
                
                // Start calibration immediately if needed (optional)
                if (eyeTrackingViewModel.calibrationStep.value == CalibrationStep.NONE) {
                    eyeTrackingViewModel.startCalibration()
                }
                
                EyeTrackerScreen(eyeTrackingViewModel)
            }
        }
    }
}