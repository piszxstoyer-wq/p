package com.example.engine3d

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.ElementType
import com.example.model.WeaponStyle
import kotlin.math.cos
import kotlin.math.sin

enum class SkillVfxShape {
    FIREBALL,
    SLASH_WAVE,
    PILLAR,
    CYBER_BEAM,
    SPIKE_BURST,
    DRAGON_SPIRAL,
    ORB_BARRAGE,
    SHOCKWAVE_RING
}

class ActiveSkillEffect3D {
    var active = false
    var shape = SkillVfxShape.FIREBALL
    var x = 0f
    var y = 0f
    var z = 0f
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var yawDeg = 0f
    var colorHex = 0xFFFFB800L
    var scale = 1f
    var age = 0f
    var maxAge = 0.65f
}

class SkillEffectSystem3D(private val maxEffects: Int = 28) {
    private val lock = Any()
    private val pool = Array(maxEffects) { ActiveSkillEffect3D() }
    private var cursor = 0

    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    fun spawnForSkill(
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        element: ElementType,
        weaponStyle: WeaponStyle,
        colorHex: Long,
        skillSlot: Int,
        isUlt: Boolean
    ) {
        val rad = Math.toRadians(yawDeg.toDouble())
        val dirX = sin(rad).toFloat()
        val dirZ = cos(rad).toFloat()

        val chosenShape = when {
            isUlt -> when (element) {
                ElementType.FIRE -> SkillVfxShape.DRAGON_SPIRAL
                ElementType.TECH -> SkillVfxShape.CYBER_BEAM
                ElementType.LIGHT, ElementType.DARK -> SkillVfxShape.PILLAR
                ElementType.ICE, ElementType.VOID -> SkillVfxShape.SPIKE_BURST
                ElementType.SPIRIT -> SkillVfxShape.ORB_BARRAGE
                else -> SkillVfxShape.SLASH_WAVE
            }
            skillSlot == 0 -> when (weaponStyle) {
                WeaponStyle.KATANA, WeaponStyle.PLASMA_BLADE, WeaponStyle.DARK_SCYTHE, WeaponStyle.DRAGON_FANG -> SkillVfxShape.SLASH_WAVE
                WeaponStyle.SPIRIT_ORB -> SkillVfxShape.ORB_BARRAGE
                else -> if (element == ElementType.TECH) SkillVfxShape.CYBER_BEAM else SkillVfxShape.FIREBALL
            }
            skillSlot == 1 -> when (element) {
                ElementType.ICE, ElementType.VOID, ElementType.DARK -> SkillVfxShape.SPIKE_BURST
                ElementType.LIGHT, ElementType.FIRE -> SkillVfxShape.DRAGON_SPIRAL
                ElementType.SPIRIT -> SkillVfxShape.ORB_BARRAGE
                else -> SkillVfxShape.SHOCKWAVE_RING
            }
            else -> SkillVfxShape.PILLAR
        }

        val speed = when (chosenShape) {
            SkillVfxShape.FIREBALL, SkillVfxShape.SLASH_WAVE, SkillVfxShape.ORB_BARRAGE -> 7.2f
            SkillVfxShape.CYBER_BEAM -> 3.0f
            SkillVfxShape.DRAGON_SPIRAL -> 5.4f
            SkillVfxShape.PILLAR, SkillVfxShape.SPIKE_BURST -> 2.8f
            SkillVfxShape.SHOCKWAVE_RING -> 1.8f
        }
        val spawnDist = when (chosenShape) {
            SkillVfxShape.PILLAR, SkillVfxShape.SPIKE_BURST -> 1.7f
            else -> 0.85f
        }
        val spawnY = when (chosenShape) {
            SkillVfxShape.PILLAR, SkillVfxShape.SPIKE_BURST, SkillVfxShape.SHOCKWAVE_RING -> 0.04f
            else -> y + 1.05f
        }

        synchronized(lock) {
            val e = pool[cursor]
            cursor = (cursor + 1) % maxEffects
            e.active = true
            e.shape = chosenShape
            e.x = x + dirX * spawnDist
            e.y = spawnY
            e.z = z + dirZ * spawnDist
            e.vx = dirX * speed
            e.vy = if (chosenShape == SkillVfxShape.SHOCKWAVE_RING) 1.4f else 0f
            e.vz = dirZ * speed
            e.yawDeg = yawDeg
            e.colorHex = colorHex
            e.scale = if (isUlt) 1.65f else 1.05f
            e.age = 0f
            e.maxAge = if (isUlt) 0.95f else 0.62f
        }
    }

