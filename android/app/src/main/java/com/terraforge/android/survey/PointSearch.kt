package com.terraforge.android.survey

import java.util.Locale

/** Pure, index-preserving search for the point table. Row numbers are one-based as displayed. */
object PointSearch {
    fun filter(points: List<SurveyPoint>, query: String): List<IndexedValue<SurveyPoint>> {
        val q = query.trim()
        if (q.isEmpty()) return points.withIndex().toList()
        // An exact in-range integer is interpreted as the displayed one-based row number.
        q.toIntOrNull()?.let { rowNumber ->
            if (rowNumber in 1..points.size) return listOf(points.withIndex().elementAt(rowNumber - 1))
        }
        return points.withIndex().filter { indexed ->
            val p = indexed.value
            val coordinates = listOf(p.easting, p.northing, p.elevation)
            p.code.orEmpty().contains(q, ignoreCase = true) ||
                coordinates.any { value ->
                    value.toString().contains(q, ignoreCase = true) ||
                        String.format(Locale.US, "%.3f", value).contains(q, ignoreCase = true)
                } ||
                (indexed.index + 1).toString() == q
        }
    }
}
