package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TinVolumeCalculatorTest {
    private val faces = listOf(TinTriangle(0, 1, 2), TinTriangle(0, 2, 3))

    private fun square(z: (Double, Double) -> Double) = listOf(
        SurveyPoint(0.0, 0.0, z(0.0, 0.0), sourceLine = 1),
        SurveyPoint(10.0, 0.0, z(10.0, 0.0), sourceLine = 2),
        SurveyPoint(10.0, 10.0, z(10.0, 10.0), sourceLine = 3),
        SurveyPoint(0.0, 10.0, z(0.0, 10.0), sourceLine = 4)
    )

    @Test
    fun constantHeightDifferenceProducesExactCutVolume() {
        val reference = square { _, _ -> 10.0 }
        val comparison = square { _, _ -> 8.0 }

        val result = TinVolumeCalculator.compare(reference, faces, comparison, faces)

        assertTrue(result.error ?: "comparison should succeed", result.isValid)
        assertEquals(100.0, result.overlapArea, 1e-8)
        assertEquals(200.0, result.cutVolume, 1e-8)
        assertEquals(0.0, result.fillVolume, 1e-8)
        assertEquals(200.0, result.netVolume, 1e-8)
    }

    @Test
    fun reversedHeightDifferenceProducesExactFillVolume() {
        val reference = square { _, _ -> 8.0 }
        val comparison = square { _, _ -> 10.0 }

        val result = TinVolumeCalculator.compare(reference, faces, comparison, faces)

        assertTrue(result.isValid)
        assertEquals(0.0, result.cutVolume, 1e-8)
        assertEquals(200.0, result.fillVolume, 1e-8)
        assertEquals(-200.0, result.netVolume, 1e-8)
    }

    @Test
    fun splitsCutAndFillWhereLinearSurfacesCross() {
        val reference = square { x, _ -> x }
        val comparison = square { x, _ -> 5.0 - x }

        val result = TinVolumeCalculator.compare(reference, faces, comparison, faces)

        assertTrue(result.error ?: "comparison should succeed", result.isValid)
        assertEquals(562.5, result.cutVolume, 1e-7)
        assertEquals(62.5, result.fillVolume, 1e-7)
        assertEquals(500.0, result.netVolume, 1e-7)
    }

    @Test
    fun reportsNoOverlapInsteadOfInventingVolume() {
        val reference = square { _, _ -> 1.0 }
        val distant = listOf(
            SurveyPoint(20.0, 20.0, 1.0, sourceLine = 1),
            SurveyPoint(30.0, 20.0, 1.0, sourceLine = 2),
            SurveyPoint(30.0, 30.0, 1.0, sourceLine = 3),
            SurveyPoint(20.0, 30.0, 1.0, sourceLine = 4)
        )

        val result = TinVolumeCalculator.compare(reference, faces, distant, faces)

        assertFalse(result.isValid)
        assertTrue(result.error.orEmpty().contains("no overlapping"))
    }
    @Test
    fun convertsInternationalFeetToSquareAndCubicMetres() {
        val reference = square { _, _ -> 2.0 }
        val comparison = square { _, _ -> 0.0 }
        val result = TinVolumeCalculator.compare(
            reference, faces, comparison, faces,
            horizontalUnit = SurveyLinearUnit.INTERNATIONAL_FOOT,
            verticalUnit = SurveyLinearUnit.INTERNATIONAL_FOOT
        )
        assertTrue(result.isValid)
        assertEquals(100.0 * 0.3048 * 0.3048, result.overlapArea, 1e-9)
        assertEquals(200.0 * 0.3048 * 0.3048 * 0.3048, result.cutVolume, 1e-9)
    }

    @Test
    fun supportsDifferentHorizontalAndVerticalUnits() {
        val reference = square { _, _ -> 2.0 }
        val comparison = square { _, _ -> 0.0 }
        val result = TinVolumeCalculator.compare(
            reference, faces, comparison, faces,
            horizontalUnit = SurveyLinearUnit.INTERNATIONAL_FOOT,
            verticalUnit = SurveyLinearUnit.METRE
        )
        assertTrue(result.isValid)
        assertEquals(100.0 * 0.3048 * 0.3048, result.overlapArea, 1e-9)
        assertEquals(200.0 * 0.3048 * 0.3048, result.cutVolume, 1e-9)
    }

    @Test
    fun convertsUsSurveyFeetUsingExactDefinition() {
        val reference = square { _, _ -> 2.0 }
        val comparison = square { _, _ -> 0.0 }
        val factor = 1200.0 / 3937.0
        val result = TinVolumeCalculator.compare(
            reference, faces, comparison, faces,
            horizontalUnit = SurveyLinearUnit.US_SURVEY_FOOT,
            verticalUnit = SurveyLinearUnit.US_SURVEY_FOOT
        )
        assertTrue(result.isValid)
        assertEquals(100.0 * factor * factor, result.overlapArea, 1e-9)
        assertEquals(200.0 * factor * factor * factor, result.cutVolume, 1e-9)
    }

    @Test
    fun preservesAreaAndVolumeAtLargeUtmCoordinateOffsets() {
        val east = 512_345.678
        val north = 4_123_456.789
        fun shifted(z: Double) = listOf(
            SurveyPoint(east, north, z, sourceLine = 1),
            SurveyPoint(east + 10.0, north, z, sourceLine = 2),
            SurveyPoint(east + 10.0, north + 10.0, z, sourceLine = 3),
            SurveyPoint(east, north + 10.0, z, sourceLine = 4)
        )
        val reference = shifted(10.0)
        val comparison = shifted(8.0)

        val result = TinVolumeCalculator.compare(reference, faces, comparison, faces)

        assertTrue(result.error ?: "UTM-offset comparison should succeed", result.isValid)
        assertEquals(100.0, result.overlapArea, 1e-7)
        assertEquals(200.0, result.cutVolume, 1e-7)
        assertEquals(0.0, result.fillVolume, 1e-7)
    }

    @Test
    fun partialFootprintOverlapUsesOnlyCommonArea() {
        val reference = square { _, _ -> 10.0 }
        val comparison = listOf(
            SurveyPoint(5.0, 0.0, 8.0, sourceLine = 1),
            SurveyPoint(15.0, 0.0, 8.0, sourceLine = 2),
            SurveyPoint(15.0, 10.0, 8.0, sourceLine = 3),
            SurveyPoint(5.0, 10.0, 8.0, sourceLine = 4)
        )
        val result = TinVolumeCalculator.compare(reference, faces, comparison, faces)
        assertTrue(result.error ?: "partial overlap should succeed", result.isValid)
        assertEquals(50.0, result.overlapArea, 1e-8)
        assertEquals(100.0, result.cutVolume, 1e-8)
        assertEquals(0.0, result.fillVolume, 1e-8)
    }

    @Test
    fun acceptsOppositeTriangleWinding() {
        val reference = square { _, _ -> 10.0 }
        val comparison = square { _, _ -> 8.0 }
        val reversedFaces = listOf(TinTriangle(2, 1, 0), TinTriangle(3, 2, 0))
        val result = TinVolumeCalculator.compare(reference, reversedFaces, comparison, faces)
        assertTrue(result.error ?: "opposite winding should succeed", result.isValid)
        assertEquals(100.0, result.overlapArea, 1e-8)
        assertEquals(200.0, result.cutVolume, 1e-8)
    }

    @Test
    fun rejectsInvalidTriangleIndicesWithoutThrowing() {
        val points = square { _, _ -> 1.0 }
        val result = TinVolumeCalculator.compare(
            points, listOf(TinTriangle(0, 1, 99)), points, faces
        )
        assertFalse(result.isValid)
        assertTrue(result.error.orEmpty().contains("invalid point index"))
    }

    @Test
    fun equalSurfacesProduceZeroCutAndFill() {
        val points = square { x, y -> x * 0.25 + y * 0.5 }
        val result = TinVolumeCalculator.compare(points, faces, points, faces)
        assertTrue(result.error ?: "equal surfaces should succeed", result.isValid)
        assertEquals(100.0, result.overlapArea, 1e-8)
        assertEquals(0.0, result.cutVolume, 1e-8)
        assertEquals(0.0, result.fillVolume, 1e-8)
        assertEquals(0.0, result.netVolume, 1e-8)
    }

}
