package com.terraforge.android.survey

import org.junit.Assert.*
import org.junit.Test

class PointFileParserTest {
    @Test fun preservesEastNorthElevationOrder() {
        val p = PointFileParser.parse("542380.25,3278450.62,124.35", PointFormat.XYZ, PointDelimiter.COMMA).points.single()
        assertEquals(542380.25, p.easting, 0.000001)
        assertEquals(3278450.62, p.northing, 0.000001)
        assertEquals(124.35, p.elevation, 0.000001)
    }
    @Test fun parsesXyzdAndCode() {
        val p = PointFileParser.parse("100;200;12.5;BK", PointFormat.XYZD, PointDelimiter.SEMICOLON).points.single()
        assertEquals("BK", p.code)
    }
    @Test fun supportsWhitespaceAndTab() {
        assertEquals(1, PointFileParser.parse("1 2 3", PointFormat.XYZ, PointDelimiter.WHITESPACE).points.size)
        assertEquals(1, PointFileParser.parse("1\t2\t3", PointFormat.XYZ, PointDelimiter.TAB).points.size)
    }
    @Test fun skipsHeaderAndComments() {
        val r = PointFileParser.parse("E,N,Z\n# survey\n1,2,3", PointFormat.XYZ, PointDelimiter.COMMA)
        assertEquals(1, r.points.size); assertEquals(2, r.ignoredLines)
    }
    @Test fun rejectsMalformedAndNonFiniteRows() {
        val r = PointFileParser.parse("1,2,3\n4,5,NaN\n7,8", PointFormat.XYZ, PointDelimiter.COMMA)
        assertEquals(1, r.points.size); assertEquals(2, r.rejectedRows)
    }
    @Test fun warnsButRetainsDuplicateCoordinates() {
        val r = PointFileParser.parse("1,2,3\n1,2,3", PointFormat.XYZ, PointDelimiter.COMMA)
        assertEquals(2, r.points.size); assertEquals(1, r.warningCount)
    }
    @Test fun rejectsEmptyCode() {
        val r = PointFileParser.parse("1,2,3,", PointFormat.XYZD, PointDelimiter.COMMA)
        assertEquals(1, r.rejectedRows); assertTrue(r.points.isEmpty())
    }
    @Test fun importedPointsReceiveDistinctStableIdsIndependentOfListOrder() {
        val points = PointFileParser.parse(
            "10,20,3\n40,50,6",
            PointFormat.XYZ,
            PointDelimiter.COMMA
        ).points
        assertEquals(2, points.map { it.id }.distinct().size)
        val reordered = points.reversed()
        assertEquals(points.first().id, reordered.last().id)
        assertEquals(points.first().id, points.first().copy(easting = 11.0).id)
        assertNotEquals(points.first().id, points.last().id)
    }

    @Test fun supportsDecimalCommaWithSemicolonDelimiter() {
        val p = PointFileParser.parse("1,25;2,5;3,75;CP", PointFormat.XYZD, PointDelimiter.SEMICOLON).points.single()
        assertEquals(1.25, p.easting, 0.000001)
    }
}
