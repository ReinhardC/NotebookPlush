package com.notebookplush

import com.notebookplush.model.Coasting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoastingTest {
    @Test fun itRunsOnEverSlowerAndComesToRest() {
        val coasting = Coasting(1400f, 400f)
        assertEquals(170f, coasting.way, .01f)
        assertEquals(0f, coasting.gone(0f), 0f)
        val steps = (1..10).map { coasting.gone(it * .1f) - coasting.gone((it - 1) * .1f) }
        assertTrue(steps.zipWithNext().all { (one, next) -> next in 0f..one && next < one })
        assertEquals(coasting.way, coasting.gone(5f), 0f)
    }

    @Test fun itRunsOnTheWayItWasGoing() {
        assertEquals(-170f, Coasting(-1400f, 400f).way, .01f)
        assertTrue(Coasting(-1400f, 400f).gone(.1f) < 0)
    }

    @Test fun letGoSlowlyItStays() {
        assertEquals(0f, Coasting(400f, 400f).way, 0f)
        assertEquals(0f, Coasting(-120f, 400f).gone(1f), 0f)
    }
}
