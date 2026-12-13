package com.terraforge.android.survey

data class TinScreenPoint(val x: Double, val y: Double)

/** Deterministic nearest-point hit testing in viewport pixel coordinates. */
object TinPointPicker {
    fun nearestIndex(
        points: List<TinScreenPoint>,
        tapX: Double,
        tapY: Double,
        hitRadius: Double = 22.0
    ): Int? {
        if (!tapX.isFinite() || !tapY.isFinite() || !hitRadius.isFinite() || hitRadius < 0.0) {
            return null
        }
        val maxDistanceSquared = hitRadius * hitRadius
        var bestIndex = -1
        var bestDistanceSquared = Double.POSITIVE_INFINITY
        points.forEachIndexed { index, point ->
            if (!point.x.isFinite() || !point.y.isFinite()) return@forEachIndexed
            val dx = point.x - tapX
            val dy = point.y - tapY
            val distanceSquared = dx * dx + dy * dy
            if (distanceSquared <= maxDistanceSquared &&
                (bestIndex < 0 || distanceSquared < bestDistanceSquared)
            ) {
                bestIndex = index
                bestDistanceSquared = distanceSquared
            }
        }
        return bestIndex.takeIf { it >= 0 }
    }
}
