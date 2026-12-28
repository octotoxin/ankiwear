package de.mcdax.wristcards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScrollGradeTest {

    @Test
    fun runwayIsZeroWhenNoButtons() {
        assertEquals(0f, scrollGradeRunway(0, 16f, 56f), 0.001f)
    }

    @Test
    fun runwayIncludesThresholdAndAllSteps() {
        assertEquals(16f + 4 * 56f, scrollGradeRunway(4, 16f, 56f), 0.001f)
        assertEquals(16f + 2 * 56f, scrollGradeRunway(2, 16f, 56f), 0.001f)
    }

    @Test
    fun indexIsNullAboveRatingZone() {
        // Short card: maxValue = 16 + 4*56 = 240, zoneStart = 16
        assertNull(scrollGradeIndex(0, 240, 4, 56f))
        assertNull(scrollGradeIndex(15, 240, 4, 56f))
        // Long card: content = 300, maxValue = 540, zoneStart = 316
        assertNull(scrollGradeIndex(0, 540, 4, 56f))
        assertNull(scrollGradeIndex(315, 540, 4, 56f))
    }

    @Test
    fun indexStepsThroughAllGradesInOrder() {
        val maxValue = 240 // zoneStart = 16, step = 56
        assertEquals(0, scrollGradeIndex(16, maxValue, 4, 56f))
        assertEquals(0, scrollGradeIndex(71, maxValue, 4, 56f))
        assertEquals(1, scrollGradeIndex(72, maxValue, 4, 56f))
        assertEquals(1, scrollGradeIndex(127, maxValue, 4, 56f))
        assertEquals(2, scrollGradeIndex(128, maxValue, 4, 56f))
        assertEquals(2, scrollGradeIndex(183, maxValue, 4, 56f))
        assertEquals(3, scrollGradeIndex(184, maxValue, 4, 56f))
        assertEquals(3, scrollGradeIndex(240, maxValue, 4, 56f))
    }

    @Test
    fun indexWorksWithSubsetOfGrades() {
        val maxValue = 16 + 2 * 56 // 128, zoneStart = 16
        assertNull(scrollGradeIndex(15, maxValue, 2, 56f))
        assertEquals(0, scrollGradeIndex(16, maxValue, 2, 56f))
        assertEquals(1, scrollGradeIndex(72, maxValue, 2, 56f))
        assertEquals(1, scrollGradeIndex(128, maxValue, 2, 56f))
    }

    @Test
    fun indexIsNullWhenDisabledOrUnscrollable() {
        assertNull(scrollGradeIndex(100, 240, 0, 56f))
        assertNull(scrollGradeIndex(0, 0, 4, 56f))
        assertNull(scrollGradeIndex(50, 240, 4, 0f))
    }

    @Test
    fun snapTargetCentersOnEachStep() {
        val maxValue = 240 // zoneStart = 16, step = 56
        assertNull(scrollGradeSnapTarget(10, maxValue, 4, 56f))
        assertEquals(44, scrollGradeSnapTarget(16, maxValue, 4, 56f))
        assertEquals(44, scrollGradeSnapTarget(71, maxValue, 4, 56f))
        assertEquals(100, scrollGradeSnapTarget(72, maxValue, 4, 56f))
        assertEquals(156, scrollGradeSnapTarget(128, maxValue, 4, 56f))
        assertEquals(212, scrollGradeSnapTarget(184, maxValue, 4, 56f))
        assertEquals(212, scrollGradeSnapTarget(240, maxValue, 4, 56f))
    }

    @Test
    fun snapTargetOffsetsCorrectlyForLongCard() {
        val maxValue = 540 // content = 300, zoneStart = 316, step = 56
        assertNull(scrollGradeSnapTarget(300, maxValue, 4, 56f))
        assertEquals(344, scrollGradeSnapTarget(320, maxValue, 4, 56f))
        assertEquals(400, scrollGradeSnapTarget(390, maxValue, 4, 56f))
        assertEquals(456, scrollGradeSnapTarget(440, maxValue, 4, 56f))
        assertEquals(512, scrollGradeSnapTarget(535, maxValue, 4, 56f))
    }

    @Test
    fun freezeOffsetIsZeroAboveZoneAndTracksOverscrollInZone() {
        val maxValue = 240 // zoneStart = 16, step = 56
        assertEquals(0f, scrollGradeFreezeOffset(0, maxValue, 4, 56f), 0.001f)
        assertEquals(0f, scrollGradeFreezeOffset(16, maxValue, 4, 56f), 0.001f)
        assertEquals(10f, scrollGradeFreezeOffset(26, maxValue, 4, 56f), 0.001f)
        assertEquals(224f, scrollGradeFreezeOffset(240, maxValue, 4, 56f), 0.001f)
        assertEquals(0f, scrollGradeFreezeOffset(100, 0, 4, 56f), 0.001f)
        assertEquals(0f, scrollGradeFreezeOffset(100, maxValue, 0, 56f), 0.001f)
    }

    @Test
    fun edgeButtonSizeMapsFromHeightDp() {
        assertEquals(ScrollGradeSize.EXTRA_SMALL, scrollGradeSize(24))
        assertEquals(ScrollGradeSize.EXTRA_SMALL, scrollGradeSize(29))
        assertEquals(ScrollGradeSize.SMALL, scrollGradeSize(30))
        assertEquals(ScrollGradeSize.SMALL, scrollGradeSize(35))
        assertEquals(ScrollGradeSize.SMALL, scrollGradeSize(36))
        assertEquals(ScrollGradeSize.MEDIUM, scrollGradeSize(37))
        assertEquals(ScrollGradeSize.MEDIUM, scrollGradeSize(42))
        assertEquals(ScrollGradeSize.LARGE, scrollGradeSize(43))
        assertEquals(ScrollGradeSize.LARGE, scrollGradeSize(46))
    }
}
