package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TinPointPickerTest {
    @Test fun selectsNearestPointRatherThanFirstPointInList() {
        val points = listOf(
            TinScreenPoint(100.0, 100.0),
            TinScreenPoint(12.0, 11.0),
            TinScreenPoint(18.0, 11.0)
        )
        assertEquals(1, TinPointPicker.nearestIndex(points, 10.0, 10.0))
    }

    @Test fun rejectsTapOutsideHitRadius() {
        assertNull(
            TinPointPicker.nearestIndex(listOf(TinScreenPoint(0.0, 0.0)), 23.0, 0.0)
        )
    }

    @Test fun ignoresNonFiniteScreenCoordinates() {
        val points = listOf(
            TinScreenPoint(Double.NaN, 0.0),
            TinScreenPoint(5.0, 5.0)
        )
        assertEquals(1, TinPointPicker.nearestIndex(points, 5.0, 5.0))
    }

    @Test fun rejectsEmptyOrInvalidTapInput() {
        assertNull(TinPointPicker.nearestIndex(emptyList(), 0.0, 0.0))
        assertNull(TinPointPicker.nearestIndex(listOf(TinScreenPoint(0.0, 0.0)), Double.NaN, 0.0))
        assertNull(TinPointPicker.nearestIndex(listOf(TinScreenPoint(0.0, 0.0)), 0.0, 0.0, -1.0))
    }
}
