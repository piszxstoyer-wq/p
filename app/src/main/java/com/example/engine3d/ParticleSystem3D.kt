package com.example.engine3d

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.random.Random

class ParticleSystem3D(private val maxParticles: Int = 420) {

    private class Particle {
        var active = false
        var x = 0f; var y = 0f; var z = 0f
        var vx = 0f; var vy = 0f; var vz = 0f
        var r = 1f; var g = 1f; var b = 1f; var a = 1f
        var size = 24f
        var life = 0f
        var maxLife = 1f
        var gravity = 0f
    }

    private val pool = Array(maxParticles) { Particle() }
    private val floatsPerParticle = 8 // xyz + rgba + size
    private val cpuBuffer = FloatArray(maxParticles * floatsPerParticle)
    private val nativeBuffer: FloatBuffer = ByteBuffer.allocateDirect(cpuBuffer.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private var cursor = 0

    fun spawnBurst(
        x: Float, y: Float, z: Float,
        colorHex: Long,
        count: Int,
        speed: Float = 4.5f,
        size: Float = 90f,
        life: Float = 0.45f,
        gravity: Float = -5.5f
    ) {
        val rgba = Math3D.colorToRgba(colorHex, 1f)
        repeat(count) {
            val p = nextSlot()
            p.active = true
            p.x = x; p.y = y; p.z = z
            val theta = Random.nextFloat() * 6.283f
            val phi = (Random.nextFloat() - 0.35f) * 2.4f
            val spd = speed * (0.4f + Random.nextFloat() * 0.85f)
            p.vx = kotlin.math.cos(theta) * spd
            p.vy = kotlin.math.sin(phi) * spd + 1.2f
            p.vz = kotlin.math.sin(theta) * spd
            p.r = rgba[0]; p.g = rgba[1]; p.b = rgba[2]; p.a = 1f
            p.size = size * (0.7f + Random.nextFloat() * 0.6f)
            p.life = life * (0.65f + Random.nextFloat() * 0.5f)
            p.maxLife = p.life
            p.gravity = gravity
        }
    }

    fun spawnAuraWisp(x: Float, y: Float, z: Float, colorHex: Long, scale: Float = 1f) {
        val rgba = Math3D.colorToRgba(colorHex, 0.85f)
        val p = nextSlot()
        p.active = true
        p.x = x + (Random.nextFloat() - 0.5f) * 0.7f
        p.y = y + Random.nextFloat() * 0.4f
        p.z = z + (Random.nextFloat() - 0.5f) * 0.7f
        p.vx = (Random.nextFloat() - 0.5f) * 0.4f
        p.vy = 1.6f + Random.nextFloat() * 1.4f
        p.vz = (Random.nextFloat() - 0.5f) * 0.4f
        p.r = rgba[0]; p.g = rgba[1]; p.b = rgba[2]; p.a = 0.85f
        p.size = 64f * scale
        p.life = 0.55f
        p.maxLife = 0.55f
        p.gravity = 0.4f
    }

    fun spawnAmbient(colorHex: Long, rise: Boolean) {
        val rgba = Math3D.colorToRgba(colorHex, 0.7f)
        val p = nextSlot()
        p.active = true
        p.x = (Random.nextFloat() - 0.5f) * 14f
        p.y = if (rise) 0.1f else 6.5f
        p.z = (Random.nextFloat() - 0.5f) * 12f
        p.vx = (Random.nextFloat() - 0.5f) * 0.6f
        p.vy = if (rise) 0.8f + Random.nextFloat() * 1.0f else -(0.9f + Random.nextFloat() * 0.8f)
        p.vz = (Random.nextFloat() - 0.5f) * 0.6f
        p.r = rgba[0]; p.g = rgba[1]; p.b = rgba[2]; p.a = 0.75f
        p.size = 52f
        p.life = 2.4f
        p.maxLife = 2.4f
        p.gravity = 0f
    }

    private fun nextSlot(): Particle {
        val p = pool[cursor]
        cursor = (cursor + 1) % maxParticles
        return p
    }

    fun update(dt: Float) {
        for (p in pool) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.vy += p.gravity * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.a = (p.life / p.maxLife).coerceIn(0f, 1f)
        }
    }

    fun draw(shader: ShaderProgram, vpMatrix: FloatArray) {
        var count = 0
        for (p in pool) {
            if (!p.active) continue
            val idx = count * floatsPerParticle
            cpuBuffer[idx] = p.x
            cpuBuffer[idx + 1] = p.y
            cpuBuffer[idx + 2] = p.z
            cpuBuffer[idx + 3] = p.r
            cpuBuffer[idx + 4] = p.g
            cpuBuffer[idx + 5] = p.b
            cpuBuffer[idx + 6] = p.a
            cpuBuffer[idx + 7] = p.size
            count++
        }
        if (count == 0) return

        shader.use()
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uVP"), 1, false, vpMatrix, 0)
        nativeBuffer.clear()
        nativeBuffer.put(cpuBuffer, 0, count * floatsPerParticle)
        nativeBuffer.position(0)

        val stride = floatsPerParticle * 4
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDepthMask(false)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, nativeBuffer)
        nativeBuffer.position(3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, stride, nativeBuffer)
        nativeBuffer.position(7)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, nativeBuffer)

        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, count)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glDepthMask(true)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun clear() {
        for (p in pool) p.active = false
    }
}
