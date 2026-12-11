package com.terraforge.android.data

import com.terraforge.android.survey.SurveyPoint
import com.terraforge.android.survey.TinTriangle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurfaceSnapshotCodecTest {
    @Test
    fun pointSnapshotRoundTripsCoordinatesCodeAndSourceLine() {
        val source = listOf(
            SurveyPoint(500123.456, 3210456.789, 123.45, "CL", 17),
            SurveyPoint(500124.0, 3210457.0, 124.0, null, 18)
        )

        val restored = SurfaceSnapshotCodec.decodePoints(SurfaceSnapshotCodec.encodePoints(source))

        assertEquals(source.size, restored.size)
        source.zip(restored).forEach { (expected, actual) ->
            assertEquals(expected.easting, actual.easting, 0.0)
            assertEquals(expected.northing, actual.northing, 0.0)
            assertEquals(expected.elevation, actual.elevation, 0.0)
            assertEquals(expected.code, actual.code)
            assertEquals(expected.sourceLine, actual.sourceLine)
        }
    }

    @Test
    fun triangleSnapshotRoundTripsOriginalPointIndices() {
        val source = listOf(TinTriangle(0, 4, 9), TinTriangle(9, 4, 12))

        val restored = SurfaceSnapshotCodec.decodeTriangles(SurfaceSnapshotCodec.encodeTriangles(source))

        assertEquals(source, restored)
    }

    @Test
    fun emptySnapshotsRemainEmpty() {
        assertEquals(emptyList<SurveyPoint>(), SurfaceSnapshotCodec.decodePoints(SurfaceSnapshotCodec.encodePoints(emptyList())))
        assertEquals(emptyList<TinTriangle>(), SurfaceSnapshotCodec.decodeTriangles(SurfaceSnapshotCodec.encodeTriangles(emptyList())))
    }
}
