package io.github.batmancpu.mangoglass.video

import io.github.batmancpu.mangoglass.Region
import org.junit.Assert.*
import org.junit.Test

class PoseConformanceTest {
    private val rect=Region(0f,0f,200f,100f)
    private fun packet()=VideoPosePacket(2,1,100,rect,rect,VideoMatrix.windowToUv(rect),rect,20f,1f,1f)
    @Test fun mappingAndClipUseTopLeftWindowPixels() {
        val p=packet()
        assertEquals(VideoPoint(.5f,.5f),p.sample(VideoPoint(100f,50f)))
        assertNull(p.sample(VideoPoint(-1f,50f)))
        val edge=requireNotNull(p.sample(VideoPoint(195f,50f)))
        assertTrue("Edge bends inward",edge.x<195f/200)
        assertEquals(.5f,edge.y,.0001f)
        assertEquals(VideoPoint(0f,0f),p.sample(VideoPoint(0f,0f)))
        val projective=VideoMatrix(listOf(1f,0f,0f,0f,1f,0f,.01f,0f,1f))
        assertEquals(VideoPoint(50f,25f),projective.map(VideoPoint(100f,50f)))
        assertArrayEquals(floatArrayOf(1f,0f,.01f,0f,1f,0f,0f,0f,1f),projective.columns(),0f)
    }
    @Test fun delayedAndClearedGenerationsNeverReturn() {
        val gate=VideoPoseGate()
        val p=packet()
        assertTrue(gate.accept(p))
        assertFalse(gate.accept(p))
        assertFalse(gate.accept(p.copy(tick=2,timeNs=99)))
        assertTrue(gate.accept(p.copy(generation=3,tick=0,timeNs=0)))
        assertFalse(gate.accept(p.copy(tick=9)))
        gate.clear(2)
        assertNotNull(gate.current)
        gate.clear(3)
        assertNull(gate.current)
        assertFalse(gate.accept(p.copy(generation=3,tick=8)))
        assertTrue(gate.accept(p.copy(generation=4,tick=0,timeNs=0)))
    }
    @Test fun invalidPacketsAndWrongVersionFailClosed() {
        val p=packet()
        val gate=VideoPoseGate()
        for (bad in listOf(p.copy(version=99),p.copy(radiusPx=Float.NaN),p.copy(opacity=2f),
            p.copy(uv=VideoMatrix(List(9) { 0f })),p.copy(lens=Region(1f,1f,0f,0f)))) {
            assertFalse(gate.accept(bad))
            assertNull(bad.sample(VideoPoint(10f,10f)))
        }
    }
}
