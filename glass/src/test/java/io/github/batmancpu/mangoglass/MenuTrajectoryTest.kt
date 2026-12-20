package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class MenuTrajectoryTest {
    private val anchor = Region(280f,20f,370f,68f)
    private val trigger = Region(326f,20f,370f,68f)
    private val destination = Region(110f,24f,370f,354f)
    private val path = MenuTrajectory(anchor,trigger,destination,24f)
    @Test fun endpointsAndReverseShareContour() {
        assertEquals(anchor,path.at(0f).bounds)
        assertEquals(destination,path.at(1f).bounds)
        assertEquals(0f,path.at(.4f).rowsAlpha,0f)
        assertEquals(0f,path.at(.85f).rowsAlpha,0f)
        assertEquals(1f,path.at(1f).rowsAlpha,0f)
        for (i in 1..100) assertTrue(path.at(i/100f).rowsAlpha >= path.at((i-1)/100f).rowsAlpha)
        for (i in 0..100) {
            val pose = path.at(i/100f)
            assertTrue(pose.bounds.valid)
            assertTrue(pose.radius in 0f..pose.bounds.radius)
            assertEquals(pose,path.at(i/100f))
        }
    }
    @Test fun joinHasContinuousVelocityAndRejectsDetachedCrossfade() {
        val h = .0001f
        val before = path.at(.36f-h).bounds
        val at = path.at(.36f).bounds
        val after = path.at(.36f+h).bounds
        val incoming = (at.left-before.left)/h
        val outgoing = (after.left-at.left)/h
        assertTrue(abs(incoming-outgoing) < 2f)
        // A crossfade between endpoints has no intermediate contour.
        val middle = path.at(.36f).bounds
        assertNotEquals(anchor,middle)
        assertNotEquals(destination,middle)
    }
}
