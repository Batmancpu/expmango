package io.github.batmancpu.mangoglass

import android.annotation.TargetApi
import android.graphics.*
import android.os.Build

/** A host-owned display list. The host records only the base content, excluding floating controls. */
@TargetApi(29)
class NodeSource(val node: RenderNode, val windowBounds: Region)

@TargetApi(29)
class NodeSampleLease(
    key: SourceKey, frame: FrameKey, extent: Region, transform: SceneTransform, val source: NodeSource,
) : SampleLease(key, frame, extent, transform, Mode.Refractive) {
    override fun release() {}
}

/** Owner-thread registry for display lists. No bitmap readback is performed. */
@TargetApi(29)
class NodeSourceProvider : SourceProvider {
    private val nodes = mutableMapOf<SourceKey, NodeSource>()
    fun register(key: SourceKey, source: NodeSource) { nodes[key] = source }
    override fun invalidate(key: SourceKey) { nodes.remove(key) }
    override fun acquire(key: SourceKey, regionPx: Region, frame: FrameKey): SampleLease? {
        val source = nodes[key] ?: return null
        val b = source.windowBounds
        if (!b.valid || !source.node.hasDisplayList() || regionPx.left < b.left || regionPx.top < b.top ||
            regionPx.right > b.right || regionPx.bottom > b.bottom) return null
        val transform = SceneTransform(tx = -b.left, ty = -b.top)
        return NodeSampleLease(key, frame, b, transform, source)
    }
}

/** API 33 runtime-effect sampling of a recorded source. The effect is limited to the padded lens ROI. */
@TargetApi(33)
class NodeLensRenderer {
    private val node = RenderNode("MangoGlassSample")
    private val path = Path()
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shader = RuntimeShader("""
        uniform shader source;
        uniform float2 center;
        uniform float2 halfSize;
        uniform float2 axis;
        uniform float2 stretch;
        uniform float radius;
        uniform float light;
        uniform float2 finger;
        uniform float softness;
        float2 transform(float2 v) {
            float2 v2=float2(-axis.y,axis.x);
            return axis*dot(axis,v)*stretch.x+v2*dot(v2,v)*stretch.y;
        }
        half4 main(float2 p) {
            float2 v2=float2(-axis.y,axis.x);
            float2 delta=p-center;
            float2 q=float2(dot(delta,axis)/stretch.x,dot(delta,v2)/stretch.y);
            float2 rotated=axis*q.x+v2*q.y;
            float2 box=abs(rotated)-halfSize+radius;
            float2 outer=max(box,float2(0));
            float d=length(outer)+min(max(box.x,box.y),0.0)-radius;
            float2 n=length(outer)>0.001 ? normalize(outer) :
                (box.x>box.y ? float2(1,0) : float2(0,1));
            n=normalize(n*sign(rotated)+float2(.00001));
            float size=min(halfSize.x,halfSize.y);
            float t=clamp(-d/max(1.0,size*.35),0.0,1.0);
            float2 uv=p-n*(4.0*t*(1.0-t)*size*(.09+.08*light));
            half4 color=source.eval(uv);
            if (softness>.1) {
                half4 filtered=half4(0);
                for (int y=-2;y<=2;y++) {
                    float wy=y==0 ? 6.0 : (abs(y)==1 ? 4.0 : 1.0);
                    for (int x=-2;x<=2;x++) {
                        float wx=x==0 ? 6.0 : (abs(x)==1 ? 4.0 : 1.0);
                        filtered+=source.eval(uv+float2(float(x),float(y))*softness*.5)*half(wx*wy/256.0);
                    }
                }
                color=filtered;
            }
            float rim=(1.0-smoothstep(0.0,1.6,-d))*(.20+.15*dot(n,float2(-.6,-.8)));
            float glow=light*(1.0-smoothstep(0.0,max(size*1.6,1.0),length(p-finger)));
            return mix(color,half4(1),half(.14+rim+.22*glow));
        }
    """.trimIndent())
    fun draw(canvas: Canvas, bounds: RectF, radius: Float, lease: NodeSampleLease,
        pose: Pose, fingerX: Float, fingerY: Float, light: Float, softness: Float): Boolean {
        if (Build.VERSION.SDK_INT < 33 || !canvas.isHardwareAccelerated || bounds.isEmpty) return false
        val source = lease.source
        val pad = (softness * 2 + 16 + maxOf(bounds.width(),bounds.height()) * .10f).coerceAtMost(96f)
        val left = maxOf(source.windowBounds.left, bounds.left-pad).toInt()
        val top = maxOf(source.windowBounds.top, bounds.top-pad).toInt()
        val right = minOf(source.windowBounds.right, bounds.right+pad).toInt()
        val bottom = minOf(source.windowBounds.bottom, bounds.bottom+pad).toInt()
        if (right <= left || bottom <= top) return false
        val cx = bounds.centerX()+pose.x
        val cy = bounds.centerY()+pose.y
        val angle = Math.toRadians(pose.angle.toDouble())
        shader.setFloatUniform("center", cx-left, cy-top)
        shader.setFloatUniform("halfSize", bounds.width()/2, bounds.height()/2)
        shader.setFloatUniform("axis", kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat())
        shader.setFloatUniform("stretch", pose.along.coerceAtLeast(.1f), pose.across.coerceAtLeast(.1f))
        shader.setFloatUniform("radius", radius.coerceIn(0f, minOf(bounds.width(),bounds.height())/2))
        shader.setFloatUniform("light", light.coerceIn(0f,1f))
        shader.setFloatUniform("finger", fingerX-left, fingerY-top)
        shader.setFloatUniform("softness", softness.coerceIn(0f,32f))
        node.setPosition(0,0,right-left,bottom-top)
        val recording = node.beginRecording(right-left,bottom-top)
        try {
            recording.translate(source.windowBounds.left-left, source.windowBounds.top-top)
            recording.drawRenderNode(source.node)
        } finally { node.endRecording() }
        node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "source"))
        val local = RectF(-bounds.width()/2,-bounds.height()/2,bounds.width()/2,bounds.height()/2)
        val r = radius.coerceIn(0f,minOf(bounds.width(),bounds.height())/2)
        val u = kotlin.math.cos(angle).toFloat()
        val v = kotlin.math.sin(angle).toFloat()
        val d = pose.along-pose.across
        val matrix = Matrix().apply { setValues(floatArrayOf(
            pose.across+d*u*u,d*u*v,cx, d*u*v,pose.across+d*v*v,cy, 0f,0f,1f)) }
        path.reset()
        path.addRoundRect(local,r,r,Path.Direction.CW)
        path.transform(matrix)
        canvas.save()
        try {
            shadow.color = 0xff242424.toInt()
            shadow.setShadowLayer(8f,0f,3f,0x55000000)
            canvas.drawPath(path,shadow)
            canvas.clipPath(path)
            canvas.translate(left.toFloat(),top.toFloat())
            canvas.drawRenderNode(node)
        } finally { canvas.restore() }
        return true
    }
}
