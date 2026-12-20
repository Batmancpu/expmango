package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test

class ControlMotionTest {
    @Test fun cancelledAndRtlDrag() {
        val m=ControlMotion(.25f)
        assertTrue(m.down(20f,0f,100f,true))
        assertEquals(.8f,m.preview,.001f)
        m.move(120f,0f,100f,true)
        assertEquals(0f,m.preview,0f)
        assertEquals(-.04f,m.overshoot,.001f)
        assertNull(m.up(false))
        assertEquals(.25f,m.preview,0f)
        assertTrue(m.down(10f,0f,100f,true))
        assertEquals(.9f,m.up(true)!!,.001f)
        assertNull(m.up(true))
    }
    @Test fun invalidAndProgrammaticChanges() {
        val m=ControlMotion()
        assertFalse(m.down(Float.NaN,0f,1f,false))
        m.sync(.7f)
        assertEquals(.7f,m.preview,0f)
        assertTrue(ControlMotion.toggle(.4f,2f))
        assertFalse(ControlMotion.toggle(.6f,-2f))
    }
    @Test fun sheetChildAndBackCancellation() {
        val m=SheetMotion(200f)
        assertEquals(-200f,m.drag(-250f,false),0f)
        assertEquals(0f,m.drag(80f,true),0f)
        m.beginBack(); m.backProgress(.5f)
        assertEquals(.5f,m.fraction(),0f)
        m.cancelBack(); assertEquals(0f,m.fraction(),0f)
        m.drag(120f,false); assertFalse(m.settle(0f))
    }
    @Test fun cropRejectsMissingAndKeepsUniformScale() {
        val a=Region(0f,0f,100f,200f); val b=Region(0f,0f,300f,200f)
        val mid=SharedSurfaceMotion.bounds(a,b,.5f)!!
        assertEquals(200f,mid.right,0f)
        assertEquals(2f,SharedSurfaceMotion.coverScale(100f,100f,mid)!!,0f)
        assertNull(SharedSurfaceMotion.bounds(Region(0f,0f,0f,1f),b,0f))
    }
}
