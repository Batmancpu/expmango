package io.github.batmancpu.mangoglass.lab

import android.opengl.GLES20.*
import io.github.batmancpu.mangoglass.Region
import io.github.batmancpu.mangoglass.video.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/** Synthetic host. Production consumers own their external texture and use the same shader contract. */
class VideoPatternRenderer {
    private var program=0
    private var texture=0
    private val vertices: FloatBuffer=ByteBuffer.allocateDirect(8*4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f)); position(0)
    }
    private fun shader(type: Int, source: String): Int {
        val id=glCreateShader(type)
        glShaderSource(id,source); glCompileShader(id)
        val status=IntArray(1); glGetShaderiv(id,GL_COMPILE_STATUS,status,0)
        check(status[0]!=0) { glGetShaderInfoLog(id) }
        return id
    }
    fun create() {
        val v=shader(GL_VERTEX_SHADER,VideoShader.vertex)
        val f=shader(GL_FRAGMENT_SHADER,VideoShader.fragment(false))
        program=glCreateProgram()
        glAttachShader(program,v); glAttachShader(program,f); glLinkProgram(program)
        val status=IntArray(1); glGetProgramiv(program,GL_LINK_STATUS,status,0)
        check(status[0]!=0) { glGetProgramInfoLog(program) }
        glDeleteShader(v); glDeleteShader(f)
        val ids=IntArray(1); glGenTextures(1,ids,0); texture=ids[0]
        glBindTexture(GL_TEXTURE_2D,texture)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE)
        val pixels=ByteBuffer.allocateDirect(256*256*4)
        for (y in 0 until 256) for (x in 0 until 256) {
            val color=pattern(x,y)
            pixels.put(color[0].toByte()); pixels.put(color[1].toByte())
            pixels.put(color[2].toByte()); pixels.put(255.toByte())
        }
        pixels.position(0)
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,256,256,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels)
    }
    fun draw(packet: VideoPosePacket, width: Int, height: Int) {
        check(packet.valid())
        glViewport(0,0,width,height)
        glClearColor(0f,0f,0f,1f); glClear(GL_COLOR_BUFFER_BIT)
        glUseProgram(program)
        fun uniform(name: String)=glGetUniformLocation(program,name)
        fun rect(name: String,r: Region) { glUniform4f(uniform(name),r.left,r.top,r.right,r.bottom) }
        glUniform2f(uniform("uViewport"),width.toFloat(),height.toFloat())
        glUniform2f(uniform("uOrigin"),0f,0f)
        glUniformMatrix3fv(uniform("uUv"),1,false,packet.uv.columns(),0)
        rect("uDisplay",packet.display); rect("uClip",packet.clip); rect("uLens",packet.lens)
        glUniform1f(uniform("uRadius"),packet.radiusPx)
        glUniform1f(uniform("uStrength"),VideoShader.strength(packet))
        glUniform1f(uniform("uOpacity"),packet.opacity)
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D,texture)
        glUniform1i(uniform("uTexture"),0)
        val pos=glGetAttribLocation(program,"aPosition")
        glEnableVertexAttribArray(pos)
        vertices.position(0); glVertexAttribPointer(pos,2,GL_FLOAT,false,0,vertices)
        glDrawArrays(GL_TRIANGLE_STRIP,0,4)
        glDisableVertexAttribArray(pos)
    }
    fun close() {
        if (texture!=0) glDeleteTextures(1,intArrayOf(texture),0)
        if (program!=0) glDeleteProgram(program)
        texture=0; program=0
    }
    companion object {
        fun pattern(x: Int,y: Int): IntArray {
            val line=if (x%16==0 || y%16==0) 120 else 0
            return intArrayOf((x+line).coerceAtMost(255),(y+line).coerceAtMost(255),
                if ((x/16+y/16)%2==0) 48 else 192)
        }
    }
}
