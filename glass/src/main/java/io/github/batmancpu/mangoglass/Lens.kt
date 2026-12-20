package io.github.batmancpu.mangoglass

import kotlin.math.*

data class Pose(val x: Float=0f, val y: Float=0f, val along: Float=1f,
                val across: Float=1f, val angle: Float=0f)

/** Pixels from initial contact. Rotation is in degrees. Keep hit bounds fixed. */
fun pressPose(radius: Float, dx: Float, dy: Float, pressed: Boolean): Pose {
    if (!pressed || radius <= 0 || !radius.isFinite()) return Pose()
    val length = hypot(dx, dy)
    if (!length.isFinite()) return Pose()
    if (length < .001f) return Pose(along=1.09f, across=1.09f)
    val k = tanh(length / radius)
    val gain = .28f * radius * k / length
    return Pose(dx*gain, dy*gain, 1.09f*(1+.16f*k), 1.09f/(1+.12f*k),
        atan2(dy,dx)*180f/PI.toFloat())
}

/** Exact underdamped step for a constant target. Retain one instance per scalar. */
class Spring(initial: Double, private val omega: Double=30.0, private val damping: Double=.8) {
    init { require(initial.isFinite() && omega.isFinite() && omega > 0 && damping > 0 && damping < 1) }
    var value = initial
        private set
    var velocity = 0.0
        private set
    fun step(target: Double, seconds: Double): Double {
        require(target.isFinite() && seconds.isFinite() && seconds >= 0)
        if (seconds == 0.0) return value
        val a = damping*omega
        val b = omega*sqrt(1-damping*damping)
        val y = value-target
        val e = exp(-a*seconds)
        val c = cos(b*seconds)
        val s = sin(b*seconds)/b
        value = target + e*(y*c + (velocity+a*y)*s)
        velocity = e*(velocity*c - (a*velocity+omega*omega*y)*s)
        return value
    }
}
