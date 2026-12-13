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
        assertEquals(1, segments.size)
        assertEquals(5.0, segments.single().elevation, 0.0)
        assertTrue(listOf(
            segments.single().startEasting,
            segments.single().startNorthing,
            segments.single().endEasting,
            segments.single().endNorthing
        ).all(Double::isFinite))
    }

    @Test fun emitsContourCoincidentWithFlatTriangleEdge() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 5.0),
            SurveyPoint(10.0, 0.0, 5.0),
            SurveyPoint(0.0, 10.0, 10.0)
        )
        val segments = TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0)
        assertEquals(1, segments.size)
        assertEquals(0.0, segments.single().startNorthing, 0.0)
        assertEquals(0.0, segments.single().endNorthing, 0.0)
    }

    @Test fun contourPassingThroughVertexProducesOneSegment() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 5.0),
            SurveyPoint(10.0, 0.0, 0.0),
            SurveyPoint(0.0, 10.0, 10.0)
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
            SurveyPoint(0.0, 0.0, 0.0),
            SurveyPoint(10.0, 0.0, 5.0),
            SurveyPoint(0.0, 10.0, 5.0),
            SurveyPoint(10.0, 10.0, 10.0)
        )
        val triangles = listOf(TinTriangle(0, 1, 2), TinTriangle(1, 3, 2))
        val segments = TinContours.generate(points, triangles, 5.0)
        assertEquals(1, segments.size)
    }

    @Test fun completelyFlatFaceDoesNotInventContourPerimeter() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 5.0),
            SurveyPoint(10.0, 0.0, 5.0),
            SurveyPoint(0.0, 10.0, 5.0)
        )
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 5.0).isEmpty())
    }

    @Test fun rejectsInvalidIntervalAndBadTriangleIndices() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 0.0),
            SurveyPoint(1.0, 0.0, 1.0),
            SurveyPoint(0.0, 1.0, 2.0)
        )
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), 0.0).isEmpty())
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 9)), 1.0).isEmpty())
        assertTrue(TinContours.generate(points, listOf(TinTriangle(0, 1, 2)), Double.NaN).isEmpty())
    }
}
