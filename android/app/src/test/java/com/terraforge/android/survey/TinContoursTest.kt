package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinContoursTest {
    @Test fun interpolatesContourAcrossTriangle() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 0.0),
            SurveyPoint(10.0, 0.0, 10.0),
            SurveyPoint(0.0, 10.0, 10.0)
        )
        val segments = TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0)
        assertEquals(2, segments.size)
        assertTrue(segments.all { it.elevation == 5.0 })
        assertTrue(segments.all { listOf(it.startEasting, it.startNorthing, it.endEasting, it.endNorthing).all(Double::isFinite) })
    }

    @Test fun rejectsInvalidIntervalAndBadTriangleIndices() {
        val points = listOf(SurveyPoint(0.0, 0.0, 0.0), SurveyPoint(1.0, 0.0, 1.0), SurveyPoint(0.0, 1.0, 2.0))
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 0.0).isEmpty())
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 9)), 1.0).isEmpty())
    }
}
