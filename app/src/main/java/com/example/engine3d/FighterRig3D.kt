package com.example.engine3d

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.model.*
import kotlin.math.cos
import kotlin.math.sin

enum class FighterPoseState {
    IDLE,
    WALK,
    SIDESTEP,
    JUMP,
    DASH,
    GUARD,
    LIGHT_PUNCH,
    HEAVY_PUNCH,
    LIGHT_KICK,
    HEAVY_KICK,
    LOW_SWEEP,
    LAUNCHER,
    AIR_COMBO,
    GRAB,
    COUNTER,
    SKILL_1,
    SKILL_2,
    SKILL_3,
    ULTIMATE_WINDUP,
    ULTIMATE_EXEC,
    HIT_STUN,
    KNOCKDOWN,
    DODGE,
    VICTORY
}

data class PoseAngles(
    val torsoPitch: Float = 0f,
    val torsoYaw: Float = 0f,
    val torsoRoll: Float = 0f,
    val hipYOffset: Float = 0f,
    val rShoulderPitch: Float = -25f,
    val rShoulderRoll: Float = 18f,
    val rElbowPitch: Float = -65f,
    val lShoulderPitch: Float = -35f,
    val lShoulderRoll: Float = -18f,
    val lElbowPitch: Float = -75f,
    val rHipPitch: Float = -12f,
    val rKneePitch: Float = 20f,
    val lHipPitch: Float = 14f,
    val lKneePitch: Float = 14f,
    val wingFlap: Float = 18f,
    val headPitch: Float = 0f
)

class SharedFighterMeshes {
    val pelvis = MeshBuilder.createTaperedBox(0.36f, 0.24f, 0.30f, 0.22f, 0.22f, 0f)
    val torso = MeshBuilder.createTaperedBox(0.48f, 0.28f, 0.34f, 0.23f, 0.48f, 0f)
    val shoulderPad = MeshBuilder.createTaperedBox(0.22f, 0.20f, 0.14f, 0.14f, 0.14f, -0.05f)
    val head = MeshBuilder.createSphere(0.19f, 10, 12)
    val visor = MeshBuilder.createTaperedBox(0.30f, 0.12f, 0.28f, 0.11f, 0.055f, -0.027f)
    val hairSpike = MeshBuilder.createSpike(0.08f, 0.28f, 5)
    val bangSpike = MeshBuilder.createSpike(0.048f, 0.18f, 4)

    // Anime Face features
    val eyeSclera = MeshBuilder.createTaperedBox(0.056f, 0.022f, 0.050f, 0.022f, 0.042f, -0.021f)
    val eyeIris = MeshBuilder.createTaperedBox(0.032f, 0.020f, 0.030f, 0.020f, 0.040f, -0.020f)
    val eyePupil = MeshBuilder.createTaperedBox(0.015f, 0.018f, 0.015f, 0.018f, 0.022f, -0.011f)
    val eyeGlint = MeshBuilder.createTaperedBox(0.010f, 0.014f, 0.010f, 0.014f, 0.010f, -0.005f)
    val eyebrow = MeshBuilder.createTaperedBox(0.064f, 0.018f, 0.058f, 0.018f, 0.013f, -0.006f)
    val noseTip = MeshBuilder.createSpike(0.016f, 0.032f, 4)
    val mouthLine = MeshBuilder.createTaperedBox(0.048f, 0.016f, 0.040f, 0.016f, 0.012f, -0.006f)

    val upperLimb = MeshBuilder.createTaperedBox(0.15f, 0.15f, 0.12f, 0.12f, 0.32f, -0.32f)
    val foreLimb = MeshBuilder.createTaperedBox(0.12f, 0.12f, 0.10f, 0.10f, 0.30f, -0.30f)
    val fist = MeshBuilder.createSphere(0.09f, 6, 8)
    val thigh = MeshBuilder.createTaperedBox(0.19f, 0.19f, 0.14f, 0.14f, 0.42f, -0.42f)
    val shin = MeshBuilder.createTaperedBox(0.14f, 0.15f, 0.11f, 0.12f, 0.42f, -0.42f)
    val foot = MeshBuilder.createTaperedBox(0.13f, 0.24f, 0.12f, 0.26f, 0.09f, -0.09f)
    val horn = MeshBuilder.createSpike(0.055f, 0.32f, 5)
    val tailSeg = MeshBuilder.createTaperedBox(0.09f, 0.09f, 0.06f, 0.06f, 0.28f, 0f)
    val wingBlade = MeshBuilder.createWingBlade(0.88f, 0.56f)
    val haloRing = MeshBuilder.createRing(0.16f, 0.21f, 0.03f, 18)
    val auraRing = MeshBuilder.createRing(0.62f, 0.78f, 0.04f, 24)
    val shadowDisc = MeshBuilder.createDisc(0.55f, 0.01f, 16)
    val slashArc = MeshBuilder.createRing(0.6f, 1.15f, 0.06f, 20)

    // Distinct 3D Outfit Meshes
    val skirtFlare = MeshBuilder.createTaperedBox(0.36f, 0.30f, 0.62f, 0.52f, 0.36f, -0.30f)
    val hakamaPanel = MeshBuilder.createTaperedBox(0.40f, 0.32f, 0.56f, 0.42f, 0.46f, -0.40f)
    val backCape = MeshBuilder.createTaperedBox(0.44f, 0.05f, 0.72f, 0.06f, 0.88f, -0.86f)
    val chestPlate = MeshBuilder.createTaperedBox(0.52f, 0.34f, 0.38f, 0.28f, 0.28f, 0f)
    val bustCrest = MeshBuilder.createTaperedBox(0.36f, 0.28f, 0.30f, 0.24f, 0.16f, 0f)
    val jacketCollar = MeshBuilder.createTaperedBox(0.46f, 0.34f, 0.42f, 0.30f, 0.14f, 0f)
    val obiSash = MeshBuilder.createTaperedBox(0.39f, 0.29f, 0.40f, 0.30f, 0.11f, 0f)
    val ribbonTail = MeshBuilder.createTaperedBox(0.11f, 0.04f, 0.07f, 0.03f, 0.36f, -0.34f)

    // Distinct 3D Hairstyles & Animal Anatomy
    val longHairBack = MeshBuilder.createTaperedBox(0.34f, 0.14f, 0.48f, 0.18f, 0.56f, -0.52f)
    val twinTailStrand = MeshBuilder.createTaperedBox(0.10f, 0.10f, 0.045f, 0.045f, 0.56f, -0.54f)
    val ponyTailStrand = MeshBuilder.createTaperedBox(0.14f, 0.14f, 0.06f, 0.06f, 0.52f, -0.50f)
    val bobSideLock = MeshBuilder.createTaperedBox(0.08f, 0.12f, 0.07f, 0.10f, 0.26f, -0.24f)
    val maneFluff = MeshBuilder.createSpike(0.11f, 0.34f, 6)
    val beastSnout = MeshBuilder.createTaperedBox(0.16f, 0.15f, 0.11f, 0.18f, 0.11f, -0.055f)
    val beastNose = MeshBuilder.createSphere(0.036f, 6, 6)
    val beastFang = MeshBuilder.createSpike(0.016f, 0.052f, 4)
    val bushyTail = MeshBuilder.createTaperedBox(0.12f, 0.12f, 0.18f, 0.18f, 0.36f, 0f)

