package com.material.demo.tracking

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.PI

class OneEuroFilter(
    private val minCutoff: Float = 1.0f, // Minimum cutoff frequency (Hz) - stabilises slow movement
    private val beta: Float = 0.007f,      // Speed coefficient - reduces lag during fast movement
    private val dCutoff: Float = 1.0f     // Cutoff for derivative
) {
    private var xPrev: Float? = null
    private var dxPrev: Float = 0f
    private var tPrev: Long = 0

    fun filter(value: Float, timestamp: Long = System.currentTimeMillis()): Float {
        if (xPrev == null) {
            xPrev = value
            tPrev = timestamp
            return value
        }

        val dt = (timestamp - tPrev) / 1000.0f // Convert to seconds
        tPrev = timestamp

        if (dt <= 0) return xPrev!!

        val dx = (value - xPrev!!) / dt
        val edx = lowPassFilter(dx, dxPrev, dt, dCutoff)
        dxPrev = edx

        val cutoff = minCutoff + beta * abs(edx)
        val x = lowPassFilter(value, xPrev!!, dt, cutoff)
        xPrev = x
        
        return x
    }

    private fun lowPassFilter(x: Float, xPrev: Float, dt: Float, cutoff: Float): Float {
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoff)
        val alpha = dt / (rc + dt)
        return xPrev + alpha * (x - xPrev)
    }
}
