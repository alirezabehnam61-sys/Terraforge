package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.max

data class TinBoundaryVertex(val easting: Double, val northing: Double)

data class TinClipResult(
    val points: List<SurveyPoint>,
    val triangles: List<TinTriangle>,
    val error: String? = null
) {
    val isUsable: Boolean get() = triangles.isNotEmpty() && error == null
}

/**
 * Clips a TIN to one simple polygon ring (convex or concave).
 *
 * The boundary is ear-clipped into non-overlapping triangles. Each source TIN
 * face is intersected with those convex pieces; new Z values are interpolated
 * on the source face plane. Source points are never modified.
 *
 * Holes and self-touching/multi-ring boundaries are deliberately rejected.
 */
object TinBoundaryClipper {
    private data class XY(val x: Double, val y: Double)

    fun clip(
        points: List<SurveyPoint>,
        triangles: List<TinTriangle>,
        boundary: List<TinBoundaryVertex>
    ): TinClipResult {
        if (boundary.size < 3) return failure("Boundary requires at least three vertices")
        if (boundary.any { !it.easting.isFinite() || !it.northing.isFinite() }) {
            return failure("Boundary contains non-finite coordinates")
        }
        if (triangles.isEmpty()) return failure("TIN contains no triangles")
        if (triangles.any { t -> listOf(t.a, t.b, t.c).any { it !in points.indices } }) {
            return failure("TIN contains an invalid point index")
        }
        if (points.any { !it.easting.isFinite() || !it.northing.isFinite() || !it.elevation.isFinite() }) {
            return failure("TIN contains non-finite point coordinates")
        }

        val extent = max(
            boundary.maxOf { it.easting } - boundary.minOf { it.easting },
            boundary.maxOf { it.northing } - boundary.minOf { it.northing }
        )
        if (!extent.isFinite() || extent <= 0.0) return failure("Boundary extent is zero or invalid")
        val linearEps = max(1e-10, extent * 1e-10)
        val areaEps = max(1e-18, extent * extent * 1e-12)
        val ring = boundary.map { XY(it.easting, it.northing) }.toMutableList()

        if (ring.indices.any { i -> distanceSquared(ring[i], ring[(i + 1) % ring.size]) <= linearEps * linearEps }) {
            return failure("Boundary contains duplicate consecutive vertices")
        }
        if (selfIntersects(ring, areaEps, linearEps)) return failure("Boundary self-intersects or touches itself")
        val signedArea = signedArea(ring)
        if (abs(signedArea) <= areaEps) return failure("Boundary area is zero or numerically unstable")
        if (signedArea < 0.0) ring.reverse()

        val boundaryTriangles = earClip(ring, areaEps)
            ?: return failure("Boundary could not be triangulated; check vertex order and geometry")

        val outputPoints = mutableListOf<SurveyPoint>()
        val outputTriangles = mutableListOf<TinTriangle>()

        triangles.forEach faceLoop@ { face ->
            val a = points[face.a]
            val b = points[face.b]
            val c = points[face.c]
            val source = listOf(XY(a.easting, a.northing), XY(b.easting, b.northing), XY(c.easting, c.northing))
            val sourceArea2 = cross(source[0], source[1], source[2])
            if (abs(sourceArea2) <= areaEps) return@faceLoop

            boundaryTriangles.forEach boundaryLoop@ { clipTriangle ->
                var polygon = source
                for (edge in clipTriangle.indices) {
                    polygon = clipAgainstEdge(
                        polygon,
                        clipTriangle[edge],
                        clipTriangle[(edge + 1) % 3],
                        areaEps
                    )
                    if (polygon.size < 3) break
                }
                polygon = removeConsecutiveDuplicates(polygon, linearEps)
                if (polygon.size < 3 || abs(signedArea(polygon)) <= areaEps) return@boundaryLoop

                val base = outputPoints.size
                polygon.forEach { xy ->
                    outputPoints += SurveyPoint(
                        easting = xy.x,
                        northing = xy.y,
                        elevation = interpolateZ(xy, source[0], source[1], source[2], a.elevation, b.elevation, c.elevation, sourceArea2),
                        code = null,
                        sourceLine = 0
                    )
                }
                for (i in 1 until polygon.lastIndex) {
                    val candidate = TinTriangle(base, base + i, base + i + 1)
                    val p0 = outputPoints[candidate.a]
                    val p1 = outputPoints[candidate.b]
                    val p2 = outputPoints[candidate.c]
                    val area = abs(cross(XY(p0.easting, p0.northing), XY(p1.easting, p1.northing), XY(p2.easting, p2.northing))) * 0.5
                    if (area > areaEps) outputTriangles += candidate
                }
            }
        }

        if (outputTriangles.isEmpty()) return failure("Boundary does not overlap the TIN")
        return TinClipResult(outputPoints, outputTriangles)
    }

    private fun failure(message: String) = TinClipResult(emptyList(), emptyList(), message)

    private fun cross(a: XY, b: XY, c: XY): Double =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    /** Local-origin shoelace sum avoids cancellation for UTM-scale coordinates. */
    private fun signedArea(polygon: List<XY>): Double {
        if (polygon.size < 3) return 0.0
        val origin = polygon.first()
        var twiceArea = 0.0
        for (i in polygon.indices) {
            val p = polygon[i]
            val q = polygon[(i + 1) % polygon.size]
            val px = p.x - origin.x
            val py = p.y - origin.y
            val qx = q.x - origin.x
            val qy = q.y - origin.y
            twiceArea += px * qy - qx * py
        }
        return twiceArea * 0.5
    }

