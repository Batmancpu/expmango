package io.github.batmancpu.mangoglass

import kotlin.math.abs

/** Preview is separate from committed value. A cancelled gesture never commits. */
class ControlMotion(initial: Float = 0f) {
    var committed = unit(initial)
        private set
    var preview = committed
        private set
    var overshoot = 0f
        private set
    private var captured = false
    fun sync(value: Float) {
        committed=unit(value)
        if (!captured) preview=committed
    }
    fun down(position: Float, start: Float, end: Float, rtl: Boolean): Boolean {
        if (!position.isFinite() || !start.isFinite() || !end.isFinite() || end <= start) return false
        captured=true
        move(position,start,end,rtl)
        return true
    }
    fun move(position: Float, start: Float, end: Float, rtl: Boolean): Float {
        if (!captured || !position.isFinite() || !start.isFinite() || !end.isFinite() || end <= start) return preview
        val raw=(position-start)/(end-start)
        val logical=if (rtl) 1f-raw else raw
        preview=unit(logical)
        overshoot=(logical-preview).coerceIn(-.04f,.04f)
        return preview
    }
    fun up(accepted: Boolean): Float? {
        if (!captured) return null
        captured=false
        overshoot=0f
        if (!accepted) { preview=committed; return null }
        committed=preview
        return committed
    }
    fun cancel() { captured=false; preview=committed; overshoot=0f }
    companion object {
        fun unit(x: Float) = if (x.isFinite()) x.coerceIn(0f,1f) else 0f
        fun toggle(preview: Float, velocity: Float, threshold: Float = .5f): Boolean {
            val projected=unit(preview)+(velocity.takeIf { it.isFinite() } ?: 0f)*.08f
            return projected >= unit(threshold)
        }
    }
}

/** Sheet displacement is in pixels measured down from the fully expanded detent. */
class SheetMotion(private val travel: Float, initiallyExpanded: Boolean = false) {
    init { require(travel.isFinite() && travel > 0f) }
    var offset = if (initiallyExpanded) 0f else travel
        private set
    private var backStart: Float? = null
    fun drag(delta: Float, childCanScrollBackward: Boolean): Float {
        if (!delta.isFinite() || backStart != null) return 0f
        if (delta > 0f && childCanScrollBackward) return 0f
        val old=offset
        offset=(offset+delta).coerceIn(0f,travel)
        return offset-old
    }
    fun settle(velocity: Float): Boolean {
        val expanded=when {
            velocity.isFinite() && abs(velocity)>travel*1.5f -> velocity < 0f
            else -> offset < travel/2f
        }
        offset=if (expanded) 0f else travel
        return expanded
    }
    fun beginBack() { backStart=offset }
    fun backProgress(progress: Float) {
        val start=backStart ?: return
        offset=start+(travel-start)*ControlMotion.unit(progress)
    }
    fun cancelBack() { backStart?.let { offset=it }; backStart=null }
    fun finishBack() { offset=travel; backStart=null }
    fun fraction() = (offset/travel).coerceIn(0f,1f)
}

/** Interpolate the visible crop while keeping the underlying painter uniformly scaled. */
object SharedSurfaceMotion {
    fun bounds(from: Region, to: Region, progress: Float): Region? {
        if (!from.valid || !to.valid) return null
        val p=ControlMotion.unit(progress)
        fun mix(a: Float,b: Float)=a+(b-a)*p
        return Region(mix(from.left,to.left),mix(from.top,to.top),mix(from.right,to.right),mix(from.bottom,to.bottom))
    }
    fun coverScale(imageWidth: Float, imageHeight: Float, viewport: Region): Float? {
        if (!viewport.valid || !imageWidth.isFinite() || !imageHeight.isFinite() || imageWidth<=0 || imageHeight<=0) return null
        return maxOf((viewport.right-viewport.left)/imageWidth,(viewport.bottom-viewport.top)/imageHeight)
    }
}
