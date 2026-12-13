package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

class SurveyExportersTest {
    private val points = listOf(
        SurveyPoint(500.0, 1000.0, 12.5, "CL", 1),
        SurveyPoint(510.0, 1000.0, 13.5, "EDGE,LEFT", 2),
        SurveyPoint(500.0, 1010.0, 14.5, null, 3)
    )
    private val faces = listOf(TinTriangle(0, 1, 2))

    @Test
    fun csvPreservesCoordinatesAndEscapesCode() {
        val csv = SurveyExporters.csv(points)

        assertTrue(csv.startsWith("PointID,Easting,Northing,Elevation,Code,SourceLine"))
        assertTrue(csv.contains("${points.first().id},500,1000,12.5,CL,1"))
        assertTrue(csv.contains("${points[1].id},510,1000,13.5"))
        assertTrue(csv.contains("\"EDGE,LEFT\""))
    }

    @Test
    fun dxfContainsPointAndThreeDimensionalFaceEntities() {
        val dxf = SurveyExporters.dxf(points, faces)

        assertTrue(dxf.contains("\nPOINT\n"))
        assertTrue(dxf.contains("\n3DFACE\n"))
        assertTrue(dxf.contains("\nEOF\n"))
        assertTrue(dxf.contains("\n10\n500\n20\n1000\n30\n12.5\n"))
    }

    @Test
    fun landXmlIsWellFormedAndPreservesOneBasedFaceIndices() {
        val xml = SurveyExporters.landXml("Existing & Design", points, faces)
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        val document = factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

        assertEquals("LandXML", document.documentElement.tagName)
        assertEquals("Existing & Design", document.getElementsByTagName("Surface").item(0).attributes.getNamedItem("name").nodeValue)
        assertEquals("1000 500 12.5", document.getElementsByTagName("P").item(0).textContent.trim())
        assertEquals("1 2 3", document.getElementsByTagName("F").item(0).textContent.trim())
    }
    @Test
    fun landXmlConvertsProjectFeetToDeclaredMetricUnits() {
        val feetPoints = listOf(
            SurveyPoint(20.0, 10.0, 5.0, sourceLine = 1),
            SurveyPoint(30.0, 10.0, 6.0, sourceLine = 2),
            SurveyPoint(20.0, 20.0, 7.0, sourceLine = 3)
        )
        val xml = SurveyExporters.landXml(
            "Feet surface", feetPoints, faces,
            horizontalUnit = SurveyLinearUnit.INTERNATIONAL_FOOT,
            verticalUnit = SurveyLinearUnit.INTERNATIONAL_FOOT
        )
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        val firstPoint = document.getElementsByTagName("P").item(0).textContent.trim()
        assertEquals("3.048 6.096 1.524", firstPoint)
        assertTrue(xml.contains("linearUnit=\"meter\""))
    }

}
