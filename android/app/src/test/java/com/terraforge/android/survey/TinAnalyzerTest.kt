package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinAnalyzerTest {
    private fun point(e: Double, n: Double, z: Double) = SurveyPoint(e, n, z, sourceLine = 1)

    @Test fun planarSquareAreasEqualPlanAndSurfaceAreas() {
        val points = listOf(point(0.0, 0.0, 5.0), point(10.0, 0.0, 5.0), point(10.0, 10.0, 5.0), point(0.0, 10.0, 5.0))
        val metrics = TinAnalyzer.analyze(points, listOf(TinTriangle(0, 1, 2), TinTriangle(0, 2, 3)))
        assertEquals(2, metrics.validTriangleCount)
        assertEquals(100.0, metrics.planArea, 1e-9)
        assertEquals(100.0, metrics.surfaceArea3d, 1e-9)
        assertEquals(0, metrics.invalidTriangleCount)
    }

    @Test fun slopedTriangleHasLargerThreeDimensionalArea() {
        val points = listOf(point(0.0, 0.0, 0.0), point(3.0, 0.0, 0.0), point(0.0, 4.0, 12.0))
        val metrics = TinAnalyzer.analyze(points, listOf(TinTriangle(0, 1, 2)))
        assertEquals(6.0, metrics.planArea, 1e-9)
        // The 3D cross-product magnitude is sqrt(36^2 + 12^2); triangle area is half of it.
        assertEquals(6.0 * kotlin.math.sqrt(10.0), metrics.surfaceArea3d, 1e-9)
        assertTrue(metrics.surfaceArea3d > metrics.planArea)
    }

    @Test fun invalidTriangleIndicesAreCountedAndIgnored() {
        val metrics = TinAnalyzer.analyze(listOf(point(0.0, 0.0, 0.0)), listOf(TinTriangle(0, 1, 2)))
        assertEquals(0, metrics.validTriangleCount)
        assertEquals(1, metrics.invalidTriangleCount)
        assertEquals(0.0, metrics.planArea, 0.0)
    }
}
