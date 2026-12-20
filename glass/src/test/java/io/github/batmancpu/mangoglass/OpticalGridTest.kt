package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class OpticalGridTest {
    @Test fun edgeRefractionHasLocalizedDisplacementAndStableCore() {
        val core = OpticalGrid.sample(0f,0f,100f,24f,24f)
        assertEquals(0f,core.first,.001f); assertEquals(0f,core.second,.001f)
        val edge = OpticalGrid.sample(0f,22f,100f,24f,24f)
        assertTrue(22f-edge.second > .5f)
        val outer = OpticalGrid.sample(0f,30f,100f,24f,24f)
        assertEquals(30f,outer.second,.001f)
        val pressed = OpticalGrid.sample(0f,22f,100f,24f,24f,1f)
        assertTrue(pressed.second < edge.second)
        // A blur-only or identity sampler cannot satisfy the displaced edge condition.
        assertTrue(abs(22f-edge.second) > 3*abs(outer.second-30f))
    }
}