    // Weapons
    val katanaBlade = MeshBuilder.createTaperedBox(0.025f, 0.07f, 0.035f, 0.08f, 0.96f, 0f)
    val clawsMesh = MeshBuilder.createSpike(0.035f, 0.38f, 4)
    val scytheShaft = MeshBuilder.createTaperedBox(0.04f, 0.04f, 0.04f, 0.04f, 1.35f, -0.4f)
    val scytheBlade = MeshBuilder.createWingBlade(0.55f, 0.24f)
    val spearHead = MeshBuilder.createSpike(0.08f, 0.45f, 4)
    val spiritOrb = MeshBuilder.createSphere(0.14f, 8, 8)
    val titanGauntlet = MeshBuilder.createTaperedBox(0.24f, 0.24f, 0.19f, 0.19f, 0.34f, -0.34f)

    // Shared 3D Skill Effect Geometries
    val skillSphere = MeshBuilder.createSphere(0.36f, 10, 12)
    val skillPillar = MeshBuilder.createTaperedBox(0.45f, 0.45f, 0.72f, 0.72f, 2.8f, 0f)
    val skillBeam = MeshBuilder.createTaperedBox(0.26f, 0.26f, 0.34f, 0.34f, 2.4f, 0f)
    val skillCrystal = MeshBuilder.createSpike(0.28f, 1.35f, 5)
    val skillCrescent = MeshBuilder.createWingBlade(1.35f, 0.48f)
    val skillShockRing = MeshBuilder.createRing(0.55f, 1.05f, 0.10f, 22)
}

class FighterRig3D(private val meshes: SharedFighterMeshes) {
    private val mStack = MatrixStack()
    private val mvp = FloatArray(16)
    private var currentPose = PoseAngles()

