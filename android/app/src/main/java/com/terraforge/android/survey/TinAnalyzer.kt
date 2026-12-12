package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.sqrt

data class TinMetrics(
    val validTriangleCount: Int,
    val planArea: Double,
    val surfaceArea3d: Double,
    val invalidTriangleCount: Int
)

/** Area metrics for an un-clipped TIN. These values describe the triangulated convex hull. */
object TinAnalyzer {
    fun analyze(points: List<SurveyPoint>, triangles: List<TinTriangle>): TinMetrics {
        var planArea = 0.0
        var surfaceArea = 0.0
        var valid = 0
        var invalid = 0

        triangles.forEach { triangle ->
            val indices = listOf(triangle.a, triangle.b, triangle.c)
            if (indices.any { it !in points.indices }) {
                invalid++
                return@forEach
            }
            val a = points[triangle.a]
            val b = points[triangle.b]
            val c = points[triangle.c]
            val abx = b.easting - a.easting
            val aby = b.northing - a.northing
            val abz = b.elevation - a.elevation
            val acx = c.easting - a.easting
            val acy = c.northing - a.northing
            val acz = c.elevation - a.elevation
            val crossX = aby * acz - abz * acy
            val crossY = abz * acx - abx * acz
            val crossZ = abx * acy - aby * acx
            val area3d = 0.5 * sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ)
            val area2d = 0.5 * abs(crossZ)
            if (!area2d.isFinite() || !area3d.isFinite() || area3d <= 0.0) {
                invalid++
            } else {
                planArea += area2d
                surfaceArea += area3d
                valid++
            }
        }
        return TinMetrics(valid, planArea, surfaceArea, invalid)
    }
}
