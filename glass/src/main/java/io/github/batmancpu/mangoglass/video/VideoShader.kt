package io.github.batmancpu.mangoglass.video

/** GLES 2 shader for 2D or external OES sources. The host owns texture and surface lifetime. */
object VideoShader {
    const val vertex = """
        attribute vec2 aPosition;
        void main() { gl_Position=vec4(aPosition,0.0,1.0); }
    """
    fun fragment(external: Boolean): String {
        val header=if (external) "#extension GL_OES_EGL_image_external : require\n" else ""
        val sampler=if (external) "samplerExternalOES" else "sampler2D"
        return header + """
            precision highp float;
            uniform ${sampler} uTexture;
            uniform mat3 uUv;
            uniform vec2 uViewport;
            uniform vec2 uOrigin;
            uniform vec4 uDisplay;
            uniform vec4 uClip;
            uniform vec4 uLens;
            uniform float uRadius;
            uniform float uStrength;
            uniform float uOpacity;
            bool inside(vec2 p,vec4 r) {
                return p.x>=r.x && p.y>=r.y && p.x<=r.z && p.y<=r.w;
            }
            void main() {
                vec2 p=uOrigin+vec2(gl_FragCoord.x,uViewport.y-gl_FragCoord.y);
                if (!inside(p,uClip) || !inside(p,uDisplay)) discard;
                vec2 halfSize=(uLens.zw-uLens.xy)*0.5;
                vec2 delta=p-(uLens.xy+uLens.zw)*0.5;
                float r=clamp(uRadius,0.0,min(halfSize.x,halfSize.y));
                vec2 box=abs(delta)-halfSize+r;
                vec2 outer=max(box,vec2(0.0));
                float len=length(outer);
                float d=len+min(max(box.x,box.y),0.0)-r;
                if (d<0.0) {
                    vec2 n;
                    if (len>0.001) n=outer/len*sign(delta);
                    else if (box.x>box.y) n=vec2(sign(delta.x),0.0);
                    else n=vec2(0.0,sign(delta.y));
                    float size=min(halfSize.x,halfSize.y);
                    float t=clamp(-d/max(1.0,size*0.35),0.0,1.0);
                    p-=n*(4.0*t*(1.0-t)*size*uStrength);
                }
                vec3 uv=uUv*vec3(p,1.0);
                if (abs(uv.z)<0.000001) discard;
                vec4 color=texture2D(uTexture,uv.xy/uv.z);
                gl_FragColor=vec4(color.rgb,color.a*uOpacity);
            }
        """.trimIndent()
    }
    fun strength(packet: VideoPosePacket) = .09f+(packet.role.displacement-.09f)*packet.light
}
