package com.terraforge.android.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleProjectFactoryTest {
    @Test fun createsStableIndependentFiveByFiveSurveyDataset() {
        val first = SampleProjectFactory.createPoints()
        val second = SampleProjectFactory.createPoints()

        assertEquals(25, first.size)
        assertEquals(first, second)
        assertEquals(25, first.map { it.id }.toSet().size)
        assertEquals(first.map { it.id }, second.map { it.id })
        assertTrue(first.all { it.id.startsWith("demo:${SampleProjectFactory.PROJECT_ID}:") })
        assertEquals(25, first.map { it.easting to it.northing }.toSet().size)
        assertEquals(1, first.count { it.code == "BM" })
        assertEquals(24, first.count { it.code == "TOPO" })
        assertEquals(512000.0, first.first().easting, 0.0)
        assertEquals(4123000.0, first.first().northing, 0.0)
        assertTrue(first.all { it.elevation.isFinite() })
        assertTrue(first.all { it.sourceLine in 1..25 })
        assertEquals("BM", first[13].code)
    }
}
