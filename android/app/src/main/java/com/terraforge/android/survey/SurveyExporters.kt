package com.terraforge.android.survey

import java.util.Locale

/** Deterministic text exporters. Coordinates are written without rounding. */
object SurveyExporters {
    fun csv(points: List<SurveyPoint>): String = buildString {
        appendLine("Point,Easting,Northing,Elevation,Code,SourceLine")
        points.forEachIndexed { index, p ->
            requireFinite(p)
            append(index + 1).append(',')
                .append(number(p.easting)).append(',')
                .append(number(p.northing)).append(',')
                .append(number(p.elevation)).append(',')
                .append(csvField(p.code.orEmpty())).append(',')
                .append(p.sourceLine).appendLine()
        }
    }

    /** ASCII DXF R12 entities: POINTs and 3DFACEs, readable by AutoCAD/Civil 3D. */
    fun dxf(points: List<SurveyPoint>, triangles: List<TinTriangle>): String {
        validate(points, triangles, requireTriangles = false)
        return buildString {
            appendLine("0"); appendLine("SECTION")
            appendLine("2"); appendLine("ENTITIES")
            points.forEach { p ->
                appendLine("0"); appendLine("POINT")
                appendLine("8"); appendLine("POINTS")
                appendLine("10"); appendLine(number(p.easting))
                appendLine("20"); appendLine(number(p.northing))
                appendLine("30"); appendLine(number(p.elevation))
            }
            triangles.forEach { face ->
                val vertices = listOf(points[face.a], points[face.b], points[face.c], points[face.c])
                appendLine("0"); appendLine("3DFACE")
                appendLine("8"); appendLine("TIN")
                vertices.forEachIndexed { i, p ->
                    val group = 10 + i
                    appendLine(group.toString()); appendLine(number(p.easting))
                    appendLine((group + 10).toString()); appendLine(number(p.northing))
                    appendLine((group + 20).toString()); appendLine(number(p.elevation))
                }
            }
            appendLine("0"); appendLine("ENDSEC")
            appendLine("0"); appendLine("EOF")
        }
    }

    /** LandXML 1.2 TIN export. Point tuples are Northing, Easting, Elevation. */
    fun landXml(
        surfaceName: String,
        points: List<SurveyPoint>,
        triangles: List<TinTriangle>,
        date: String = "2026-12-12",
        time: String = "00:00:00",
        horizontalUnit: SurveyLinearUnit = SurveyLinearUnit.METRE,
        verticalUnit: SurveyLinearUnit = SurveyLinearUnit.METRE
    ): String {
        validate(points, triangles, requireTriangles = true)
        val name = xmlEscape(surfaceName.ifBlank { "TerraForge Surface" })
        // LandXML declares metric units below, so convert raw project values to metres.
        val zMin = points.minOf { it.elevation } * verticalUnit.metresPerUnit
        val zMax = points.maxOf { it.elevation } * verticalUnit.metresPerUnit
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<LandXML xmlns="http://www.landxml.org/schema/LandXML-1.2" version="1.2" date="$date" time="$time" language="English">""")
            appendLine("""  <Units><Metric linearUnit="meter" areaUnit="squareMeter" volumeUnit="cubicMeter" temperatureUnit="celsius" pressureUnit="milliBars" angularUnit="decimal degrees" directionUnit="decimal degrees"/></Units>""")
            appendLine("  <Surfaces>")
            appendLine("""    <Surface name="$name">""")
            appendLine("""      <Definition surfType="TIN" elevMin="${number(zMin)}" elevMax="${number(zMax)}">""")
            appendLine("        <Pnts>")
            points.forEachIndexed { index, p ->
                appendLine("""          <P id="${index + 1}">${number(p.northing * horizontalUnit.metresPerUnit)} ${number(p.easting * horizontalUnit.metresPerUnit)} ${number(p.elevation * verticalUnit.metresPerUnit)}</P>""")
            }
            appendLine("        </Pnts>")
            appendLine("        <Faces>")
            triangles.forEach { face ->
                appendLine("          <F>${face.a + 1} ${face.b + 1} ${face.c + 1}</F>")
            }
            appendLine("        </Faces>")
            appendLine("      </Definition>")
            appendLine("    </Surface>")
            appendLine("  </Surfaces>")
            appendLine("</LandXML>")
        }
    }

    private fun validate(points: List<SurveyPoint>, triangles: List<TinTriangle>, requireTriangles: Boolean) {
        require(points.isNotEmpty()) { "No survey points to export" }
        require(!requireTriangles || triangles.isNotEmpty()) { "A TIN is required for this export" }
        points.forEach(::requireFinite)
        triangles.forEach { face ->
            require(face.a in points.indices && face.b in points.indices && face.c in points.indices) {
                "TIN contains an invalid point index"
            }
        }
    }

    private fun requireFinite(point: SurveyPoint) {
        require(point.easting.isFinite() && point.northing.isFinite() && point.elevation.isFinite()) {
            "Survey point contains a non-finite coordinate"
        }
    }

    private fun number(value: Double): String =
        String.format(Locale.US, "%.12f", value).trimEnd('0').trimEnd('.').ifEmpty { "0" }

    private fun csvField(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\n' || it == '\r' }) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun xmlEscape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
