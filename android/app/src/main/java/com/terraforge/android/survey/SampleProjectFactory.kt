package com.terraforge.android.survey

/**
 * Deterministic source data for the isolated, editable TerraForge demonstration project.
 * These points are never inserted into or substituted for a user's active survey project.
 */
object SampleProjectFactory {
    const val PROJECT_ID = "terraforge-demo-project"
    const val PROJECT_NAME = "TerraForge Demonstration"
    const val SURFACE_ID = "terraforge-demo-existing-ground"

    fun createPoints(): List<SurveyPoint> = buildList {
        val originE = 512000.0
        val originN = 4123000.0
        for (row in 0..4) for (col in 0..4) {
            val easting = originE + col * 10.0
            val northing = originN + row * 10.0
            val elevation = 124.0 + 0.18 * col + 0.12 * row +
                1.8 * kotlin.math.sin(col * 0.72) * kotlin.math.cos(row * 0.58) +
                if (row == 2 && col == 3) 0.9 else 0.0
            add(
                SurveyPoint(
                    easting = easting,
                    northing = northing,
                    elevation = elevation,
                    code = if (row == 2 && col == 3) "BM" else "TOPO",
                    sourceLine = size + 1,
                    id = "demo:$PROJECT_ID:row-$row:col-$col"
                )
            )
        }
    }
}
