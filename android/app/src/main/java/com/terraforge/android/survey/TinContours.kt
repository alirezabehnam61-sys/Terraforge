package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

data class TinContourSegment(
    val elevation: Double,
    val startEasting: Double,
    val startNorthing: Double,
    val endEasting: Double,
    val endNorthing: Double
)

/**
 * Builds deterministic contour segments from a TIN's piecewise-planar faces.
 *
 * A contour coincident with a triangle edge is emitted once, even when that
 * edge is shared by two faces. A face that is completely flat at the contour
 * elevation does not emit an arbitrary perimeter.
 */
object TinContours {
    /**
     * Classifies every Nth contour interval as a major contour.
     * The level index is measured from baseElevation, so negative elevations
     * and non-zero project datums remain deterministic.
     */
    fun isMajor(
        elevation: Double,
        interval: Double,
        majorEvery: Int = 5,
        baseElevation: Double = 0.0
    ): Boolean {
        if (!elevation.isFinite() || !interval.isFinite() || interval <= 0.0 ||
            majorEvery <= 0 || !baseElevation.isFinite()
        ) return false
        val level = (elevation - baseElevation) / interval
        if (!level.isFinite()) return false
        val nearest = kotlin.math.round(level)
        if (kotlin.math.abs(level - nearest) > 1e-7) return false
        return nearest.toLong() % majorEvery.toLong() == 0L
    }

    private const val XY_KEY_SCALE = 10_000_000.0
    private const val MAX_LEVELS = 10_000L

    private data class XY(val x: Double, val y: Double) {
        fun key(): Pair<Long, Long> =
            (x * XY_KEY_SCALE).roundToLong() to (y * XY_KEY_SCALE).roundToLong()
    }

    private data class SegmentKey(
        val first: Pair<Long, Long>,
        val second: Pair<Long, Long>
    ) {
        companion object {
            fun of(a: XY, b: XY): SegmentKey {
                val ka = a.key()
                val kb = b.key()
                val ordered = ka.first < kb.first || (ka.first == kb.first && ka.second <= kb.second)
                return if (ordered) SegmentKey(ka, kb) else SegmentKey(kb, ka)
            }
        }
    }

    fun generate(
        points: List<SurveyPoint>,
        triangles: List<TinTriangle>,
        interval: Double,
        baseElevation: Double = 0.0
    ): List<TinContourSegment> {
        if (!interval.isFinite() || interval <= 0.0 || !baseElevation.isFinite()) return emptyList()
        if (points.isEmpty() || triangles.isEmpty()) return emptyList()

        val validElevations = points.asSequence()
            .filter { it.easting.isFinite() && it.northing.isFinite() && it.elevation.isFinite() }
            .map { it.elevation }
            .toList()
        if (validElevations.isEmpty()) return emptyList()

        val minZ = validElevations.minOrNull() ?: return emptyList()
        val maxZ = validElevations.maxOrNull() ?: return emptyList()
        val firstValue = ceil((minZ - baseElevation) / interval)
        val lastValue = floor((maxZ - baseElevation) / interval)
        if (!firstValue.isFinite() || !lastValue.isFinite() ||
            firstValue < Long.MIN_VALUE.toDouble() || firstValue > Long.MAX_VALUE.toDouble() ||
            lastValue < Long.MIN_VALUE.toDouble() || lastValue > Long.MAX_VALUE.toDouble()
        ) return emptyList()

        val first = firstValue.toLong()
        val last = lastValue.toLong()
        if (last < first || lastValue - firstValue > MAX_LEVELS.toDouble()) return emptyList()

        val output = ArrayList<TinContourSegment>()
        var levelIndex = first
        while (true) {
            val level = baseElevation + levelIndex.toDouble() * interval
            if (!level.isFinite()) break
            val emitted = HashSet<SegmentKey>()

            triangles.forEach { triangle ->
                if (triangle.a !in points.indices || triangle.b !in points.indices ||
                    triangle.c !in points.indices
                ) return@forEach

                val vertices = listOf(points[triangle.a], points[triangle.b], points[triangle.c])
                if (vertices.any {
                        !it.easting.isFinite() || !it.northing.isFinite() || !it.elevation.isFinite()
                    }
                ) return@forEach

                val zTolerance = 1e-10 * maxOf(
                    1.0, abs(level),
                    abs(vertices[0].elevation), abs(vertices[1].elevation), abs(vertices[2].elevation)
                )
                val onLevel = vertices.map { abs(it.elevation - level) <= zTolerance }
                if (onLevel.all { it }) return@forEach // flat face: no unique contour trace

                val intersections = ArrayList<XY>(3)
                for (edge in 0..2) {
                    val a = vertices[edge]
                    val b = vertices[(edge + 1) % 3]
                    val aOn = onLevel[edge]
                    val bOn = onLevel[(edge + 1) % 3]

                    when {
                        aOn && bOn -> {
                            // Preserve a contour coincident with a TIN edge.
                            intersections += XY(a.easting, a.northing)
                            intersections += XY(b.easting, b.northing)
                        }
                        aOn -> intersections += XY(a.easting, a.northing)
                        bOn -> intersections += XY(b.easting, b.northing)
                        (a.elevation < level && b.elevation > level) ||
                            (a.elevation > level && b.elevation < level) -> {
                            val t = (level - a.elevation) / (b.elevation - a.elevation)
                            val x = a.easting + (b.easting - a.easting) * t
                            val y = a.northing + (b.northing - a.northing) * t
                            if (x.isFinite() && y.isFinite()) intersections += XY(x, y)
                        }
                    }
                }

                val unique = intersections.distinctBy { it.key() }
                if (unique.size != 2) return@forEach
                val start = unique[0]
                val end = unique[1]
                if (start.key() == end.key()) return@forEach
                val key = SegmentKey.of(start, end)
                if (emitted.add(key)) {
                    output += TinContourSegment(level, start.x, start.y, end.x, end.y)
                }
            }
            if (levelIndex == last) break
            levelIndex++
        }
        return output
    }
}
