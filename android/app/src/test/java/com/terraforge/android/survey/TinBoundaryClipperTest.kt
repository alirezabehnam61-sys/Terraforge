package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TinBoundaryClipperTest {
    private fun p(x: Double, y: Double) = SurveyPoint(x, y, x + y, sourceLine = 1)
    private val squarePoints = listOf(p(0.0, 0.0), p(10.0, 0.0), p(10.0, 10.0), p(0.0, 10.0))
    private val squareTin = listOf(TinTriangle(0, 1, 2), TinTriangle(0, 2, 3))

    @Test
    fun clipsToConvexBoundaryAndPreservesPlaneElevation() {
        val boundary = listOf(
            TinBoundaryVertex(2.0, 2.0), TinBoundaryVertex(8.0, 2.0),
            TinBoundaryVertex(8.0, 8.0), TinBoundaryVertex(2.0, 8.0)
        )

        val result = TinBoundaryClipper.clip(squarePoints, squareTin, boundary)

        assertTrue(result.error ?: "clip should succeed", result.isUsable)
        val metrics = TinAnalyzer.analyze(result.points, result.triangles)
        assertEquals(36.0, metrics.planArea, 1e-8)
        result.points.forEach { assertEquals(it.easting + it.northing, it.elevation, 1e-8) }
    }

    @Test
    fun clipsToConcaveLShapedBoundaryWithoutFillingNotch() {
        val boundary = listOf(
            TinBoundaryVertex(1.0, 1.0), TinBoundaryVertex(8.0, 1.0),
            TinBoundaryVertex(8.0, 3.0), TinBoundaryVertex(3.0, 3.0),
            TinBoundaryVertex(3.0, 8.0), TinBoundaryVertex(1.0, 8.0)
        )

        val result = TinBoundaryClipper.clip(squarePoints, squareTin, boundary)

        assertTrue(result.error ?: "clip should succeed", result.isUsable)
        val metrics = TinAnalyzer.analyze(result.points, result.triangles)
        assertEquals(24.0, metrics.planArea, 1e-8)
        assertTrue(metrics.validTriangleCount > 0)
    }

    @Test
    fun rejectsSelfIntersectingBoundary() {
        val boundary = listOf(
            TinBoundaryVertex(1.0, 1.0), TinBoundaryVertex(8.0, 8.0),
            TinBoundaryVertex(1.0, 8.0), TinBoundaryVertex(8.0, 1.0)
        )

        val result = TinBoundaryClipper.clip(squarePoints, squareTin, boundary)

        assertFalse(result.isUsable)
        assertTrue(result.error.orEmpty().contains("self-intersects"))
    }

    @Test
    fun rejectsBoundaryOutsideTin() {
        val boundary = listOf(
            TinBoundaryVertex(20.0, 20.0), TinBoundaryVertex(25.0, 20.0),
            TinBoundaryVertex(25.0, 25.0), TinBoundaryVertex(20.0, 25.0)
        )

        val result = TinBoundaryClipper.clip(squarePoints, squareTin, boundary)

        assertFalse(result.isUsable)
        assertTrue(result.error.orEmpty().contains("does not overlap"))
    }
    @Test
    fun clipsCorrectlyAtLargeUtmCoordinateOffsets() {
        val east = 512_345.678
        val north = 4_123_456.789
        val points = listOf(
            SurveyPoint(east, north, 10.0, sourceLine = 1),
            SurveyPoint(east + 10.0, north, 20.0, sourceLine = 2),
            SurveyPoint(east + 10.0, north + 10.0, 30.0, sourceLine = 3),
            SurveyPoint(east, north + 10.0, 20.0, sourceLine = 4)
        )
        val boundary = listOf(
            TinBoundaryVertex(east + 2.0, north + 2.0),
            TinBoundaryVertex(east + 8.0, north + 2.0),
            TinBoundaryVertex(east + 8.0, north + 8.0),
            TinBoundaryVertex(east + 2.0, north + 8.0)
        )

        val result = TinBoundaryClipper.clip(points, squareTin, boundary)

        assertTrue(result.error ?: "UTM-offset clipping should succeed", result.isUsable)
        assertEquals(36.0, TinAnalyzer.analyze(result.points, result.triangles).planArea, 1e-7)
    }

}