    fun drawFighter(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        cameraPos: FloatArray,
        lightDir: FloatArray,
        fighter: FighterDef,
        x: Float,
        y: Float,
        z: Float,
        facingYawDeg: Float,
        poseState: FighterPoseState,
        stateProgress: Float,
        timeSec: Float,
        isBlocking: Boolean,
        isUltGlow: Boolean,
        drawOutline: Boolean,
        overridePrimaryColor: Long? = null,
        overrideAuraColor: Long? = null,
        overrideBody: BodyArchetype? = null,
        overrideOutfit: OutfitStyle? = null,
        overrideHair: HairStyle3D? = null
    ) {
        val target = computeTargetPose(poseState, stateProgress, timeSec)
        val blendSpeed = when {
            isAttackPose(poseState) || poseState == FighterPoseState.JUMP ||
                poseState == FighterPoseState.DODGE || poseState == FighterPoseState.DASH -> 0.80f
            poseState == FighterPoseState.HIT_STUN || poseState == FighterPoseState.GUARD -> 0.68f
            else -> 0.28f
        }
        currentPose = blendPose(currentPose, target, blendSpeed)

        val v = fighter.visual
        val activeBody = overrideBody ?: v.bodyArchetype
        val activeOutfit = overrideOutfit ?: v.outfitStyle
        val activeHair = overrideHair ?: v.hairStyle
        val primaryHex = overridePrimaryColor ?: v.primaryColor
        val auraHex = overrideAuraColor ?: v.auraColor
        val rimRgba = Math3D.colorToRgba(if (isUltGlow) 0xFFFFFFFF else auraHex, 1f)

        val archWidthScale = when (activeBody) {
            BodyArchetype.FEMALE_AGILE -> 0.86f
            BodyArchetype.BEAST_CREATURE -> 1.08f
            BodyArchetype.COLOSSUS_MONSTER -> 1.18f
            BodyArchetype.MALE_WARRIOR -> 1.0f
        }
        val archHeightScale = when (activeBody) {
            BodyArchetype.FEMALE_AGILE -> 0.96f
            BodyArchetype.BEAST_CREATURE -> 0.98f
            BodyArchetype.COLOSSUS_MONSTER -> 1.10f
            BodyArchetype.MALE_WARRIOR -> 1.0f
        }

        shader.use()
        GLES30.glUniform3fv(shader.uniformLocation("uLightDir"), 1, lightDir, 0)
        GLES30.glUniform3fv(shader.uniformLocation("uCameraPos"), 1, cameraPos, 0)
        GLES30.glUniform4fv(shader.uniformLocation("uRimColor"), 1, rimRgba, 0)

        // Contact shadow on ground y=0.015
        mStack.reset()
        mStack.translate(x, 0.015f, z)
        val shadowScale = (1f - (y * 0.16f)).coerceIn(0.42f, 1.05f) * v.bulkScale * archWidthScale
        mStack.scale(shadowScale, 1f, shadowScale)
        drawPart(shader, vpMatrix, meshes.shadowDisc, 0xAA020408, 0f, false)

        // Rarity ground aura ring
        if (fighter.rarity.auraIntensity > 0.2f || isUltGlow) {
            mStack.reset()
            mStack.translate(x, 0.03f, z)
            mStack.rotateY(timeSec * (60f + fighter.rarity.auraIntensity * 50f))
            val pulse = 1f + sin(timeSec * 4.5f) * 0.08f + (if (isUltGlow) 0.35f else 0f)
            mStack.scale(pulse, 1f, pulse)
            drawPart(shader, vpMatrix, meshes.auraRing, auraHex, 0.85f, false)
        }

        // Guard shield bubble
        if (isBlocking) {
            mStack.reset()
            mStack.translate(x, y + 1.05f, z)
            mStack.rotateY(facingYawDeg)
            mStack.translate(0f, 0f, 0.42f)
            mStack.rotateX(90f)
            mStack.scale(0.95f, 0.2f, 0.95f)
            drawPart(shader, vpMatrix, meshes.auraRing, 0xFF00E5FF, 0.95f, false)
        }

        // Root skeleton transform
        mStack.reset()
        mStack.translate(x, y + 0.90f * v.heightScale * archHeightScale + currentPose.hipYOffset, z)
        mStack.rotateY(facingYawDeg)
        mStack.scale(v.bulkScale * archWidthScale, v.heightScale * archHeightScale, v.bulkScale * archWidthScale)

        // Render twice if outline enabled: outline pass then cel pass
        val passes = if (drawOutline) arrayOf(true, false) else arrayOf(false)
        for (outlinePass in passes) {
            if (outlinePass) {
                GLES30.glCullFace(GLES30.GL_FRONT)
            } else {
                GLES30.glCullFace(GLES30.GL_BACK)
            }

            // Pelvis + Skirt / Hakama waist garments
            mStack.push()
            if (activeBody == BodyArchetype.FEMALE_AGILE) {
                mStack.scale(1.06f, 0.96f, 1.05f)
            }
            drawPart(shader, vpMatrix, meshes.pelvis, v.secondaryColor, 0f, outlinePass)
            mStack.pop()

            when (activeOutfit) {
                OutfitStyle.BATTLE_SKIRT -> {
                    mStack.push()
                    mStack.translate(0f, 0.14f, 0f)
                    drawPart(shader, vpMatrix, meshes.skirtFlare, primaryHex, 0.05f, outlinePass)
                    mStack.translate(0f, -0.02f, 0.02f)
                    drawPart(shader, vpMatrix, meshes.obiSash, v.accentColor, 0.15f, outlinePass)
                    mStack.pop()
                }
                OutfitStyle.KIMONO_HAKAMA -> {
                    mStack.push()
                    mStack.translate(0f, 0.16f, 0f)
                    drawPart(shader, vpMatrix, meshes.hakamaPanel, v.secondaryColor, 0f, outlinePass)
                    drawPart(shader, vpMatrix, meshes.obiSash, v.accentColor, 0.12f, outlinePass)
                    mStack.translate(0.14f, 0.04f, -0.14f)
                    mStack.rotateX(16f)
                    drawPart(shader, vpMatrix, meshes.ribbonTail, v.accentColor, 0.1f, outlinePass)
                    mStack.pop()
                }
                else -> {}
            }

            // Tail (Beast/Dragon/Demon/Monster — bushy animal tail for BEAST_CREATURE)
            if (v.hasTail || activeBody == BodyArchetype.BEAST_CREATURE) {
                mStack.push()
                mStack.translate(0f, 0.05f, -0.14f)
                mStack.rotateX(-70f + sin(timeSec * 5f) * 14f)
                mStack.rotateY(sin(timeSec * 3.5f) * 24f)
                if (activeBody == BodyArchetype.BEAST_CREATURE) {
                    drawPart(shader, vpMatrix, meshes.bushyTail, v.hairColor, 0.05f, outlinePass)
                    mStack.translate(0f, 0.32f, 0f)
                    mStack.rotateX(18f)
                    drawPart(shader, vpMatrix, meshes.bushyTail, v.accentColor, 0.15f, outlinePass)
                } else {
                    drawPart(shader, vpMatrix, meshes.tailSeg, primaryHex, 0f, outlinePass)
                    mStack.translate(0f, 0.26f, 0f)
                    mStack.rotateX(22f)
                    drawPart(shader, vpMatrix, meshes.tailSeg, v.accentColor, 0.2f, outlinePass)
                }
                mStack.pop()
            }

            // Legs
            drawLeg(shader, vpMatrix, true, currentPose.rHipPitch, currentPose.rKneePitch, v, primaryHex, activeOutfit, activeBody, outlinePass)
            drawLeg(shader, vpMatrix, false, currentPose.lHipPitch, currentPose.lKneePitch, v, primaryHex, activeOutfit, activeBody, outlinePass)

            // Torso & 3D Outfit
            mStack.push()
            mStack.translate(0f, 0.20f, 0f)
            mStack.rotateY(currentPose.torsoYaw)
            mStack.rotateX(currentPose.torsoPitch)
            mStack.rotateZ(currentPose.torsoRoll)

            mStack.push()
            if (activeBody == BodyArchetype.FEMALE_AGILE) {
                mStack.scale(0.84f, 0.98f, 0.86f)
            } else if (activeBody == BodyArchetype.COLOSSUS_MONSTER) {
                mStack.scale(1.18f, 1.05f, 1.15f)
            }
            drawPart(shader, vpMatrix, meshes.torso, primaryHex, if (isUltGlow) 0.45f else 0f, outlinePass)
            mStack.pop()

            // Feminine bust/waist accent or outfit overlay
            drawOutfitTorso(shader, vpMatrix, v, activeBody, activeOutfit, primaryHex, auraHex, timeSec, outlinePass)

            // Wings on upper back
            if (v.wingStyle != WingStyle.NONE) {
                drawWings(shader, vpMatrix, v, auraHex, currentPose.wingFlap, timeSec, outlinePass)
            }

            // Head, Anime / Animal Face & Hairstyles/Horns/Halo
            mStack.push()
            mStack.translate(0f, 0.66f, 0.02f)
            mStack.rotateX(currentPose.headPitch)
            val headCol = if (activeBody == BodyArchetype.BEAST_CREATURE) v.hairColor else v.skinColor
            drawPart(shader, vpMatrix, meshes.head, headCol, 0f, outlinePass)

            if (activeBody == BodyArchetype.BEAST_CREATURE) {
                // Distinct 3D Animal Snout / Muzzle + Nose + Fangs
                mStack.push()
                mStack.translate(0f, -0.042f, 0.175f)
                drawPart(shader, vpMatrix, meshes.beastSnout, v.skinColor, 0f, outlinePass)
                mStack.translate(0f, 0.028f, 0.088f)
                drawPart(shader, vpMatrix, meshes.beastNose, 0xFF18181B, 0.1f, outlinePass)
                for (fangSide in floatArrayOf(-1f, 1f)) {
                    mStack.push()
                    mStack.translate(fangSide * 0.035f, -0.055f, -0.01f)
                    mStack.rotateX(175f)
                    drawPart(shader, vpMatrix, meshes.beastFang, 0xFFF8FAFC, 0.2f, outlinePass)
                    mStack.pop()
                }
                mStack.pop()
            }

            if (!outlinePass) {
                drawAnimeFace(shader, vpMatrix, fighter, v, auraHex, poseState, activeBody)
            }

            // Cyber brow visor positioned above eyes so anime eyes shine beneath
            if (fighter.race == Race.CYBER || activeOutfit == OutfitStyle.CYBER_SUIT) {
                mStack.push()
                mStack.translate(0f, 0.072f, 0.148f)
                drawPart(shader, vpMatrix, meshes.visor, v.accentColor, 0.9f, outlinePass)
                mStack.pop()
            }

            // 3D Hairstyles (7 distinct looks!)
            drawHair3D(shader, vpMatrix, v, activeHair, fighter.race == Race.CYBER, timeSec, outlinePass)

            // Race Horns / Halo / Beast Ears
            val effectiveHorns = if (activeBody == BodyArchetype.BEAST_CREATURE && v.hornStyle == HornStyle.NONE) {
                HornStyle.BEAST_EARS
            } else {
                v.hornStyle
            }
            when (effectiveHorns) {
                HornStyle.DRAGON_SWEEP, HornStyle.DEMON_CURVE, HornStyle.BEAST_EARS, HornStyle.CYBER_FIN -> {
                    for (side in floatArrayOf(-1f, 1f)) {
                        mStack.push()
                        mStack.translate(side * 0.135f, 0.145f, 0.02f)
                        mStack.rotateZ(-side * if (effectiveHorns == HornStyle.DEMON_CURVE) 38f else if (effectiveHorns == HornStyle.BEAST_EARS) 28f else 22f)
                        mStack.rotateX(if (effectiveHorns == HornStyle.DRAGON_SWEEP) -25f else 10f)
                        val hornCol = if (effectiveHorns == HornStyle.BEAST_EARS) v.hairColor else v.accentColor
                        drawPart(shader, vpMatrix, meshes.horn, hornCol, 0.25f, outlinePass)
                        mStack.pop()
                    }
                }
                HornStyle.HALO_CROWN -> {
                    mStack.push()
                    mStack.translate(0f, 0.31f, -0.04f)
                    mStack.rotateX(12f)
                    drawPart(shader, vpMatrix, meshes.haloRing, v.accentColor, 0.95f, outlinePass)
                    mStack.pop()
                }
                HornStyle.NONE -> {}
            }
            mStack.pop() // end Head

            // Right Arm + Weapon
            drawArm(
                shader, vpMatrix, true,
                currentPose.rShoulderPitch, currentPose.rShoulderRoll, currentPose.rElbowPitch,
                v, primaryHex, auraHex, activeBody, activeOutfit, outlinePass,
                hasWeapon = true
            )
            // Left Arm
            drawArm(
                shader, vpMatrix, false,
                currentPose.lShoulderPitch, currentPose.lShoulderRoll, currentPose.lElbowPitch,
                v, primaryHex, auraHex, activeBody, activeOutfit, outlinePass,
                hasWeapon = (v.weaponStyle == WeaponStyle.CLAWS || v.weaponStyle == WeaponStyle.TITAN_GAUNTLET || v.weaponStyle == WeaponStyle.SPIRIT_ORB)
            )

            mStack.pop() // end Torso
        }
        GLES30.glCullFace(GLES30.GL_BACK)

        // Attack energy slash visual during active frames
        if (isAttackPose(poseState) && stateProgress in 0.18f..0.75f) {
            mStack.reset()
            mStack.translate(x, y + 1.12f * v.heightScale * archHeightScale, z)
            mStack.rotateY(facingYawDeg)
            mStack.translate(0f, 0f, 0.78f)
            val tilt = when (poseState) {
                FighterPoseState.LOW_SWEEP -> 80f
                FighterPoseState.LAUNCHER, FighterPoseState.SKILL_2 -> -55f
                FighterPoseState.HEAVY_KICK -> 12f
                else -> 32f
            }
            mStack.rotateX(tilt)
            mStack.rotateZ(stateProgress * 240f)
            val sScale = when (poseState) {
                FighterPoseState.ULTIMATE_EXEC -> 1.85f
                FighterPoseState.SKILL_1, FighterPoseState.SKILL_2, FighterPoseState.SKILL_3 -> 1.4f
                FighterPoseState.HEAVY_PUNCH, FighterPoseState.HEAVY_KICK -> 1.2f
                else -> 0.92f
            }
            mStack.scale(sScale, sScale, sScale)
            drawPart(shader, vpMatrix, meshes.slashArc, auraHex, 1.0f, false)
        }
    }

