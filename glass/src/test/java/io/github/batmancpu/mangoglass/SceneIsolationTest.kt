package io.github.batmancpu.mangoglass

import org.junit.Assert.*
import org.junit.Test

class SceneIsolationTest {
    private val area = Region(0f, 0f, 300f, 300f)
    private fun source(key: SourceKey, controls: Set<Long> = emptySet()) =
        SourceRegistration(key, area, SceneTransform(), controls)

    @Test fun lateArtworkAndDisposalCannotRestoreOldPixels() {
        val registry = SourceRegistry()
        val old = SourceKey(4, 1)
        val current = SourceKey(4, 2)
        val other = SourceKey(9, 1)
        registry.register(source(old))
        registry.register(source(current, setOf(12)))
        registry.register(source(other))
        registry.register(source(old))
        registry.remove(old)
        assertNull(registry.resolve(old, 11, area))
        assertNotNull(registry.resolve(current, 11, area))
        assertNull(registry.resolve(current, 12, area))
        assertNotNull(registry.resolve(other, 11, area))
        registry.remove(current)
        registry.register(source(old))
        assertNull(registry.resolve(old, 11, area))
        assertNull(registry.resolve(current, 11, area))
        assertNotNull(registry.resolve(other, 11, area))
    }

    @Test fun sourceReplacementDuringHeldGestureKeepsMotionIndependent() {
        val registry = SourceRegistry()
        val control = PressController()
        val old = SourceKey(2, 1)
        val fresh = SourceKey(2, 2)
        registry.register(source(old))
        assertTrue(control.input(GlassInput(1, 80f, 30f, 0, GlassInput.Kind.Down), area))
        assertTrue(control.input(GlassInput(1, 120f, 40f, 16_000_000, GlassInput.Kind.Move), area))
        val before = control.advance(FrameKey(1, 1, 32_000_000))
        registry.register(source(fresh, setOf(5)))
        registry.register(source(old))
        val after = control.advance(FrameKey(1, 2, 32_000_000))
        assertEquals(before.translationX, after.translationX, .001f)
        assertNull(registry.resolve(old, 4, area))
        assertNotNull(registry.resolve(fresh, 4, area))
        assertNull(registry.resolve(fresh, 5, area))
        assertTrue(control.input(GlassInput(1, 120f, 40f, 48_000_000, GlassInput.Kind.Up), area))
    }

    @Test fun storageRejectsStaleProviderResults() {
        val store = GenerationStore<String>()
        val old = SourceKey(1, 3)
        val fresh = SourceKey(1, 4)
        store.put(fresh, "new")
        store.put(old, "late")
        store.remove(old)
        assertEquals("new", store.get(fresh))
        assertNull(store.get(old))
        store.remove(fresh)
        store.put(old, "late")
        assertNull(store.get(old))
        assertNull(store.get(fresh))
    }
}
