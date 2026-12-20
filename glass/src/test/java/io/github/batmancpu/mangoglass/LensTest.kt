package io.github.batmancpu.mangoglass
import org.junit.Test
import org.junit.Assert.*
class LensTest {
    @Test fun contact() {
        assertEquals(Pose(), pressPose(20f,10f,0f,false))
        val hold=pressPose(20f,0f,0f,true)
        assertTrue(hold.along>1 && hold.along==hold.across)
        val drag=pressPose(20f,1000f,0f,true)
        assertTrue(drag.x<=5.61f && drag.along>hold.along && drag.across<hold.across)
    }
    @Test fun cadenceAndRetarget() {
        val a=Spring(0.0)
        val b=Spring(0.0)
        repeat(6){a.step(1.0,1.0/60)}
        repeat(12){b.step(1.0,1.0/120)}
        assertEquals(a.value,b.value,1e-9)
        val v=a.velocity
        a.step(0.0,0.0)
        assertEquals(v,a.velocity,0.0)
        assertEquals(0.0,a.step(0.0,1.0),1e-7)
    }
}
