package com.terraforge.android.survey

/**
 * Linear units used by imported survey coordinates and elevations.
 *
 * US survey foot is distinct from the international foot:
 * 1 US survey foot = 1200/3937 metres exactly.
 */
enum class SurveyLinearUnit(
    val displayName: String,
    val metresPerUnit: Double
) {
    METRE("m", 1.0),
    INTERNATIONAL_FOOT("ft", 0.3048),
    US_SURVEY_FOOT("US survey ft", 1200.0 / 3937.0);

    fun next(): SurveyLinearUnit = values()[(ordinal + 1) % values().size]
}
