package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test

class GlassSceneTest {
    private val bounds = Region(0f,0f,120f,48f)
    @Test fun sourceRejectsRecursiveStaleSingularAndOutOfBounds() {
        val registry = SourceRegistry()
        val key = SourceKey(1,2)
        val source = SourceRegistration(key, Region(0f,0f,200f,200f), SceneTransform(), setOf(7))
        registry.register(source)
        assertNotNull(registry.resolve(key, 8, bounds))
        assertNull(registry.resolve(key, 7, bounds))
        assertNull(registry.resolve(SourceKey(1,1), 8, bounds))
        assertNull(registry.resolve(key, 8, Region(-1f,0f,10f,10f)))
        registry.register(source.copy(windowToSource = SceneTransform(a = 0f, d = 0f)))
        assertNull(registry.resolve(key, 8, bounds))
        val transform = SceneTransform(2f, .2f, 12f, -.3f, 1.5f, 4f)
        val (x,y) = transform.map(13f,21f)
        val (rx,ry) = requireNotNull(transform.inverse()).map(x,y)
        assertEquals(13f,rx,.001f); assertEquals(21f,ry,.001f)
    }

    @Test fun reversalRetainsVelocityAndCancelSettlesWithoutSecondPointer() {
        val c = PressController()
        fun input(kind: GlassInput.Kind, id: Long, x: Float, time: Long) =
            c.input(GlassInput(id,x,24f,time,kind), bounds)
        assertTrue(input(GlassInput.Kind.Down,1,60f,0))
        assertFalse(input(GlassInput.Kind.Down,2,60f,1))
        assertTrue(input(GlassInput.Kind.Move,1,100f,16_000_000))
        val before = c.advance(FrameKey(1,1,48_000_000))
        assertTrue(before.translationX > 0)
        assertTrue(input(GlassInput.Kind.Move,1,20f,48_000_000))
        val immediate = c.advance(FrameKey(1,2,48_000_000))
        assertEquals(before.translationX, immediate.translationX, .001f)
        c.cancel(CancelReason.PointerLost)
        assertFalse(input(GlassInput.Kind.Up,1,20f,60_000_000))
        var pose = immediate
        for (i in 1..180) pose = c.advance(FrameKey(1,i.toLong(),48_000_000L+i*16_666_667L))
        assertTrue(pose.settled)
        assertEquals(0f,pose.translationX,.01f)
        assertEquals(1f,pose.deformation.xx,.001f)
    }

    @Test fun reducedMotionAndIrregularCadence() {
        val c = PressController(true)
        c.input(GlassInput(1,30f,20f,0,GlassInput.Kind.Down), bounds)
        val pose = c.advance(FrameKey(1,1,8_000_000))
        assertEquals(1.09f,pose.deformation.xx,.001f)
        c.cancel(CancelReason.HostPaused)
        assertEquals(0f,c.advance(FrameKey(1,2,1_000_000_000)).light,.001f)
    }
}
