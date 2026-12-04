package com.terraforge.surveycore.importer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class XyzParserTest {
    @Test fun parsesWhitespaceXYZ() {
        val result = XyzParser.parse("100.0 200.0 12.5\n101 201 13")
        assertEquals(2, result.acceptedCount)
        assertEquals(0, result.rejectedCount)
        assertEquals(100.0, result.accepted[0].point.easting)
        assertEquals(200.0, result.accepted[0].point.northing)
    }

    @Test fun parsesHeaderAndCode() {
        val result = XyzParser.parse("E,N,Z,Code\n100,200,12.5,CL\n101,201,13,TOE", XyzImportOptions(layout = XyzLayout.XYZ_CODE))
        assertTrue(result.headerSkipped)
        assertEquals("CL", result.accepted[0].point.code)
        assertEquals(2, result.acceptedCount)
    }

    @Test fun rejectsMalformedRowsAndKeepsOriginalText() {
        val raw = "100,200,12\n101,not-a-number,13"
        val result = XyzParser.parse(raw, XyzImportOptions(delimiter = FieldDelimiter.COMMA, layout = XyzLayout.XYZ))
        assertEquals(1, result.acceptedCount)
        assertEquals(1, result.rejectedCount)
        assertEquals("101,not-a-number,13", result.rejected.single().rawLine)
    }

    @Test fun duplicateCoordinatesAreWarnedButNotDeleted() {
        val result = XyzParser.parse("1 2 3\n1 2 3")
        assertEquals(2, result.acceptedCount)
        assertEquals(1, result.warnings.size)
    }

    @Test fun rejectsNonFiniteNumbers() {
        val result = XyzParser.parse("NaN 2 3\n1 2 Infinity")
        assertEquals(0, result.acceptedCount)
        assertEquals(2, result.rejectedCount)
    }
}
