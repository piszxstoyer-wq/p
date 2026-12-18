package com.example.combat

import com.example.audio.MusicMood
import com.example.audio.SfxType
import com.example.audio.SoundEngine
import com.example.engine3d.FighterPoseState
import com.example.engine3d.ParticleSystem3D
import com.example.engine3d.SkillEffectSystem3D
import com.example.model.*
import kotlin.math.*
import kotlin.random.Random

enum class CombatAction {
    LIGHT_PUNCH,
    HEAVY_PUNCH,
    LIGHT_KICK,
    HEAVY_KICK,
    JUMP,
    DASH,
    SKILL_1,
    SKILL_2,
    SKILL_3,
    ULTIMATE
}

enum class PracticeAiMode(val labelId: String) {
    DUMMY("Diam"),
    GUARD_ALL("Selalu Tangkis"),
    COUNTER_ATTACK("Serang Balik"),
    ACTIVE_AI("AI Aktif")
}

data class CombatInputState(
    var joyX: Float = 0f, // -1..1
    var joyY: Float = 0f, // -1..1
    var guardHeld: Boolean = false
)

data class FighterRuntime(
    val def: FighterDef,
    val level: Int,
    val awakening: Int,
    val overridePrimaryColor: Long? = null,
    val overrideAuraColor: Long? = null,
    val overrideOutfitStyle: OutfitStyle? = null,
    val overrideHairStyle: HairStyle3D? = null,
    var x: Float,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var facingYaw: Float = 90f,
    var maxHp: Float = 1000f,
    var hp: Float = 1000f,
    var guardGauge: Float = 100f,
    var ultGauge: Float = 0f,
    var pose: FighterPoseState = FighterPoseState.IDLE,
    var stateTimer: Float = 0f,
    var stateDuration: Float = 0f,
    var hasHitThisMove: Boolean = false,
    var activeMoveDamageMult: Float = 1f,
    var activeMoveRange: Float = 2.0f,
    var activeMoveKnockback: Float = 2.5f,
    var activeMoveLaunchY: Float = 0f,
    var activeMoveIsLow: Boolean = false,
    var activeMoveIsGuardBreak: Boolean = false,
    var activeMoveIsGrab: Boolean = false,
    var activeMoveIsUlt: Boolean = false,
    var activeMoveElement: ElementType = ElementType.PHYSICAL,
    var comboStep: Int = 0,
    var comboResetTimer: Float = 0f,
    var skillCooldowns: FloatArray = floatArrayOf(0f, 0f, 0f),
    var invulnTimer: Float = 0f,
    var hitCountReceived: Int = 0,
    var comboDamageTaken: Int = 0,
    var bossPhase: Int = 1
) {
    val isAttacking: Boolean
        get() = pose in setOf(
            FighterPoseState.LIGHT_PUNCH, FighterPoseState.HEAVY_PUNCH,
            FighterPoseState.LIGHT_KICK, FighterPoseState.HEAVY_KICK,
            FighterPoseState.LOW_SWEEP, FighterPoseState.LAUNCHER,
            FighterPoseState.AIR_COMBO, FighterPoseState.GRAB,
            FighterPoseState.COUNTER, FighterPoseState.SKILL_1,
            FighterPoseState.SKILL_2, FighterPoseState.SKILL_3,
            FighterPoseState.ULTIMATE_WINDUP, FighterPoseState.ULTIMATE_EXEC
        )
}

data class CombatHudSnapshot(
    val p1Hp: Float = 1000f,
    val p1MaxHp: Float = 1000f,
    val p1Guard: Float = 100f,
    val p1Ult: Float = 0f,
    val p1Cooldowns: List<Float> = listOf(0f, 0f, 0f),
    val p2Hp: Float = 1000f,
    val p2MaxHp: Float = 1000f,
    val p2Guard: Float = 100f,
    val p2Ult: Float = 0f,
    val p2BossPhase: Int = 1,
    val timeRemaining: Float = 99f,
    val comboCount: Int = 0,
    val comboDamage: Int = 0,
    val comboMultiplier: Float = 1.0f,
    val comboRank: String = "",
    val comboLabel: String = "",
    val bannerText: String = "",
    val ultimateBannerText: String = "",
    val isSlowMo: Boolean = false,
    val isFinished: Boolean = false,
    val playerWon: Boolean = false,
    val maxComboAchieved: Int = 0,
    val totalDamageDealt: Int = 0,
    val ultimatesLanded: Int = 0
)

