package com.example.engine3d

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSource: String, fragmentSource: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        programId = GLES30.glCreateProgram().also { prog ->
            GLES30.glAttachShader(prog, vs)
            GLES30.glAttachShader(prog, fs)
            GLES30.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                Log.e("ShaderProgram", "Link error: ${GLES30.glGetProgramInfoLog(prog)}")
            }
            GLES30.glDeleteShader(vs)
            GLES30.glDeleteShader(fs)
        }
    }

    fun use() = GLES30.glUseProgram(programId)

    fun uniformLocation(name: String): Int = GLES30.glGetUniformLocation(programId, name)

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Compile error: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        const val CEL_VERTEX = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform float uOutlineWidth;
            out vec3 vNormal;
            out vec3 vWorldPos;
            void main() {
                vec3 pos = aPosition + aNormal * uOutlineWidth;
                vec4 world = uModel * vec4(pos, 1.0);
                vWorldPos = world.xyz;
                vNormal = mat3(uModel) * aNormal;
                gl_Position = uMVP * vec4(pos, 1.0);
            }
        """

        const val CEL_FRAGMENT = """#version 300 es
            precision mediump float;
            in vec3 vNormal;
            in vec3 vWorldPos;
            uniform vec4 uColor;
            uniform vec4 uRimColor;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uEmissive;
            uniform float uIsOutline;
            out vec4 fragColor;
            void main() {
                if (uIsOutline > 0.5) {
                    fragColor = vec4(0.03, 0.04, 0.07, uColor.a);
                    return;
                }
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                float ndotl = dot(N, L);
                // Crisp 3-band anime cel shading with brighter shadow bounce
                float band = ndotl > 0.40 ? 1.04 : (ndotl > -0.15 ? 0.78 : 0.56);
                float rim = pow(clamp(1.0 - max(dot(N, V), 0.0), 0.0, 1.0), 2.5);
                vec3 baseRgb = uColor.rgb * (band + uEmissive * 0.80);
                vec3 finalRgb = baseRgb + uRimColor.rgb * rim * (0.50 + uEmissive * 0.65);
                fragColor = vec4(clamp(finalRgb, 0.0, 1.5), uColor.a);
            }
        """

        const val PARTICLE_VERTEX = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec4 aColor;
            layout(location = 2) in float aSize;
            uniform mat4 uVP;
            out vec4 vColor;
            void main() {
                vColor = aColor;
                gl_Position = uVP * vec4(aPosition, 1.0);
                gl_PointSize = clamp(aSize / max(gl_Position.w, 0.5), 2.0, 64.0);
            }
        """

        const val PARTICLE_FRAGMENT = """#version 300 es
            precision mediump float;
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                float d = length(c) * 2.0;
                if (d > 1.0) discard;
                float glow = pow(1.0 - d, 1.8);
                fragColor = vec4(vColor.rgb * (1.2 + glow * 0.8), vColor.a * glow);
            }
        """

        const val SKY_VERTEX = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.9995, 1.0);
            }
        """

        const val SKY_FRAGMENT = """#version 300 es
            precision mediump float;
            in vec2 vUv;
            uniform vec4 uTopColor;
            uniform vec4 uBottomColor;
            uniform vec4 uAccentGlow;
            uniform float uTime;
            out vec4 fragColor;
            void main() {
                float h = clamp(vUv.y, 0.0, 1.0);
                vec3 sky = mix(uBottomColor.rgb, uTopColor.rgb, pow(h, 0.78));

                // Horizon atmospheric light band
                float horizonGlow = exp(-abs(vUv.y - 0.30) * 5.2);
                sky += uAccentGlow.rgb * horizonGlow * 0.42;

                // Anime celestial sun / moon orb
                vec2 sunPos = vec2(0.72, 0.72);
                float sunDist = length((vUv - sunPos) * vec2(1.77, 1.0));
                float sunDisc = smoothstep(0.11, 0.085, sunDist);
                float sunHalo = exp(-sunDist * 6.5) * 0.65;
                sky += mix(uAccentGlow.rgb, vec3(1.0, 0.98, 0.90), 0.7) * (sunDisc * 0.9 + sunHalo);

                // Scrolling layered clouds / nebula ribbons
                float c1 = sin(vUv.x * 6.5 + uTime * 0.22) * cos(vUv.y * 9.0 - uTime * 0.08);
                float c2 = sin(vUv.x * 13.0 - uTime * 0.35 + vUv.y * 5.0);
                float cloudMask = smoothstep(0.15, 0.85, 0.5 + 0.32 * c1 + 0.22 * c2) * smoothstep(0.20, 0.85, vUv.y);
                sky = mix(sky, mix(uBottomColor.rgb, vec3(1.0), 0.35), cloudMask * 0.26);

                // Subtle upper sky sparkles
                float starGrid = sin(vUv.x * 140.0) * sin(vUv.y * 95.0);
                float star = smoothstep(0.985, 1.0, starGrid) * smoothstep(0.48, 0.92, vUv.y);
                sky += vec3(0.9, 0.95, 1.0) * star * (0.55 + 0.45 * sin(uTime * 3.0 + vUv.x * 40.0));

                fragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
            }
        """
    }
}
