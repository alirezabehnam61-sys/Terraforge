package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.max

/** A Delaunay triangle referencing original SurveyPoint list indices. */
data class TinTriangle(val a: Int, val b: Int, val c: Int)

data class TinTriangulationResult(
    val triangles: List<TinTriangle>,
    val duplicatePointIndices: List<Int>,
    val message: String? = null
) {
    val isUsable: Boolean get() = triangles.isNotEmpty()
}

/**
 * Deterministic Bowyer-Watson Delaunay triangulation.
 *
 * Coordinates are translated and scaled before predicates are evaluated so
 * large UTM northings/eastings do not dominate the floating-point arithmetic.
 * The engine never changes or reorders the source SurveyPoint collection.
 */
object TinTriangulator {
    private const val EPS = 1e-12

    private data class XY(val x: Double, val y: Double)
    private data class WorkTriangle(val a: Int, val b: Int, val c: Int)
    private data class Edge(val low: Int, val high: Int) {
        companion object {
            fun of(a: Int, b: Int) = if (a < b) Edge(a, b) else Edge(b, a)
        }
    }
    private data class Circumcircle(val x: Double, val y: Double, val radiusSquared: Double)

    fun triangulate(points: List<SurveyPoint>): TinTriangulationResult {
        if (points.size < 3) return TinTriangulationResult(emptyList(), emptyList(), "At least three points are required")
        if (points.any { !it.easting.isFinite() || !it.northing.isFinite() || !it.elevation.isFinite() }) {
            return TinTriangulationResult(emptyList(), emptyList(), "All E, N and Z coordinates must be finite before triangulation")
        }

        val uniqueIndices = ArrayList<Int>()
        val duplicateIndices = ArrayList<Int>()
        val seen = HashSet<Pair<Long, Long>>()
        points.forEachIndexed { index, point ->
            val key = (if (point.easting == 0.0) 0L else point.easting.toBits()) to
                (if (point.northing == 0.0) 0L else point.northing.toBits())
            if (seen.add(key)) uniqueIndices += index else duplicateIndices += index
        }
        if (uniqueIndices.size < 3) {
            return TinTriangulationResult(emptyList(), duplicateIndices, "Fewer than three unique XY positions")
        }

        val minX = uniqueIndices.minOf { points[it].easting }
        val maxX = uniqueIndices.maxOf { points[it].easting }
        val minY = uniqueIndices.minOf { points[it].northing }
        val maxY = uniqueIndices.maxOf { points[it].northing }
        val scale = max(maxX - minX, maxY - minY)
        if (!scale.isFinite() || scale <= 0.0) {
            return TinTriangulationResult(emptyList(), duplicateIndices, "Point extent is zero or invalid")
        }

        val normalized = uniqueIndices.map { index ->
            XY((points[index].easting - minX) / scale, (points[index].northing - minY) / scale)
        }
        val count = normalized.size
        val work = normalized.toMutableList()
        work += XY(-20.0, -10.0)
        work += XY(0.5, 30.0)
        work += XY(20.0, -10.0)
        val superA = count
        val superB = count + 1
        val superC = count + 2
        var triangles = mutableListOf(oriented(superA, superB, superC, work))

        for (pointIndex in 0 until count) {
            val bad = triangles.filter { triangle ->
                val circle = circumcircle(triangle, work)
                circle != null && squaredDistance(work[pointIndex], XY(circle.x, circle.y)) <= circle.radiusSquared + EPS
            }
            if (bad.isEmpty()) continue

            val edgeCounts = LinkedHashMap<Edge, Int>()
            bad.forEach { triangle ->
                listOf(
                    Edge.of(triangle.a, triangle.b),
                    Edge.of(triangle.b, triangle.c),
                    Edge.of(triangle.c, triangle.a)
                ).forEach { edge -> edgeCounts[edge] = (edgeCounts[edge] ?: 0) + 1 }
            }
            triangles.removeAll(bad.toSet())
            edgeCounts.filterValues { it == 1 }.keys.forEach { edge ->
                if (abs(cross(work[edge.low], work[edge.high], work[pointIndex])) > EPS) {
                    triangles += oriented(edge.low, edge.high, pointIndex, work)
                }
            }
        }

        val output = triangles
            .filter { it.a < count && it.b < count && it.c < count }
            .map { triangle ->
                TinTriangle(uniqueIndices[triangle.a], uniqueIndices[triangle.b], uniqueIndices[triangle.c])
            }
            .distinct()
        val message = when {
            output.isEmpty() -> "The XY points are collinear or could not form a stable TIN"
            duplicateIndices.isNotEmpty() -> "Duplicate XY positions were excluded from triangulation; source points were preserved"
            else -> null
        }
        return TinTriangulationResult(output, duplicateIndices, message)
    }

    private fun oriented(a: Int, b: Int, c: Int, points: List<XY>): WorkTriangle =
        if (cross(points[a], points[b], points[c]) >= 0.0) WorkTriangle(a, b, c)
        else WorkTriangle(b, a, c)

    private fun cross(a: XY, b: XY, c: XY): Double =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    private fun squaredDistance(a: XY, b: XY): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    private fun circumcircle(triangle: WorkTriangle, points: List<XY>): Circumcircle? {
        val a = points[triangle.a]
        val b = points[triangle.b]
        val c = points[triangle.c]
        val d = 2.0 * (a.x * (b.y - c.y) + b.x * (c.y - a.y) + c.x * (a.y - b.y))
        if (abs(d) <= EPS) return null
        val aa = a.x * a.x + a.y * a.y
        val bb = b.x * b.x + b.y * b.y
        val cc = c.x * c.x + c.y * c.y
        val ux = (aa * (b.y - c.y) + bb * (c.y - a.y) + cc * (a.y - b.y)) / d
        val uy = (aa * (c.x - b.x) + bb * (a.x - c.x) + cc * (b.x - a.x)) / d
        val radius = squaredDistance(a, XY(ux, uy))
        if (!ux.isFinite() || !uy.isFinite() || !radius.isFinite()) return null
        return Circumcircle(ux, uy, radius)
    }
}
