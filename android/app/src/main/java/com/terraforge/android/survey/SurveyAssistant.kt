package com.terraforge.android.survey

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.abs

enum class AssistantSeverity { ERROR, WARNING, INFO }

data class AssistantFinding(
    val code: String,
    val severity: AssistantSeverity,
    val title: String,
    val detail: String,
    val recommendation: String
)

/**
 * Deterministic, local survey-data and TIN integrity checks.
 * Read-only by design: it never edits points, surfaces, or project metadata.
 * Threshold-based findings are diagnostics, not survey certification.
 */
object SurveyAssistant {
    private const val NORMALIZED_AREA_EPS = 1e-12

    fun inspect(
        points: List<SurveyPoint>,
        triangles: List<TinTriangle> = emptyList()
    ): List<AssistantFinding> {
        val findings = mutableListOf<AssistantFinding>()
        if (points.isEmpty()) return listOf(
            AssistantFinding("NO_POINTS", AssistantSeverity.INFO,
                "No survey points loaded", "The active project does not contain any points.",
                "Import an XYZ/XYZD file or add a point manually.")
        )

        val invalid = points.withIndex().filter { (_, p) ->
            !p.easting.isFinite() || !p.northing.isFinite() || !p.elevation.isFinite()
        }
        if (invalid.isNotEmpty()) findings += AssistantFinding(
            "NON_FINITE_COORDINATES", AssistantSeverity.ERROR,
            "${invalid.size} point(s) have invalid coordinates",
            "Non-finite E, N or Z values cannot be used safely in geometry. Source rows: ${invalid.take(12).joinToString { it.value.sourceLine.toString() }}.",
            "Correct or remove the invalid observations before building or comparing surfaces."
        )

        val finite = points.filter { it.easting.isFinite() && it.northing.isFinite() && it.elevation.isFinite() }
        val duplicateGroups = finite.groupBy { canonicalBits(it.easting) to canonicalBits(it.northing) }
            .values.filter { it.size > 1 }
        if (duplicateGroups.isNotEmpty()) {
            val conflicting = duplicateGroups.count { group -> group.map { it.elevation.toBits() }.distinct().size > 1 }
            findings += AssistantFinding(
                "DUPLICATE_XY", AssistantSeverity.WARNING,
                "${duplicateGroups.sumOf { it.size - 1 }} duplicate XY observation(s)",
                "${duplicateGroups.size} repeated plan positions found; ${conflicting} group(s) have conflicting Z values. Duplicate source rows: ${duplicateGroups.flatten().take(12).joinToString { it.sourceLine.toString() }}.",
                "Resolve duplicate plan positions deliberately. The triangulator excludes repeated XY vertices from faces but preserves the original observations."
            )
        }

        val uniqueXY = finite.distinctBy { canonicalBits(it.easting) to canonicalBits(it.northing) }
        if (uniqueXY.size < 3) {
            findings += AssistantFinding(
                "TOO_FEW_UNIQUE_XY", AssistantSeverity.ERROR,
                "Fewer than three unique plan positions",
                "Only ${uniqueXY.size} unique E,N position(s) are available after exact duplicate grouping.",
                "Provide at least three unique, non-collinear plan positions.")
        } else {
            val minE = uniqueXY.minOf { it.easting }; val maxE = uniqueXY.maxOf { it.easting }
            val minN = uniqueXY.minOf { it.northing }; val maxN = uniqueXY.maxOf { it.northing }
            val width = maxE - minE; val height = maxN - minN
            val scale = max(width, height)
            if (!scale.isFinite() || scale <= 0.0 || width == 0.0 || height == 0.0) {
                findings += AssistantFinding(
                    "DEGENERATE_EXTENT", AssistantSeverity.ERROR,
                    "Point extent is degenerate",
                    "The plan coordinates have zero or invalid spread in at least one direction.",
                    "Check E/N column order, units and whether the observations span a real two-dimensional area.")
            } else {
                val ratio = max(width, height) / min(width, height)
                if (ratio > 100.0) findings += AssistantFinding(
                    "EXTREME_ASPECT_RATIO", AssistantSeverity.WARNING,
                    "Survey extent is highly elongated",
                    "The plan extent ratio is ${"%.1f".format(ratio)}:1; sparse cross-sections may create weak triangles.",
                    "Inspect long edges and survey coverage. Add observations or breaklines only when supported by field evidence.")
                val origin = uniqueXY.first()
                val far = uniqueXY.maxBy { hypot((it.easting - origin.easting) / scale, (it.northing - origin.northing) / scale) }
                val maxNormalizedCross = uniqueXY.maxOf { p ->
                    abs(((far.easting - origin.easting) / scale) * ((p.northing - origin.northing) / scale) -
                        ((far.northing - origin.northing) / scale) * ((p.easting - origin.easting) / scale))
                }
                if (maxNormalizedCross <= NORMALIZED_AREA_EPS) findings += AssistantFinding(
                    "COLLINEAR_XY", AssistantSeverity.ERROR,
                    "Plan positions are collinear or nearly collinear",
                    "The maximum normalized triangle area indicator is ${"%.3e".format(maxNormalizedCross)}; a stable 2D TIN cannot be formed.",
                    "Check coordinate precision and add independent observations across the width of the survey.")
            }
        }

        if (finite.size < 3) findings += AssistantFinding(
            "TOO_FEW_POINTS", AssistantSeverity.WARNING,
            "Not enough valid points for a TIN",
            "At least three finite, unique, non-collinear XY positions are required.",
            "Import or add more valid observations before creating a surface.")

        if (triangles.isEmpty()) {
            findings += AssistantFinding(
                "TIN_NOT_AVAILABLE", AssistantSeverity.INFO,
                "No active TIN to inspect",
                "Point checks are available, but triangulation topology has not been evaluated.",
                "Create or load a saved TIN to enable surface diagnostics.")
        } else {
            val validFaces = triangles.filter { t -> t.a in points.indices && t.b in points.indices && t.c in points.indices }
            val invalidFaces = triangles.size - validFaces.size
            if (invalidFaces > 0) findings += AssistantFinding(
                "INVALID_TRIANGLE_INDEX", AssistantSeverity.ERROR,
                "TIN contains invalid triangle references",
                "$invalidFaces triangle(s) refer to missing point indices.",
                "Do not use this TIN for quantities until its topology is rebuilt and checked.")

            val faceKeys = validFaces.map { listOf(it.a, it.b, it.c).sorted() }
            val duplicateFaces = faceKeys.size - faceKeys.distinct().size
            if (duplicateFaces > 0) findings += AssistantFinding(
                "DUPLICATE_TRIANGLES", AssistantSeverity.ERROR,
                "Duplicate TIN faces detected",
                "$duplicateFaces face(s) repeat an existing vertex triplet.",
                "Rebuild the TIN and inspect face indexing before using it for area or volume.")

            val edgeCounts = mutableMapOf<Pair<Int, Int>, Int>()
            val adjacency = mutableMapOf<Int, MutableSet<Int>>()
            var degenerateFaces = 0
            validFaces.forEach { t ->
                val ids = listOf(t.a, t.b, t.c)
                val a = points[t.a]; val b = points[t.b]; val c = points[t.c]
                val localScale = max(
                    max(hypot(b.easting-a.easting, b.northing-a.northing), hypot(c.easting-a.easting, c.northing-a.northing)),
                    hypot(c.easting-b.easting, c.northing-b.northing)
                )
                val normalizedArea2 = if (localScale > 0.0 && localScale.isFinite()) {
                    abs(((b.easting-a.easting)/localScale)*((c.northing-a.northing)/localScale) -
                        ((b.northing-a.northing)/localScale)*((c.easting-a.easting)/localScale))
                } else 0.0
                if (!normalizedArea2.isFinite() || normalizedArea2 <= NORMALIZED_AREA_EPS) degenerateFaces++
                listOf(t.a to t.b, t.b to t.c, t.c to t.a).forEach { (u,v) ->
                    val edge = if (u < v) u to v else v to u
                    edgeCounts[edge] = (edgeCounts[edge] ?: 0) + 1
                    adjacency.getOrPut(u) { mutableSetOf() }.add(v)
                    adjacency.getOrPut(v) { mutableSetOf() }.add(u)
                }
                ids.forEach { adjacency.getOrPut(it) { mutableSetOf() } }
            }
            if (degenerateFaces > 0) findings += AssistantFinding(
                "DEGENERATE_TRIANGLES", AssistantSeverity.ERROR,
                "Degenerate or near-zero-area TIN faces",
                "$degenerateFaces face(s) have zero, invalid or numerically negligible plan area.",
                "Rebuild the triangulation and inspect duplicate or near-collinear observations.")
            val nonManifold = edgeCounts.count { it.value > 2 }
            if (nonManifold > 0) findings += AssistantFinding(
                "NON_MANIFOLD_EDGES", AssistantSeverity.ERROR,
                "Non-manifold TIN edges detected",
                "$nonManifold edge(s) are shared by more than two faces.",
                "Do not use this mesh for engineering quantities until the overlapping or invalid topology is corrected.")
            if (adjacency.isNotEmpty()) {
                val remaining = adjacency.keys.toMutableSet()
                var components = 0
                while (remaining.isNotEmpty()) {
                    components++
                    val stack = ArrayDeque<Int>()
                    stack.add(remaining.first())
                    while (stack.isNotEmpty()) {
                        val current = stack.removeLast()
                        if (remaining.remove(current)) adjacency[current].orEmpty().forEach { if (it in remaining) stack.add(it) }
                    }
                }
                if (components > 1) findings += AssistantFinding(
                    "DISCONNECTED_TIN", AssistantSeverity.WARNING,
                    "TIN contains disconnected face groups",
                    "The face adjacency graph has $components disconnected components.",
                    "Check for isolated point clusters, missing faces or intentionally separate survey areas.")
            }

            val validEdges = validFaces.flatMap { t ->
                listOf(edgeLength(points[t.a], points[t.b]), edgeLength(points[t.b], points[t.c]), edgeLength(points[t.c], points[t.a]))
            }.filter { it.isFinite() && it > 0.0 }.sorted()
            if (validEdges.size >= 6) {
                val median = validEdges[validEdges.size / 2]
                val longest = validEdges.last()
                if (median > 0.0 && longest / median > 20.0) findings += AssistantFinding(
                    "LONG_TIN_EDGE", AssistantSeverity.WARNING,
                    "Potentially weak long TIN edge",
                    "The longest triangle edge is ${"%.1f".format(longest / median)} times the median edge length.",
                    "Review the affected area in the surface view; add observations or breaklines only when supported by field evidence.")
            }
        }

        if (findings.isEmpty()) findings += AssistantFinding(
            "BASIC_CHECKS_PASSED", AssistantSeverity.INFO,
            "Basic checks passed",
            "No issue was detected by the current deterministic checks.",
            "This is not survey certification. Verify control, field coding, CRS, units, boundary and breakline behavior before deliverables.")
        return findings
    }

    private fun canonicalBits(value: Double): Long = if (value == 0.0) 0L else value.toBits()
    private fun edgeLength(a: SurveyPoint, b: SurveyPoint): Double =
        hypot(a.easting - b.easting, a.northing - b.northing)
}
