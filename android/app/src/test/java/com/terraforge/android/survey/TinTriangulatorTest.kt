package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TinTriangulatorTest {
    private fun point(e: Double, n: Double, z: Double) = SurveyPoint(e, n, z, sourceLine = 1)

    @Test fun triangleProducesOneFace() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 10.0),
            SurveyPoint(10.0, 0.0, 11.0),
            SurveyPoint(0.0, 10.0, 12.0)
        )
        val result = TinTriangulator.triangulate(points)
        assertEquals(1, result.triangles.size)
        assertTrue(result.isUsable)
    }

    @Test fun squareProducesTwoFacesWithoutChangingSourceIndices() {
        val points = listOf(
            SurveyPoint(500000.0, 3500000.0, 10.0),
            SurveyPoint(500010.0, 3500000.0, 11.0),
            SurveyPoint(500010.0, 3500010.0, 12.0),
            SurveyPoint(500000.0, 3500010.0, 13.0)
        )
        val result = TinTriangulator.triangulate(points)
        assertEquals(2, result.triangles.size)
        assertTrue(result.triangles.all { it.a in points.indices && it.b in points.indices && it.c in points.indices })
    }

    @Test fun duplicateXYIsReportedAndExcludedFromFaces() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 10.0),
            SurveyPoint(10.0, 0.0, 11.0),
            SurveyPoint(0.0, 10.0, 12.0),
            SurveyPoint(0.0, 0.0, 99.0)
        )
        val result = TinTriangulator.triangulate(points)
        assertEquals(listOf(3), result.duplicatePointIndices)
        assertTrue(result.triangles.none { it.a == 3 || it.b == 3 || it.c == 3 })
        assertEquals(4, points.size)
    }

    @Test fun collinearPointsDoNotProduceTin() {
        val result = TinTriangulator.triangulate(listOf(
            SurveyPoint(0.0, 0.0, 1.0),
            SurveyPoint(1.0, 1.0, 2.0),
            SurveyPoint(2.0, 2.0, 3.0),
            SurveyPoint(3.0, 3.0, 4.0)
        ))
        assertFalse(result.isUsable)
    }

    @Test fun fewerThanThreePointsReturnsClearMessage() {
        val result = TinTriangulator.triangulate(listOf(SurveyPoint(1.0, 2.0, 3.0)))
        assertFalse(result.isUsable)
        assertTrue(result.message!!.contains("three"))
    }
}