    private fun drawOutfitTorso(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        v: VisualProfile3D,
        body: BodyArchetype,
        outfit: OutfitStyle,
        primaryHex: Long,
        auraHex: Long,
        timeSec: Float,
        outlinePass: Boolean
    ) {
        if (body == BodyArchetype.FEMALE_AGILE) {
            mStack.push()
            mStack.translate(0f, 0.28f, 0.045f)
            drawPart(shader, vpMatrix, meshes.bustCrest, v.secondaryColor, 0.05f, outlinePass)
            mStack.pop()
        }

        when (outfit) {
            OutfitStyle.STREET_JACKET -> {
                mStack.push()
                mStack.translate(0f, 0.37f, -0.02f)
                drawPart(shader, vpMatrix, meshes.jacketCollar, v.secondaryColor, 0.06f, outlinePass)
                mStack.pop()
                mStack.push()
                mStack.translate(0f, 0.01f, 0f)
                drawPart(shader, vpMatrix, meshes.obiSash, v.accentColor, 0.12f, outlinePass)
                mStack.pop()
            }
            OutfitStyle.KIMONO_HAKAMA -> {
                mStack.push()
                mStack.translate(0f, 0.34f, 0.02f)
                drawPart(shader, vpMatrix, meshes.jacketCollar, v.accentColor, 0.15f, outlinePass)
                mStack.pop()
                mStack.push()
                mStack.translate(0f, 0.02f, 0f)
                drawPart(shader, vpMatrix, meshes.obiSash, v.accentColor, 0.18f, outlinePass)
                mStack.pop()
            }
            OutfitStyle.BATTLE_SKIRT -> {
                mStack.push()
                mStack.translate(0f, 0.36f, 0.01f)
                drawPart(shader, vpMatrix, meshes.jacketCollar, v.accentColor, 0.2f, outlinePass)
                mStack.pop()
            }
            OutfitStyle.HOODED_CLOAK -> {
                mStack.push()
                mStack.translate(0f, 0.42f, -0.17f)
                mStack.rotateX(12f + sin(timeSec * 3.5f) * 4f)
                drawPart(shader, vpMatrix, meshes.backCape, v.secondaryColor, 0.08f, outlinePass)
                mStack.pop()
                mStack.push()
                mStack.translate(0f, 0.39f, -0.01f)
                drawPart(shader, vpMatrix, meshes.jacketCollar, primaryHex, 0.05f, outlinePass)
                mStack.pop()
            }
            OutfitStyle.CYBER_SUIT -> {
                mStack.push()
                mStack.translate(0f, 0.22f, 0.03f)
                drawPart(shader, vpMatrix, meshes.chestPlate, v.secondaryColor, 0.15f, outlinePass)
                mStack.translate(0f, 0.08f, 0.16f)
                mStack.scale(0.45f, 0.45f, 0.45f)
                drawPart(shader, vpMatrix, meshes.spiritOrb, auraHex, 0.95f, outlinePass)
                mStack.pop()
            }
            OutfitStyle.ROYAL_ARMOR -> {
                mStack.push()
                mStack.translate(0f, 0.23f, 0.02f)
                drawPart(shader, vpMatrix, meshes.chestPlate, v.accentColor, 0.32f, outlinePass)
                mStack.pop()
                mStack.push()
                mStack.translate(0f, 0.44f, -0.18f)
                mStack.rotateX(14f + sin(timeSec * 3f) * 3f)
                drawPart(shader, vpMatrix, meshes.backCape, primaryHex, 0.12f, outlinePass)
                mStack.pop()
            }
        }
    }

