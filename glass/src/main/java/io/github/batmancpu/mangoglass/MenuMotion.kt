package io.github.batmancpu.mangoglass

import kotlin.math.*

data class MenuPose(val bounds: Region, val radius: Float, val rowsAlpha: Float)

/** A single contour owns the source, intermediate bud and destination.
 * Progress may run backwards from any point without changing geometry. */
class MenuTrajectory(
    private val anchor: Region,
    private val trigger: Region,
    private val destination: Region,
    private val destinationRadius: Float,
) {
    init { require(anchor.valid && trigger.valid && destination.valid && destinationRadius.isFinite()) }
    private val budRadius = min(trigger.radius * 1.08f, min(destination.radius, anchor.radius))
    private val budX = trigger.centerX * .72f + destination.centerX * .28f
    private val budY = trigger.centerY * .72f + destination.centerY * .28f
    private val bud = Region(budX-budRadius, budY-budRadius, budX+budRadius, budY+budRadius)
    private fun edges(r: Region) = floatArrayOf(r.left,r.top,r.right,r.bottom)
    fun at(progress: Float): MenuPose {
        val t = progress.takeIf(Float::isFinite)?.coerceIn(0f,1f) ?: 0f
        val join = .36f
        val a = edges(anchor); val m = edges(bud); val z = edges(destination)
        val first = t <= join
        val u = if (first) t/join else (t-join)/(1f-join)
        val start = if (first) a else m
        val end = if (first) m else z
        val duration = if (first) join else 1f-join
        val out = FloatArray(4) { i ->
            // Shared derivative at the bud, zero at both endpoints.
            val middleVelocity = (z[i]-a[i]) * .7f
            val v0 = if (first) 0f else middleVelocity * duration
            val v1 = if (first) middleVelocity * duration else 0f
            val u2 = u*u; val u3 = u2*u
            (2*u3-3*u2+1)*start[i] + (u3-2*u2+u)*v0 +
                (-2*u3+3*u2)*end[i] + (u3-u2)*v1
        }
        val rect = if (out[2] > out[0] && out[3] > out[1])
            Region(out[0],out[1],out[2],out[3]) else if (first) anchor else destination
        val radius = if (first) lerp(anchor.radius, budRadius, smooth(u))
            else lerp(budRadius, destinationRadius, smooth(u))
        // Keep fixed-size text hidden until the destination contour nearly contains it.
        val rows = smooth(((t-.86f)/.14f).coerceIn(0f,1f))
        return MenuPose(rect, radius.coerceIn(0f,rect.radius), rows)
    }
    private fun lerp(a: Float,b: Float,t: Float) = a+(b-a)*t
    private fun smooth(t: Float) = t*t*(3f-2f*t)
}
