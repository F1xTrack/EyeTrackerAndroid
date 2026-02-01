package com.material.demo.tracking

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.sqrt

object EyeGeometry {
    const val LEFT_EYE_INNER = 362
    const val LEFT_EYE_OUTER = 263
    const val LEFT_EYE_TOP = 386
    const val LEFT_EYE_BOTTOM = 374
    const val LEFT_IRIS_CENTER = 473

    const val RIGHT_EYE_INNER = 133
    const val RIGHT_EYE_OUTER = 33
    const val RIGHT_EYE_TOP = 159
    const val RIGHT_EYE_BOTTOM = 145
    const val RIGHT_IRIS_CENTER = 468

    fun getEyeRatio(
        iris: NormalizedLandmark,
        inner: NormalizedLandmark,
        outer: NormalizedLandmark,
        top: NormalizedLandmark,
        bottom: NormalizedLandmark
    ): Pair<Float, Float> {
        val eyeWidthX = outer.x() - inner.x()
        val eyeWidthY = outer.y() - inner.y()
        val lenSq = eyeWidthX * eyeWidthX + eyeWidthY * eyeWidthY
        
        val irisToInnerX = iris.x() - inner.x()
        val irisToInnerY = iris.y() - inner.y()
        
        var ratioX = (irisToInnerX * eyeWidthX + irisToInnerY * eyeWidthY) / lenSq

        val centerX = (inner.x() + outer.x()) / 2
        val centerY = (inner.y() + outer.y()) / 2
        
        val eyeHeight = sqrt(
            (bottom.x() - top.x()) * (bottom.x() - top.x()) + 
            (bottom.y() - top.y()) * (bottom.y() - top.y())
        )
        
        val distToTop = sqrt(
            (iris.x() - top.x()) * (iris.x() - top.x()) + 
            (iris.y() - top.y()) * (iris.y() - top.y())
        )
        
        var ratioY = distToTop / eyeHeight

        return Pair(ratioX, ratioY)
    }
}
