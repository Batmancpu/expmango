package io.github.batmancpu.mangoglass

import kotlin.math.*

/** Coordinates and velocity are window pixels and pixels per second. Time is monotonic ns. */
data class FrameKey(val scene: Long, val tick: Long, val timeNs: Long)
data class SourceKey(val id: Long, val generation: Long)
data class Region(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val valid: Boolean get() = listOf(left, top, right, bottom).all { it.isFinite() } &&
        right > left && bottom > top
    val centerX: Float get() = (left + right) / 2
    val centerY: Float get() = (top + bottom) / 2
    val radius: Float get() = min(right - left, bottom - top) / 2
    fun contains(x: Float, y: Float) = valid && x in left..right && y in top..bottom
}

/** Affine mapping using column vectors. Source transforms are immutable per generation. */
data class SceneTransform(
    val a: Float = 1f, val b: Float = 0f, val tx: Float = 0f,
    val c: Float = 0f, val d: Float = 1f, val ty: Float = 0f,
) {
    fun map(x: Float, y: Float): Pair<Float, Float> = (a*x + b*y + tx) to (c*x + d*y + ty)
    fun inverse(): SceneTransform? {
        if (!listOf(a,b,tx,c,d,ty).all { it.isFinite() }) return null
        val det = a*d - b*c
        if (!det.isFinite() || abs(det) < 1e-6f) return null
        return SceneTransform(d/det, -b/det, (b*ty-d*tx)/det,
            -c/det, a/det, (c*tx-a*ty)/det).takeIf {
                listOf(it.a,it.b,it.tx,it.c,it.d,it.ty).all(Float::isFinite)
            }
    }
}

enum class Material { Regular, Clear, Diffuse, Edge, Solid, None }
enum class Mode { Refractive, Diffused, Tinted, Opaque, DirectVideo }
enum class CancelReason { PointerLost, HostPaused, Disposed, GeometryChanged, Cancelled }

data class SourceRegistration(
    val key: SourceKey, val extent: Region, val windowToSource: SceneTransform,
    /** IDs of controls recorded in this source. A control may never sample its own pixels. */
    val includedControls: Set<Long> = emptySet(),
)

abstract class SampleLease(
    val key: SourceKey, val frame: FrameKey, val extent: Region,
    val windowToSource: SceneTransform, val mode: Mode,
) : AutoCloseable {
    private val owner = Thread.currentThread()
    private var closed = false
    final override fun close() {
        check(Thread.currentThread() === owner) { "Lease must close on its owner thread" }
        if (!closed) { closed = true; release() }
    }
    protected abstract fun release()
}

interface SourceProvider {
    fun acquire(key: SourceKey, regionPx: Region, frame: FrameKey): SampleLease?
    fun invalidate(key: SourceKey)
}

/** Owner-thread storage. Late results and disposals cannot replace a newer generation. */
internal class GenerationStore<T : Any> {
    private val entries = mutableMapOf<Long, Pair<SourceKey, T?>>()
    fun put(key: SourceKey, value: T) {
        val current = entries[key.id]?.first
        if (current != null && key.generation < current.generation) return
        entries[key.id] = key to value
    }
    fun get(key: SourceKey): T? = entries[key.id]?.takeIf { it.first == key }?.second
    fun remove(key: SourceKey) {
        if (entries[key.id]?.first == key) entries[key.id] = key to null
    }
}

/** Validates registration and ownership before a host acquires a sample. */
class SourceRegistry {
    private val registrations = GenerationStore<SourceRegistration>()
    fun register(source: SourceRegistration) { registrations.put(source.key, source) }
    fun remove(key: SourceKey) { registrations.remove(key) }
    fun resolve(key: SourceKey, control: Long, region: Region): SourceRegistration? {
        val source = registrations.get(key) ?: return null
        if (source.key != key || control in source.includedControls || !region.valid ||
            !source.extent.valid || source.windowToSource.inverse() == null) return null
        val corners = listOf(region.left to region.top, region.right to region.top,
            region.left to region.bottom, region.right to region.bottom)
        return source.takeIf { corners.all { (x,y) ->
            val (sx,sy) = it.windowToSource.map(x,y)
            it.extent.contains(sx,sy)
        } }
    }
}

data class GlassInput(
    val pointer: Long, val x: Float, val y: Float, val timeNs: Long,
    val kind: Kind,
) {
    enum class Kind { Down, Move, Up, Cancel }
}

