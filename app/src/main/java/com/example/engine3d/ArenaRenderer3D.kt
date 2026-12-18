package com.example.engine3d

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.ArenaDef
import com.example.model.ArenaThemeType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

class ArenaRenderer3D {
    private val floorBase = MeshBuilder.createDisc(7.4f, 0.45f, 32)
    private val innerFloorDisc = MeshBuilder.createDisc(4.4f, 0.02f, 28)
    private val worldGroundDisc = MeshBuilder.createDisc(56f, 0.5f, 36)
    private val horizonRing = MeshBuilder.createRing(22f, 24.5f, 0.08f, 36)
    private val outerRing = MeshBuilder.createRing(6.85f, 7.25f, 0.14f, 32)
    private val centerRing = MeshBuilder.createRing(1.8f, 2.05f, 0.04f, 28)
    private val pillarMesh = MeshBuilder.createTaperedBox(0.58f, 0.58f, 0.72f, 0.72f, 4.6f, 0f)
    private val mountainCone = MeshBuilder.createSpike(5.5f, 11.5f, 6)
    private val spireMesh = MeshBuilder.createSpike(0.65f, 4.8f, 6)
    private val monolithMesh = MeshBuilder.createTaperedBox(0.85f, 0.45f, 0.65f, 0.35f, 3.8f, 0f)
    private val treeCanopy = MeshBuilder.createSphere(1.5f, 6, 8)
    private val lanternOrb = MeshBuilder.createSphere(0.32f, 6, 8)
    private val beamColumn = MeshBuilder.createTaperedBox(1.2f, 1.2f, 1.2f, 1.2f, 0.08f, 0f)
    private val rimPost = MeshBuilder.createTaperedBox(0.18f, 0.18f, 0.24f, 0.24f, 0.65f, 0f)
    private val throneWing = MeshBuilder.createWingBlade(0.92f, 0.56f)

    private val mStack = MatrixStack()
    private val mvp = FloatArray(16)

    private val skyVao: Int
    private val skyVbo: Int