    fun update(dt: Float) {
        synchronized(lock) {
            for (e in pool) {
                if (!e.active) continue
                e.age += dt
                if (e.age >= e.maxAge) {
                    e.active = false
                    continue
                }
                e.x += e.vx * dt
                e.y += e.vy * dt
                e.z += e.vz * dt
            }
        }
    }

    fun draw(shader: ShaderProgram, vpMatrix: FloatArray, meshes: SharedFighterMeshes) {
        synchronized(lock) {
            var anyActive = false
            for (e in pool) {
                if (e.active) {
                    anyActive = true
                    break
                }
            }
            if (!anyActive) return

            shader.use()
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            for (e in pool) {
                if (!e.active) continue
                val t = (e.age / e.maxAge).coerceIn(0f, 1f)
                val grow = sin(t * Math.PI).toFloat().coerceAtLeast(0.25f) * e.scale

                when (e.shape) {
                    SkillVfxShape.FIREBALL -> {
                        drawMesh(shader, vpMatrix, meshes.skillSphere, e.colorHex, 1.0f, e.x, e.y, e.z, e.yawDeg, t * 420f, 0f, grow * 1.15f, grow * 1.15f, grow * 1.15f)
                        drawMesh(shader, vpMatrix, meshes.skillSphere, 0xFFFFFFFF, 1.0f, e.x, e.y, e.z, e.yawDeg, 0f, 0f, grow * 0.62f, grow * 0.62f, grow * 0.62f)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 0.9f, e.x, e.y, e.z, e.yawDeg, 90f, t * 360f, grow * 0.95f, grow * 0.95f, grow * 0.95f)
                    }
                    SkillVfxShape.SLASH_WAVE -> {
                        drawMesh(shader, vpMatrix, meshes.skillCrescent, e.colorHex, 1.0f, e.x, e.y, e.z, e.yawDeg + 20f, 18f, -15f, grow * 1.2f, grow * 1.2f, grow * 1.2f)
                        drawMesh(shader, vpMatrix, meshes.skillCrescent, 0xFFFFFFFF, 1.0f, e.x, e.y, e.z, e.yawDeg - 160f, -18f, 15f, grow * 1.1f, grow * 1.1f, grow * 1.1f)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 0.9f, e.x, e.y, e.z, e.yawDeg, 78f, t * 320f, grow * 0.85f, grow * 0.85f, grow * 0.85f)
                    }
                    SkillVfxShape.PILLAR -> {
                        val hScale = (1f + t * 0.85f) * e.scale
                        val wScale = (1f - t * 0.35f) * e.scale
                        drawMesh(shader, vpMatrix, meshes.skillPillar, e.colorHex, 1.0f, e.x, e.y, e.z, t * 220f, 0f, 0f, wScale, hScale, wScale)
                        drawMesh(shader, vpMatrix, meshes.skillPillar, 0xFFFFFFFF, 1.0f, e.x, e.y, e.z, -t * 220f, 0f, 0f, wScale * 0.48f, hScale * 1.05f, wScale * 0.48f)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 0.95f, e.x, 0.05f, e.z, t * 140f, 0f, 0f, (0.7f + t * 1.4f) * e.scale, 1.2f, (0.7f + t * 1.4f) * e.scale)
                    }
                    SkillVfxShape.CYBER_BEAM -> {
                        drawMesh(shader, vpMatrix, meshes.skillBeam, e.colorHex, 1.0f, e.x, e.y, e.z, e.yawDeg, 90f, 0f, grow * 0.85f, 1.35f * e.scale, grow * 0.85f)
                        drawMesh(shader, vpMatrix, meshes.skillBeam, 0xFFFFFFFF, 1.0f, e.x, e.y, e.z, e.yawDeg, 90f, 0f, grow * 0.42f, 1.42f * e.scale, grow * 0.42f)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 0.95f, e.x, e.y, e.z, e.yawDeg, 90f, t * 480f, grow * 0.75f, grow * 0.75f, grow * 0.75f)
                    }
                    SkillVfxShape.SPIKE_BURST -> {
                        val rad = Math.toRadians(e.yawDeg.toDouble())
                        val dx = sin(rad).toFloat()
                        val dz = cos(rad).toFloat()
                        for (i in 0..2) {
                            val dist = (i - 1) * 0.75f
                            val s = (1.1f - i * 0.12f) * grow
                            drawMesh(shader, vpMatrix, meshes.skillCrystal, if (i == 1) 0xFFFFFFFF else e.colorHex, 0.95f, e.x + dx * dist, e.y, e.z + dz * dist, e.yawDeg + i * 35f, (i - 1) * 14f, 0f, s, s * 1.25f, s)
                        }
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 0.9f, e.x, 0.05f, e.z, 0f, 0f, 0f, (0.8f + t) * e.scale, 1f, (0.8f + t) * e.scale)
                    }
                    SkillVfxShape.DRAGON_SPIRAL -> {
                        drawMesh(shader, vpMatrix, meshes.skillSphere, e.colorHex, 1.0f, e.x, e.y, e.z, e.yawDeg, 0f, 0f, grow * 1.1f, grow * 1.1f, grow * 1.1f)
                        drawMesh(shader, vpMatrix, meshes.skillCrystal, 0xFFFFFFFF, 1.0f, e.x, e.y, e.z, e.yawDeg, 82f, t * 540f, grow * 0.9f, grow * 1.15f, grow * 0.9f)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 1.0f, e.x, e.y, e.z, e.yawDeg + t * 280f, 45f, 35f, grow * 1.15f, grow * 1.15f, grow * 1.15f)
                    }
                    SkillVfxShape.ORB_BARRAGE -> {
                        for (i in 0..2) {
                            val ang = Math.toRadians((t * 540f + i * 120f).toDouble())
                            val ox = cos(ang).toFloat() * 0.42f
                            val oy = sin(ang).toFloat() * 0.42f
                            drawMesh(shader, vpMatrix, meshes.skillSphere, if (i == 0) 0xFFFFFFFF else e.colorHex, 1.0f, e.x + ox, e.y + oy, e.z, 0f, 0f, 0f, grow * 0.62f, grow * 0.62f, grow * 0.62f)
                        }
                    }
                    SkillVfxShape.SHOCKWAVE_RING -> {
                        val ringScale = (0.7f + t * 1.7f) * e.scale
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, e.colorHex, 1.0f, e.x, e.y, e.z, t * 200f, 15f, 0f, ringScale, 1.3f, ringScale)
                        drawMesh(shader, vpMatrix, meshes.skillShockRing, 0xFFFFFFFF, 1.0f, e.x, e.y + 0.12f, e.z, -t * 200f, -15f, 0f, ringScale * 0.72f, 1.2f, ringScale * 0.72f)
                    }
                }
            }
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }
    }

    private fun drawMesh(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        mesh: Mesh3D,
        colorHex: Long,
        emissive: Float,
        x: Float, y: Float, z: Float,
        ry: Float, rx: Float, rz: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(model, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(model, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(model, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)

        GLES30.glUniformMatrix4fv(shader.uniformLocation("uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uMVP"), 1, false, mvp, 0)
        val rgba = Math3D.colorToRgba(colorHex)
        GLES30.glUniform4fv(shader.uniformLocation("uColor"), 1, rgba, 0)
        GLES30.glUniform1f(shader.uniformLocation("uEmissive"), emissive)
        GLES30.glUniform1f(shader.uniformLocation("uOutlineWidth"), 0f)
        GLES30.glUniform1f(shader.uniformLocation("uIsOutline"), 0f)
        mesh.draw()
    }

    fun clear() {
        synchronized(lock) {
            for (e in pool) e.active = false
        }
    }
}
