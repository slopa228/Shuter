package com.example.game

import kotlin.math.hypot

/**
 * Predicts where a remote player is between network snapshots.
 * The lead grows for up to 200 ms, then fades back to the last real position,
 * so a lost or late packet never leaves the player drifting away.
 */
class DeadReckoning {
    private var rawX = 0f
    private var rawY = 0f
    private var velX = 0f
    private var velY = 0f
    private var lastNanos = 0L

    fun onSnapshot(x: Float, y: Float) {
        // Repeated snapshots with the same position carry no new movement data
        if (lastNanos != 0L && x == rawX && y == rawY) return
        val now = System.nanoTime()
        val dt = (now - lastNanos) / 1_000_000_000f
        val dist = hypot(x - rawX, y - rawY)
        if (lastNanos != 0L && dt < 0.6f && dist < 250f) {
            val safeDt = dt.coerceAtLeast(0.08f)
            velX = ((x - rawX) / safeDt).coerceIn(-700f, 700f)
            velY = ((y - rawY) / safeDt).coerceIn(-700f, 700f)
        } else {
            velX = 0f
            velY = 0f
        }
        rawX = x
        rawY = y
        lastNanos = now
    }

    private fun lead(): Float {
        val age = (System.nanoTime() - lastNanos) / 1_000_000_000f
        return if (age <= 0.2f) age else (0.4f - age).coerceAtLeast(0f)
    }

    fun predictX(): Float = rawX + velX * lead()

    fun predictY(): Float = rawY + velY * lead()
}
