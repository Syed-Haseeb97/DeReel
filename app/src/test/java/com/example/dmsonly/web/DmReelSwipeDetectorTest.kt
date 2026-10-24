package com.example.dmsonly.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DmReelSwipeDetectorTest {
    @Test
    fun verticalMovementIsConsumedWhilePinned() {
        val detector = DmReelSwipeDetector(thresholdPx = 20f)
        detector.start(100f, 200f, enabled = true)
        assertTrue(detector.consumeVerticalMove(104f, 230f, enabled = true))
        assertFalse(detector.consumeVerticalMove(104f, 250f, enabled = true))
    }

    @Test
    fun horizontalMovementAndUnpinnedTouchesRemainAvailableToReelControls() {
        val detector = DmReelSwipeDetector(thresholdPx = 20f)
        detector.start(100f, 200f, enabled = true)
        assertFalse(detector.consumeVerticalMove(140f, 205f, enabled = true))

        detector.start(100f, 200f, enabled = false)
        assertFalse(detector.consumeVerticalMove(100f, 250f, enabled = false))
    }
}
