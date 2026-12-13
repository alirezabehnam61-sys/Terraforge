package com.terraforge.android.survey

import kotlin.math.abs
import kotlin.math.max

data class TinVolumeMetrics(
    val overlapArea: Double,
    val cutVolume: Double,
    val fillVolume: Double,
    val netVolume: Double,
    val intersectingFacePairs: Int,
    val error: String? = null
) {
    val isValid: Boolean get() = error == null && overlapArea > 0.0
}

object TinVolumeCalculator {
    private data class Vertex(val x: Double, val y: Double, val difference: Double)

    /**
     * Compares two piecewise-planar TINs over their common XY footprint.
     * Positive (reference - comparison) is cut; negative is fill.
     * Integrates the linear height difference exactly over each intersected
     * triangle pair, splitting along the zero-difference contour for cut/fill.
     */
    fun compare(
        referencePoints: List<SurveyPoint>,
        referenceTriangles: List<TinTriangle>,
        comparisonPoints: List<SurveyPoint>,
        comparisonTriangles: List<TinTriangle>,
        horizontalUnit: SurveyLinearUnit = SurveyLinearUnit.METRE,
        verticalUnit: SurveyLinearUnit = SurveyLinearUnit.METRE
    ): TinVolumeMetrics {
        if (referenceTriangles.isEmpty() || comparisonTriangles.isEmpty()) return invalid("Both TINs must contain triangles")
        if (referenceTriangles.any { t -> listOf(t.a, t.b, t.c).any { it !in referencePoints.indices } }) {
            return invalid("Reference TIN contains an invalid point index")
        }
        if (comparisonTriangles.any { t -> listOf(t.a, t.b, t.c).any { it !in comparisonPoints.indices } }) {
            return invalid("Comparison TIN contains an invalid point index")
        }
        if ((referencePoints + comparisonPoints).any {
                !it.easting.isFinite() || !it.northing.isFinite() || !it.elevation.isFinite()
            }) return invalid("TIN contains non-finite coordinates")

        val allX = (referencePoints + comparisonPoints).map { it.easting }
        val allY = (referencePoints + comparisonPoints).map { it.northing }
        val extent = max(allX.maxOrNull()!! - allX.minOrNull()!!, allY.maxOrNull()!! - allY.minOrNull()!!)
        if (!extent.isFinite() || extent <= 0.0) return invalid("TIN coordinate extent is zero or invalid")
        val eps = max(1e-18, extent * extent * 1e-12)

        var areaTotal = 0.0
        var cut = 0.0
        var fill = 0.0
        var pairs = 0

        referenceTriangles.forEach referenceLoop@ { referenceFace ->
            val ra = referencePoints[referenceFace.a]
            val rb = referencePoints[referenceFace.b]
            val rc = referencePoints[referenceFace.c]
            val referenceXY = listOf(Vertex(ra.easting, ra.northing, 0.0), Vertex(rb.easting, rb.northing, 0.0), Vertex(rc.easting, rc.northing, 0.0))
            val referenceDenominator = cross(referenceXY[0], referenceXY[1], referenceXY[2])
            if (abs(referenceDenominator) <= eps) return@referenceLoop

            comparisonTriangles.forEach comparisonLoop@ { comparisonFace ->
                val ca = comparisonPoints[comparisonFace.a]
                val cb = comparisonPoints[comparisonFace.b]
                val cc = comparisonPoints[comparisonFace.c]
                val comparisonXY = listOf(Vertex(ca.easting, ca.northing, 0.0), Vertex(cb.easting, cb.northing, 0.0), Vertex(cc.easting, cc.northing, 0.0))
                val comparisonDenominator = cross(comparisonXY[0], comparisonXY[1], comparisonXY[2])
                if (abs(comparisonDenominator) <= eps) return@comparisonLoop

                var polygon = referenceXY
                val clip = if (comparisonDenominator > 0.0) comparisonXY else comparisonXY.reversed()
                for (i in 0..2) {
                    polygon = clipByEdge(polygon, clip[i], clip[(i + 1) % 3], eps)
                    if (polygon.size < 3) break
                }
                polygon = removeDuplicates(polygon, extent * 1e-10)
                if (polygon.size < 3 || abs(area(polygon)) <= eps) return@comparisonLoop

                pairs++
                for (i in 1 until polygon.lastIndex) {
                    val p0 = polygon[0]
                    val p1 = polygon[i]
                    val p2 = polygon[i + 1]
                    val faceArea = abs(cross(p0, p1, p2)) * 0.5
                    if (faceArea <= eps) continue
                    areaTotal += faceArea

                    val differences = listOf(
                        heightAt(p0, referenceXY, ra.elevation, rb.elevation, rc.elevation, referenceDenominator) -
                            heightAt(p0, comparisonXY, ca.elevation, cb.elevation, cc.elevation, comparisonDenominator),
                        heightAt(p1, referenceXY, ra.elevation, rb.elevation, rc.elevation, referenceDenominator) -
                            heightAt(p1, comparisonXY, ca.elevation, cb.elevation, cc.elevation, comparisonDenominator),
                        heightAt(p2, referenceXY, ra.elevation, rb.elevation, rc.elevation, referenceDenominator) -
                            heightAt(p2, comparisonXY, ca.elevation, cb.elevation, cc.elevation, comparisonDenominator)
                    )
                    val differenceTriangle = listOf(
                        Vertex(p0.x, p0.y, differences[0]),
                        Vertex(p1.x, p1.y, differences[1]),
                        Vertex(p2.x, p2.y, differences[2])
                    )
                    val positive = clipByDifference(differenceTriangle, keepPositive = true, eps = 1e-12)
                    val negative = clipByDifference(differenceTriangle, keepPositive = false, eps = 1e-12)
                    cut += integrateAbsolute(positive)
                    fill += integrateAbsolute(negative)
                }
            }
        }

        if (areaTotal <= eps) return invalid("The two TINs have no overlapping XY area")
        val horizontalFactor = horizontalUnit.metresPerUnit
        val verticalFactor = verticalUnit.metresPerUnit
        val areaInSquareMetres = areaTotal * horizontalFactor * horizontalFactor
        val volumeFactor = horizontalFactor * horizontalFactor * verticalFactor
        val cutInCubicMetres = cut * volumeFactor
        val fillInCubicMetres = fill * volumeFactor
        return TinVolumeMetrics(
            areaInSquareMetres,
            cutInCubicMetres,
            fillInCubicMetres,
            cutInCubicMetres - fillInCubicMetres,
            pairs
        )
    }

