package com.terraforge.surveycore.model

/** A measured point. Coordinates are stored exactly as parsed; no CRS or unit conversion is implied. */
data class SurveyPoint(
    val pointNumber: String,
    val easting: Double,
    val northing: Double,
    val elevation: Double,
    val code: String? = null,
    val sourceLine: Int,
    val originalRow: String,
)

enum class PointRole { POINT, BREAKLINE, BOUNDARY, EXCLUDE, CHECK, UNKNOWN }

data class PointRecord(
    val point: SurveyPoint,
    val role: PointRole = PointRole.UNKNOWN,
)
