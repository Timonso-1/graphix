package dev.timonso.graphix.ui

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class Viewport(
    val xMin: Double,
    val xMax: Double,
    val yMin: Double,
    val yMax: Double,
) {
    val width: Double get() = xMax - xMin
    val height: Double get() = yMax - yMin
    val centerX: Double get() = (xMin + xMax) / 2
    val centerY: Double get() = (yMin + yMax) / 2

    fun toScreenX(x: Double, pixelWidth: Float): Float = ((x - xMin) / width * pixelWidth).toFloat()
    fun toScreenY(y: Double, pixelHeight: Float): Float = ((yMax - y) / height * pixelHeight).toFloat()
    fun toWorldX(sx: Float, pixelWidth: Float): Double = xMin + sx.toDouble() / pixelWidth * width
    fun toWorldY(sy: Float, pixelHeight: Float): Double = yMax - sy.toDouble() / pixelHeight * height

    fun zoom(factor: Double, anchorX: Double, anchorY: Double): Viewport {
        val newWidth = width * factor
        if (newWidth < MIN_SIZE || newWidth > MAX_SIZE) return this
        return Viewport(
            xMin = anchorX - (anchorX - xMin) * factor,
            xMax = anchorX + (xMax - anchorX) * factor,
            yMin = anchorY - (anchorY - yMin) * factor,
            yMax = anchorY + (yMax - anchorY) * factor,
        )
    }

    fun panByPixels(dx: Float, dy: Float, pixelWidth: Float, pixelHeight: Float): Viewport {
        val worldDx = dx.toDouble() / pixelWidth * width
        val worldDy = dy.toDouble() / pixelHeight * height
        return Viewport(xMin - worldDx, xMax - worldDx, yMin + worldDy, yMax + worldDy)
    }

    fun resize(oldPixelWidth: Float, newPixelWidth: Float, newPixelHeight: Float): Viewport {
        val unitsPerPixel = width / oldPixelWidth
        val halfW = unitsPerPixel * newPixelWidth / 2
        val halfH = unitsPerPixel * newPixelHeight / 2
        return Viewport(centerX - halfW, centerX + halfW, centerY - halfH, centerY + halfH)
    }

    companion object {
        private const val MIN_SIZE = 1e-6
        private const val MAX_SIZE = 1e9

        fun default(pixelWidth: Float, pixelHeight: Float): Viewport {
            val halfH = if (pixelWidth > 0) 10.0 * pixelHeight / pixelWidth else 7.0
            return Viewport(-10.0, 10.0, -halfH, halfH)
        }

        fun gridStep(range: Double, pixels: Float, targetPixels: Float = 90f): Double {
            val raw = range / (pixels / targetPixels)
            val magnitude = 10.0.pow(floor(log10(raw)))
            val normalized = raw / magnitude
            val nice = when {
                normalized < 1.5 -> 1.0
                normalized < 3.5 -> 2.0
                normalized < 7.5 -> 5.0
                else -> 10.0
            }
            return nice * magnitude
        }
    }
}
