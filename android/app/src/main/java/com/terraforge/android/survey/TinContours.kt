package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

data class TinContourSegment(
    val elevation: Double,
    val startEasting: Double,
    val startNorthing: Double,
    val endEasting: Double,
    val endNorthing: Double
)

/**
 * Computes contour segments by linearly interpolating each TIN triangle.
 * Segments are intentionally returned per face; renderers may stitch adjacent
 * segments for smoother labels, while the geometry remains deterministic.
 */
object TinContours {
    fun generate(
        points: List<SurveyPoint>,
        triangles: List<TinTriangle>,
        interval: Double,
        baseElevation: Double = 0.0
    ): List<TinContourSegment> {
        if (!interval.isFinite() || interval <= 0.0 || !baseElevation.isFinite()) return emptyList()
        if (points.isEmpty() || triangles.isEmpty()) return emptyList()
        val finite = points.filter { it.easting.isFinite() && it.northing.isFinite() && it.elevation.isFinite() }
        if (finite.isEmpty()) return emptyList()
        val minZ = finite.minOf { it.elevation }
        val maxZ = finite.maxOf { it.elevation }
        val first = ceil((minZ - baseElevation) / interval).toLong()
        val last = floor((maxZ - baseElevation) / interval).toLong()
        if (last < first || last - first > 10000L) return emptyList()
        val output = ArrayList<TinContourSegment>()
        for (levelIndex in first..last) {
            val level = baseElevation + levelIndex * interval
            triangles.forEach { triangle ->
                if (triangle.a !in points.indices || triangle.b !in points.indices || triangle.c !in points.indices) return@forEach
                val vertices = listOf(points[triangle.a], points[triangle.b], points[triangle.c])
                if (vertices.any { !it.easting.isFinite() || !it.northing.isFinite() || !it.elevation.isFinite() }) return@forEach
                val intersections = ArrayList<Pair<Double, Double>>(3)
                for (edge in 0..2) {
                    val a = vertices[edge]
                    val b = vertices[(edge + 1) % 3]
                    val da = a.elevation - level
                    val db = b.elevation - level
                    if ((da < 0.0 && db > 0.0) || (da > 0.0 && db < 0.0)) {
                        val t = (level - a.elevation) / (b.elevation - a.elevation)
                        intersections += (a.easting + (b.easting - a.easting) * t) to
                            (a.northing + (b.northing - a.northing) * t)
                    } else if (abs(da) <= 1e-10 && abs(db) > 1e-10) {
                        intersections += a.easting to a.northing
                    }
                }
                val unique = intersections.distinctBy { (x, y) -> (x * 1e8).toLong() to (y * 1e8).toLong() }
                if (unique.size == 2) {
                    output += TinContourSegment(level, unique[0].first, unique[0].second, unique[1].first, unique[1].second)
                }
            }
        }
        return output
    }
}
