package com.pulseroutines.app.engine

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure Kotlin math helpers evaluating hardware sensor events for
 * shake, wrist-twist, face-down flip, magnetic field, and ambient light triggers.
 */
object SensorGestureDetector {

    private const val GRAVITY = 9.80665f

    fun netAcceleration(x: Float, y: Float, z: Float): Float {
        val total = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        return abs(total - GRAVITY)
    }

    /**
     * @param sensitivityThreshold Suggested: 11f (Gentle), 15f (Normal), 20f (Hard)
     */
    fun isShake(x: Float, y: Float, z: Float, sensitivityThreshold: Float = 15f): Boolean {
        val clamped = sensitivityThreshold.coerceIn(7f, 35f)
        return netAcceleration(x, y, z) >= clamped
    }

    /**
     * Detects a quick gyroscope wrist twist around the vertical phone axis.
     */
    fun isTwist(gx: Float, gy: Float, gz: Float, thresholdRadPerSec: Float = 6.5f): Boolean {
        return abs(gy) >= thresholdRadPerSec || abs(gz) >= thresholdRadPerSec * 1.15f
    }

    /**
     * Screen facing straight down onto a flat surface (z-axis close to -9.81 m/s²).
     */
    fun isFaceDown(az: Float): Boolean = az <= -8.2f

    fun magneticFieldMagnitude(mx: Float, my: Float, mz: Float): Float =
        sqrt((mx * mx + my * my + mz * mz).toDouble()).toFloat()

    /**
     * Earth's baseline magnetic field is ~25–65 µT; a magnet/dock pushes it above ~95 µT.
     */
    fun isStrongMagnet(mx: Float, my: Float, mz: Float, thresholdMicroTesla: Float = 95f): Boolean =
        magneticFieldMagnitude(mx, my, mz) >= thresholdMicroTesla
}
