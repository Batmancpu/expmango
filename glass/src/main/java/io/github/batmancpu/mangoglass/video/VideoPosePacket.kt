package io.github.batmancpu.mangoglass.video

import io.github.batmancpu.mangoglass.Region
import kotlin.math.*

/** Window pixels have a top-left origin. UV coordinates are normalized texture coordinates. */
data class VideoPoint(val x: Float, val y: Float)
data class VideoMatrix(val m: List<Float>) {
    fun map(p: VideoPoint): VideoPoint? {
        if (m.size != 9 || m.any { !it.isFinite() } || !p.x.isFinite() || !p.y.isFinite()) return null
        val w=m[6]*p.x+m[7]*p.y+m[8]
        if (!w.isFinite() || abs(w)<1e-6f) return null
        return VideoPoint((m[0]*p.x+m[1]*p.y+m[2])/w, (m[3]*p.x+m[4]*p.y+m[5])/w)
            .takeIf { it.x.isFinite() && it.y.isFinite() }
    }
    fun valid(): Boolean {
        if (m.size!=9 || m.any { !it.isFinite() }) return false
        val d=m[0]*(m[4]*m[8]-m[5]*m[7])-m[1]*(m[3]*m[8]-m[5]*m[6])+m[2]*(m[3]*m[7]-m[4]*m[6])
        return d.isFinite() && abs(d)>1e-8f
    }
    /** OpenGL expects column-major matrices. */
    fun columns(): FloatArray = FloatArray(9) { i -> m[(i%3)*3+i/3] }
    companion object {
        fun windowToUv(r: Region) = VideoMatrix(listOf(1f/(r.right-r.left),0f,-r.left/(r.right-r.left),
            0f,1f/(r.bottom-r.top),-r.top/(r.bottom-r.top),0f,0f,1f))
    }
}

enum class VideoRole(val displacement: Float) { Clear(.09f), Regular(.17f), Edge(.12f) }

/** Portable version 1 packet. All geometry is in window pixels, time is monotonic nanoseconds. */
data class VideoPosePacket(
    val generation: Long, val tick: Long, val timeNs: Long,
    val display: Region, val clip: Region, val uv: VideoMatrix,
    val lens: Region, val radiusPx: Float, val light: Float, val opacity: Float,
    val role: VideoRole = VideoRole.Regular, val version: Int = VERSION,
) {
    fun valid() = version==VERSION && generation>=0 && tick>=0 && timeNs>=0 &&
        display.valid && clip.valid && lens.valid && uv.valid() && radiusPx.isFinite() && radiusPx>=0 &&
        light.isFinite() && light in 0f..1f && opacity.isFinite() && opacity in 0f..1f
    fun sample(p: VideoPoint): VideoPoint? {
        if (!valid() || !clip.contains(p.x,p.y) || !display.contains(p.x,p.y)) return null
        val q=displace(p)
        return uv.map(q)
    }
    fun displace(p: VideoPoint): VideoPoint {
        val hx=(lens.right-lens.left)/2; val hy=(lens.bottom-lens.top)/2
        val r=radiusPx.coerceIn(0f,min(hx,hy))
        val dx=p.x-lens.centerX; val dy=p.y-lens.centerY
        val bx=abs(dx)-hx+r; val by=abs(dy)-hy+r
        val ox=max(bx,0f); val oy=max(by,0f)
        val len=hypot(ox,oy)
        val d=len+min(max(bx,by),0f)-r
        if (d>=0f) return p
        val nx: Float; val ny: Float
        if (len>.001f) { nx=ox/len*sign(dx); ny=oy/len*sign(dy) }
        else if (bx>by) { nx=sign(dx); ny=0f } else { nx=0f; ny=sign(dy) }
        val size=min(hx,hy)
        val t=(-d/max(1f,size*.35f)).coerceIn(0f,1f)
        val amount=4*t*(1-t)*size*(.09f+(role.displacement-.09f)*light)
        return VideoPoint(p.x-nx*amount,p.y-ny*amount)
    }
    companion object { const val VERSION=1 }
}

/** A sink owns the texture. Reject stale submissions and clear only the active generation. */
interface VideoPoseSink {
    fun submit(packet: VideoPosePacket): Boolean
    fun clear(generation: Long)
}

class VideoPoseGate {
    var current: VideoPosePacket? = null
        private set
    private var generation = -1L
    private var lastTick = -1L
    private var lastTime = -1L
    fun accept(packet: VideoPosePacket): Boolean {
        if (!packet.valid() || packet.generation<generation) return false
        if (packet.generation==generation && (packet.tick<=lastTick || packet.timeNs<lastTime)) return false
        generation=packet.generation; lastTick=packet.tick; lastTime=packet.timeNs
        current=packet
        return true
    }
    fun clear(generation: Long) {
        if (generation>=this.generation) {
            this.generation=generation
            current=null
            // A cleared generation cannot be resurrected by a delayed frame.
            lastTick=Long.MAX_VALUE
        }
    }
}