    init {
        val skyVerts = floatArrayOf(
            -1f, -1f, 1f, -1f, 1f, 1f,
            -1f, -1f, 1f, 1f, -1f, 1f
        )
        val buf: FloatBuffer = ByteBuffer.allocateDirect(skyVerts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(skyVerts)
                position(0)
            }
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        skyVao = vaos[0]
        skyVbo = vbos[0]

        GLES30.glBindVertexArray(skyVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, skyVerts.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, 0)
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun drawSky(skyShader: ShaderProgram, arena: ArenaDef, timeSec: Float) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(false)

        skyShader.use()
        GLES30.glUniform4fv(skyShader.uniformLocation("uTopColor"), 1, Math3D.colorToRgba(arena.skyTopColor, 1f), 0)
        GLES30.glUniform4fv(skyShader.uniformLocation("uBottomColor"), 1, Math3D.colorToRgba(arena.skyBottomColor, 1f), 0)
        GLES30.glUniform4fv(skyShader.uniformLocation("uAccentGlow"), 1, Math3D.colorToRgba(arena.glowColor, 1f), 0)
        GLES30.glUniform1f(skyShader.uniformLocation("uTime"), timeSec)

        GLES30.glBindVertexArray(skyVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glBindVertexArray(0)

        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    fun drawArena(
        celShader: ShaderProgram,
        vpMatrix: FloatArray,
        cameraPos: FloatArray,
        lightDir: FloatArray,
        arena: ArenaDef,
        timeSec: Float
    ) {
        celShader.use()
        GLES30.glUniform3fv(celShader.uniformLocation("uLightDir"), 1, lightDir, 0)
        GLES30.glUniform3fv(celShader.uniformLocation("uCameraPos"), 1, cameraPos, 0)
        GLES30.glUniform4fv(celShader.uniformLocation("uRimColor"), 1, Math3D.colorToRgba(arena.glowColor, 1f), 0)

        // 1. Vast surrounding terrain/ocean/cloud floor so horizon never falls into black emptiness
        mStack.reset()
        mStack.translate(0f, -1.8f, 0f)
        drawMesh(celShader, vpMatrix, worldGroundDisc, arena.skyBottomColor, 0.22f)

        mStack.reset()
        mStack.translate(0f, -1.72f, 0f)
        mStack.rotateY(-timeSec * 4f)
        drawMesh(celShader, vpMatrix, horizonRing, arena.glowColor, 0.55f)

        // 2. Main fighting floor platform + inner detail disc
        mStack.reset()
        drawMesh(celShader, vpMatrix, floorBase, arena.floorPrimaryColor, 0.12f)

        mStack.reset()
        mStack.translate(0f, 0.008f, 0f)
        drawMesh(celShader, vpMatrix, innerFloorDisc, arena.pillarColor, 0.18f)

        // Boundary ring (wall impact visual indicator) + rim beacons
        mStack.reset()
        mStack.translate(0f, 0.015f, 0f)
        drawMesh(celShader, vpMatrix, outerRing, arena.floorAccentColor, 0.72f)

        for (i in 0 until 16) {
            val ang = i * 22.5f
            val rad = Math.toRadians(ang.toDouble())
            mStack.reset()
            mStack.translate(cos(rad).toFloat() * 7.05f, 0.02f, sin(rad).toFloat() * 7.05f)
            mStack.rotateY(-ang)
            drawMesh(celShader, vpMatrix, rimPost, arena.floorAccentColor, 0.45f)
        }

        // Inner medallion ring
        mStack.reset()
        mStack.translate(0f, 0.022f, 0f)
        mStack.rotateY(timeSec * 12f)
        drawMesh(celShader, vpMatrix, centerRing, arena.glowColor, 0.85f)

        // 3. Distant 3D Horizon Skyline / Mountains / Floating Islands (14 landmarks around perimeter)
        val distantCount = 14
        for (i in 0 until distantCount) {
            val ang = i * (360f / distantCount)
            val rad = Math.toRadians(ang.toDouble())
            val dist = 23f + (i % 3) * 4.5f
            val dx = cos(rad).toFloat() * dist
            val dz = sin(rad).toFloat() * dist

            when (arena.themeType) {
                ArenaThemeType.CYBER_CITY -> {
                    val hScale = 2.6f + (i % 4) * 1.15f
                    mStack.reset()
                    mStack.translate(dx, -2.0f, dz)
                    mStack.rotateY(-ang)
                    mStack.scale(3.2f, hScale, 3.2f)
                    drawMesh(celShader, vpMatrix, monolithMesh, arena.pillarColor, 0.25f)
                    mStack.translate(0f, 3.82f, 0f)
                    mStack.scale(1.06f, 1.4f, 1.06f)
                    drawMesh(celShader, vpMatrix, beamColumn, arena.glowColor, 1.0f)
                }
                ArenaThemeType.SKY_ISLAND, ArenaThemeType.SPIRIT_WORLD, ArenaThemeType.FINAL_DIMENSION -> {
                    val floatY = -0.8f + (i % 3) * 1.8f + sin(timeSec * 1.1f + i) * 0.45f
                    mStack.reset()
                    mStack.translate(dx, floatY, dz)
                    mStack.scale(0.65f, 0.9f, 0.65f)
                    drawMesh(celShader, vpMatrix, floorBase, arena.pillarColor, 0.35f)
                    mStack.translate(0f, 0.1f, 0f)
                    mStack.scale(0.45f, 0.55f, 0.45f)
                    drawMesh(celShader, vpMatrix, mountainCone, arena.glowColor, 0.55f)
                }
                ArenaThemeType.ICE_PALACE -> {
                    mStack.reset()
                    mStack.translate(dx, -2.0f, dz)
                    mStack.rotateY(ang)
                    mStack.scale(0.85f, 0.95f + (i % 3) * 0.35f, 0.85f)
                    drawMesh(celShader, vpMatrix, mountainCone, 0xFF7DD3FC, 0.45f)
                }
                else -> {
                    mStack.reset()
                    mStack.translate(dx, -2.2f, dz)
                    mStack.rotateY(ang * 1.5f)
                    val s = 0.85f + (i % 3) * 0.32f
                    mStack.scale(s * 1.25f, s, s * 1.25f)
                    drawMesh(celShader, vpMatrix, mountainCone, arena.pillarColor, 0.18f)
                }
            }
        }

        // 4. Midground 3D Arena Props around the platform perimeter
        val propCount = 8
        for (i in 0 until propCount) {
            val angle = i * (360f / propCount) + 22.5f
            val rad = Math.toRadians(angle.toDouble())
            val dist = if (arena.themeType == ArenaThemeType.CYBER_CITY) 10.2f else 8.8f
            val px = cos(rad).toFloat() * dist
            val pz = sin(rad).toFloat() * dist

            when (arena.themeType) {
                ArenaThemeType.DRAGON_TEMPLE -> {
                    mStack.reset()
                    mStack.translate(px, -0.4f, pz)
                    mStack.rotateY(-angle)
                    drawMesh(celShader, vpMatrix, pillarMesh, arena.pillarColor, 0.2f)
                    mStack.translate(0f, 4.65f, 0f)
                    drawMesh(celShader, vpMatrix, lanternOrb, 0xFFFF6B00, 1.0f)
                }
                ArenaThemeType.DEMON_CASTLE -> {
                    mStack.reset()
                    mStack.translate(px, -0.4f, pz)
                    drawMesh(celShader, vpMatrix, spireMesh, arena.pillarColor, 0.25f)
                    mStack.translate(0f, 2.3f + sin(timeSec * 2f + i) * 0.25f, 0f)
                    drawMesh(celShader, vpMatrix, lanternOrb, 0xFFFF3358, 0.95f)
                }
                ArenaThemeType.SKY_ISLAND -> {
                    mStack.reset()
                    mStack.translate(px, -1.2f + sin(timeSec * 1.4f + i) * 0.35f, pz)
                    mStack.scale(1.4f, 0.7f, 1.4f)
                    drawMesh(celShader, vpMatrix, floorBase, arena.pillarColor, 0.28f)
                    mStack.scale(0.6f, 1.2f, 0.6f)
                    drawMesh(celShader, vpMatrix, pillarMesh, 0xFFF8FAFC, 0.45f)
                }
                ArenaThemeType.CYBER_CITY -> {
                    mStack.reset()
                    mStack.translate(px, -2.5f, pz)
                    mStack.scale(1.6f, 2.2f + (i % 3) * 0.55f, 1.6f)
                    drawMesh(celShader, vpMatrix, monolithMesh, 0xFF1E293B, 0.2f)
                    mStack.translate(0f, 3.6f, 0f)
                    mStack.scale(1.05f, 1f, 1.05f)
                    drawMesh(celShader, vpMatrix, beamColumn, arena.glowColor, 1.0f)
                }
                ArenaThemeType.ANCIENT_FOREST -> {
                    mStack.reset()
                    mStack.translate(px, -0.4f, pz)
                    drawMesh(celShader, vpMatrix, pillarMesh, arena.pillarColor, 0.12f)
                    mStack.translate(0f, 4.9f, 0f)
                    drawMesh(celShader, vpMatrix, treeCanopy, 0xFF22C55E, 0.28f)
                }
                ArenaThemeType.VOLCANO_ARENA -> {
                    mStack.reset()
                    mStack.translate(px, -0.4f, pz)
                    mStack.rotateZ((i % 2 * 2 - 1) * 14f)
                    drawMesh(celShader, vpMatrix, spireMesh, 0xFF44403C, 0.2f)
                    mStack.translate(0f, 0.6f, 0f)
                    drawMesh(celShader, vpMatrix, lanternOrb, 0xFFF97316, 1.0f)
                }
                ArenaThemeType.ICE_PALACE -> {
                    mStack.reset()
                    mStack.translate(px, -0.3f, pz)
                    mStack.rotateY(angle * 2f)
                    drawMesh(celShader, vpMatrix, spireMesh, 0xFFBAE6FD, 0.62f)
                }
                ArenaThemeType.COLISEUM -> {
                    mStack.reset()
                    mStack.translate(px, -0.4f, pz)
                    drawMesh(celShader, vpMatrix, pillarMesh, arena.pillarColor, 0.22f)
                    mStack.translate(0f, 4.6f, 0f)
                    mStack.scale(1.3f, 0.45f, 0.8f)
                    drawMesh(celShader, vpMatrix, monolithMesh, arena.floorAccentColor, 0.42f)
                }
                ArenaThemeType.SPIRIT_WORLD -> {
                    mStack.reset()
                    mStack.translate(px, 1.8f + sin(timeSec * 1.8f + i) * 0.45f, pz)
                    drawMesh(celShader, vpMatrix, lanternOrb, 0xFFE879F9, 1.0f)
                    mStack.translate(0f, -1.8f, 0f)
                    mStack.scale(0.5f, 0.6f, 0.5f)
                    drawMesh(celShader, vpMatrix, pillarMesh, 0xFF6D28D9, 0.35f)
                }
                ArenaThemeType.FINAL_DIMENSION -> {
                    mStack.reset()
                    mStack.translate(px, 0.5f + sin(timeSec * 2.2f + i) * 0.6f, pz)
                    mStack.rotateY(timeSec * 25f + angle)
                    mStack.rotateX(18f)
                    drawMesh(celShader, vpMatrix, monolithMesh, 0xFF312E81, 0.55f)
                }
            }
        }
    }

    /**
     * Renders the glowing 3D "Tahta Dunia" (World Throne of the 8 Races) with stepped dais,
     * dragon-wing backrest, floating Crown Core, and 8 octagonal race pillars that ignite to the music beats.
     */
    fun drawWorldThroneAndRacePillars(
        celShader: ShaderProgram,
        vpMatrix: FloatArray,
        cameraPos: FloatArray,
        lightDir: FloatArray,
        timeSec: Float,
        throneX: Float,
        throneZ: Float,
        awakenProgress: Float,
        litPillars: Int,
        throneGlowHex: Long = 0xFFFFB800
    ) {
        celShader.use()
        GLES30.glUniform3fv(celShader.uniformLocation("uLightDir"), 1, lightDir, 0)
        GLES30.glUniform3fv(celShader.uniformLocation("uCameraPos"), 1, cameraPos, 0)
        GLES30.glUniform4fv(celShader.uniformLocation("uRimColor"), 1, Math3D.colorToRgba(throneGlowHex, 1f), 0)

        // Stepped Throne Dais
        mStack.reset()
        mStack.translate(throneX, 0.04f, throneZ)
        mStack.scale(0.32f, 0.55f, 0.32f)
        drawMesh(celShader, vpMatrix, floorBase, 0xFF1E293B, 0.22f)

        mStack.reset()
        mStack.translate(throneX, 0.22f, throneZ)
        mStack.scale(0.22f, 0.45f, 0.22f)
        drawMesh(celShader, vpMatrix, floorBase, 0xFF334155, 0.35f)

        // Glowing dais magic ring
        mStack.reset()
        mStack.translate(throneX, 0.36f, throneZ)
        mStack.rotateY(timeSec * 36f)
        mStack.scale(1.1f, 1.0f, 1.1f)
        drawMesh(celShader, vpMatrix, centerRing, throneGlowHex, 0.75f + awakenProgress * 0.25f)

        // Throne Seat & High Jagged Backrest
        mStack.reset()
        mStack.translate(throneX, 0.45f, throneZ)
        mStack.scale(1.25f, 0.22f, 1.05f)
        drawMesh(celShader, vpMatrix, monolithMesh, 0xFF0F172A, 0.3f)

        // Main Throne Crown Backplate
        mStack.reset()
        mStack.translate(throneX, 0.45f, throneZ - 0.52f)
        mStack.scale(1.35f, 0.75f, 0.7f)
        drawMesh(celShader, vpMatrix, monolithMesh, 0xFF1E1B4B, 0.35f)

        // Twin Dragon-Horn / Wing Spires flanking the Throne
        for (side in floatArrayOf(-1f, 1f)) {
            mStack.reset()
            mStack.translate(throneX + side * 0.78f, 0.42f, throneZ - 0.32f)
            mStack.rotateZ(-side * 16f)
            mStack.scale(0.65f, 0.68f, 0.65f)
            drawMesh(celShader, vpMatrix, spireMesh, throneGlowHex, 0.85f)

            mStack.reset()
            mStack.translate(throneX + side * 0.62f, 1.75f, throneZ - 0.55f)
            mStack.rotateY(side * 18f)
            mStack.rotateZ(side * 22f)
            mStack.scale(1.45f, 1.45f, 1.0f)
            drawMesh(celShader, vpMatrix, throneWing, throneGlowHex, 0.65f + awakenProgress * 0.35f)
        }

        // Hovering Crown Core Orb + Vertical Beacon when awakened
        val orbY = 2.45f + sin(timeSec * 3.2f) * 0.14f
        mStack.reset()
        mStack.translate(throneX, orbY, throneZ - 0.2f)
        mStack.rotateY(timeSec * 95f)
        val orbScale = 1.15f + awakenProgress * 0.85f
        mStack.scale(orbScale, orbScale, orbScale)
        drawMesh(celShader, vpMatrix, lanternOrb, if (awakenProgress > 0.7f) 0xFFFFFFFF else throneGlowHex, 1.0f)

        if (awakenProgress > 0.15f) {
            mStack.reset()
            mStack.translate(throneX, 0.6f, throneZ - 0.2f)
            mStack.scale(0.32f + awakenProgress * 0.24f, 65f * awakenProgress, 0.32f + awakenProgress * 0.24f)
            drawMesh(celShader, vpMatrix, beamColumn, throneGlowHex, 0.95f)
        }

        // 8 Elemental Pillars representing the 8 Races around the Throne
        val raceColors = longArrayOf(
            0xFF38BDF8, // Manusia
            0xFFF97316, // Buas
            0xFFEF4444, // Naga
            0xFFA855F7, // Iblis
            0xFFFDE047, // Malaikat
            0xFF14B8A6, // Roh
            0xFF00E5FF, // Siber
            0xFFEC4899  // Monster
        )
        for (i in 0 until 8) {
            val ang = i * 45f + 22.5f
            val rad = Math.toRadians(ang.toDouble())
            val px = throneX + cos(rad).toFloat() * 5.2f
            val pz = throneZ + sin(rad).toFloat() * 5.2f
            val isLit = i < litPillars
            val pColor = if (isLit) raceColors[i] else 0xFF1E293B
            val emissive = if (isLit) 0.92f else 0.15f

            mStack.reset()
            mStack.translate(px, 0.0f, pz)
            mStack.scale(0.75f, 0.78f, 0.75f)
            drawMesh(celShader, vpMatrix, pillarMesh, pColor, if (isLit) 0.42f else 0.12f)

            mStack.reset()
            mStack.translate(px, 3.85f + sin(timeSec * 2.5f + i) * 0.15f, pz)
            mStack.scale(if (isLit) 1.35f else 0.75f, if (isLit) 1.35f else 0.75f, if (isLit) 1.35f else 0.75f)
            drawMesh(celShader, vpMatrix, lanternOrb, pColor, emissive)

            if (isLit) {
                mStack.reset()
                mStack.translate(px, 0.2f, pz)
                mStack.scale(0.16f, 48f, 0.16f)
                drawMesh(celShader, vpMatrix, beamColumn, raceColors[i], 0.95f)
            }
        }
    }

    private fun drawMesh(shader: ShaderProgram, vpMatrix: FloatArray, mesh: Mesh3D, colorHex: Long, emissive: Float) {
        val model = mStack.current
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uMVP"), 1, false, mvp, 0)
        GLES30.glUniform4fv(shader.uniformLocation("uColor"), 1, Math3D.colorToRgba(colorHex, 1f), 0)
        GLES30.glUniform1f(shader.uniformLocation("uEmissive"), emissive)
        GLES30.glUniform1f(shader.uniformLocation("uOutlineWidth"), 0f)
        GLES30.glUniform1f(shader.uniformLocation("uIsOutline"), 0f)
        mesh.draw()
    }
}
