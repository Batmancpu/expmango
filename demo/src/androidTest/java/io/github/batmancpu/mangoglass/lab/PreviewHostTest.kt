package io.github.batmancpu.mangoglass.lab

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import android.os.Build

@RunWith(AndroidJUnit4::class)
class PreviewHostTest {
    @Test fun mappedSourceAndMissingSource() {
        ActivityScenario.launch(LabActivity::class.java).use { scenario ->
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            fun awaitDraw() {
                var drawn = false
                repeat(100) {
                    scenario.onActivity { drawn = it.scene.frames > 0 }
                    if (!drawn) Thread.sleep(20)
                }
                assertTrue("Scene must draw", drawn)
            }
            awaitDraw()
            scenario.onActivity {
                assertTrue(it.scene.width > 0)
                assertTrue(it.scene.frames > 0)
                if (Build.VERSION.SDK_INT >= 33 && it.scene.isHardwareAccelerated) assertTrue(it.scene.live)
                it.scene.sourceEnabled = false
                it.scene.invalidate()
            }
            var opaque = false
            repeat(100) {
                if (!opaque) {
                    scenario.onActivity { opaque = !it.scene.live }
                    if (!opaque) Thread.sleep(20)
                }
            }
            assertTrue("Missing source must select fallback", opaque)
            scenario.recreate()
            instrumentation.waitForIdleSync()
            scenario.onActivity { assertTrue(it.scene.width > 0) }
        }
    }
}
