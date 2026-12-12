package com.terraforge.android.survey

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class AssistantSeverity { ERROR, WARNING, INFO }

data class AssistantFinding(
    val code: String,
    val severity: AssistantSeverity,
    val title: String,
    val detail: String,
    val recommendation: String
)

/**
 * Deterministic, local survey-data checks.
 * This is an explainable rule engine, not a cloud/LLM assistant.
 * It is read-only: it never edits points, surfaces, or project metadata.
 */
object SurveyAssistant {
    fun inspect(
        points: List<SurveyPoint>,
        triangles: List<TinTriangle> = emptyList()
    ): List<AssistantFinding> {
        val findings = mutableListOf<AssistantFinding>()
        if (points.isEmpty()) {
            return listOf(
                AssistantFinding(
                    "NO_POINTS", AssistantSeverity.INFO,
                    "No survey points loaded",
                    "The active project does not contain any points.",
                    "Import an XYZ/XYZD file or add a point manually."
                )
            )
        }

        val invalid = points.withIndex().filter { (_, p) ->
            !p.easting.isFinite() || !p.northing.isFinite() || !p.elevation.isFinite()
        }
        if (invalid.isNotEmpty()) {
            findings += AssistantFinding(
                "NON_FINITE_COORDINATES", AssistantSeverity.ERROR,
                "${invalid.size} point(s) have invalid coordinates",
                "Non-finite E, N or Z values cannot be used safely in geometry.",
                "Review the listed source rows and correct them in the point editor."
            )
        }

        val duplicateGroups = points.withIndex()
            .filter { (_, p) -> p.easting.isFinite() && p.northing.isFinite() }
            .groupBy { it.value.easting.toBits() to it.value.northing.toBits() }
            .values.filter { it.size > 1 }
        if (duplicateGroups.isNotEmpty()) {
            findings += AssistantFinding(
                "DUPLICATE_XY", AssistantSeverity.WARNING,
                "${duplicateGroups.sumOf { it.size - 1 }} duplicate XY observation(s)",
                "There are ${duplicateGroups.size} repeated plan positions. Their elevations or codes may differ.",
                "Compare each repeated position and decide which observation should control the surface. No point was removed."
            )
        }

        val finite = points.filter { it.easting.isFinite() && it.northing.isFinite() && it.elevation.isFinite() }
        if (finite.size >= 3) {
            val minE = finite.minOf { it.easting }; val maxE = finite.maxOf { it.easting }
            val minN = finite.minOf { it.northing }; val maxN = finite.maxOf { it.northing }
            val width = maxE - minE; val height = maxN - minN
            if (width == 0.0 || height == 0.0 || !width.isFinite() || !height.isFinite()) {
                findings += AssistantFinding(
                    "DEGENERATE_EXTENT", AssistantSeverity.ERROR,
                    "Point extent is degenerate",
                    "The points have zero or invalid spread in at least one plan direction.",
                    "Check coordinate columns, units and whether the dataset is truly two-dimensional."
                )
            } else {
                val ratio = max(width, height) / min(width, height)
                if (ratio > 100.0) findings += AssistantFinding(
                    "EXTREME_ASPECT_RATIO", AssistantSeverity.WARNING,
                    "Survey extent is highly elongated",
                    "The plan extent ratio is ${"%.1f".format(ratio)}:1; triangulation may bridge sparse gaps.",
                    "Inspect long edges and consider adding survey observations or breaklines where justified."
                )
            }
        }

        if (finite.size < 3) findings += AssistantFinding(
            "TOO_FEW_POINTS", AssistantSeverity.WARNING,
            "Not enough valid points for a TIN",
            "At least three unique, non-collinear XY positions are required.",
            "Import or add more valid survey points before creating a surface."
        )

        if (triangles.isNotEmpty()) {
            val invalidFaces = triangles.count { t ->
                t.a !in points.indices || t.b !in points.indices || t.c !in points.indices
            }
            if (invalidFaces > 0) findings += AssistantFinding(
                "INVALID_TRIANGLE_INDEX", AssistantSeverity.ERROR,
                "TIN contains invalid triangle references",
                "$invalidFaces triangle(s) refer to missing point indices.",
                "Do not use this TIN for quantities until its topology is rebuilt and checked."
            )
            val validEdges = triangles.flatMap { t ->
                if (t.a in points.indices && t.b in points.indices && t.c in points.indices) {
                    listOf(edgeLength(points[t.a], points[t.b]), edgeLength(points[t.b], points[t.c]), edgeLength(points[t.c], points[t.a]))
                } else emptyList()
            }.filter { it.isFinite() && it > 0.0 }.sorted()
            if (validEdges.size >= 6) {
                val median = validEdges[validEdges.size / 2]
                val longest = validEdges.last()
                if (median > 0.0 && longest / median > 20.0) findings += AssistantFinding(
                    "LONG_TIN_EDGE", AssistantSeverity.WARNING,
                    "Potentially weak long TIN edge",
                    "The longest triangle edge is ${"%.1f".format(longest / median)} times the median edge length.",
                    "Review the affected area in the surface view; add observations or breaklines only when supported by field evidence."
                )
            }
        } else {
            findings += AssistantFinding(
                "TIN_NOT_AVAILABLE", AssistantSeverity.INFO,
                "No active TIN to inspect",
                "Point checks are available, but triangulation quality has not been evaluated.",
                "Create or load a saved TIN to enable surface diagnostics."
            )
        }

        if (findings.isEmpty()) findings += AssistantFinding(
            "BASIC_CHECKS_PASSED", AssistantSeverity.INFO,
            "Basic checks passed",
            "No issue was detected by the current deterministic checks.",
            "This is not a survey certification. Review field coding, control, CRS and surface behavior before deliverables."
        )
        return findings
    }

    private fun edgeLength(a: SurveyPoint, b: SurveyPoint): Double =
        hypot(a.easting - b.easting, a.northing - b.northing)
}
