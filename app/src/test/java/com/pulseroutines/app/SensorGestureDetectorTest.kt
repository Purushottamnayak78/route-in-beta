package com.pulseroutines.app

import com.pulseroutines.app.engine.SensorGestureDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorGestureDetectorTest {

    @Test
    fun shakeDetection_ignoresRestingGravity_andTriggersAboveThreshold() {
        // Resting upright on table (~9.81 m/s² on Y)
        assertFalse(SensorGestureDetector.isShake(0f, 9.81f, 0f, 15f))
        // Gentle shake (~22 m/s² total -> ~12 net)
        assertTrue(SensorGestureDetector.isShake(22f, 0f, 0f, 11f))
        assertFalse(SensorGestureDetector.isShake(22f, 0f, 0f, 15f))
        // Firm shake (~28 m/s² total -> ~18 net)
        assertTrue(SensorGestureDetector.isShake(20f, 20f, 0f, 15f))
    }

    @Test
    fun twistAndFaceDownAndMagnet_detectAccurately() {
        assertTrue(SensorGestureDetector.isTwist(0f, 7.2f, 0f))
        assertFalse(SensorGestureDetector.isTwist(0.5f, 1.2f, 0.2f))

        assertTrue(SensorGestureDetector.isFaceDown(-9.4f))
        assertFalse(SensorGestureDetector.isFaceDown(9.4f))

        assertTrue(SensorGestureDetector.isStrongMagnet(110f, 20f, 10f))
        assertFalse(SensorGestureDetector.isStrongMagnet(30f, 25f, 15f))
    }
}