/** Symmetric deformation tensor avoids angle discontinuities near a stationary press. */
data class Deformation(val xx: Float = 1f, val xy: Float = 0f, val yy: Float = 1f) {
    fun asPose(x: Float, y: Float): Pose {
        val angle = .5f * atan2(2*xy, xx-yy)
        val mid = (xx+yy)/2
        val delta = hypot((xx-yy)/2, xy)
        return Pose(x, y, (mid+delta).coerceAtLeast(.1f), (mid-delta).coerceAtLeast(.1f),
            angle * 180f / PI.toFloat())
    }
}

data class ScenePose(
    val frame: FrameKey, val translationX: Float, val translationY: Float,
    val deformation: Deformation, val light: Float, val fingerX: Float, val fingerY: Float,
    val active: Boolean, val settled: Boolean,
) {
    fun lensPose(): Pose = deformation.asPose(translationX, translationY)
}

/** One controller per control. Input and frames are delivered on the same owner thread. */
class PressController(private var reducedMotion: Boolean = false) {
    private val x = Spring(0.0)
    private val y = Spring(0.0)
    private val xx = Spring(1.0)
    private val xy = Spring(0.0)
    private val yy = Spring(1.0)
    private val light = Spring(0.0)
    private var pointer: Long? = null
    private var originX = 0f
    private var originY = 0f
    private var fingerX = 0f
    private var fingerY = 0f
    private var radius = 1f
    private var lastNs: Long? = null
    private var target = Deformation()
    private var targetX = 0f
    private var targetY = 0f
    private var settledFrames = 0

    fun setReducedMotion(value: Boolean) { reducedMotion = value }
    fun input(event: GlassInput, bounds: Region): Boolean {
        if (!bounds.valid || !event.x.isFinite() || !event.y.isFinite()) return false
        when (event.kind) {
            GlassInput.Kind.Down -> {
                if (pointer != null || !bounds.contains(event.x,event.y)) return false
                advanceTime(event.timeNs)
                pointer = event.pointer
                originX = event.x; originY = event.y
                radius = bounds.radius
            }
            GlassInput.Kind.Move, GlassInput.Kind.Up, GlassInput.Kind.Cancel -> {
                if (pointer != event.pointer) return false
                advanceTime(event.timeNs)
                if (event.kind != GlassInput.Kind.Move) pointer = null
            }
        }
        fingerX = event.x; fingerY = event.y
        updateTarget()
        settledFrames = 0
        return true
    }
    fun cancel(reason: CancelReason) {
        pointer = null
        updateTarget()
        settledFrames = 0
        if (reason == CancelReason.HostPaused || reason == CancelReason.Disposed) lastNs = null
    }
    private fun updateTarget() {
        if (pointer == null) {
            target = Deformation(); targetX = 0f; targetY = 0f
            return
        }
        val pose = pressPose(radius, fingerX-originX, fingerY-originY, true)
        targetX = pose.x; targetY = pose.y
        val angle = pose.angle * PI.toFloat() / 180f
        val u = cos(angle); val v = sin(angle)
        target = Deformation(pose.across + (pose.along-pose.across)*u*u,
            (pose.along-pose.across)*u*v, pose.across + (pose.along-pose.across)*v*v)
    }
    private fun advanceTime(ns: Long) {
        val previous = lastNs
        if (previous != null && ns <= previous) return
        val seconds = if (previous == null) 0.0 else ((ns-previous) / 1e9).coerceAtMost(.1)
        lastNs = ns
        if (reducedMotion) {
            // Large exact spring steps settle to the target without changing hit geometry.
            step(2.0)
        } else step(seconds)
    }
    private fun step(dt: Double) {
        x.step(targetX.toDouble(), dt); y.step(targetY.toDouble(), dt)
        xx.step(target.xx.toDouble(), dt); xy.step(target.xy.toDouble(), dt); yy.step(target.yy.toDouble(), dt)
        light.step(if (pointer != null) 1.0 else 0.0, dt)
    }
    fun advance(frame: FrameKey): ScenePose {
        advanceTime(frame.timeNs)
        val close = abs(x.value-targetX) < .25 && abs(y.value-targetY) < .25 &&
            abs(x.velocity) < 2 && abs(y.velocity) < 2 &&
            abs(xx.value-target.xx) < .001 && abs(xy.value-target.xy) < .001 &&
            abs(yy.value-target.yy) < .001 && abs(light.value - if (pointer != null) 1.0 else 0.0) < .001 &&
            abs(xx.velocity) < .01 && abs(xy.velocity) < .01 && abs(yy.velocity) < .01
        settledFrames = if (close) settledFrames + 1 else 0
        return ScenePose(frame, x.value.toFloat(), y.value.toFloat(),
            Deformation(xx.value.toFloat(), xy.value.toFloat(), yy.value.toFloat()),
            light.value.toFloat().coerceIn(0f,1f), fingerX, fingerY,
            pointer != null, settledFrames >= 2)
    }
}
