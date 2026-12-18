package com.example.engine3d

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Mesh3D(vertices: FloatArray) {
    private val vaoId: Int
    private val vboId: Int
    val vertexCount: Int = vertices.size / 6

    init {
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]

        val buffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buffer, GLES30.GL_STATIC_DRAW)

        val stride = 6 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
        GLES30.glBindVertexArray(0)
    }
}

object MeshBuilder {

    private fun addTri(list: MutableList<Float>, p1: FloatArray, p2: FloatArray, p3: FloatArray) {
        val ux = p2[0] - p1[0]; val uy = p2[1] - p1[1]; val uz = p2[2] - p1[2]
        val vx = p3[0] - p1[0]; val vy = p3[1] - p1[1]; val vz = p3[2] - p1[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        for (p in arrayOf(p1, p2, p3)) {
            list.add(p[0]); list.add(p[1]); list.add(p[2])
            list.add(nx); list.add(ny); list.add(nz)
        }
    }

    private fun addQuad(list: MutableList<Float>, p1: FloatArray, p2: FloatArray, p3: FloatArray, p4: FloatArray) {
        addTri(list, p1, p2, p3)
        addTri(list, p1, p3, p4)
    }

    /** Tapered 3D box (can form stylized anime torso, limbs, armor plates, blades). */
    fun createTaperedBox(
        topW: Float, topD: Float,
        botW: Float, botD: Float,
        height: Float,
        yOffset: Float = 0f
    ): Mesh3D {
        val list = ArrayList<Float>(36 * 6)
        val tw = topW * 0.5f; val td = topD * 0.5f
        val bw = botW * 0.5f; val bd = botD * 0.5f
        val y0 = yOffset; val y1 = yOffset + height

        val b0 = floatArrayOf(-bw, y0, bd)
        val b1 = floatArrayOf(bw, y0, bd)
        val b2 = floatArrayOf(bw, y0, -bd)
        val b3 = floatArrayOf(-bw, y0, -bd)

        val t0 = floatArrayOf(-tw, y1, td)
        val t1 = floatArrayOf(tw, y1, td)
        val t2 = floatArrayOf(tw, y1, -td)
        val t3 = floatArrayOf(-tw, y1, -td)

        addQuad(list, b0, b1, t1, t0) // front
        addQuad(list, b1, b2, t2, t1) // right
        addQuad(list, b2, b3, t3, t2) // back
        addQuad(list, b3, b0, t0, t3) // left
        addQuad(list, t0, t1, t2, t3) // top
        addQuad(list, b3, b2, b1, b0) // bottom

        return Mesh3D(list.toFloatArray())
    }

    /** Faceted stylized 3D sphere / head / orb. */
    fun createSphere(radius: Float, stacks: Int = 8, slices: Int = 10): Mesh3D {
        val list = ArrayList<Float>()
        for (i in 0 until stacks) {
            val lat0 = Math.PI * (-0.5 + i.toDouble() / stacks)
            val z0 = sin(lat0).toFloat() * radius
            val r0 = cos(lat0).toFloat() * radius

            val lat1 = Math.PI * (-0.5 + (i + 1).toDouble() / stacks)
            val z1 = sin(lat1).toFloat() * radius
            val r1 = cos(lat1).toFloat() * radius

            for (j in 0 until slices) {
                val lng0 = 2 * Math.PI * j.toDouble() / slices
                val x0 = cos(lng0).toFloat(); val y0 = sin(lng0).toFloat()
                val lng1 = 2 * Math.PI * (j + 1).toDouble() / slices
                val x1 = cos(lng1).toFloat(); val y1 = sin(lng1).toFloat()

                val p1 = floatArrayOf(x0 * r0, z0, y0 * r0)
                val p2 = floatArrayOf(x1 * r0, z0, y1 * r0)
                val p3 = floatArrayOf(x1 * r1, z1, y1 * r1)
                val p4 = floatArrayOf(x0 * r1, z1, y0 * r1)
                addQuad(list, p1, p2, p3, p4)
            }
        }
        return Mesh3D(list.toFloatArray())
    }

    /** 3D Pyramid/Cone spike for anime hair, horns, dragon spikes, claws, spears. */
    fun createSpike(baseRadius: Float, height: Float, sides: Int = 5): Mesh3D {
        val list = ArrayList<Float>()
        val tip = floatArrayOf(0f, height, 0f)
        val center = floatArrayOf(0f, 0f, 0f)
        for (i in 0 until sides) {
            val a0 = 2.0 * Math.PI * i / sides
            val a1 = 2.0 * Math.PI * (i + 1) / sides
            val p0 = floatArrayOf(cos(a0).toFloat() * baseRadius, 0f, sin(a0).toFloat() * baseRadius)
            val p1 = floatArrayOf(cos(a1).toFloat() * baseRadius, 0f, sin(a1).toFloat() * baseRadius)
            addTri(list, p0, p1, tip)
            addTri(list, p1, p0, center)
        }
        return Mesh3D(list.toFloatArray())
    }

    /** 3D Octagonal Arena Ring / Floor Disc. */
    fun createDisc(radius: Float, thickness: Float, sides: Int = 24): Mesh3D {
        val list = ArrayList<Float>()
        val topC = floatArrayOf(0f, 0f, 0f)
        val botC = floatArrayOf(0f, -thickness, 0f)
        for (i in 0 until sides) {
            val a0 = 2.0 * Math.PI * i / sides
            val a1 = 2.0 * Math.PI * (i + 1) / sides
            val x0 = cos(a0).toFloat() * radius; val z0 = sin(a0).toFloat() * radius
            val x1 = cos(a1).toFloat() * radius; val z1 = sin(a1).toFloat() * radius
            val t0 = floatArrayOf(x0, 0f, z0)
            val t1 = floatArrayOf(x1, 0f, z1)
            val b0 = floatArrayOf(x0, -thickness, z0)
            val b1 = floatArrayOf(x1, -thickness, z1)
            addTri(list, topC, t1, t0)
            addTri(list, botC, b0, b1)
            addQuad(list, b0, b1, t1, t0)
        }
        return Mesh3D(list.toFloatArray())
    }

    /** Hollow 3D Torus-like flat Ring for Halo, Aura Rings, Arena Magic Circles. */
    fun createRing(innerR: Float, outerR: Float, height: Float, segments: Int = 24): Mesh3D {
        val list = ArrayList<Float>()
        for (i in 0 until segments) {
            val a0 = 2.0 * Math.PI * i / segments
            val a1 = 2.0 * Math.PI * (i + 1) / segments
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()

            val it0 = floatArrayOf(c0 * innerR, height, s0 * innerR)
            val ot0 = floatArrayOf(c0 * outerR, height, s0 * outerR)
            val it1 = floatArrayOf(c1 * innerR, height, s1 * innerR)
            val ot1 = floatArrayOf(c1 * outerR, height, s1 * outerR)

            val ib0 = floatArrayOf(c0 * innerR, 0f, s0 * innerR)
            val ob0 = floatArrayOf(c0 * outerR, 0f, s0 * outerR)
            val ib1 = floatArrayOf(c1 * innerR, 0f, s1 * innerR)
            val ob1 = floatArrayOf(c1 * outerR, 0f, s1 * outerR)

            addQuad(list, it0, ot0, ot1, it1)
            addQuad(list, ob0, ib0, ib1, ob1)
            addQuad(list, ob0, ob1, ot1, ot0)
            addQuad(list, ib1, ib0, it0, it1)
        }
        return Mesh3D(list.toFloatArray())
    }

    /** Stylized Wing Blade Mesh. */
    fun createWingBlade(length: Float, width: Float): Mesh3D {
        val list = ArrayList<Float>()
        val root = floatArrayOf(0f, 0f, 0f)
        val top = floatArrayOf(length * 0.45f, width * 0.55f, 0.04f)
        val tip = floatArrayOf(length, width * 0.15f, -0.05f)
        val bot = floatArrayOf(length * 0.35f, -width * 0.35f, 0.02f)
        val backTop = floatArrayOf(length * 0.45f, width * 0.55f, -0.04f)
        val backBot = floatArrayOf(length * 0.35f, -width * 0.35f, -0.02f)

        addTri(list, root, bot, top)
        addTri(list, top, bot, tip)
        addTri(list, root, backTop, backBot)
        addTri(list, backTop, tip, backBot)
        return Mesh3D(list.toFloatArray())
    }
}