    private fun invalid(message: String) = TinVolumeMetrics(0.0, 0.0, 0.0, 0.0, 0, message)

    private fun cross(a: Vertex, b: Vertex, c: Vertex): Double =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    /**
     * Shoelace area evaluated relative to the first vertex. Translating the
     * polygon to a local origin avoids subtracting products of large absolute
     * UTM eastings/northings (which can erase small parcel areas).
     */
    private fun area(polygon: List<Vertex>): Double {
        if (polygon.size < 3) return 0.0
        val origin = polygon.first()
        var twiceArea = 0.0
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            val ax = a.x - origin.x
            val ay = a.y - origin.y
            val bx = b.x - origin.x
            val by = b.y - origin.y
            twiceArea += ax * by - bx * ay
        }
        return twiceArea * 0.5
    }

    private fun clipByEdge(subject: List<Vertex>, a: Vertex, b: Vertex, eps: Double): List<Vertex> {
        if (subject.isEmpty()) return emptyList()
        val out = mutableListOf<Vertex>()
        var previous = subject.last()
        var dp = cross(a, b, previous)
        subject.forEach { current ->
            val dc = cross(a, b, current)
            val insideP = dp >= -eps
            val insideC = dc >= -eps
            when {
                insideP && insideC -> out += current
                insideP && !insideC -> out += intersection(previous, current, dp, dc)
                !insideP && insideC -> {
                    out += intersection(previous, current, dp, dc)
                    out += current
                }
            }
            previous = current
            dp = dc
        }
        return out
    }

    private fun intersection(p: Vertex, q: Vertex, dp: Double, dq: Double): Vertex {
        val denominator = dp - dq
        val t = if (abs(denominator) < 1e-30) 0.0 else (dp / denominator).coerceIn(0.0, 1.0)
        return Vertex(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t, p.difference + (q.difference - p.difference) * t)
    }

    private fun removeDuplicates(points: List<Vertex>, eps: Double): List<Vertex> {
        val result = mutableListOf<Vertex>()
        points.forEach { p ->
            if (result.isEmpty() || (result.last().x - p.x) * (result.last().x - p.x) +
                (result.last().y - p.y) * (result.last().y - p.y) > eps * eps) result += p
        }
        if (result.size > 1) {
            val a = result.first()
            val b = result.last()
            if ((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) <= eps * eps) result.removeAt(result.lastIndex)
        }
        return result
    }

    private fun heightAt(
        p: Vertex, triangle: List<Vertex>,
        za: Double, zb: Double, zc: Double,
        denominator: Double
    ): Double {
        val a = triangle[0]
        val b = triangle[1]
        val c = triangle[2]
        val wa = cross(b, c, p) / denominator
        val wb = cross(c, a, p) / denominator
        val wc = cross(a, b, p) / denominator
        return wa * za + wb * zb + wc * zc
    }

    private fun clipByDifference(input: List<Vertex>, keepPositive: Boolean, eps: Double): List<Vertex> {
        val output = mutableListOf<Vertex>()
        var previous = input.last()
        var previousInside = if (keepPositive) previous.difference >= -eps else previous.difference <= eps
        input.forEach { current ->
            val currentInside = if (keepPositive) current.difference >= -eps else current.difference <= eps
            when {
                previousInside && currentInside -> output += current
                previousInside && !currentInside -> output += differenceIntersection(previous, current)
                !previousInside && currentInside -> {
                    output += differenceIntersection(previous, current)
                    output += current
                }
            }
            previous = current
            previousInside = currentInside
        }
        return output
    }

    private fun differenceIntersection(a: Vertex, b: Vertex): Vertex {
        val denominator = a.difference - b.difference
        val t = if (abs(denominator) < 1e-30) 0.0 else (a.difference / denominator).coerceIn(0.0, 1.0)
        return Vertex(
            a.x + (b.x - a.x) * t,
            a.y + (b.y - a.y) * t,
            0.0
        )
    }

    private fun integrateAbsolute(polygon: List<Vertex>): Double {
        if (polygon.size < 3) return 0.0
        var volume = 0.0
        for (i in 1 until polygon.lastIndex) {
            val a = polygon[0]
            val b = polygon[i]
            val c = polygon[i + 1]
            val triangleArea = abs(cross(a, b, c)) * 0.5
            volume += triangleArea * (abs(a.difference) + abs(b.difference) + abs(c.difference)) / 3.0
        }
        return volume
    }
}
