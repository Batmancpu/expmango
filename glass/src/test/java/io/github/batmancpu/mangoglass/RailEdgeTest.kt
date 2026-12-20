package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test

class RailEdgeTest {
    private val cells = listOf(RailCell(1,Region(0f,0f,48f,48f)),RailCell(2,Region(56f,0f,104f,48f)))
    @Test fun collapsePreservesGapAndCommittedSelection() {
        for (t in listOf(0f,.25f,.5f,.75f,1f,.75f,.25f,0f)) {
            val p = RailMotion.pose(cells,1,.5f,t,Region(0f,0f,80f,48f),
                Region(112f,0f,160f,48f),Region(120f,0f,168f,48f))
            assertEquals(1L,p.committed)
            val gap = (p.cells[0].bounds.right+p.cells[1].bounds.left)/2
            if (t == 0f) assertNull(p.hit(gap,24f))
            if (t == 0f) assertEquals(2L,p.hit(p.cells[1].bounds.centerX,24f))
            if (t == 1f) assertEquals(1f,p.cells[0].alpha,0f)
            val search = requireNotNull(p.detached)
            assertEquals(RailPose.SEARCH_KEY,p.hit(search.centerX,search.centerY))
        }
    }
    @Test fun edgeOnlyRespondsToResidualAndSettles() {
        val e=EdgeMotion(32f)
        assertEquals(0f,e.scroll(20f,0f).strength,0f)
        assertEquals(20f,e.headingOffset(),0f)
        assertTrue(e.scroll(0f,-100f).strength<0f)
        assertTrue(EdgeMotion.veil(0f,40f,e.pose().strength)>0f)
        assertEquals(0f,EdgeMotion.veil(50f,40f,1f),0f)
        repeat(200) { e.advance(1f/60) }
        assertEquals(0f,e.pose().strength,0f)
    }
    @Test fun editorHandoffIsOncePerOpenAndWaitsForIme() {
        val s=SearchHandoff(17)
        s.open()
        assertFalse(s.geometry(.5f,true)); assertFalse(s.geometry(1f,false))
        assertTrue(s.geometry(1f,true)); assertFalse(s.geometry(1f,true))
        s.close(); assertFalse(s.geometry(1f,true)); s.returned()
        s.open(); assertTrue(s.geometry(.95f,true)); assertEquals(17L,s.editorId)
    }
    @Test fun unionRejectsPhantomDistantBridge() {
        assertEquals(2f,RailMotion.unionDistance(2f,20f,5f),0f)
        assertTrue(RailMotion.unionDistance(2f,2f,4f)<2f)
    }
}