    private fun drawHair3D(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        v: VisualProfile3D,
        hairStyle: HairStyle3D,
        isCyberGlow: Boolean,
        timeSec: Float,
        outlinePass: Boolean
    ) {
        val emissive = if (isCyberGlow || hairStyle == HairStyle3D.CYBER_CREST) 0.42f else 0f

        // Anime front bangs (all hairstyles get sleek framing bangs; Beast has tuft bangs)
        for (b in -1..1) {
            mStack.push()
            mStack.translate(b * 0.068f, 0.132f, 0.138f)
            mStack.rotateX(142f)
            mStack.rotateZ(b * -18f)
            drawPart(shader, vpMatrix, meshes.bangSpike, v.hairColor, emissive, outlinePass)
            mStack.pop()
        }

        when (hairStyle) {
            HairStyle3D.SPIKY_SHONEN -> {
                val spikeAngles = floatArrayOf(-34f, -12f, 12f, 34f)
                for ((idx, ang) in spikeAngles.withIndex()) {
                    mStack.push()
                    mStack.translate((idx - 1.5f) * 0.055f, 0.13f, -0.05f)
                    mStack.rotateX(-35f - idx * 5f)
                    mStack.rotateZ(ang)
                    drawPart(shader, vpMatrix, meshes.hairSpike, v.hairColor, emissive, outlinePass)
                    mStack.pop()
                }
            }
            HairStyle3D.TWIN_TAILS -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    mStack.push()
                    mStack.translate(side * 0.18f, 0.11f, -0.04f)
                    mStack.rotateZ(-side * (24f + sin(timeSec * 3.8f) * 4f))
                    mStack.rotateX(16f)
                    drawPart(shader, vpMatrix, meshes.twinTailStrand, v.hairColor, emissive, outlinePass)
                    mStack.pop()
                }
            }
            HairStyle3D.LONG_FLOWING -> {
                mStack.push()
                mStack.translate(0f, 0.09f, -0.14f)
                mStack.rotateX(14f + sin(timeSec * 3f) * 4f)
                drawPart(shader, vpMatrix, meshes.longHairBack, v.hairColor, emissive, outlinePass)
                mStack.pop()
                for (side in floatArrayOf(-1f, 1f)) {
                    mStack.push()
                    mStack.translate(side * 0.15f, 0.06f, 0.04f)
                    mStack.rotateZ(-side * 8f)
                    drawPart(shader, vpMatrix, meshes.bobSideLock, v.hairColor, emissive, outlinePass)
                    mStack.pop()
                }
            }
            HairStyle3D.HIGH_PONYTAIL -> {
                mStack.push()
                mStack.translate(0f, 0.17f, -0.12f)
                mStack.rotateX(36f + sin(timeSec * 4f) * 5f)
                drawPart(shader, vpMatrix, meshes.ponyTailStrand, v.hairColor, emissive, outlinePass)
                mStack.pop()
                mStack.push()
                mStack.translate(0f, 0.17f, -0.08f)
                drawPart(shader, vpMatrix, meshes.obiSash, v.accentColor, 0.25f, outlinePass)
                mStack.pop()
            }
            HairStyle3D.SHORT_BOB -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    mStack.push()
                    mStack.translate(side * 0.155f, 0.08f, 0.01f)
                    mStack.rotateZ(-side * 10f)
                    drawPart(shader, vpMatrix, meshes.bobSideLock, v.hairColor, emissive, outlinePass)
                    mStack.pop()
                }
                mStack.push()
                mStack.translate(0f, 0.08f, -0.14f)
                mStack.scale(0.8f, 0.5f, 0.8f)
                drawPart(shader, vpMatrix, meshes.longHairBack, v.hairColor, emissive, outlinePass)
                mStack.pop()
            }
            HairStyle3D.WILD_MANE -> {
                for (i in 0..5) {
                    val yaw = i * 60f
                    mStack.push()
                    mStack.rotateY(yaw)
                    mStack.translate(0f, 0.11f, -0.12f)
                    mStack.rotateX(-48f)
                    drawPart(shader, vpMatrix, meshes.maneFluff, v.hairColor, 0.05f, outlinePass)
                    mStack.pop()
                }
            }
            HairStyle3D.CYBER_CREST -> {
                for (s in -1..1) {
                    mStack.push()
                    mStack.translate(s * 0.08f, 0.16f, -0.03f)
                    mStack.rotateZ(-s * 18f)
                    mStack.rotateX(-28f)
                    drawPart(shader, vpMatrix, meshes.hairSpike, if (s == 0) v.accentColor else v.hairColor, 0.7f, outlinePass)
                    mStack.pop()
                }
            }
        }
    }

    private fun drawAnimeFace(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        fighter: FighterDef,
        v: VisualProfile3D,
        auraHex: Long,
        poseState: FighterPoseState,
        body: BodyArchetype
    ) {
        val isHit = poseState == FighterPoseState.HIT_STUN || poseState == FighterPoseState.KNOCKDOWN
        val isFierce = isAttackPose(poseState)
        val irisHex = when (fighter.race) {
            Race.DEMON -> 0xFFEF4444
            Race.ANGEL -> 0xFF38BDF8
            Race.DRAGON -> 0xFFF59E0B
            Race.CYBER -> 0xFF00F0FF
            Race.SPIRIT -> 0xFFA855F7
            else -> v.accentColor
        }
        val eyeScaleY = if (body == BodyArchetype.FEMALE_AGILE) 1.18f else 1.0f

        // Eyes & Expressive Eyebrows
        for (side in floatArrayOf(-1f, 1f)) {
            mStack.push()
            mStack.translate(side * 0.064f, 0.015f, 0.172f)
            mStack.rotateY(side * 16f)
            mStack.scale(1.0f, if (isHit) 0.52f else eyeScaleY, 1.0f)
            drawPart(shader, vpMatrix, meshes.eyeSclera, 0xFFF8FAFC, 0.35f, false)

            // Iris
            mStack.translate(0f, -0.002f, 0.005f)
            drawPart(shader, vpMatrix, meshes.eyeIris, irisHex, 0.65f, false)

            // Pupil + anime catchlight
            mStack.translate(0f, 0f, 0.004f)
            drawPart(shader, vpMatrix, meshes.eyePupil, 0xFF090B12, 0f, false)
            mStack.translate(side * 0.010f, 0.011f, 0.002f)
            drawPart(shader, vpMatrix, meshes.eyeGlint, 0xFFFFFFFF, 1.0f, false)
            mStack.pop()

            // Eyebrow
            mStack.push()
            mStack.translate(side * 0.064f, if (isHit) 0.062f else 0.056f, 0.173f)
            mStack.rotateY(side * 16f)
            mStack.rotateZ(if (isHit) side * 14f else -side * (if (isFierce) 20f else 10f))
            drawPart(shader, vpMatrix, meshes.eyebrow, v.hairColor, 0f, false)
            mStack.pop()
        }

        if (body != BodyArchetype.BEAST_CREATURE) {
            // Nose bridge
            mStack.push()
            mStack.translate(0f, -0.024f, 0.184f)
            mStack.rotateX(75f)
            drawPart(shader, vpMatrix, meshes.noseTip, v.skinColor, 0f, false)
            mStack.pop()

            // Mouth (opens wide when executing fierce attack or hit)
            mStack.push()
            mStack.translate(0f, -0.072f, 0.173f)
            if (isFierce || isHit) {
                mStack.scale(1.1f, 2.3f, 1.0f)
            }
            drawPart(shader, vpMatrix, meshes.mouthLine, if (isFierce || isHit) 0xFF7F1D1D else if (body == BodyArchetype.FEMALE_AGILE) 0xFFBE185D else 0xFF5C2828, 0f, false)
            mStack.pop()
        }
    }

    private fun drawLeg(
        shader: ShaderProgram, vpMatrix: FloatArray,
        isRight: Boolean, hipPitch: Float, kneePitch: Float,
        v: VisualProfile3D, primaryHex: Long, outfit: OutfitStyle, body: BodyArchetype, outlinePass: Boolean
    ) {
        val side = if (isRight) 1f else -1f
        val thighCol = when (outfit) {
            OutfitStyle.KIMONO_HAKAMA -> v.secondaryColor
            OutfitStyle.BATTLE_SKIRT -> v.skinColor
            else -> v.secondaryColor
        }
        val shinCol = when (outfit) {
            OutfitStyle.BATTLE_SKIRT -> v.secondaryColor
            else -> primaryHex
        }
        mStack.push()
        mStack.translate(side * 0.13f, 0.02f, 0f)
        mStack.rotateX(hipPitch)
        if (body == BodyArchetype.BEAST_CREATURE) mStack.rotateX(-12f)
        drawPart(shader, vpMatrix, meshes.thigh, thighCol, 0f, outlinePass)
        mStack.translate(0f, -0.40f, 0f)
        mStack.rotateX(kneePitch + if (body == BodyArchetype.BEAST_CREATURE) 18f else 0f)
        drawPart(shader, vpMatrix, meshes.shin, shinCol, 0f, outlinePass)
        mStack.translate(0f, -0.40f, 0.04f)
        drawPart(shader, vpMatrix, meshes.foot, v.accentColor, 0.1f, outlinePass)
        mStack.pop()
    }

    private fun drawArm(
        shader: ShaderProgram, vpMatrix: FloatArray,
        isRight: Boolean, shoulderPitch: Float, shoulderRoll: Float, elbowPitch: Float,
        v: VisualProfile3D, primaryHex: Long, auraHex: Long, body: BodyArchetype, outfit: OutfitStyle, outlinePass: Boolean,
        hasWeapon: Boolean
    ) {
        val side = if (isRight) 1f else -1f
        val shoulderX = if (body == BodyArchetype.FEMALE_AGILE) 0.25f else 0.30f
        mStack.push()
        mStack.translate(side * shoulderX, 0.43f, 0f)
        if (outfit == OutfitStyle.ROYAL_ARMOR || outfit == OutfitStyle.CYBER_SUIT) {
            drawPart(shader, vpMatrix, meshes.shoulderPad, v.accentColor, 0.15f, outlinePass)
        } else if (body != BodyArchetype.FEMALE_AGILE) {
            mStack.push()
            mStack.scale(0.8f, 0.8f, 0.8f)
            drawPart(shader, vpMatrix, meshes.shoulderPad, primaryHex, 0.05f, outlinePass)
            mStack.pop()
        }
        mStack.rotateZ(shoulderRoll)
        mStack.rotateX(shoulderPitch)
        val sleeveCol = if (outfit == OutfitStyle.BATTLE_SKIRT) v.skinColor else primaryHex
        drawPart(shader, vpMatrix, meshes.upperLimb, sleeveCol, 0f, outlinePass)
        mStack.translate(0f, -0.31f, 0f)
        mStack.rotateX(elbowPitch)
        if (v.weaponStyle == WeaponStyle.TITAN_GAUNTLET && hasWeapon) {
            drawPart(shader, vpMatrix, meshes.titanGauntlet, v.accentColor, 0.3f, outlinePass)
        } else {
            val foreCol = if (outfit == OutfitStyle.KIMONO_HAKAMA || outfit == OutfitStyle.CYBER_SUIT) primaryHex else v.skinColor
            drawPart(shader, vpMatrix, meshes.foreLimb, foreCol, 0f, outlinePass)
        }
        mStack.translate(0f, -0.30f, 0f)
        drawPart(shader, vpMatrix, meshes.fist, v.secondaryColor, 0f, outlinePass)

        if (hasWeapon && !outlinePass) {
            when (v.weaponStyle) {
                WeaponStyle.KATANA -> {
                    mStack.push()
                    mStack.rotateX(82f)
                    drawPart(shader, vpMatrix, meshes.katanaBlade, 0xFFE2E8F0, 0.45f, false)
                    mStack.pop()
                }
                WeaponStyle.PLASMA_BLADE -> {
                    mStack.push()
                    mStack.rotateX(82f)
                    drawPart(shader, vpMatrix, meshes.katanaBlade, auraHex, 0.95f, false)
                    mStack.pop()
                }
                WeaponStyle.DRAGON_FANG -> {
                    mStack.push()
                    mStack.rotateX(85f)
                    mStack.scale(1.6f, 1.0f, 1.6f)
                    drawPart(shader, vpMatrix, meshes.katanaBlade, v.accentColor, 0.7f, false)
                    mStack.pop()
                }
                WeaponStyle.CLAWS -> {
                    for (c in -1..1) {
                        mStack.push()
                        mStack.translate(c * 0.04f, 0f, 0.06f)
                        mStack.rotateX(95f)
                        drawPart(shader, vpMatrix, meshes.clawsMesh, v.accentColor, 0.6f, false)
                        mStack.pop()
                    }
                }
                WeaponStyle.DARK_SCYTHE -> {
                    mStack.push()
                    mStack.rotateX(75f)
                    drawPart(shader, vpMatrix, meshes.scytheShaft, 0xFF1E1B4B, 0.1f, false)
                    mStack.translate(0f, 0.92f, 0f)
                    mStack.rotateZ(-85f)
                    drawPart(shader, vpMatrix, meshes.scytheBlade, auraHex, 0.85f, false)
                    mStack.pop()
                }
                WeaponStyle.LIGHT_SPEAR -> {
                    mStack.push()
                    mStack.rotateX(80f)
                    drawPart(shader, vpMatrix, meshes.scytheShaft, v.accentColor, 0.5f, false)
                    mStack.translate(0f, 0.95f, 0f)
                    drawPart(shader, vpMatrix, meshes.spearHead, 0xFFFFFFFF, 0.95f, false)
                    mStack.pop()
                }
                WeaponStyle.SPIRIT_ORB -> {
                    mStack.push()
                    mStack.translate(0f, -0.08f, 0.18f)
                    drawPart(shader, vpMatrix, meshes.spiritOrb, auraHex, 1.0f, false)
                    mStack.pop()
                }
                WeaponStyle.BARE_FIST, WeaponStyle.TITAN_GAUNTLET -> {}
            }
        }
        mStack.pop()
    }

    private fun drawWings(
        shader: ShaderProgram, vpMatrix: FloatArray,
        v: VisualProfile3D, auraHex: Long, flap: Float, timeSec: Float, outlinePass: Boolean
    ) {
        val wingColor = when (v.wingStyle) {
            WingStyle.ANGEL -> 0xFFF8FAFC
            WingStyle.CYBER_JET -> v.accentColor
            WingStyle.SPIRIT_WISPS -> auraHex
            else -> v.secondaryColor
        }
        val emissive = if (v.wingStyle == WingStyle.ANGEL || v.wingStyle == WingStyle.SPIRIT_WISPS || v.wingStyle == WingStyle.CYBER_JET) 0.7f else 0.15f
        for (side in floatArrayOf(-1f, 1f)) {
            mStack.push()
            mStack.translate(side * 0.16f, 0.36f, -0.15f)
            mStack.rotateY(side * (26f + flap + sin(timeSec * 4f) * 8f))
            mStack.rotateZ(side * 12f)
            mStack.scale(side, 1f, 1f)
            drawPart(shader, vpMatrix, meshes.wingBlade, wingColor, emissive, outlinePass)
            mStack.pop()
        }
    }

    private fun drawPart(
        shader: ShaderProgram,
        vpMatrix: FloatArray,
        mesh: Mesh3D,
        colorHex: Long,
        emissive: Float,
        outlinePass: Boolean
    ) {
        val model = mStack.current
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(shader.uniformLocation("uMVP"), 1, false, mvp, 0)
        val rgba = Math3D.colorToRgba(colorHex)
        GLES30.glUniform4fv(shader.uniformLocation("uColor"), 1, rgba, 0)
        GLES30.glUniform1f(shader.uniformLocation("uEmissive"), emissive)
        GLES30.glUniform1f(shader.uniformLocation("uOutlineWidth"), if (outlinePass) 0.016f else 0f)
        GLES30.glUniform1f(shader.uniformLocation("uIsOutline"), if (outlinePass) 1f else 0f)
        mesh.draw()
    }

    private fun isAttackPose(pose: FighterPoseState): Boolean = when (pose) {
        FighterPoseState.LIGHT_PUNCH, FighterPoseState.HEAVY_PUNCH,
        FighterPoseState.LIGHT_KICK, FighterPoseState.HEAVY_KICK,
        FighterPoseState.LOW_SWEEP, FighterPoseState.LAUNCHER,
        FighterPoseState.AIR_COMBO, FighterPoseState.GRAB,
        FighterPoseState.COUNTER, FighterPoseState.SKILL_1,
        FighterPoseState.SKILL_2, FighterPoseState.SKILL_3,
        FighterPoseState.ULTIMATE_EXEC -> true
        else -> false
    }

    private fun computeTargetPose(state: FighterPoseState, p: Float, t: Float): PoseAngles {
        val bob = sin(t * 4.2f) * 0.025f
        // Snap peak faster so quick punches/kicks reach full extension unmistakably
        val swing = sin(p.coerceIn(0f, 1f) * Math.PI).toFloat().let { if (it > 0.35f) 1f else it / 0.35f }
        return when (state) {
            FighterPoseState.IDLE -> PoseAngles(
                torsoPitch = 6f, torsoYaw = -12f, hipYOffset = bob,
                rShoulderPitch = -42f, rElbowPitch = -85f,
                lShoulderPitch = -54f, lElbowPitch = -95f,
                rHipPitch = -16f, rKneePitch = 26f,
                lHipPitch = 18f, lKneePitch = 16f,
                wingFlap = 16f + sin(t * 3f) * 8f
            )
            FighterPoseState.WALK -> {
                val stride = sin(t * 12f) * 36f
                PoseAngles(
                    torsoPitch = 14f, torsoYaw = -6f, hipYOffset = kotlin.math.abs(sin(t * 12f)) * 0.05f,
                    rShoulderPitch = -45f - stride * 0.55f, lShoulderPitch = -45f + stride * 0.55f,
                    rHipPitch = stride, rKneePitch = 30f, lHipPitch = -stride, lKneePitch = 30f
                )
            }
            FighterPoseState.JUMP -> PoseAngles(
                torsoPitch = 12f, hipYOffset = 0.08f,
                rShoulderPitch = -118f, rShoulderRoll = 26f, rElbowPitch = -40f,
                lShoulderPitch = -118f, lShoulderRoll = -26f, lElbowPitch = -40f,
                rHipPitch = -58f, rKneePitch = 92f,
                lHipPitch = -36f, lKneePitch = 68f,
                wingFlap = 58f
            )
            FighterPoseState.SIDESTEP, FighterPoseState.DASH, FighterPoseState.DODGE -> PoseAngles(
                torsoPitch = 24f, torsoRoll = if (state == FighterPoseState.SIDESTEP) 18f else 0f,
                hipYOffset = -0.06f,
                rShoulderPitch = 26f, lShoulderPitch = -55f,
                rHipPitch = -36f, rKneePitch = 45f, lHipPitch = 34f, lKneePitch = 22f,
                wingFlap = 38f
            )
            FighterPoseState.GUARD -> PoseAngles(
                torsoPitch = 8f, torsoYaw = 10f, hipYOffset = -0.08f,
                rShoulderPitch = -88f, rShoulderRoll = -22f, rElbowPitch = -105f,
                lShoulderPitch = -88f, lShoulderRoll = 22f, lElbowPitch = -105f,
                rHipPitch = -22f, rKneePitch = 42f, lHipPitch = 22f, lKneePitch = 30f
            )
            FighterPoseState.LIGHT_PUNCH -> PoseAngles(
                torsoYaw = 42f * swing, torsoPitch = 18f,
                rShoulderPitch = -98f * swing, rElbowPitch = -4f,
                lShoulderPitch = -35f, lElbowPitch = -100f
            )
            FighterPoseState.HEAVY_PUNCH, FighterPoseState.COUNTER -> PoseAngles(
                torsoYaw = 68f * swing, torsoPitch = 26f, hipYOffset = 0.05f,
                rShoulderPitch = -106f * swing, rElbowPitch = -2f,
                lShoulderPitch = 35f, lElbowPitch = -45f,
                rHipPitch = -22f, rKneePitch = 30f,
                wingFlap = 45f
            )
            FighterPoseState.LIGHT_KICK -> PoseAngles(
                torsoPitch = -18f * swing, torsoYaw = -36f * swing,
                rHipPitch = -106f * swing, rKneePitch = 6f,
                lHipPitch = 12f, lKneePitch = 14f
            )
            FighterPoseState.HEAVY_KICK -> PoseAngles(
                torsoPitch = -28f * swing, torsoYaw = 115f * swing, hipYOffset = 0.22f * swing,
                rHipPitch = -118f * swing, rKneePitch = 6f,
                rShoulderPitch = 30f, lShoulderPitch = -75f,
                wingFlap = 50f
            )
            FighterPoseState.LOW_SWEEP -> PoseAngles(
                torsoPitch = 30f, torsoYaw = 58f * swing, hipYOffset = -0.38f,
                rHipPitch = -82f * swing, rKneePitch = 6f,
                lHipPitch = 20f, lKneePitch = 85f
            )
            FighterPoseState.LAUNCHER -> PoseAngles(
                torsoPitch = -22f * swing, hipYOffset = 0.30f * swing,
                rShoulderPitch = -162f * swing, rElbowPitch = -10f,
                rHipPitch = -50f * swing, rKneePitch = 52f,
                wingFlap = 58f
            )
            FighterPoseState.AIR_COMBO -> PoseAngles(
                torsoPitch = 24f, torsoYaw = 55f * swing, hipYOffset = 0.16f,
                rShoulderPitch = -112f * swing, rElbowPitch = -8f,
                rHipPitch = -92f * swing, rKneePitch = 12f,
                lHipPitch = -25f, lKneePitch = 75f,
                wingFlap = 55f
            )
            FighterPoseState.GRAB -> PoseAngles(
                torsoPitch = 16f, rShoulderPitch = -88f, rElbowPitch = -25f,
                lShoulderPitch = -88f, lElbowPitch = -25f
            )
            FighterPoseState.SKILL_1 -> PoseAngles(
                torsoPitch = 24f, torsoYaw = 28f * swing, hipYOffset = 0.04f,
                rShoulderPitch = -96f * swing, rShoulderRoll = 6f, rElbowPitch = -4f,
                lShoulderPitch = -96f * swing, lShoulderRoll = -6f, lElbowPitch = -4f,
                wingFlap = 52f
            )
            FighterPoseState.SKILL_2 -> PoseAngles(
                torsoPitch = -20f * swing, torsoYaw = 58f * swing, hipYOffset = 0.24f * swing,
                rShoulderPitch = -155f * swing, rElbowPitch = -8f,
                lShoulderPitch = -50f, lElbowPitch = -80f,
                rHipPitch = -48f * swing, rKneePitch = 40f,
                wingFlap = 62f
            )
            FighterPoseState.SKILL_3 -> PoseAngles(
                torsoPitch = 34f * swing, torsoYaw = -22f * swing, hipYOffset = -0.10f,
                rShoulderPitch = -128f * swing, rShoulderRoll = 32f, rElbowPitch = -6f,
                lShoulderPitch = -128f * swing, lShoulderRoll = -32f, lElbowPitch = -6f,
                rHipPitch = -28f, rKneePitch = 46f,
                wingFlap = 66f
            )
            FighterPoseState.ULTIMATE_WINDUP -> PoseAngles(
                torsoPitch = -22f, hipYOffset = 0.14f,
                rShoulderPitch = -158f, rShoulderRoll = 35f, rElbowPitch = -20f,
                lShoulderPitch = -158f, lShoulderRoll = -35f, lElbowPitch = -20f,
                wingFlap = 68f, headPitch = -20f
            )
            FighterPoseState.ULTIMATE_EXEC -> PoseAngles(
                torsoPitch = 24f, torsoYaw = (p * 360f) % 360f, hipYOffset = 0.25f,
                rShoulderPitch = -95f, rElbowPitch = -5f,
                lShoulderPitch = -95f, lElbowPitch = -5f,
                rHipPitch = -65f, rKneePitch = 25f,
                wingFlap = 72f
            )
            FighterPoseState.HIT_STUN -> PoseAngles(
                torsoPitch = -26f, headPitch = -25f,
                rShoulderPitch = 28f, lShoulderPitch = 28f,
                rHipPitch = 18f, lHipPitch = -10f
            )
            FighterPoseState.KNOCKDOWN -> PoseAngles(
                torsoPitch = -84f, hipYOffset = -0.68f,
                rShoulderPitch = 40f, lShoulderPitch = 30f,
                rHipPitch = -15f, lHipPitch = 15f
            )
            FighterPoseState.VICTORY -> PoseAngles(
                torsoPitch = -6f, hipYOffset = 0.04f,
                rShoulderPitch = -148f, rShoulderRoll = 22f, rElbowPitch = -18f,
                lShoulderPitch = 18f, lElbowPitch = -40f,
                wingFlap = 32f + sin(t * 4f) * 10f
            )
        }
    }

    private fun blendPose(a: PoseAngles, b: PoseAngles, t: Float): PoseAngles = PoseAngles(
        torsoPitch = Math3D.lerp(a.torsoPitch, b.torsoPitch, t),
        torsoYaw = Math3D.lerp(a.torsoYaw, b.torsoYaw, t),
        torsoRoll = Math3D.lerp(a.torsoRoll, b.torsoRoll, t),
        hipYOffset = Math3D.lerp(a.hipYOffset, b.hipYOffset, t),
        rShoulderPitch = Math3D.lerp(a.rShoulderPitch, b.rShoulderPitch, t),
        rShoulderRoll = Math3D.lerp(a.rShoulderRoll, b.rShoulderRoll, t),
        rElbowPitch = Math3D.lerp(a.rElbowPitch, b.rElbowPitch, t),
        lShoulderPitch = Math3D.lerp(a.lShoulderPitch, b.lShoulderPitch, t),
        lShoulderRoll = Math3D.lerp(a.lShoulderRoll, b.lShoulderRoll, t),
        lElbowPitch = Math3D.lerp(a.lElbowPitch, b.lElbowPitch, t),
        rHipPitch = Math3D.lerp(a.rHipPitch, b.rHipPitch, t),
        rKneePitch = Math3D.lerp(a.rKneePitch, b.rKneePitch, t),
        lHipPitch = Math3D.lerp(a.lHipPitch, b.lHipPitch, t),
        lKneePitch = Math3D.lerp(a.lKneePitch, b.lKneePitch, t),
        wingFlap = Math3D.lerp(a.wingFlap, b.wingFlap, t),
        headPitch = Math3D.lerp(a.headPitch, b.headPitch, t)
    )
}
