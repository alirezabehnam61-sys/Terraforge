package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Test

class PointSearchTest {
    private val points = listOf(
        SurveyPoint(542380.25, 3278450.62, 124.35, "BM-01", 1),
        SurveyPoint(542410.0, 3278460.0, 125.0, "ROAD", 2),
        SurveyPoint(542450.5, 3278490.0, 126.0, "bm-02", 3)
    )

    @Test fun emptyQueryReturnsAllPointsInOriginalOrder() {
        assertEquals(listOf(0, 1, 2), PointSearch.filter(points, "").map { it.index })
    }

    @Test fun codeSearchIsCaseInsensitive() {
        assertEquals(listOf(0, 2), PointSearch.filter(points, "Bm").map { it.index })
    }

    @Test fun coordinateSearchMatchesRawAndDisplayedPrecision() {
        assertEquals(listOf(0), PointSearch.filter(points, "542380.25").map { it.index })
        assertEquals(listOf(0), PointSearch.filter(points, "542380.250").map { it.index })
        assertEquals(listOf(1), PointSearch.filter(points, "3278460.000").map { it.index })
    }

    @Test fun rowNumberUsesOneBasedDisplayedNumber() {
        assertEquals(listOf(0), PointSearch.filter(points, "1").map { it.index })
        assertEquals(listOf(2), PointSearch.filter(points, "3").map { it.index })
    }

    @Test fun filteredResultsKeepOriginalIndices() {
        val result = PointSearch.filter(points, "ROAD")
        assertEquals(1, result.single().index)
        assertEquals("ROAD", result.single().value.code)
    }
}
