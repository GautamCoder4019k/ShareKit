package io.github.gautamcoder4019k.sharekit.data.knock

import kotlin.math.sqrt

/**
 * Turns accelerometer samples (seconds, m/s²) into knocks. A knock is a short, hard jolt mostly along the
 * phone's long (y) axis, measured against the average of the previous [baselineSeconds].
 */
class KnockFilter(
    private val threshold: Double = 9.0,
    private val axisShare: Double = 0.5,
    private val baselineSeconds: Double = 0.05,
    private val peakSeconds: Double = 0.04,
    private val gapSeconds: Double = 0.5,
    private val onCandidate: (peak: Double, share: Double, accepted: Boolean) -> Unit = { _, _, _ -> },
) {
    private class Sample(val time: Double, val x: Double, val y: Double, val z: Double)

    private val history = ArrayDeque<Sample>()
    private var peakStart = -1.0
    private var peak = 0.0
    private var peakShare = 0.0
    private var lastKnock = -1e9

    /** Returns true when the sample completes a knock. */
    fun add(time: Double, x: Double, y: Double, z: Double): Boolean {
        while (history.isNotEmpty() && time - history.first().time > baselineSeconds) history.removeFirst()
        val baseline = history.takeIf { it.isNotEmpty() }
        history.addLast(Sample(time, x, y, z))
        if (baseline == null) return false
        val dx = x - baseline.sumOf { it.x } / baseline.size
        val dy = y - baseline.sumOf { it.y } / baseline.size
        val dz = z - baseline.sumOf { it.z } / baseline.size
        val energy = dx * dx + dy * dy + dz * dz
        val magnitude = sqrt(energy)

        if (peakStart < 0) {
            if (magnitude < threshold / 2 || time - lastKnock < gapSeconds) return false
            peakStart = time
        }
        if (magnitude > peak) {
            peak = magnitude
            peakShare = if (energy == 0.0) 0.0 else dy * dy / energy
        }
        if (time - peakStart < peakSeconds) return false

        val accepted = peak >= threshold && peakShare >= axisShare
        onCandidate(peak, peakShare, accepted)
        if (accepted) lastKnock = time
        peakStart = -1.0
        peak = 0.0
        peakShare = 0.0
        return accepted
    }
}
