package io.github.batmancpu.mangoglass

import android.graphics.*
import android.os.Build
import android.annotation.TargetApi

/** One instance per control, called on the drawing thread. All coordinates in local px. */
class GlassLens {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val deformation = Matrix()
    private val matrixValues = FloatArray(9)
    private var optics: Optics? = null
    private var failed = false
    private var nodeRenderer: NodeLensRenderer? = null
    private var nodeFailed = false

    /** Accept a validated owner-thread source lease. The caller closes it after drawing. */
    fun drawLease(canvas: Canvas, bounds: RectF, radius: Float, lease: SampleLease?,
        pose: Pose = Pose(), touchX: Float = bounds.centerX(), touchY: Float = bounds.centerY(),
        light: Float = 0f, material: Material = Material.Clear, softnessPx: Float = 0f,
        shadow: Boolean = false, fallback: Int = 0xff30343b.toInt(),
    ): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && lease is NodeSampleLease && !nodeFailed) {
            try {
                val renderer = nodeRenderer ?: NodeLensRenderer().also { nodeRenderer = it }
                if (renderer.draw(canvas, bounds, radius, lease, pose, touchX, touchY, light, softnessPx)) return true
            } catch (_: RuntimeException) { nodeFailed = true }
        }
        val shader = (lease as? ShaderSampleLease)?.shader
        return drawMaterial(canvas, bounds, radius, shader, pose, touchX, touchY, light,
            opaque = shader == null, fallback = fallback, material = material, softnessPx = softnessPx, shadow = shadow)
    }

    /** Supply an unfiltered backdrop shader mapped to canvas coordinates, excluding this control.
     * Returns true for refractive rendering and false for an opaque fallback. */
    fun draw(canvas: Canvas, bounds: RectF, radius: Float, backdrop: Shader?,
             pose: Pose = Pose(), touchX: Float = bounds.centerX(), touchY: Float = bounds.centerY(),
             light: Float = 0f, opaque: Boolean = false, fallback: Int = 0xff30343b.toInt()): Boolean {
        return drawMaterial(canvas, bounds, radius, backdrop, pose, touchX, touchY, light,
            opaque, fallback, Material.Clear, 0f, false)
    }

    /** Draw a bounded material with optional outside shadow. Softness is in canvas pixels. */
    fun drawMaterial(canvas: Canvas, bounds: RectF, radius: Float, backdrop: Shader?,
        pose: Pose = Pose(), touchX: Float = bounds.centerX(), touchY: Float = bounds.centerY(),
        light: Float = 0f, opaque: Boolean = false, fallback: Int = 0xff30343b.toInt(),
        material: Material = Material.Regular, softnessPx: Float = 8f, shadow: Boolean = true,
    ): Boolean {
        if (bounds.isEmpty) return false
        val safePose = pose.takeIf { listOf(it.x, it.y, it.along, it.across, it.angle).all(Float::isFinite) &&
            it.along > 0f && it.across > 0f } ?: Pose()
        val cx = bounds.centerX()+safePose.x
        val cy = bounds.centerY()+safePose.y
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
            // Stretch along the drag axis while keeping an elongated control upright.
            val angle = Math.toRadians(safePose.angle.toDouble())
            val u = kotlin.math.cos(angle).toFloat()
            val v = kotlin.math.sin(angle).toFloat()
            val delta = safePose.along - safePose.across
            matrixValues[0] = safePose.across + delta*u*u
            matrixValues[1] = delta*u*v
            matrixValues[2] = 0f
            matrixValues[3] = delta*u*v
            matrixValues[4] = safePose.across + delta*v*v
            matrixValues[5] = 0f
            matrixValues[6] = 0f; matrixValues[7] = 0f; matrixValues[8] = 1f
            deformation.setValues(matrixValues)
            canvas.concat(deformation)
            if (shadow && material != Material.None) {
                shadowPaint.apply {
                    color = 0xff242424.toInt()
                    setShadowLayer((h * .24f).coerceIn(2f, 18f), 0f, (h * .12f).coerceAtMost(8f), 0x55000000)
                }
                canvas.drawRoundRect(-w,-h,w,h,r,r,shadowPaint)
            }
            if (live && Build.VERSION.SDK_INT >= 33) {
                try {
                    val effect = optics ?: Optics().also { optics=it }
                    paint.shader = effect.prepare(requireNotNull(backdrop), cx,cy,w,h,r,
                        safePose,touchX,touchY,light.coerceIn(0f,1f),
                        if (material == Material.Regular || material == Material.Diffuse) softnessPx.coerceIn(0f,32f) else 0f,
                        if (material == Material.Regular) .14f else .07f)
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
            uniform float softness;
            uniform float wash;
            float2 deform(float2 v) {
                float2 perpendicular=float2(-axis.y,axis.x);
                return axis*dot(axis,v)*stretch.x + perpendicular*dot(perpendicular,v)*stretch.y;
            }
            float2 normalToWindow(float2 v) {
                float2 perpendicular=float2(-axis.y,axis.x);
                return normalize(axis*dot(axis,v)/stretch.x + perpendicular*dot(perpendicular,v)/stretch.y);
            }
            half4 main(float2 p) {
                float2 q=abs(p)-halfSize+radius;
                float2 outside=max(q,float2(0.0));
                float d=length(outside)+min(max(q.x,q.y),0.0)-radius;
                float2 n=length(outside)>0.001 ? normalize(outside) :
                    (q.x>q.y ? float2(1,0) : float2(0,1));
                n=normalToWindow(n*sign(p) + float2(0.00001));
                float size=min(halfSize.x,halfSize.y);
                float t=clamp(-d/max(1.0,size*0.35),0.0,1.0);
                float2 pos=center+deform(p);
                float2 uv=pos-n*(4.0*t*(1.0-t)*size*(0.09+0.08*light));
                half4 color=source.eval(uv);
                if (softness > 0.1) {
                    // Separable binomial weights evaluated as a compact 5x5 kernel.
                    half4 filtered=half4(0.0);
                    for (int y=-2; y<=2; y++) {
                        float wy = y == 0 ? 6.0 : (abs(y) == 1 ? 4.0 : 1.0);
                        for (int x=-2; x<=2; x++) {
                            float wx = x == 0 ? 6.0 : (abs(x) == 1 ? 4.0 : 1.0);
                            filtered += source.eval(uv + float2(float(x),float(y))*softness*.5) * half(wx*wy/256.0);
                        }
                    }
                    color=filtered;
                }
                float rim=(1.0-smoothstep(0.0,1.6,-d))*(0.20+0.15*dot(n,float2(-0.6,-0.8)));
                float glow=light*(1.0-smoothstep(0.0,max(size*1.6,1.0),length(pos-finger)));
                return mix(color,half4(1.0),half(wash+rim+0.22*glow));
            }
        """)
        fun prepare(src:Shader,x:Float,y:Float,w:Float,h:Float,r:Float,p:Pose,
                    tx:Float,ty:Float,light:Float,softness:Float,wash:Float):Shader {
            val a=Math.toRadians(p.angle.toDouble())
            shader.setInputShader("source",src)
            shader.setFloatUniform("center",x,y)
            shader.setFloatUniform("halfSize",w,h)
            shader.setFloatUniform("stretch",p.along,p.across)
            shader.setFloatUniform("axis",kotlin.math.cos(a).toFloat(),kotlin.math.sin(a).toFloat())
            shader.setFloatUniform("finger",tx,ty)
            shader.setFloatUniform("radius",r)
            shader.setFloatUniform("light",light)
            shader.setFloatUniform("softness",softness)
            shader.setFloatUniform("wash",wash)
            return shader
        }
    }
}

/** A host-owned shader already mapped into window coordinates. */
abstract class ShaderSampleLease(
    key: SourceKey, frame: FrameKey, extent: Region, windowToSource: SceneTransform,
    val shader: Shader,
) : SampleLease(key, frame, extent, windowToSource, Mode.Refractive)
