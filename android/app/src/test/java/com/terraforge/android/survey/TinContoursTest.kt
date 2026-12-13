package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TinContoursTest {
    private fun point(e: Double, n: Double, z: Double) = SurveyPoint(e, n, z, sourceLine = 0)

    @Test fun classifiesMajorContoursEveryFiveIntervalsAcrossZeroDatum() {
        assertTrue(TinContours.isMajor(-10.0, 1.0))
        assertTrue(TinContours.isMajor(-5.0, 1.0))
        assertTrue(TinContours.isMajor(0.0, 1.0))
        assertTrue(TinContours.isMajor(5.0, 1.0))
        assertTrue(!TinContours.isMajor(4.0, 1.0))
        assertTrue(TinContours.isMajor(102.5, 0.5, baseElevation = 100.0))
        assertTrue(!TinContours.isMajor(101.5, 0.5, majorEvery = 0))
        assertTrue(!TinContours.isMajor(Double.NaN, 1.0))
    }

    @Test fun interpolatesContourAcrossTriangle() {
        val points = listOf(
            point(0.0, 0.0, 0.0),
            point(10.0, 0.0, 10.0),
            point(0.0, 10.0, 10.0)
        )
        val segments = TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0)
        // The z=5 contour crosses the triangle interior. The z=10 contour
        // is also valid: it coincides with the edge joining the two 10 m vertices.
        assertEquals(2, segments.size)
        val middleContour = segments.single { it.elevation == 5.0 }
        val upperEdgeContour = segments.single { it.elevation == 10.0 }
        assertEquals(
            setOf(5.0 to 0.0, 0.0 to 5.0),
            setOf(
                middleContour.startEasting to middleContour.startNorthing,
                middleContour.endEasting to middleContour.endNorthing
            )
        )
        assertEquals(
            setOf(10.0 to 0.0, 0.0 to 10.0),
            setOf(
                upperEdgeContour.startEasting to upperEdgeContour.startNorthing,
                upperEdgeContour.endEasting to upperEdgeContour.endNorthing
            )
        )
        assertTrue(segments.flatMap { listOf(
            it.startEasting, it.startNorthing, it.endEasting, it.endNorthing
        ) }.all(Double::isFinite))
    }

    @Test fun emitsContourCoincidentWithFlatTriangleEdge() {
        val points = listOf(
            point(0.0, 0.0, 5.0),
            point(10.0, 0.0, 5.0),
            point(0.0, 10.0, 10.0)
        )
        val segments = TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0)
        assertEquals(1, segments.size)
        assertEquals(0.0, segments.single().startNorthing, 0.0)
        assertEquals(0.0, segments.single().endNorthing, 0.0)
    }

    @Test fun contourPassingThroughVertexProducesOneSegment() {
        val points = listOf(
            point(0.0, 0.0, 5.0),
            point(10.0, 0.0, 0.0),
            point(0.0, 10.0, 10.0)
        )
        val segments = TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0)
        assertEquals(1, segments.size)
        assertTrue(
            listOf(
                segments.single().startEasting to segments.single().startNorthing,
                segments.single().endEasting to segments.single().endNorthing
            ).any { it.first == 0.0 && it.second == 0.0 }
        )
    }

    @Test fun sharedFlatEdgeIsNotDuplicatedAcrossAdjacentFaces() {
        val points = listOf(
            point(0.0, 0.0, 0.0),
            point(10.0, 0.0, 5.0),
            point(0.0, 10.0, 5.0),
            point(10.0, 10.0, 10.0)
        )
        val triangles = listOf(TinTriangle(0, 1, 2), TinTriangle(1, 3, 2))
        val segments = TinContours.generate(points, triangles, 5.0)
        assertEquals(1, segments.size)
    }

    @Test fun completelyFlatFaceDoesNotInventContourPerimeter() {
        val points = listOf(
            point(0.0, 0.0, 5.0),
            point(10.0, 0.0, 5.0),
            point(0.0, 10.0, 5.0)
        )
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0).isEmpty())
    }

    @Test fun rejectsInvalidIntervalAndBadTriangleIndices() {
        val points = listOf(
            point(0.0, 0.0, 0.0),
            point(1.0, 0.0, 1.0),
            point(0.0, 1.0, 2.0)
        )
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 0.0).isEmpty())
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 9)), 1.0).isEmpty())
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), Double.NaN).isEmpty())
    }
}
