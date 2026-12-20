package io.github.batmancpu.mangoglass.lab

import android.opengl.EGL14.*
import android.opengl.GLES20.*
import io.github.batmancpu.mangoglass.Region
import io.github.batmancpu.mangoglass.video.*
import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class VideoPoseGlTest {
    @Test fun canvasCoordinatesMatchPresentedGlSamples() {
        val display=eglGetDisplay(EGL_DEFAULT_DISPLAY)
        val version=IntArray(2)
        assertTrue(eglInitialize(display,version,0,version,1))
        val configs=arrayOfNulls<android.opengl.EGLConfig>(1); val count=IntArray(1)
        val attrs=intArrayOf(EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,
            EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_ALPHA_SIZE,8,EGL_NONE)
        assertTrue(eglChooseConfig(display,attrs,0,configs,0,1,count,0)); assertTrue(count[0]>0)
        val context=eglCreateContext(display,configs[0],EGL_NO_CONTEXT,intArrayOf(EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE),0)
        val surface=eglCreatePbufferSurface(display,configs[0],intArrayOf(EGL_WIDTH,200,EGL_HEIGHT,100,EGL_NONE),0)
        assertTrue(eglMakeCurrent(display,surface,surface,context))
        val renderer=VideoPatternRenderer()
        try {
            renderer.create()
            val r=Region(0f,0f,200f,100f)
            val packet=VideoPosePacket(1,1,0,r,r,VideoMatrix.windowToUv(r),r,20f,1f,1f)
            renderer.draw(packet,200,100)
            assertEquals(GL_NO_ERROR,glGetError())
            for ((x,y) in listOf(100 to 50, 30 to 25, 195 to 50, 9 to 50, 150 to 4, 150 to 95)) {
                val uv=requireNotNull(packet.sample(VideoPoint(x+.5f,y+.5f)))
                val px=(uv.x*256).toInt().coerceIn(0,255)
                val py=(uv.y*256).toInt().coerceIn(0,255)
                val expected=VideoPatternRenderer.pattern(px,py)
                val bytes=ByteBuffer.allocateDirect(4)
                glReadPixels(x,99-y,1,1,GL_RGBA,GL_UNSIGNED_BYTE,bytes)
                for (channel in 0..2) assertTrue("GL sample ($x,$y) channel $channel",
                    abs((bytes.get(channel).toInt() and 255)-expected[channel])<=2)
            }
        } finally {
            renderer.close()
            eglMakeCurrent(display,EGL_NO_SURFACE,EGL_NO_SURFACE,EGL_NO_CONTEXT)
            eglDestroySurface(display,surface); eglDestroyContext(display,context); eglTerminate(display)
        }
    }
}
