package io.github.batmancpu.mangoglass

import android.graphics.*
import android.os.Build
import android.annotation.TargetApi

/** One instance per control, called on the drawing thread. All coordinates in local px. */
class GlassLens {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var optics: Optics? = null
    private var failed = false

    /** Supply an unfiltered backdrop shader mapped to canvas coordinates, excluding this control.
     * Returns true for refractive rendering and false for an opaque fallback. */
    fun draw(canvas: Canvas, bounds: RectF, radius: Float, backdrop: Shader?,
             pose: Pose = Pose(), touchX: Float = bounds.centerX(), touchY: Float = bounds.centerY(),
             light: Float = 0f, opaque: Boolean = false, fallback: Int = 0xff30343b.toInt()): Boolean {
        if (bounds.isEmpty) return false
        val cx = bounds.centerX()+pose.x
        val cy = bounds.centerY()+pose.y
        val w = bounds.width()/2
        val h = bounds.height()/2
        val r = radius.coerceIn(0f,minOf(w,h))
        paint.shader = null
        paint.color = fallback or 0xff000000.toInt()
        val live = Build.VERSION.SDK_INT >= 33 && canvas.isHardwareAccelerated &&
            !opaque && backdrop != null && !failed
        canvas.save()
        try {
            canvas.translate(cx,cy)
            canvas.rotate(pose.angle)
            canvas.scale(pose.along,pose.across)
            if (live && Build.VERSION.SDK_INT >= 33) {
                try {
                    val effect = optics ?: Optics().also { optics=it }
                    paint.shader = effect.prepare(requireNotNull(backdrop), cx,cy,w,h,r,
                        pose,touchX,touchY,light.coerceIn(0f,1f))
                    paint.color=Color.WHITE
                } catch (_: IllegalArgumentException) { failed=true }
            }
            canvas.drawRoundRect(-w,-h,w,h,r,r,paint)
            return paint.shader != null
        } finally { canvas.restore() }
    }

    @TargetApi(33)
    private class Optics {
        private val shader = RuntimeShader("""
            uniform shader source;
            uniform float2 center;
            uniform float2 halfSize;
            uniform float2 stretch;
            uniform float2 axis;
            uniform float2 finger;
            uniform float radius;
            uniform float light;
            float2 turn(float2 v) {
                return float2(axis.x*v.x-axis.y*v.y,axis.y*v.x+axis.x*v.y);
            }
            half4 main(float2 p) {
                float2 q=abs(p)-halfSize+radius;
                float2 outside=max(q,float2(0.0));
                float d=length(outside)+min(max(q.x,q.y),0.0)-radius;
                float2 n=length(outside)>0.001 ? normalize(outside) :
                    (q.x>q.y ? float2(1,0) : float2(0,1));
                n=turn(n*sign(p));
                float size=min(halfSize.x,halfSize.y);
                float t=clamp(-d/max(1.0,size*0.35),0.0,1.0);
                float2 pos=center+turn(p*stretch);
                float2 uv=pos-n*(4.0*t*(1.0-t)*size*(0.09+0.08*light));
                half4 color=source.eval(uv);
                float rim=(1.0-smoothstep(0.0,1.6,-d))*(0.20+0.15*dot(n,float2(-0.6,-0.8)));
                float glow=light*(1.0-smoothstep(0.0,max(size*1.6,1.0),length(pos-finger)));
                return mix(color,half4(1.0),half(0.07+rim+0.22*glow));
            }
        """)
        fun prepare(src:Shader,x:Float,y:Float,w:Float,h:Float,r:Float,p:Pose,
                    tx:Float,ty:Float,light:Float):Shader {
            val a=Math.toRadians(p.angle.toDouble())
            shader.setInputShader("source",src)
            shader.setFloatUniform("center",x,y)
            shader.setFloatUniform("halfSize",w,h)
            shader.setFloatUniform("stretch",p.along,p.across)
            shader.setFloatUniform("axis",kotlin.math.cos(a).toFloat(),kotlin.math.sin(a).toFloat())
            shader.setFloatUniform("finger",tx,ty)
            shader.setFloatUniform("radius",r)
            shader.setFloatUniform("light",light)
            return shader
        }
    }
}
