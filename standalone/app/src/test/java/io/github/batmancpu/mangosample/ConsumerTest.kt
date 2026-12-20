package io.github.batmancpu.mangosample

import io.github.batmancpu.mangoglass.Region
import io.github.batmancpu.mangoglass.video.*
import org.junit.Assert.*
import org.junit.Test

class ConsumerTest {
    @Test fun publishedContractAndRestoredGeneration() {
        val r=Region(0f,0f,200f,100f)
        val packet=VideoPosePacket(1,1,1,r,r,VideoMatrix.windowToUv(r),r,20f,1f,1f)
        val gate=VideoPoseGate()
        assertTrue(gate.accept(packet))
        gate.clear(1)
        assertFalse(gate.accept(packet.copy(tick=2)))
        assertTrue(gate.accept(packet.copy(generation=2)))
        assertEquals(VideoPoint(.5f,.5f),packet.sample(VideoPoint(100f,50f)))
    }
}
