package io.github.batmancpu.mangoglass

import kotlin.math.*

/** Only unconsumed scroll drives overscroll. Heading pinning uses consumed displacement. */
data class EdgePose(val offset: Float, val strength: Float, val depth: Float)
class EdgeMotion(private val limitPx: Float) {
    init { require(limitPx.isFinite() && limitPx > 0f) }
    private var distance = 0f
    private var consumed = 0f
    private var velocity = 0f
    fun scroll(consumedPx: Float, residualPx: Float): EdgePose {
        if (!consumedPx.isFinite() || !residualPx.isFinite()) return pose()
        consumed += consumedPx
        if (consumedPx != 0f) { distance = 0f; velocity = 0f }
        distance = (distance+residualPx).coerceIn(-limitPx*8,limitPx*8)
        return pose()
    }
    fun fling(velocityPxPerSecond: Float) {
        velocity = velocityPxPerSecond.takeIf { it.isFinite() }?.coerceIn(-limitPx*12,limitPx*12) ?: 0f
    }
    fun advance(seconds: Float): EdgePose {
        val dt = seconds.takeIf { it.isFinite() }?.coerceIn(0f,.05f) ?: 0f
        val decay = exp(-18f*dt)
        distance = (distance+velocity*dt)*decay
        velocity *= decay
        if (abs(distance)<.1f && abs(velocity)<1f) { distance=0f; velocity=0f }
        return pose()
    }
    fun headingOffset() = consumed
    fun reset() { distance=0f; consumed=0f; velocity=0f }
    fun pose(): EdgePose {
        val s = sign(distance)*(1f-exp(-abs(distance)/limitPx))
        return EdgePose(s*limitPx,s,abs(s)*limitPx*2)
    }
    companion object {
        /** No veil at rest. Preserve high-frequency detail outside the bounded edge band. */
        fun veil(distanceFromEdge: Float, bandPx: Float, strength: Float): Float {
            if (!distanceFromEdge.isFinite() || !bandPx.isFinite() || bandPx<=0 || !strength.isFinite()) return 0f
            val t = (1f-distanceFromEdge.coerceAtLeast(0f)/bandPx).coerceIn(0f,1f)
            return t*t*(3f-2f*t)*abs(strength).coerceIn(0f,1f)
        }
    }
}

/** One editor identity survives geometry and IME changes. The host owns text and selection. */
class SearchHandoff(val editorId: Long) {
    enum class Phase { Idle, Opening, Editing, Closing }
    var phase = Phase.Idle
        private set
    private var focused = false
    fun open() { phase=Phase.Opening; focused=false }
    fun geometry(progress: Float, imeReady: Boolean): Boolean {
        if (phase != Phase.Opening || !progress.isFinite()) return false
        if (progress >= .92f && imeReady && !focused) {
            focused=true; phase=Phase.Editing
            return true
        }
        return false
    }
    fun close() { phase=Phase.Closing; focused=false }
    fun returned() { phase=Phase.Idle; focused=false }
}
