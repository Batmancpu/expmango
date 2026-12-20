package io.github.batmancpu.mangoglass.lab

import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import io.github.batmancpu.mangoglass.Region
import io.github.batmancpu.mangoglass.video.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

/** Offline generated video texture with pause, direct mode and a draggable lens. */
class VideoLabActivity : Activity() {
    private lateinit var surface: GLSurfaceView
    private val renderer=VideoDemo()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        surface=GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            contentDescription="Synthetic video surface"
            setOnTouchListener { _, event ->
                val x=event.x; val y=event.y
                queueEvent { renderer.touch(x,y) }
                true
            }
        }
        val root=FrameLayout(this)
        root.addView(surface,FrameLayout.LayoutParams(-1,-1))
        val controls=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        val pause=Button(this).apply {
            text="Pause texture"
            setOnClickListener {
                queue { renderer.paused=!renderer.paused }
                text=if (text=="Pause texture") "Play texture" else "Pause texture"
            }
        }
        val direct=Button(this).apply {
            text="Direct video"
            setOnClickListener {
                queue { renderer.direct=!renderer.direct }
                text=if (text=="Direct video") "Glass video" else "Direct video"
            }
        }
        controls.addView(pause); controls.addView(direct)
        root.addView(controls,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
        setContentView(root)
    }
    private fun queue(action: () -> Unit) { surface.queueEvent { action() } }
    override fun onPause() {
        queue { renderer.stop() }
        surface.onPause()
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        surface.onResume()
        queue { renderer.resume() }
    }
}

private class VideoDemo : GLSurfaceView.Renderer {
    private var pattern=VideoPatternRenderer()
    private val gate=VideoPoseGate()
    private var width=0; private var height=0
    private var generation=1L; private var tick=0L
    private var active=true
    private var x=0f; private var y=0f
    private var time=0f; private var last=0L
    var paused=false
    var direct=false
    fun touch(x: Float,y: Float) { this.x=x; this.y=y }
    fun stop() { active=false; gate.clear(generation) }
    fun resume() { generation++; tick=0; active=true; last=0 }
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        pattern=VideoPatternRenderer().also { it.create() }
        generation++; tick=0
    }
    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width=width; this.height=height
        x=width*.5f; y=height*.45f
        generation++; tick=0
    }
    override fun onDrawFrame(gl: GL10?) {
        if (!active || width<=0 || height<=0) return
        val now=SystemClock.elapsedRealtimeNanos()
        if (!paused && last!=0L) time=(time+(now-last).coerceAtMost(100_000_000L)/1e9f) % 6.283185f
        last=now
        val w=width.toFloat(); val h=height.toFloat()
        val r=Region(0f,0f,w,h)
        val radius=minOf(w,h)*.15f
        val lens=if (direct) Region(-5000f,-5000f,-4000f,-4000f)
            else Region(x-radius*1.5f,y-radius,x+radius*1.5f,y+radius)
        val uv=VideoMatrix(listOf(.8f/w,0f,.1f+.09f*sin(time),0f,.8f/h,.1f,0f,0f,1f))
        val packet=VideoPosePacket(generation,++tick,now,r,r,uv,lens,radius*.6f,1f,1f)
        if (gate.accept(packet)) pattern.draw(packet,width,height)
    }
}
