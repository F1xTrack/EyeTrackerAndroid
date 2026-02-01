package com.material.demo.tracking

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.PI

class SensorStabilizer(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    
    // Baseline rotation (captured when calibration finishes)
    private var baselinePitch = 0f
    private var baselineRoll = 0f
    
    // Current rotation
    private var currentPitch = 0f
    private var currentRoll = 0f
    
    // Sensitivity: How much screen distance corresponds to 1 radian of tilt
    // Higher value = stronger compensation
    private val sensorSensitivity = 2.0f 

    fun start() {
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    fun setBaseline() {
        baselinePitch = currentPitch
        baselineRoll = currentRoll
    }

    // Returns X, Y offset in normalized screen coordinates (0..1)
    fun getCompensationOffset(): Pair<Float, Float> {
        val deltaPitch = currentPitch - baselinePitch
        val deltaRoll = currentRoll - baselineRoll
        
        // If phone tilts UP (positive pitch), eyes look DOWN relative to cam.
        // We need to move cursor UP to compensate.
        // Note: Sign depends on sensor axis definitions.
        // Usually: Pitch around X, Roll around Y.
        
        // We invert logic: if hand shakes up, we want cursor to NOT drop.
        val yOffset = deltaPitch * sensorSensitivity 
        val xOffset = -deltaRoll * sensorSensitivity // Roll affects X axis
        
        return Pair(xOffset, yOffset)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, it.values)
                
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                
                // orientation[1] is Pitch ( -PI/2 to PI/2 )
                // orientation[2] is Roll ( -PI to PI )
                currentPitch = orientation[1]
                currentRoll = orientation[2]
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