    private fun distanceSquared(a: XY, b: XY): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return dx * dx + dy * dy
    }

    private fun selfIntersects(ring: List<XY>, areaEps: Double, linearEps: Double): Boolean {
        for (i in ring.indices) {
            val a1 = ring[i]
            val a2 = ring[(i + 1) % ring.size]
            for (j in i + 1 until ring.size) {
                val adjacent = j == i || j == (i + 1) % ring.size || (j + 1) % ring.size == i
                if (adjacent) continue
                val b1 = ring[j]
                val b2 = ring[(j + 1) % ring.size]
                if (segmentsIntersect(a1, a2, b1, b2, areaEps, linearEps)) return true
            }
        }
        return false
    }

    private fun segmentsIntersect(a: XY, b: XY, c: XY, d: XY, areaEps: Double, linearEps: Double): Boolean {
        val o1 = cross(a, b, c)
        val o2 = cross(a, b, d)
        val o3 = cross(c, d, a)
        val o4 = cross(c, d, b)
        if (((o1 > areaEps && o2 < -areaEps) || (o1 < -areaEps && o2 > areaEps)) &&
            ((o3 > areaEps && o4 < -areaEps) || (o3 < -areaEps && o4 > areaEps))) return true
        return (abs(o1) <= areaEps && onSegment(a, b, c, linearEps)) ||
            (abs(o2) <= areaEps && onSegment(a, b, d, linearEps)) ||
            (abs(o3) <= areaEps && onSegment(c, d, a, linearEps)) ||
            (abs(o4) <= areaEps && onSegment(c, d, b, linearEps))
    }

    private fun onSegment(a: XY, b: XY, p: XY, eps: Double): Boolean =
        p.x >= minOf(a.x, b.x) - eps && p.x <= maxOf(a.x, b.x) + eps &&
            p.y >= minOf(a.y, b.y) - eps && p.y <= maxOf(a.y, b.y) + eps

    private fun earClip(polygon: List<XY>, eps: Double): List<List<XY>>? {
        val remaining = polygon.indices.toMutableList()
        val result = mutableListOf<List<XY>>()
        var guard = 0
        while (remaining.size > 3 && guard++ < polygon.size * polygon.size) {
            var earFound = false
            for (position in remaining.indices) {
                val previous = remaining[(position - 1 + remaining.size) % remaining.size]
                val current = remaining[position]
                val next = remaining[(position + 1) % remaining.size]
                val a = polygon[previous]
                val b = polygon[current]
                val c = polygon[next]
                if (cross(a, b, c) <= eps) continue
                val containsOther = remaining.any { index ->
                    index != previous && index != current && index != next &&
                        pointInTriangle(polygon[index], a, b, c, eps)
                }
                if (!containsOther) {
                    result += listOf(a, b, c)
                    remaining.removeAt(position)
                    earFound = true
                    break
                }
            }
            if (!earFound) return null
        }
        if (remaining.size != 3) return null
        result += remaining.map { polygon[it] }
        return result
    }

    private fun pointInTriangle(p: XY, a: XY, b: XY, c: XY, eps: Double): Boolean =
        cross(a, b, p) >= -eps && cross(b, c, p) >= -eps && cross(c, a, p) >= -eps

    private fun clipAgainstEdge(subject: List<XY>, a: XY, b: XY, eps: Double): List<XY> {
        if (subject.isEmpty()) return emptyList()
        val output = mutableListOf<XY>()
        var previous = subject.last()
        var previousDistance = cross(a, b, previous)
        subject.forEach { current ->
            val currentDistance = cross(a, b, current)
            val previousInside = previousDistance >= -eps
            val currentInside = currentDistance >= -eps
            when {
                previousInside && currentInside -> output += current
                previousInside && !currentInside -> output += intersection(previous, current, previousDistance, currentDistance)
                !previousInside && currentInside -> {
                    output += intersection(previous, current, previousDistance, currentDistance)
                    output += current
                }
            }
            previous = current
            previousDistance = currentDistance
        }
        return output
    }

    private fun intersection(p: XY, q: XY, dp: Double, dq: Double): XY {
        val denominator = dp - dq
        if (abs(denominator) < 1e-30) return p
        val t = (dp / denominator).coerceIn(0.0, 1.0)
        return XY(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t)
    }

    private fun removeConsecutiveDuplicates(points: List<XY>, eps: Double): List<XY> {
        val result = mutableListOf<XY>()
        points.forEach { p ->
            if (result.isEmpty() || distanceSquared(result.last(), p) > eps * eps) result += p
        }
        if (result.size > 1 && distanceSquared(result.first(), result.last()) <= eps * eps) result.removeAt(result.lastIndex)
        return result
    }

    private fun interpolateZ(
        p: XY, a: XY, b: XY, c: XY,
        za: Double, zb: Double, zc: Double,
        denominator: Double
    ): Double {
        val wa = cross(b, c, p) / denominator
        val wb = cross(c, a, p) / denominator
        val wc = cross(a, b, p) / denominator
        return wa * za + wb * zb + wc * zc
    }
}
