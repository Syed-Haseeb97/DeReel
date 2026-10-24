package com.example.dmsonly.web

import kotlin.math.abs

/** Detects a vertical gesture while a DM-shared Reel is pinned. */
internal class DmReelSwipeDetector(private val thresholdPx: Float) {
    private var startX: Float? = null
    private var startY: Float? = null

    fun start(x: Float, y: Float, enabled: Boolean) {
        startX = x.takeIf { enabled }
        startY = y.takeIf { enabled }
    }

    fun consumeVerticalMove(x: Float, y: Float, enabled: Boolean): Boolean {
        val originX = startX
        val originY = startY
        if (!enabled || originX == null || originY == null) return false
        val dx = x - originX
        val dy = y - originY
        if (abs(dy) < thresholdPx || abs(dy) <= abs(dx)) return false
        reset()
        return true
    }

    fun reset() {
        startX = null
        startY = null
    }
}
