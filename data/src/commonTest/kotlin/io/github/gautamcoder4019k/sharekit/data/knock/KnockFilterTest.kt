package io.github.gautamcoder4019k.sharekit.data.knock

import kotlin.test.Test
import kotlin.test.assertEquals

class KnockFilterTest {
    private val gravity = 9.81

    private fun run(filter: KnockFilter, jolts: Map<Int, Triple<Double, Double, Double>>, samples: Int = 400): Int {
        var knocks = 0
        repeat(samples) { i ->
            val (x, y, z) = jolts[i] ?: Triple(0.0, 0.0, 0.0)
            if (filter.add(i * 0.0025, x, y, z + gravity)) knocks++
        }
        return knocks
    }

    @Test
    fun hardJoltAlongLongAxisIsAKnock() {
        assertEquals(1, run(KnockFilter(), mapOf(100 to Triple(1.0, 20.0, 1.0), 101 to Triple(0.0, -12.0, 0.0))))
    }

    @Test
    fun equallyHardJoltSidewaysIsNot() {
        assertEquals(0, run(KnockFilter(), mapOf(100 to Triple(20.0, 2.0, 5.0))))
    }

    @Test
    fun softJoltIsNot() {
        assertEquals(0, run(KnockFilter(), mapOf(100 to Triple(0.0, 6.0, 0.0))))
    }

    @Test
    fun ringingRightAfterAKnockIsIgnored() {
        assertEquals(1, run(KnockFilter(), mapOf(100 to Triple(0.0, 20.0, 0.0), 160 to Triple(0.0, 18.0, 0.0))))
    }

    @Test
    fun twoKnocksASecondApartBothCount() {
        assertEquals(2, run(KnockFilter(), mapOf(100 to Triple(0.0, 20.0, 0.0), 500 to Triple(0.0, 20.0, 0.0)), samples = 800))
    }
}
