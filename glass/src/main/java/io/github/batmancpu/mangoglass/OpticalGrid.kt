package io.github.batmancpu.mangoglass

import kotlin.math.*

/** CPU reference for the untransformed rounded-box shader. Coordinates are relative to its centre. */
object OpticalGrid {
    fun sample(x: Float, y: Float, halfWidth: Float, halfHeight: Float, radius: Float, light: Float = 0f): Pair<Float, Float> {
        require(halfWidth > 0 && halfHeight > 0)
        val r = radius.coerceIn(0f,min(halfWidth,halfHeight))
        val qx = abs(x)-halfWidth+r
        val qy = abs(y)-halfHeight+r
        val ox = max(qx,0f); val oy = max(qy,0f)
        val length = hypot(ox,oy)
        val distance = length+min(max(qx,qy),0f)-r
        var nx = if (length > .001f) ox/length else if (qx > qy) 1f else 0f
        var ny = if (length > .001f) oy/length else if (qx > qy) 0f else 1f
        nx *= sign(x); ny *= sign(y)
        val norm = hypot(nx+.00001f,ny+.00001f)
        val size = min(halfWidth,halfHeight)
        val t = (-distance / max(1f,size*.35f)).coerceIn(0f,1f)
        val displacement = 4f*t*(1f-t)*size*(.09f+.08f*light.coerceIn(0f,1f))
        return (x-(nx+.00001f)/norm*displacement) to (y-(ny+.00001f)/norm*displacement)
    }
}