class CombatEngine(
    private val soundEngine: SoundEngine,
    private val particles: ParticleSystem3D,
    val skillVfx: SkillEffectSystem3D = SkillEffectSystem3D()
) {
    lateinit var p1: FighterRuntime
    lateinit var p2: FighterRuntime
    lateinit var arena: ArenaDef
    var mode: GameMode = GameMode.VERSUS_AI
    var difficulty: AiDifficulty = AiDifficulty.NORMAL
    var practiceAiMode: PracticeAiMode = PracticeAiMode.DUMMY
    var practiceUnlimitedHp: Boolean = true

    @Volatile var adminGodMode: Boolean = false
    @Volatile var adminUnlimitedUlt: Boolean = false
    @Volatile var adminOneHitKo: Boolean = false

    val p1Input = CombatInputState()
    val p2Input = CombatInputState()

    var timeScale = 1f
    var slowMoTimer = 0f
    var hitStopTimer = 0f
    var cameraShake = 0f
    var whiteFlashAlpha = 0f
    var matchTimer = 99f
    var introCountdownTimer = 2.0f
    var finishHoldTimer = 0f

    var p1ComboCount = 0
    var p1ComboDamage = 0
    var p1MaxCombo = 0
    var p1TotalDamage = 0
    var p1UltLanded = 0
    var comboLabel = ""
    var bannerText = "SIAP..."
    var bannerTimer = 1.4f
    var ultimateBannerText = ""
    var ultimateCutsceneTimer = 0f
    var ultimateAttackerIsP1 = true

    var isFinished = false
    var playerWon = false
    var matchPaused = false

    private var aiDecisionTimer = 0f
    private var aiActionTimer = 0f
    private var aiDesiredStrafe = 0f
    private var timeSec = 0f

    fun startMatch(
        p1Def: FighterDef,
        p1Level: Int,
        p1Awakening: Int,
        p1SkinColor: Long?,
        p1AuraColor: Long?,
        p2Def: FighterDef,
        p2Level: Int,
        arenaDef: ArenaDef,
        gameMode: GameMode,
        aiDiff: AiDifficulty,
        p1OutfitOverride: OutfitStyle? = null,
        p1HairOverride: HairStyle3D? = null
    ) {
        arena = arenaDef
        mode = gameMode
        difficulty = aiDiff

        val p1StatScale = p1Def.rarity.statMultiplier * (1f + (p1Level - 1) * 0.04f + p1Awakening * 0.08f)
        val p2StatScale = p2Def.rarity.statMultiplier * (1f + (p2Level - 1) * 0.04f) *
            (if (gameMode == GameMode.BOSS_BATTLE || p2Def.isBossOnly) 1.22f else 1.0f)

        p1 = FighterRuntime(
            def = p1Def, level = p1Level, awakening = p1Awakening,
            overridePrimaryColor = p1SkinColor, overrideAuraColor = p1AuraColor,
            overrideOutfitStyle = p1OutfitOverride, overrideHairStyle = p1HairOverride,
            x = -2.2f, z = 0f, facingYaw = 90f,
            maxHp = p1Def.baseHp * p1StatScale, hp = p1Def.baseHp * p1StatScale
        )
        p2 = FighterRuntime(
            def = p2Def, level = p2Level, awakening = 0,
            x = 2.2f, z = 0f, facingYaw = -90f,
            maxHp = p2Def.baseHp * p2StatScale, hp = p2Def.baseHp * p2StatScale
        )

        p1Input.joyX = 0f; p1Input.joyY = 0f; p1Input.guardHeld = false
        p2Input.joyX = 0f; p2Input.joyY = 0f; p2Input.guardHeld = false

        timeScale = 1f; slowMoTimer = 0f; hitStopTimer = 0f; cameraShake = 0f; whiteFlashAlpha = 0f
        matchTimer = if (gameMode == GameMode.PRACTICE) 999f else 99f
        introCountdownTimer = if (gameMode == GameMode.PRACTICE) 0.3f else 2.1f
        finishHoldTimer = 0f
        p1ComboCount = 0; p1ComboDamage = 0; p1MaxCombo = 0; p1TotalDamage = 0; p1UltLanded = 0
        comboLabel = ""; bannerText = if (gameMode == GameMode.PRACTICE) "MODE LATIHAN" else "SIAP..."
        bannerTimer = 1.6f; ultimateBannerText = ""; ultimateCutsceneTimer = 0f
        isFinished = false; playerWon = false; matchPaused = false

        particles.clear()
        skillVfx.clear()
        soundEngine.currentArenaTheme = arenaDef.themeType
        soundEngine.currentMood = if (p2Def.isBossOnly || gameMode == GameMode.BOSS_BATTLE) MusicMood.BOSS_PHASE_1 else MusicMood.BATTLE_CALM
    }

    fun resetPracticePositions() {
        p1.x = -2.2f; p1.y = 0f; p1.z = 0f; p1.vx = 0f; p1.vy = 0f; p1.vz = 0f
        p2.x = 2.2f; p2.y = 0f; p2.z = 0f; p2.vx = 0f; p2.vy = 0f; p2.vz = 0f
        p1.hp = p1.maxHp; p2.hp = p2.maxHp
        p1.guardGauge = 100f; p2.guardGauge = 100f
        p1.pose = FighterPoseState.IDLE; p2.pose = FighterPoseState.IDLE
        p1ComboCount = 0; p1ComboDamage = 0
        particles.clear()
        skillVfx.clear()
        bannerText = "POSISI DIRESET"; bannerTimer = 1.0f
    }

    fun fillPracticeUltimate() {
        p1.ultGauge = 100f
        p1.skillCooldowns.fill(0f)
        soundEngine.playSfx(SfxType.UI_CONFIRM)
    }

    fun triggerAction(isPlayerOne: Boolean, action: CombatAction) {
        if (matchPaused || isFinished || introCountdownTimer > 0.5f) return
        val attacker = if (isPlayerOne) p1 else p2
        val defender = if (isPlayerOne) p2 else p1
        if (attacker.pose == FighterPoseState.HIT_STUN || attacker.pose == FighterPoseState.KNOCKDOWN) return

        // Cancel window for smooth Tekken-style combo chaining
        val canCancel = attacker.isAttacking && attacker.stateTimer > attacker.stateDuration * 0.45f && !attacker.activeMoveIsUlt
        if (attacker.isAttacking && !canCancel) return

        val input = if (isPlayerOne) p1Input else p2Input
        val dist = attacker.x - defender.x
        val distXZ = sqrt(dist * dist + (attacker.z - defender.z) * (attacker.z - defender.z))

        when (action) {
            CombatAction.JUMP -> {
                if (attacker.y <= 0.14f) {
                    attacker.vy = 7.8f
                    attacker.pose = FighterPoseState.JUMP
                    attacker.stateTimer = 0f
                    attacker.stateDuration = 0.44f
                    val dx = defender.x - attacker.x
                    val dz = defender.z - attacker.z
                    val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                    if (abs(input.joyX) > 0.2f) {
                        attacker.vx = (dx / len) * 4.4f * input.joyX.sign
                        attacker.vz = (dz / len) * 4.4f * input.joyX.sign
                    }
                    soundEngine.playSfx(SfxType.JUMP_WHOOSH, 1.05f)
                    particles.spawnBurst(attacker.x, 0.08f, attacker.z, 0xFFCBD5E1, 10, speed = 2.4f, size = 55f)
                }
            }
            CombatAction.DASH -> {
                // Perfect dodge check if enemy is actively swinging nearby
                if (defender.isAttacking && distXZ < 2.8f && defender.stateTimer in 0.1f..0.45f) {
                    attacker.pose = FighterPoseState.DODGE
                    attacker.stateTimer = 0f; attacker.stateDuration = 0.35f
                    attacker.invulnTimer = 0.45f
                    attacker.ultGauge = (attacker.ultGauge + 18f).coerceAtMost(100f)
                    triggerSlowMo(0.45f, 0.35f)
                    if (isPlayerOne) {
                        bannerText = "HINDAR SEMPURNA!"
                        bannerTimer = 1.2f
                    }
                    soundEngine.playSfx(SfxType.DODGE_WHOOSH, 1.2f)
                } else {
                    attacker.pose = FighterPoseState.DASH
                    attacker.stateTimer = 0f; attacker.stateDuration = 0.28f
                    attacker.invulnTimer = 0.18f
                    val dx = defender.x - attacker.x
                    val dz = defender.z - attacker.z
                    val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                    val dirSign = if (input.joyX < -0.3f) -1f else 1f
                    attacker.vx = (dx / len) * 9.5f * dirSign
                    attacker.vz = (dz / len) * 9.5f * dirSign
                    soundEngine.playSfx(SfxType.DODGE_WHOOSH)
                }
            }
            CombatAction.LIGHT_PUNCH -> {
                if (attacker.y > 0.22f || (defender.y > 0.28f && distXZ < 2.5f)) {
                    if (attacker.y > 0.22f) attacker.vy = max(attacker.vy, 1.8f)
                    startMove(attacker, FighterPoseState.AIR_COMBO, 0.32f, 0.92f, 2.35f, 2.0f, 2.8f, SfxType.LIGHT_PUNCH)
                    if (isPlayerOne) comboLabel = "Kombo Udara"
                } else if (defender.pose == FighterPoseState.KNOCKDOWN && distXZ < 2.2f) {
                    startMove(attacker, FighterPoseState.LOW_SWEEP, 0.35f, 0.9f, 2.2f, 1.0f, 0f, SfxType.LIGHT_PUNCH, isLow = true)
                    if (isPlayerOne) comboLabel = "Serangan Bawah"
                } else {
                    attacker.comboStep = (attacker.comboStep + 1) % 3
                    attacker.comboResetTimer = 0.9f
                    startMove(attacker, FighterPoseState.LIGHT_PUNCH, 0.26f, 0.72f, 2.05f, 1.3f, 0f, SfxType.LIGHT_PUNCH)
                    if (isPlayerOne && attacker.comboStep >= 1) comboLabel = "Kombo Ringan"
                }
                soundEngine.playWeaponSwing(attacker.def.visual.weaponStyle, isHeavy = false)
            }
            CombatAction.HEAVY_PUNCH -> {
                if (attacker.y > 0.22f) {
                    attacker.vy = min(attacker.vy, -2.5f)
                    startMove(attacker, FighterPoseState.AIR_COMBO, 0.38f, 1.28f, 2.4f, 3.6f, 1.5f, SfxType.HEAVY_PUNCH)
                    if (isPlayerOne) comboLabel = "Hantaman Udara"
                } else if (input.guardHeld && distXZ < 1.95f) {
                    startMove(attacker, FighterPoseState.GRAB, 0.45f, 1.45f, 1.95f, 4.2f, 1.8f, SfxType.HEAVY_PUNCH, isGrab = true)
                    if (isPlayerOne) comboLabel = "Bantingan"
                } else if (input.joyY > 0.55f || attacker.comboStep == 2) {
                    attacker.comboStep = 0
                    startMove(attacker, FighterPoseState.LAUNCHER, 0.46f, 1.35f, 2.25f, 2.0f, 6.4f, SfxType.HEAVY_PUNCH)
                    if (isPlayerOne) comboLabel = "Kombo Pelontar!"
                } else {
                    startMove(attacker, FighterPoseState.HEAVY_PUNCH, 0.42f, 1.30f, 2.25f, 4.4f, 0.5f, SfxType.HEAVY_PUNCH)
                    if (isPlayerOne) comboLabel = "Kombo Berat"
                }
                soundEngine.playWeaponSwing(attacker.def.visual.weaponStyle, isHeavy = true)
                soundEngine.playCharacterVoice(attacker.def.voice, isAttack = true)
            }
            CombatAction.LIGHT_KICK -> {
                if (attacker.y > 0.22f || defender.y > 0.28f) {
                    if (attacker.y > 0.22f) attacker.vy = max(attacker.vy, 1.6f)
                    startMove(attacker, FighterPoseState.AIR_COMBO, 0.34f, 1.02f, 2.45f, 2.2f, 3.0f, SfxType.LIGHT_KICK)
                    if (isPlayerOne) comboLabel = "Tendangan Udara"
                } else if (input.joyX < -0.45f) {
                    startMove(attacker, FighterPoseState.LOW_SWEEP, 0.36f, 0.95f, 2.25f, 1.8f, 0f, SfxType.LIGHT_KICK, isLow = true)
                } else {
                    attacker.comboStep = (attacker.comboStep + 1) % 3
                    attacker.comboResetTimer = 0.9f
                    startMove(attacker, FighterPoseState.LIGHT_KICK, 0.30f, 0.88f, 2.2f, 2.0f, 0f, SfxType.LIGHT_KICK)
                }
                soundEngine.playWeaponSwing(WeaponStyle.BARE_FIST, isHeavy = false, pitchVar = 0.85f)
            }
            CombatAction.HEAVY_KICK -> {
                if (input.joyX < -0.45f) {
                    startMove(attacker, FighterPoseState.LOW_SWEEP, 0.44f, 1.25f, 2.35f, 2.8f, 1.5f, SfxType.HEAVY_KICK, isLow = true)
                } else {
                    startMove(attacker, FighterPoseState.HEAVY_KICK, 0.48f, 1.48f, 2.5f, 5.2f, 1.8f, SfxType.HEAVY_KICK)
                }
                soundEngine.playWeaponSwing(WeaponStyle.BARE_FIST, isHeavy = true, pitchVar = 0.85f)
                soundEngine.playCharacterVoice(attacker.def.voice, isAttack = true)
            }
            CombatAction.SKILL_1, CombatAction.SKILL_2, CombatAction.SKILL_3 -> {
                val idx = when (action) {
                    CombatAction.SKILL_1 -> 0
                    CombatAction.SKILL_2 -> 1
                    else -> 2
                }
                if (attacker.skillCooldowns[idx] > 0f) return
                val skill = attacker.def.skills[idx]
                val cdScale = if (attacker.def.race == Race.CYBER) 0.85f else 1f
                attacker.skillCooldowns[idx] = skill.cooldownSeconds * cdScale
                val pose = when (idx) {
                    0 -> FighterPoseState.SKILL_1
                    1 -> FighterPoseState.SKILL_2
                    else -> FighterPoseState.SKILL_3
                }
                startMove(
                    attacker, pose, 0.50f, skill.damageMultiplier, skill.range,
                    if (skill.isLauncher) 2.2f else 4.8f,
                    if (skill.isLauncher) 6.8f else 0.8f,
                    SfxType.SKILL_CAST,
                    isLow = skill.isLowAttack,
                    isGuardBreak = skill.isGuardBreak,
                    element = skill.element
                )
                skillVfx.spawnForSkill(
                    x = attacker.x, y = attacker.y, z = attacker.z,
                    yawDeg = attacker.facingYaw,
                    element = skill.element,
                    weaponStyle = attacker.def.visual.weaponStyle,
                    colorHex = if (skill.element != ElementType.PHYSICAL) skill.element.colorHex else (attacker.overrideAuraColor ?: attacker.def.visual.auraColor),
                    skillSlot = idx,
                    isUlt = false
                )
                soundEngine.playWeaponSwing(attacker.def.visual.weaponStyle, isHeavy = true)
                soundEngine.playElementSkillSound(skill.element)
                soundEngine.playCharacterVoice(attacker.def.voice, isAttack = true)
                if (isPlayerOne) comboLabel = skill.name
            }
            CombatAction.ULTIMATE -> {
                if (attacker.ultGauge < 100f && !(isPlayerOne && adminUnlimitedUlt)) return
                attacker.ultGauge = if (isPlayerOne && adminUnlimitedUlt) 100f else 0f
                attacker.invulnTimer = 1.6f
                attacker.pose = FighterPoseState.ULTIMATE_WINDUP
                attacker.stateTimer = 0f
                attacker.stateDuration = 1.35f
                attacker.hasHitThisMove = false
                attacker.activeMoveDamageMult = attacker.def.ultimate.damageMultiplier
                attacker.activeMoveRange = 3.9f
                attacker.activeMoveKnockback = 7.5f
                attacker.activeMoveLaunchY = 4.2f
                attacker.activeMoveIsUlt = true
                attacker.activeMoveIsGuardBreak = true
                attacker.activeMoveElement = attacker.def.ultimate.element

                ultimateAttackerIsP1 = isPlayerOne
                ultimateCutsceneTimer = 1.35f
                ultimateBannerText = "${attacker.def.name}: ${attacker.def.ultimate.name}!"
                triggerSlowMo(0.45f, 1.15f)
                soundEngine.currentMood = MusicMood.ULTIMATE_CLIMAX
                soundEngine.playSfx(SfxType.ULTIMATE_BURST)
                soundEngine.playCharacterVoice(attacker.def.voice, isAttack = true, isUlt = true)
                particles.spawnBurst(attacker.x, attacker.y + 1.1f, attacker.z, attacker.def.visual.auraColor, 40, speed = 6.5f, size = 120f)
            }
        }
    }

    private fun startMove(
        f: FighterRuntime,
        pose: FighterPoseState,
        dur: Float,
        dmgMult: Float,
        range: Float,
        knockback: Float,
        launchY: Float,
        sfx: SfxType,
        isLow: Boolean = false,
        isGuardBreak: Boolean = false,
        isGrab: Boolean = false,
        element: ElementType = ElementType.PHYSICAL
    ) {
        f.pose = pose
        f.stateTimer = 0f
        f.stateDuration = dur
        f.hasHitThisMove = false
        f.activeMoveDamageMult = dmgMult
        f.activeMoveRange = range
        f.activeMoveKnockback = knockback
        f.activeMoveLaunchY = launchY
        f.activeMoveIsLow = isLow
        f.activeMoveIsGuardBreak = isGuardBreak
        f.activeMoveIsGrab = isGrab
        f.activeMoveIsUlt = false
        f.activeMoveElement = element
        soundEngine.playSfx(sfx, 0.94f + Random.nextFloat() * 0.12f)
    }

    fun step(rawDt: Float) {
        timeSec += rawDt
        if (matchPaused) return

        if (whiteFlashAlpha > 0f) whiteFlashAlpha = (whiteFlashAlpha - rawDt * 2.2f).coerceAtLeast(0f)
        if (cameraShake > 0f) cameraShake = (cameraShake - rawDt * 3.8f).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= rawDt
            if (bannerTimer <= 0f) bannerText = ""
        }
        if (ultimateCutsceneTimer > 0f) {
            ultimateCutsceneTimer -= rawDt
            if (ultimateCutsceneTimer <= 0f) {
                ultimateBannerText = ""
            }
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= rawDt
            particles.update(rawDt * 0.2f)
            return
        }

        if (slowMoTimer > 0f) {
            slowMoTimer -= rawDt
            if (slowMoTimer <= 0f) timeScale = 1f
        }

        val dt = rawDt * timeScale

        if (introCountdownTimer > 0f) {
            introCountdownTimer -= rawDt
            if (introCountdownTimer <= 0.5f && bannerText == "SIAP...") {
                bannerText = "BERTARUNG!"
                bannerTimer = 0.8f
                soundEngine.playSfx(SfxType.UI_CONFIRM)
            }
            particles.update(dt)
            return
        }

        if (isFinished) {
            finishHoldTimer += rawDt
            particles.update(dt)
            return
        }

        // Countdown timer
        if (mode != GameMode.PRACTICE) {
            matchTimer = (matchTimer - dt).coerceAtLeast(0f)
            if (matchTimer <= 0f) {
                val p1Pct = p1.hp / p1.maxHp
                val p2Pct = p2.hp / p2.maxHp
                endMatch(p1Pct >= p2Pct)
                return
            }
        } else if (practiceUnlimitedHp) {
            if (!p2.isAttacking && p2.pose == FighterPoseState.IDLE) {
                p2.hp = (p2.hp + 600f * dt).coerceAtMost(p2.maxHp)
            }
            p1.hp = p1.maxHp
        }

        if (adminGodMode) {
            p1.hp = p1.maxHp
            p1.guardGauge = 100f
        }
        if (adminUnlimitedUlt) {
            p1.ultGauge = 100f
            p1.skillCooldowns.fill(0f)
        }

        // Update AI for P2 if not local PvP
        if (mode != GameMode.VERSUS_PVP) {
            updateAi(dt)
        }

        updateFighter(p1, p2, p1Input, dt, isPlayerOne = true)
        updateFighter(p2, p1, p2Input, dt, isPlayerOne = false)

        // Prevent fighter overlap only when bodies physically clip (< 0.78)
        val dx = p2.x - p1.x
        val dz = p2.z - p1.z
        val dist = sqrt(dx * dx + dz * dz)
        if (dist < 0.78f && dist > 0.001f) {
            val push = (0.78f - dist) * 0.5f
            val nx = dx / dist; val nz = dz / dist
            p1.x -= nx * push; p1.z -= nz * push
            p2.x += nx * push; p2.z += nz * push
        }

        // Dynamic Music state adaptation
        updateDynamicMusic()

        // Rarity aura particles
        if (Random.nextFloat() < p1.def.rarity.auraIntensity * 0.35f) {
            particles.spawnAuraWisp(p1.x, p1.y + 0.3f, p1.z, p1.overrideAuraColor ?: p1.def.visual.auraColor)
        }
        if (Random.nextFloat() < p2.def.rarity.auraIntensity * 0.35f) {
            particles.spawnAuraWisp(p2.x, p2.y + 0.3f, p2.z, p2.overrideAuraColor ?: p2.def.visual.auraColor)
        }
        if (Random.nextFloat() < 0.28f) {
            particles.spawnAmbient(arena.glowColor, rise = arena.themeType != ArenaThemeType.ICE_PALACE)
        }
        particles.update(dt)
        skillVfx.update(dt)
    }

    private fun updateFighter(
        f: FighterRuntime,
        opp: FighterRuntime,
        input: CombatInputState,
        dt: Float,
        isPlayerOne: Boolean
    ) {
        for (i in 0..2) {
            if (f.skillCooldowns[i] > 0f) f.skillCooldowns[i] = (f.skillCooldowns[i] - dt).coerceAtLeast(0f)
        }
        if (f.invulnTimer > 0f) f.invulnTimer = (f.invulnTimer - dt).coerceAtLeast(0f)
        if (f.comboResetTimer > 0f) {
            f.comboResetTimer -= dt
            if (f.comboResetTimer <= 0f) f.comboStep = 0
        }

        // Face opponent smoothly when idle/walking/guarding
        if (!f.isAttacking && f.pose != FighterPoseState.KNOCKDOWN) {
            val dx = opp.x - f.x
            val dz = opp.z - f.z
            f.facingYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        }

        // Gravity & Air Juggle / Jump Physics
        if (f.y > 0f || f.vy != 0f) {
            f.vy -= 18.5f * dt
            f.y += f.vy * dt
            if (f.y <= 0f) {
                f.y = 0f
                if (f.vy < -4.5f && f.pose == FighterPoseState.HIT_STUN) {
                    f.pose = FighterPoseState.KNOCKDOWN
                    f.stateTimer = 0f
                    f.stateDuration = 0.72f
                    soundEngine.playSfx(SfxType.KNOCKDOWN_THUD)
                    particles.spawnBurst(f.x, 0.1f, f.z, 0xFFE2E8F0, 12, speed = 2.8f, size = 65f)
                } else if (f.vy < -2.2f && f.pose != FighterPoseState.KNOCKDOWN) {
                    soundEngine.playSfx(SfxType.LAND_THUD, 0.95f)
                }
                f.vy = 0f
            }
        }

        // Velocity & Wall Impact check
        f.x += f.vx * dt
        f.z += f.vz * dt
        f.vx *= (1f - 7f * dt).coerceIn(0f, 1f)
        f.vz *= (1f - 7f * dt).coerceIn(0f, 1f)

        val radDist = sqrt(f.x * f.x + f.z * f.z)
        if (radDist > 6.5f) {
            val nx = f.x / radDist; val nz = f.z / radDist
            f.x = nx * 6.5f; f.z = nz * 6.5f
            if (!(isPlayerOne && adminGodMode) && f.pose == FighterPoseState.HIT_STUN && (abs(f.vx) + abs(f.vz)) > 2.2f) {
                // WALL IMPACT!
                f.vx = -nx * 3.8f; f.vz = -nz * 3.8f
                f.vy = 2.4f
                val wallDmg = 45f
                f.hp = (f.hp - wallDmg).coerceAtLeast(1f)
                cameraShake = 0.45f
                bannerText = "BENTURAN DINDING!"
                bannerTimer = 1.0f
                soundEngine.playSfx(SfxType.WALL_IMPACT)
                particles.spawnBurst(f.x, f.y + 1.0f, f.z, arena.floorAccentColor, 22, speed = 5.5f, size = 95f)
            }
        }

        // State progression
        if (f.stateDuration > 0f) {
            f.stateTimer += dt
            val prog = (f.stateTimer / f.stateDuration).coerceIn(0f, 1f)

            // Transition windup -> execution for Ult
            if (f.pose == FighterPoseState.ULTIMATE_WINDUP && prog >= 0.99f) {
                f.pose = FighterPoseState.ULTIMATE_EXEC
                f.stateTimer = 0f
                f.stateDuration = 0.75f
                f.hasHitThisMove = false
                // Lunge toward opponent
                val dx = opp.x - f.x; val dz = opp.z - f.z
                val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
                if (len > 1.3f) {
                    f.vx = (dx / len) * 11f
                    f.vz = (dz / len) * 11f
                }
                skillVfx.spawnForSkill(
                    x = f.x, y = f.y, z = f.z,
                    yawDeg = f.facingYaw,
                    element = f.def.ultimate.element,
                    weaponStyle = f.def.visual.weaponStyle,
                    colorHex = f.overrideAuraColor ?: f.def.visual.auraColor,
                    skillSlot = 2,
                    isUlt = true
                )
            } else if (f.isAttacking && !f.hasHitThisMove && f.pose != FighterPoseState.ULTIMATE_WINDUP && prog in 0.25f..0.72f) {
                checkHitboxCollision(f, opp, isPlayerOne)
            }

            if (f.stateTimer >= f.stateDuration) {
                f.pose = FighterPoseState.IDLE
                f.stateTimer = 0f
                f.stateDuration = 0f
                f.activeMoveIsUlt = false
                if (!isPlayerOne && p1ComboCount > 0) {
                    p1ComboCount = 0
                    p1ComboDamage = 0
                }
            }
            return
        }

        // Passive guard recovery
        if (!input.guardHeld) {
            f.guardGauge = (f.guardGauge + 14f * dt).coerceAtMost(100f)
        }

        // Movement & Guard when idle
        if (input.guardHeld) {
            f.pose = FighterPoseState.GUARD
            return
        }

        val joyMag = sqrt(input.joyX * input.joyX + input.joyY * input.joyY)
        if (joyMag > 0.18f) {
            val dx = opp.x - f.x
            val dz = opp.z - f.z
            val dist = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
            val fx = dx / dist; val fz = dz / dist // forward vector toward opponent
            val sx = -fz; val sz = fx // perpendicular sidestep vector

            val speedBase = 3.6f * (f.def.baseSpeed / 110f)
            val moveForward = input.joyX * speedBase
            val moveSide = input.joyY * speedBase * 0.92f
            f.x += (fx * moveForward + sx * moveSide) * dt
            f.z += (fz * moveForward + sz * moveSide) * dt
            f.pose = if (f.y > 0.18f) FighterPoseState.JUMP
            else if (abs(input.joyY) > abs(input.joyX) * 1.2f) FighterPoseState.SIDESTEP
            else FighterPoseState.WALK
        } else {
            f.pose = if (f.y > 0.18f) FighterPoseState.JUMP else FighterPoseState.IDLE
        }
    }

    private fun checkHitboxCollision(attacker: FighterRuntime, defender: FighterRuntime, attackerIsP1: Boolean) {
        val dx = defender.x - attacker.x
        val dz = defender.z - attacker.z
        val distXZ = sqrt(dx * dx + dz * dz)
        val dy = abs(defender.y - attacker.y)

        if (distXZ > attacker.activeMoveRange || dy > 2.4f) return
        if (defender.invulnTimer > 0f) return

        attacker.hasHitThisMove = true

        if (!attackerIsP1 && adminGodMode) {
            particles.spawnBurst(defender.x, defender.y + 1.1f, defender.z, 0xFF00E5FF, 16, speed = 4f, size = 80f)
            soundEngine.playSfx(SfxType.BLOCK_CLANG)
            bannerText = "KEBAL ADMIN!"
            bannerTimer = 0.75f
            return
        }

        val defenderBlocking = defender.pose == FighterPoseState.GUARD && !attacker.activeMoveIsGrab && !attacker.activeMoveIsLow
        if (defenderBlocking) {
            val guardDrain = if (attacker.activeMoveIsGuardBreak) 65f else 22f * attacker.activeMoveDamageMult
            defender.guardGauge -= guardDrain
            val chipDmg = (12f * attacker.activeMoveDamageMult).coerceAtLeast(4f)
            defender.hp = (defender.hp - chipDmg).coerceAtLeast(1f)
            particles.spawnBurst(defender.x, defender.y + 1.1f, defender.z, 0xFF00E5FF, 16, speed = 4f, size = 75f)
            if (defender.guardGauge <= 0f) {
                // GUARD BREAK!
                defender.guardGauge = 0f
                defender.pose = FighterPoseState.HIT_STUN
                defender.stateTimer = 0f; defender.stateDuration = 1.15f
                bannerText = "PERTAHANAN HANCUR!"
                bannerTimer = 1.1f
                hitStopTimer = 0.12f
                cameraShake = 0.4f
                soundEngine.playSfx(SfxType.GUARD_BREAK)
            } else {
                soundEngine.playSfx(SfxType.BLOCK_CLANG)
                val nx = dx / distXZ.coerceAtLeast(0.1f)
                val nz = dz / distXZ.coerceAtLeast(0.1f)
                defender.vx += nx * 2.2f; defender.vz += nz * 2.2f
            }
            return
        }

        // Counter Hit Check
        val isCounter = defender.isAttacking && defender.stateTimer < defender.stateDuration * 0.45f
        val counterMult = if (isCounter) 1.35f else 1f
        val critChance = attacker.def.baseCrit + (if (attacker.def.race == Race.BEAST) 0.12f else 0f)
        val isCrit = Random.nextFloat() < critChance
        val critMult = if (isCrit) 1.35f else 1f

        val statRatio = (attacker.def.baseAttack * (1f + attacker.level * 0.03f)) /
            (defender.def.baseDefense * (1f + defender.level * 0.02f)).coerceAtLeast(40f)
        val comboScaling = if (attackerIsP1) max(0.55f, 1f - p1ComboCount * 0.06f) else 1f
        val groundedBonus = if (defender.pose == FighterPoseState.KNOCKDOWN) 1.2f else 1f
        val phaseMult = if (attacker.bossPhase >= 2) 1.22f else 1f

        val rawDamage = 58f * attacker.activeMoveDamageMult * statRatio * counterMult * critMult * comboScaling * groundedBonus * phaseMult
        val finalDamage = if (attackerIsP1 && adminOneHitKo) 99999 else rawDamage.roundToInt().coerceAtLeast(18)

        defender.hp = (defender.hp - finalDamage).coerceAtLeast(0f)
        attacker.ultGauge = (attacker.ultGauge + 12f * attacker.activeMoveDamageMult).coerceAtMost(100f)
        defender.ultGauge = (defender.ultGauge + 7f).coerceAtMost(100f)

        // Knockback & Launch
        val nx = dx / distXZ.coerceAtLeast(0.1f)
        val nz = dz / distXZ.coerceAtLeast(0.1f)
        defender.vx = nx * attacker.activeMoveKnockback
        defender.vz = nz * attacker.activeMoveKnockback
        if (attacker.activeMoveLaunchY > 0f || defender.y > 0.1f) {
            defender.vy = max(defender.vy, attacker.activeMoveLaunchY.coerceAtLeast(3.8f))
        }

        defender.pose = FighterPoseState.HIT_STUN
        defender.stateTimer = 0f
        defender.stateDuration = if (attacker.activeMoveIsUlt) 1.0f else if (isCounter) 0.72f else 0.52f

        // Boss Phase 2 Transition Check
        if (defender.def.isBossOnly && defender.bossPhase == 1 && defender.hp > 0f && defender.hp <= defender.maxHp * 0.55f) {
            defender.bossPhase = 2
            defender.invulnTimer = 0.8f
            bannerText = "FASE 2: AMUKAN BOS!"
            bannerTimer = 1.6f
            cameraShake = 0.6f
            particles.spawnBurst(defender.x, 1.2f, defender.z, defender.def.visual.auraColor, 55, speed = 7f, size = 130f)
            soundEngine.currentMood = MusicMood.BOSS_PHASE_2
            soundEngine.playSfx(SfxType.ULTIMATE_BURST)
            soundEngine.playCharacterVoice(defender.def.voice, isAttack = true, isUlt = true)
        }

        // Visual & Slow-Motion Finisher feedback + audible hit-connect SFX
        val hitColor = if (attacker.activeMoveElement != ElementType.PHYSICAL) attacker.activeMoveElement.colorHex else 0xFFFFB800
        particles.spawnBurst(defender.x, defender.y + 1.1f, defender.z, hitColor, if (attacker.activeMoveIsUlt) 50 else 22, speed = 5.5f, size = 95f)
        soundEngine.playHitConnect(
            attacker.def.visual.weaponStyle,
            isHeavy = attacker.activeMoveDamageMult >= 1.25f,
            isUlt = attacker.activeMoveIsUlt
        )
        soundEngine.playCharacterVoice(defender.def.voice, isAttack = false, isHurt = true)

        if (attackerIsP1) {
            p1ComboCount++
            p1ComboDamage += finalDamage
            p1TotalDamage += finalDamage
            if (p1ComboCount > p1MaxCombo) p1MaxCombo = p1ComboCount
            if (attacker.activeMoveIsUlt) p1UltLanded++
        }

        if (defender.hp <= 0f) {
            // FINISHER / K.O. SLOW MOTION!
            defender.pose = FighterPoseState.KNOCKDOWN
            defender.stateDuration = 3.0f
            whiteFlashAlpha = 0.85f
            cameraShake = 0.75f
            triggerSlowMo(0.24f, 1.75f)
            soundEngine.playSfx(SfxType.FINISHER_KO)
            endMatch(attackerIsP1)
            return
        }

        if (attacker.activeMoveIsUlt) {
            whiteFlashAlpha = 0.7f
            cameraShake = 0.65f
            hitStopTimer = 0.14f
            triggerSlowMo(0.32f, 0.85f)
        } else if (isCounter) {
            hitStopTimer = 0.09f
            cameraShake = 0.35f
            triggerSlowMo(0.55f, 0.35f)
            if (attackerIsP1) {
                bannerText = "SERANGAN BALIK!"
                bannerTimer = 0.9f
            }
        } else if (attacker.activeMoveDamageMult >= 1.25f) {
            hitStopTimer = 0.06f
            cameraShake = 0.25f
        }
    }

    private fun triggerSlowMo(scale: Float, duration: Float) {
        timeScale = scale
        slowMoTimer = duration
    }

    private fun endMatch(didP1Win: Boolean) {
        if (isFinished) return
        if (mode == GameMode.PRACTICE) {
            p2.hp = p2.maxHp
            return
        }
        isFinished = true
        playerWon = didP1Win
        bannerText = if (didP1Win) "KEMENANGAN!" else "KALAH!"
        bannerTimer = 5f
        if (didP1Win) {
            p1.pose = FighterPoseState.VICTORY
            soundEngine.currentMood = MusicMood.VICTORY
            soundEngine.playCharacterVoice(p1.def.voice, isAttack = false)
        } else {
            p2.pose = FighterPoseState.VICTORY
            soundEngine.currentMood = MusicMood.DEFEAT
        }
    }

    private fun updateAi(dt: Float) {
        if (mode == GameMode.PRACTICE) {
            when (practiceAiMode) {
                PracticeAiMode.DUMMY -> {
                    p2Input.joyX = 0f; p2Input.joyY = 0f; p2Input.guardHeld = false
                    return
                }
                PracticeAiMode.GUARD_ALL -> {
                    p2Input.joyX = 0f; p2Input.joyY = 0f; p2Input.guardHeld = true
                    return
                }
                PracticeAiMode.COUNTER_ATTACK -> {
                    p2Input.guardHeld = p1.isAttacking
                    if (!p1.isAttacking && p2.pose == FighterPoseState.IDLE) {
                        aiActionTimer -= dt
                        if (aiActionTimer <= 0f) {
                            aiActionTimer = 1.4f
                            triggerAction(false, CombatAction.LIGHT_PUNCH)
                        }
                    }
                    return
                }
                PracticeAiMode.ACTIVE_AI -> {}
            }
        }

        val dx = p1.x - p2.x
        val dz = p1.z - p2.z
        val dist = sqrt(dx * dx + dz * dz)

        aiDecisionTimer -= dt
        aiActionTimer -= dt
        if (aiDecisionTimer <= 0f) {
            aiDecisionTimer = 0.35f - difficulty.reactionRate * 0.22f
            val shouldGuard = p1.isAttacking && dist < 2.8f && Random.nextFloat() < difficulty.defenseRate
            p2Input.guardHeld = shouldGuard
            aiDesiredStrafe = if (Random.nextFloat() < 0.35f) (Random.nextFloat() * 2f - 1f) else 0f

            if (shouldGuard && Random.nextFloat() < difficulty.reactionRate * 0.45f) {
                triggerAction(false, CombatAction.DASH)
            }
        }

        if (p2Input.guardHeld) {
            p2Input.joyX = 0f; p2Input.joyY = 0f
            return
        }

        p2Input.joyX = when {
            dist > 2.15f -> 0.85f
            dist < 1.25f -> -0.35f
            else -> 0.1f
        }
        p2Input.joyY = aiDesiredStrafe

        if (aiActionTimer <= 0f && dist < 3.0f) {
            val phaseSpeedup = if (p2.bossPhase >= 2) 0.72f else 1.0f
            aiActionTimer = (1.15f - difficulty.aggression * 0.75f) * phaseSpeedup
            if (p2.ultGauge >= 100f && Random.nextFloat() < 0.65f) {
                triggerAction(false, CombatAction.ULTIMATE)
            } else {
                val roll = Random.nextFloat()
                val act = when {
                    roll < 0.22f -> CombatAction.LIGHT_PUNCH
                    roll < 0.40f -> CombatAction.LIGHT_KICK
                    roll < 0.56f -> CombatAction.HEAVY_PUNCH
                    roll < 0.70f -> CombatAction.HEAVY_KICK
                    roll < 0.80f && p2.skillCooldowns[0] <= 0f -> CombatAction.SKILL_1
                    roll < 0.90f && p2.skillCooldowns[1] <= 0f -> CombatAction.SKILL_2
                    p2.skillCooldowns[2] <= 0f -> CombatAction.SKILL_3
                    else -> CombatAction.LIGHT_PUNCH
                }
                triggerAction(false, act)
            }
        }
    }

    private fun updateDynamicMusic() {
        if (isFinished) return
        soundEngine.currentMood = when {
            ultimateCutsceneTimer > 0f -> MusicMood.ULTIMATE_CLIMAX
            p2.bossPhase >= 2 -> MusicMood.BOSS_PHASE_2
            p1.hp < p1.maxHp * 0.28f || p2.hp < p2.maxHp * 0.28f -> MusicMood.BATTLE_LOW_HP
            p1ComboCount >= 4 -> MusicMood.BATTLE_INTENSE
            mode == GameMode.BOSS_BATTLE || p2.def.isBossOnly -> MusicMood.BOSS_PHASE_1
            else -> MusicMood.BATTLE_CALM
        }
    }

    fun snapshot(): CombatHudSnapshot {
        val rank = when {
            p1ComboCount >= 12 -> "SSS"
            p1ComboCount >= 9 -> "SS"
            p1ComboCount >= 7 -> "S"
            p1ComboCount >= 5 -> "A"
            p1ComboCount >= 3 -> "B"
            p1ComboCount >= 2 -> "C"
            else -> ""
        }
        val mult = 1f + (p1ComboCount.coerceAtLeast(1) - 1) * 0.15f
        return CombatHudSnapshot(
            p1Hp = p1.hp, p1MaxHp = p1.maxHp, p1Guard = p1.guardGauge, p1Ult = p1.ultGauge,
            p1Cooldowns = p1.skillCooldowns.toList(),
            p2Hp = p2.hp, p2MaxHp = p2.maxHp, p2Guard = p2.guardGauge, p2Ult = p2.ultGauge,
            p2BossPhase = p2.bossPhase,
            timeRemaining = matchTimer,
            comboCount = p1ComboCount, comboDamage = p1ComboDamage,
            comboMultiplier = mult, comboRank = rank, comboLabel = comboLabel,
            bannerText = bannerText, ultimateBannerText = ultimateBannerText,
            isSlowMo = timeScale < 0.9f, isFinished = isFinished, playerWon = playerWon,
            maxComboAchieved = p1MaxCombo, totalDamageDealt = p1TotalDamage, ultimatesLanded = p1UltLanded
        )
    }
}
