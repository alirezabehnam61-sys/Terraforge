package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurveyAssistantTest {
    @Test fun emptyProjectExplainsNextStep() {
        val result = SurveyAssistant.inspect(emptyList())
        assertEquals("NO_POINTS", result.single().code)
    }

    @Test fun duplicatePlanPositionsAreFlaggedWithoutChangingInput() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 1.0, sourceLine = 1),
            SurveyPoint(0.0, 0.0, 2.0, sourceLine = 2),
            SurveyPoint(10.0, 0.0, 3.0, sourceLine = 3)
        )
        val result = SurveyAssistant.inspect(points)
        assertTrue(result.any { it.code == "DUPLICATE_XY" })
        assertEquals(3, points.size)
    }

    @Test fun tooFewPointsAreFlagged() {
        val result = SurveyAssistant.inspect(listOf(SurveyPoint(1.0, 2.0, 3.0, sourceLine = 1)))
        assertTrue(result.any { it.code == "TOO_FEW_POINTS" })
    }

    @Test fun longEdgeDiagnosticIsReportedForSparseGeometry() {
        val points = listOf(
            SurveyPoint(0.0, 0.0, 0.0, sourceLine = 1),
            SurveyPoint(1.0, 0.0, 0.0, sourceLine = 2),
            SurveyPoint(0.0, 1.0, 0.0, sourceLine = 3),
            SurveyPoint(100.0, 0.0, 0.0, sourceLine = 4),
            SurveyPoint(100.0, 1.0, 0.0, sourceLine = 5)
        )
        val triangles = listOf(TinTriangle(0, 1, 2), TinTriangle(1, 3, 4))
        val result = SurveyAssistant.inspect(points, triangles)
        assertTrue(result.any { it.code == "LONG_TIN_EDGE" })
    }
}
