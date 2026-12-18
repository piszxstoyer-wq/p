package com.example.engine3d

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.combat.CombatEngine
import com.example.combat.CombatHudSnapshot
import com.example.data.GameCatalog
import com.example.model.ArenaDef
import com.example.model.ElementType
import com.example.model.FighterDef
import com.example.model.GraphicsQuality
import com.example.model.HairStyle3D
import com.example.model.OutfitStyle
import com.example.model.WeaponStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*
import kotlin.random.Random

enum class RenderSceneMode {
    OPENING_CINEMATIC,
    MAIN_MENU,
    CHARACTER_PREVIEW,
    GACHA_SUMMON,
    FIGHTING
}

data class OpeningStateSnapshot(
    val elapsedSec: Float = 0f,
    val totalDurationSec: Float = 61.5f,
    val sceneIndex: Int = 1,
    val sceneTitle: String = "",
    val sceneSubtitle: String = "",
    val beatPulse: Float = 0f,
    val whiteFlashAlpha: Float = 0f,
    val showLogoReveal: Boolean = false,
    val canSkip: Boolean = false
)

class ClashGLRenderer(
    private val combatEngine: CombatEngine,
    val particles: ParticleSystem3D,
    private val onHudUpdate: (CombatHudSnapshot) -> Unit,
    private val onOpeningUpdate: (OpeningStateSnapshot) -> Unit,
    private val onOpeningComplete: () -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var sceneMode: RenderSceneMode = RenderSceneMode.OPENING_CINEMATIC
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var targetFps: Int = 60
    @Volatile var openingTimeProvider: (() -> Float)? = null

    @Volatile var menuFighter: FighterDef = GameCatalog.fighters[0]
    @Volatile var menuArena: ArenaDef = GameCatalog.arenas[0]
    @Volatile var menuPrimaryOverride: Long? = null
    @Volatile var menuAuraOverride: Long? = null
    @Volatile var menuOutfitOverride: OutfitStyle? = null
    @Volatile var menuHairOverride: HairStyle3D? = null

    @Volatile var gachaBurstColor: Long = 0xFFFFB800
    @Volatile var gachaProgress: Float = 0f

    private lateinit var celShader: ShaderProgram
    private lateinit var particleShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var sharedMeshes: SharedFighterMeshes
    private lateinit var rigP1: FighterRig3D
    private lateinit var rigP2: FighterRig3D
    private lateinit var rigP3: FighterRig3D
    private lateinit var rigP4: FighterRig3D
    private lateinit var arenaRenderer: ArenaRenderer3D
    private val introVfx = SkillEffectSystem3D(32)

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val cameraPos = floatArrayOf(0f, 2.4f, 6.8f)
    private val lightDir = floatArrayOf(0.45f, 0.85f, 0.35f)

    private var lastFrameNs = System.nanoTime()
    private var totalTimeSec = 0f
    private var hudEmitAccum = 0f
    private var openingElapsed = 0f
    private var openingCompletedDispatched = false
    private var lastIntroCueIdx = -1
    private var previewYaw = 25f

    private val fHuman = GameCatalog.findFighter("ren_hayato")
    private val fBeast = GameCatalog.findFighter("fenrir_fang")
    private val fTiger = GameCatalog.findFighter("byakko_tora")
    private val fDragon = GameCatalog.findFighter("ignis_draco")
    private val fDragonKing = GameCatalog.findFighter("boss_king_dragons")
    private val fDemon = GameCatalog.findFighter("malakor_abyss")
    private val fDemonGirl = GameCatalog.findFighter("lilith_veil")
    private val fDemonBoss = GameCatalog.findFighter("boss_demon_emperor")
    private val fAngel = GameCatalog.findFighter("seraphina_lux")
    private val fCyber = GameCatalog.findFighter("kurogane_zero")
    private val fCyberGirl = GameCatalog.findFighter("nova_prime")
    private val fSpirit = GameCatalog.findFighter("void_astrea")
    private val fMonster = GameCatalog.findFighter("gorgon_crush")
    private val fBeastBoss = GameCatalog.findFighter("boss_ancient_beast")

    private val introCues = floatArrayOf(
        0.5f, 2.7f, 5.5f, 8.2f, 9.6f,
        11.0f, 13.8f, 16.6f, 19.4f,
        22.2f, 25.0f, 27.8f, 30.5f,
        33.2f, 36.0f, 38.8f, 41.5f,
        44.2f, 47.0f, 49.8f, 51.2f, 52.6f, 54.0f, 55.5f
    )

    fun restartOpening() {
        openingElapsed = 0f
        openingCompletedDispatched = false
        lastIntroCueIdx = -1
        sceneMode = RenderSceneMode.OPENING_CINEMATIC
        particles.clear()
        introVfx.clear()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.035f, 0.043f, 0.07f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        celShader = ShaderProgram(ShaderProgram.CEL_VERTEX, ShaderProgram.CEL_FRAGMENT)
        particleShader = ShaderProgram(ShaderProgram.PARTICLE_VERTEX, ShaderProgram.PARTICLE_FRAGMENT)
        skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX, ShaderProgram.SKY_FRAGMENT)

        sharedMeshes = SharedFighterMeshes()
        rigP1 = FighterRig3D(sharedMeshes)
        rigP2 = FighterRig3D(sharedMeshes)
        rigP3 = FighterRig3D(sharedMeshes)
        rigP4 = FighterRig3D(sharedMeshes)
        arenaRenderer = ArenaRenderer3D()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        // Dynamic perspective FOV preserves true 3D proportions on 1920x1080, 1280x720, and wide screens without stretching
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.3f, 80f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        totalTimeSec += rawDt

        // Frame limiter when 30 FPS mode is chosen in Settings
        if (targetFps <= 30) {
            Thread.sleep(16)
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        val outline = graphicsQuality.outlineEnabled

        when (sceneMode) {
            RenderSceneMode.OPENING_CINEMATIC -> renderOpeningCinematic(rawDt, outline)
            RenderSceneMode.MAIN_MENU -> renderMainMenu(rawDt, outline)
            RenderSceneMode.CHARACTER_PREVIEW -> renderCharacterPreview(rawDt, outline)
            RenderSceneMode.GACHA_SUMMON -> renderGachaSummon(rawDt)
            RenderSceneMode.FIGHTING -> renderFighting(rawDt, outline)
        }
    }

    private fun renderOpeningCinematic(dt: Float, outline: Boolean) {
        val syncedPos = openingTimeProvider?.invoke() ?: -1f
        val t = if (syncedPos >= 0f) {
            openingElapsed = syncedPos
            syncedPos
        } else {
            openingElapsed += dt
            openingElapsed
        }

        // 150 BPM rock beat pulse (0.40s per quarter-note beat)
        val beatPulse = abs(cos(t * PI.toFloat() / 0.40f)).pow(5)
        var cueIdx = -1
        for (i in introCues.indices) {
            if (t >= introCues[i]) cueIdx = i
        }
        val newCueTriggered = cueIdx > lastIntroCueIdx
        if (newCueTriggered) {
            lastIntroCueIdx = cueIdx
        }

        val sceneIdx: Int
        val title: String
        val sub: String
        var flash = 0f
        var logoReveal = false
        val arena: ArenaDef

        when {
            // ACT 1 (0.0s - 11.0s): Intro Riff & Drums — World Throne Awakening
            t < 11.0f -> {
                sceneIdx = 1
                title = "BAB I · TAHTA SANG NAGA"
                sub = when {
                    t < 2.7f -> "Dahulu kala, keseimbangan dunia dijaga oleh Mahkota Tahta Naga..."
                    t < 5.5f -> "Ketika segel Tahta retak, nafsu kekuasaan membangkitkan Kedelapan Ras!"
                    t < 8.2f -> "Delapan pilar kuno menyala — manusia, buas, naga, iblis, dan malaikat bersiap!"
                    else -> "Hanya satu ras yang layak duduk sebagai Penguasa Tertinggi Dunia!"
                }
                arena = GameCatalog.arenas[9] // Dimensi Akhir
                val litPillars = when {
                    t < 1.2f -> 1
                    t < 2.7f -> 2
                    t < 4.2f -> 4
                    t < 5.5f -> 6
                    else -> 8
                }
                val awaken = (t / 10.5f).coerceIn(0f, 1f)
                val beatCutFlash = when {
                    t in 2.70f..2.98f -> 1f - (t - 2.70f) / 0.28f
                    t in 5.50f..5.80f -> 1f - (t - 5.50f) / 0.30f
                    t in 8.20f..8.48f -> 1f - (t - 8.20f) / 0.28f
                    else -> 0f
                }
                flash = beatCutFlash * 0.42f

                val camAng = if (t < 8.2f) 180f + t * 24f else 180f + t * 68f
                val camDist = if (t < 5.5f) 8.8f - t * 0.35f else 6.8f - ((t - 5.5f) / 5.5f) * 1.4f
                val camH = if (t < 8.2f) 3.4f - t * 0.15f else 2.2f + ((t - 8.2f) / 2.8f) * 2.1f
                val cx = sin(Math.toRadians(camAng.toDouble())).toFloat() * camDist
                val cz = cos(Math.toRadians(camAng.toDouble())).toFloat() * camDist
                setCamera(cx, camH + beatPulse * 0.08f, cz, 0f, 1.55f, -0.4f)

                arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                arenaRenderer.drawWorldThroneAndRacePillars(
                    celShader, vpMatrix, cameraPos, lightDir, totalTimeSec,
                    throneX = 0f, throneZ = -1.6f,
                    awakenProgress = awaken, litPillars = litPillars, throneGlowHex = 0xFFFFB800
                )

                // Rival rulers confronting across the awakening Throne
                rigP1.drawFighter(
                    celShader, vpMatrix, cameraPos, lightDir, fDragonKing,
                    -2.5f, 0f, 0.9f, 118f,
                    if (t > 5.5f) FighterPoseState.ULTIMATE_WINDUP else FighterPoseState.IDLE,
                    (t % 1.4f) / 1.4f, totalTimeSec, false, t > 5.5f, outline
                )
                rigP2.drawFighter(
                    celShader, vpMatrix, cameraPos, lightDir, fDemonBoss,
                    2.5f, 0f, 0.9f, -118f,
                    if (t > 5.5f) FighterPoseState.ULTIMATE_WINDUP else FighterPoseState.IDLE,
                    (t % 1.4f) / 1.4f, totalTimeSec, false, t > 5.5f, outline
                )

                if (newCueTriggered) {
                    particles.spawnBurst(0f, 2.2f, -1.6f, 0xFFFFB800, 14, 7.5f, 120f)
                }
                if (Random.nextFloat() < 0.55f) {
                    particles.spawnAmbient(0xFFFFB800, true)
                }
            }

            // ACT 2 (11.0s - 22.2s): Verse 1A — "Steel meets fire as the factions collide..."
            t < 22.2f -> {
                sceneIdx = 2
                title = "BAB II · BENTURAN DELAPAN KUBU"
                val cut = ((t - 11.0f) / 2.8f).toInt().coerceIn(0, 3)
                val lt = (t - 11.0f) - cut * 2.8f
                val cutProg = (lt / 2.8f).coerceIn(0f, 1f)
                flash = if (lt < 0.18f) (1f - lt / 0.18f) * 0.45f else 0f

                when (cut) {
                    0 -> {
                        // Cut 1 (11.0s): Manusia vs Buas — Steel meets claws
                        sub = "Baja Manusia menebas cakar Raja Buas di Kuil Naga!"
                        arena = GameCatalog.arenas[0]
                        val camAng = 22f + cutProg * 36f
                        setCamera(sin(Math.toRadians(camAng.toDouble())).toFloat() * 4.5f, 1.75f, cos(Math.toRadians(camAng.toDouble())).toFloat() * 4.5f, 0f, 1.05f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        val sep = 1.65f - sin(cutProg * PI.toFloat()) * 0.72f
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fHuman, -sep, 0f, 0f, 90f, FighterPoseState.SKILL_1, cutProg, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fBeast, sep, 0f, 0f, -90f, FighterPoseState.HEAVY_PUNCH, cutProg, totalTimeSec, false, false, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(-sep, 0f, 0f, 90f, ElementType.PHYSICAL, WeaponStyle.KATANA, 0xFF38BDF8, 0, false)
                            particles.spawnBurst(0f, 1.15f, 0f, 0xFFFFB800, 12, 6.5f, 100f)
                        }
                    }
                    1 -> {
                        // Cut 2 (13.8s): Malaikat vs Iblis — Sky descent vs Abyss
                        sub = "Sayap Malaikat menghantam kegelapan Kaisar Iblis!"
                        arena = GameCatalog.arenas[1] // Kastil Iblis
                        setCamera(-1.6f + cutProg * 3.2f, 2.0f + sin(cutProg * 3f) * 0.35f, 4.4f, 0f, 1.15f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        val angelY = (1f - cutProg) * 1.4f
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fAngel, -1.2f, angelY, 0f, 90f, FighterPoseState.HEAVY_KICK, cutProg, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemonBoss, 1.25f, 0f, 0f, -90f, FighterPoseState.COUNTER, cutProg, totalTimeSec, false, true, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(1.25f, 0f, 0f, -90f, ElementType.DARK, WeaponStyle.DARK_SCYTHE, 0xFFA855F7, 2, false)
                            particles.spawnBurst(0f, 1.2f, 0f, 0xFFFDE047, 12, 7f, 110f)
                        }
                    }
                    2 -> {
                        // Cut 3 (16.6s): Monster Raksasa vs Harimau Putih
                        sub = "Para Monster purba dan Pendekar Buas menggetarkan kawah!"
                        arena = GameCatalog.arenas[5] // Kawah Berapi
                        setCamera(sin(cutProg * 2.2f) * 3.8f, 1.55f, 4.7f - cutProg * 0.8f, 0f, 1.2f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fMonster, -1.4f, 0f, 0.2f, 90f, FighterPoseState.HEAVY_PUNCH, cutProg, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fTiger, 1.3f, sin(cutProg * PI.toFloat()) * 0.8f, -0.2f, -90f, FighterPoseState.LAUNCHER, cutProg, totalTimeSec, false, false, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(0f, 0f, 0f, 90f, ElementType.FIRE, WeaponStyle.TITAN_GAUNTLET, 0xFFF97316, 1, false)
                        }
                    }
                    else -> {
                        // Cut 4 (19.4s): 4-Way Melee Clash at Coliseum!
                        sub = "Delapan pewaris takhta bertempur habis-habisan di bawah bintang!"
                        arena = GameCatalog.arenas[7] // Koloseum
                        val orbit = cutProg * 75f
                        setCamera(sin(Math.toRadians(orbit.toDouble())).toFloat() * 5.6f, 2.35f, cos(Math.toRadians(orbit.toDouble())).toFloat() * 5.6f, 0f, 1.1f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fHuman, -1.5f, 0f, 0.9f, 65f, FighterPoseState.SKILL_2, cutProg, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fBeast, 1.5f, 0f, 0.9f, -65f, FighterPoseState.AIR_COMBO, cutProg, totalTimeSec, false, false, outline)
                        rigP3.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fAngel, -1.5f, 0f, -1.1f, 120f, FighterPoseState.SKILL_1, cutProg, totalTimeSec, false, true, outline)
                        rigP4.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemonGirl, 1.5f, 0f, -1.1f, -120f, FighterPoseState.HEAVY_KICK, cutProg, totalTimeSec, false, false, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(0f, 0.3f, 0f, 0f, ElementType.LIGHT, WeaponStyle.LIGHT_SPEAR, 0xFFFDE047, 1, false)
                            particles.spawnBurst(0f, 1.1f, 0f, 0xFF00E5FF, 16, 8f, 115f)
                        }
                    }
                }
            }

            // ACT 3 (22.2s - 33.2s): Verse 1B Direct Lyric Sync + Pre-Chorus Ignition Riser
            t < 33.2f -> {
                sceneIdx = 3
                title = "BAB III · KEBANGKITAN ELEMEN"
                when {
                    t < 25.0f -> {
                        // "Ancient dragons breathing fire and light"
                        val lt = t - 22.2f
                        val p = (lt / 2.8f).coerceIn(0f, 1f)
                        flash = if (lt < 0.16f) (1f - lt / 0.16f) * 0.42f else 0f
                        sub = "Para Naga Purba menghembuskan api suci dan cahaya langit!"
                        arena = GameCatalog.arenas[0]
                        setCamera(sin(p * 1.4f) * 4.4f, 1.85f + beatPulse * 0.1f, 4.6f - p * 0.6f, 0f, 1.15f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDragon, -1.1f, 0.25f, 0f, 65f, FighterPoseState.ULTIMATE_EXEC, p, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDragonKing, 1.25f, 0.4f, -0.4f, -65f, FighterPoseState.SKILL_3, p, totalTimeSec, false, true, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(-1.0f, 0.3f, 0f, 90f, ElementType.FIRE, WeaponStyle.DRAGON_FANG, 0xFFFF5722, 0, true)
                        }
                        if (Random.nextFloat() < 0.7f) particles.spawnBurst(0f, 1.2f, 0f, 0xFFFF6B00, 6, 6.2f, 110f)
                    }
                    t < 27.8f -> {
                        // "Demon shadows ready for the ultimate fight"
                        val lt = t - 25.0f
                        val p = (lt / 2.8f).coerceIn(0f, 1f)
                        flash = if (lt < 0.16f) (1f - lt / 0.16f) * 0.42f else 0f
                        sub = "Bayangan Iblis menyala siap menghadapi perang penghabisan!"
                        arena = GameCatalog.arenas[1]
                        setCamera(-sin(p * 1.6f) * 4.2f, 1.65f, 4.3f, 0f, 1.1f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemon, -1.15f, 0f, 0f, 75f, FighterPoseState.SKILL_2, p, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemonGirl, 1.2f, 0f, 0.3f, -85f, FighterPoseState.SKILL_3, p, totalTimeSec, false, true, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(-0.5f, 0f, 0f, 90f, ElementType.DARK, WeaponStyle.DARK_SCYTHE, 0xFFA855F7, 1, true)
                        }
                        if (Random.nextFloat() < 0.7f) particles.spawnBurst(0f, 1.1f, 0f, 0xFFA855F7, 6, 5.8f, 105f)
                    }
                    t < 30.5f -> {
                        // "Cybernetic gods and spirits collide"
                        val lt = t - 27.8f
                        val p = (lt / 2.7f).coerceIn(0f, 1f)
                        flash = if (lt < 0.16f) (1f - lt / 0.16f) * 0.42f else 0f
                        sub = "Dewa Siber dan Roh Kuno bertabrakan dalam kilatan energi neon!"
                        arena = GameCatalog.arenas[3] // Kota Siber
                        setCamera(0f, 1.9f + p * 0.4f, 4.8f - p * 0.5f, 0f, 1.1f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fCyber, -1.6f, 0f, 0f, 90f, FighterPoseState.SKILL_1, p, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fSpirit, 1.6f, 0.25f, 0f, -90f, FighterPoseState.SKILL_2, p, totalTimeSec, false, true, outline)
                        rigP3.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fCyberGirl, -2.5f, 0f, -0.8f, 70f, FighterPoseState.IDLE, p, totalTimeSec, false, true, outline)
                        if (newCueTriggered) {
                            introVfx.spawnForSkill(-1.4f, 0f, 0f, 90f, ElementType.TECH, WeaponStyle.PLASMA_BLADE, 0xFF00E5FF, 0, true)
                            introVfx.spawnForSkill(1.4f, 0.2f, 0f, -90f, ElementType.SPIRIT, WeaponStyle.SPIRIT_ORB, 0xFFEC4899, 1, true)
                        }
                    }
                    else -> {
                        // Pre-Chorus Riser (30.5s - 33.2s): "Feel the ignition from deep down inside!"
                        val lt = t - 30.5f
                        val p = (lt / 2.7f).coerceIn(0f, 1f)
                        sub = "Rasakan api kebangkitan meledak dari dalam jiwa!"
                        arena = GameCatalog.arenas[9]
                        val spinAng = p * 300f
                        val dist = 5.2f - p * 2.1f
                        setCamera(sin(Math.toRadians(spinAng.toDouble())).toFloat() * dist, 1.45f + p * 0.9f, cos(Math.toRadians(spinAng.toDouble())).toFloat() * dist, 0f, 1.2f, 0f)
                        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                        arenaRenderer.drawWorldThroneAndRacePillars(celShader, vpMatrix, cameraPos, lightDir, totalTimeSec, 0f, -1.8f, 0.85f + p * 0.15f, 8, 0xFFFFB800)

                        rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fHuman, -1.2f, p * 0.35f, 0.6f, 35f, FighterPoseState.ULTIMATE_WINDUP, p, totalTimeSec, false, true, outline)
                        rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fBeast, 1.2f, p * 0.35f, 0.6f, -35f, FighterPoseState.ULTIMATE_WINDUP, p, totalTimeSec, false, true, outline)
                        rigP3.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fAngel, 0f, 0.55f + p * 0.35f, 0f, 0f, FighterPoseState.ULTIMATE_WINDUP, p, totalTimeSec, false, true, outline)
                        particles.spawnBurst(0f, 1.3f, 0.2f, 0xFFFFB800, 9, 5f + p * 6f, 115f)
                        if (p > 0.78f) flash = ((p - 0.78f) / 0.22f) * 0.92f
                    }
                }
            }

            // ACT 4 (33.2s - 44.2s): CHORUS 1 DROP — "Shine bright legacy... Rise up warriors claim your own throne!"
            t < 44.2f -> {
                sceneIdx = 4
                title = "REBUT TAHTA SANG NAGA!"
                sub = when {
                    t < 38.8f -> "Bangkitlah para pejuang — bersinarlah demi kejayaan rasmu!"
                    else -> "Di arena inilah legenda sejati mengklaim Mahkota Tahta Dunia!"
                }
                arena = GameCatalog.arenas[9] // Dimensi Akhir
                val lt = t - 33.2f
                val subPhase = ((lt) / 2.75f).toInt().coerceIn(0, 3)
                val localP = ((lt % 2.75f) / 2.75f).coerceIn(0f, 1f)
                flash = when {
                    lt < 0.45f -> (1f - lt / 0.45f) * 0.95f
                    (lt % 2.75f) < 0.14f -> (1f - (lt % 2.75f) / 0.14f) * 0.35f
                    else -> 0f
                }

                // Dynamic Chorus Camera Cuts every 4 beats
                val camOrbit = -55f + lt * 26f
                val camDist = if (subPhase % 2 == 0) 6.6f - localP * 1.1f else 5.2f
                val camY = if (subPhase == 1) 2.65f else 1.75f + beatPulse * 0.14f
                setCamera(
                    sin(Math.toRadians(camOrbit.toDouble())).toFloat() * camDist,
                    camY,
                    cos(Math.toRadians(camOrbit.toDouble())).toFloat() * camDist,
                    0f, 1.35f, -0.4f
                )

                arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                arenaRenderer.drawWorldThroneAndRacePillars(
                    celShader, vpMatrix, cameraPos, lightDir, totalTimeSec,
                    throneX = 0f, throneZ = -2.2f,
                    awakenProgress = 1.0f, litPillars = 8, throneGlowHex = 0xFFFFB800
                )

                val airArc = sin(localP * PI.toFloat()) * 1.15f
                rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fHuman, -1.35f, airArc * 0.4f, 1.1f, 78f, if (subPhase % 2 == 0) FighterPoseState.LAUNCHER else FighterPoseState.AIR_COMBO, localP, totalTimeSec, false, true, outline)
                rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemonBoss, 1.35f, airArc, 1.1f, -78f, FighterPoseState.HIT_STUN, localP, totalTimeSec, false, true, outline)
                rigP3.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDragon, -2.5f, 0f, -0.1f, 45f, FighterPoseState.SKILL_1, localP, totalTimeSec, false, true, outline)
                rigP4.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fBeast, 2.5f, 0f, -0.1f, -45f, FighterPoseState.HEAVY_KICK, localP, totalTimeSec, false, true, outline)

                if (newCueTriggered) {
                    introVfx.spawnForSkill(-1.2f, 0.3f, 1.1f, 90f, ElementType.LIGHT, WeaponStyle.KATANA, 0xFFFFB800, 0, true)
                    introVfx.spawnForSkill(2.2f, 0f, 0f, -45f, ElementType.FIRE, WeaponStyle.CLAWS, 0xFFF97316, 1, false)
                    particles.spawnBurst(0f, 1.4f, 0.8f, 0xFFFFB800, 18, 9.5f, 130f)
                }
            }

            // ACT 5 (44.2s - 55.5s): CHORUS CLIMAX — Ultimate Collisions + 4-Beat Staccato Finishers
            t < 55.5f -> {
                sceneIdx = 5
                title = "SERANGAN PAMUNGKAS PENENTU TAKDIR"
                arena = GameCatalog.arenas[9]

                if (t < 49.8f) {
                    sub = "Naga Api dan Kaisar Iblis melepaskan Jurus Pamungkas bersamaan!"
                    val lt = t - 44.2f
                    val p = (lt / 5.6f).coerceIn(0f, 1f)
                    flash = if (lt < 0.22f) (1f - lt / 0.22f) * 0.55f else 0f
                    setCamera(sin(lt * 1.4f) * 4.9f, 1.55f + beatPulse * 0.12f, cos(lt * 1.4f) * 4.9f, 0f, 1.2f, 0f)
                    arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                    arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                    arenaRenderer.drawWorldThroneAndRacePillars(celShader, vpMatrix, cameraPos, lightDir, totalTimeSec, 0f, -2.5f, 1.0f, 8, 0xFFEF4444)

                    val gap = 2.0f - p * 0.85f
                    rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDragonKing, -gap, 0.35f, 0.5f, 90f, FighterPoseState.ULTIMATE_EXEC, p, totalTimeSec, false, true, outline)
                    rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fDemonBoss, gap, 0.35f, 0.5f, -90f, FighterPoseState.ULTIMATE_EXEC, p, totalTimeSec, false, true, outline)

                    if (newCueTriggered) {
                        introVfx.spawnForSkill(-gap, 0.4f, 0.5f, 90f, ElementType.FIRE, WeaponStyle.DRAGON_FANG, 0xFFFF5722, 2, true)
                        introVfx.spawnForSkill(gap, 0.4f, 0.5f, -90f, ElementType.DARK, WeaponStyle.DARK_SCYTHE, 0xFFA855F7, 2, true)
                    }
                    particles.spawnBurst(0f, 1.35f, 0.5f, 0xFFFF5722, 7, 7f, 120f)
                    particles.spawnBurst(0f, 1.35f, 0.5f, 0xFFA855F7, 7, 7f, 120f)
                } else {
                    // 49.8s - 55.5s: 4 Staccato Drum Flash-Cuts (~1.42s each: 49.8, 51.2, 52.6, 54.0)
                    sub = "Tak ada kata mundur — satu dentuman terakhir menaklukkan arena!"
                    val stacIdx = ((t - 49.8f) / 1.42f).toInt().coerceIn(0, 3)
                    val lt = (t - 49.8f) - stacIdx * 1.42f
                    val p = (lt / 1.42f).coerceIn(0f, 1f)
                    val risingWhite = if (t >= 54.4f) ((t - 54.4f) / 1.1f).coerceIn(0f, 1f) else 0f
                    flash = max(if (lt < 0.14f) (1f - lt / 0.14f) * 0.52f else 0f, risingWhite)

                    val showcaseFighters = arrayOf(fHuman, fBeastBoss, fCyber, fAngel)
                    val showcaseColors = longArrayOf(0xFF38BDF8, 0xFFF97316, 0xFF00E5FF, 0xFFFDE047)
                    val hero = showcaseFighters[stacIdx]
                    val side = if (stacIdx % 2 == 0) 1f else -1f

                    setCamera(side * 1.4f, 1.55f, 3.2f - p * 0.5f, 0f, 1.15f, 0f)
                    arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                    arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                    rigP1.drawFighter(celShader, vpMatrix, cameraPos, lightDir, hero, 0f, 0.15f, 0f, side * -18f, FighterPoseState.ULTIMATE_EXEC, p, totalTimeSec, false, true, outline)
                    if (newCueTriggered) {
                        introVfx.spawnForSkill(0f, 0.25f, 0f, 0f, hero.skills.first().element, hero.visual.weaponStyle, showcaseColors[stacIdx], 2, true)
                        particles.spawnBurst(0f, 1.3f, 0f, showcaseColors[stacIdx], 20, 10f, 145f)
                    }
                }
            }

            // ACT 6 (55.5s - 61.5s): Guitar Solo Crash -> Royal World Throne Lineup & Title Reveal
            else -> {
                sceneIdx = 6
                title = "ANIME CLASH: LEGENDS OF RACES"
                sub = "Siapkan jurusmu — Rebut Tahta Dunia sekarang!"
                arena = menuArena
                val lt = t - 55.5f
                flash = (1f - lt / 1.4f).coerceIn(0f, 1f)
                logoReveal = true

                val camDist = 4.6f + lt * 0.35f
                setCamera(sin(lt * 0.35f) * 1.2f, 1.95f, camDist, 0f, 1.25f, -0.5f)
                arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
                arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)
                arenaRenderer.drawWorldThroneAndRacePillars(
                    celShader, vpMatrix, cameraPos, lightDir, totalTimeSec,
                    throneX = 0f, throneZ = -2.3f,
                    awakenProgress = 1.0f, litPillars = 8, throneGlowHex = 0xFFFFB800
                )

                // Hero Alliance standing unified before the World Throne!
                rigP1.drawFighter(
                    celShader, vpMatrix, cameraPos, lightDir, menuFighter,
                    0f, 0f, 0.85f, 8f, FighterPoseState.VICTORY, 0.65f, totalTimeSec,
                    false, true, outline,
                    overridePrimaryColor = menuPrimaryOverride,
                    overrideAuraColor = menuAuraOverride,
                    overrideOutfit = menuOutfitOverride,
                    overrideHair = menuHairOverride
                )
                rigP2.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fBeast, -1.65f, 0f, 0.25f, 22f, FighterPoseState.VICTORY, 0.55f, totalTimeSec, false, true, outline)
                rigP3.drawFighter(celShader, vpMatrix, cameraPos, lightDir, fAngel, 1.65f, 0f, 0.25f, -22f, FighterPoseState.VICTORY, 0.55f, totalTimeSec, false, true, outline)

                if (Random.nextFloat() < 0.65f) {
                    particles.spawnAuraWisp(0f, 1.1f, -1.5f, 0xFFFFB800, 1.6f)
                }
                if (t >= 61.5f && !openingCompletedDispatched) {
                    openingCompletedDispatched = true
                    onOpeningComplete()
                }
            }
        }

        introVfx.update(dt)
        introVfx.draw(celShader, vpMatrix, sharedMeshes)
        particles.update(dt)
        particles.draw(particleShader, vpMatrix)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.04f) {
            hudEmitAccum = 0f
            onOpeningUpdate(
                OpeningStateSnapshot(
                    elapsedSec = t,
                    totalDurationSec = 61.5f,
                    sceneIndex = sceneIdx,
                    sceneTitle = title,
                    sceneSubtitle = sub,
                    beatPulse = beatPulse,
                    whiteFlashAlpha = flash,
                    showLogoReveal = logoReveal,
                    canSkip = t >= 2.0f
                )
            )
        }
    }

    private fun renderMainMenu(dt: Float, outline: Boolean) {
        val camAngle = sin(totalTimeSec * 0.28f) * 14f
        val cx = sin(Math.toRadians(camAngle.toDouble())).toFloat() * 4.4f + 1.15f // shift hero slightly right for left-aligned menu
        val cz = cos(Math.toRadians(camAngle.toDouble())).toFloat() * 4.4f
        setCamera(cx, 1.75f, cz, 0.85f, 1.15f, 0f)

        arenaRenderer.drawSky(skyShader, menuArena, totalTimeSec)
        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, menuArena, totalTimeSec)

        rigP1.drawFighter(
            celShader, vpMatrix, cameraPos, lightDir, menuFighter,
            0.35f, 0f, 0f, -18f, FighterPoseState.IDLE, 0f, totalTimeSec,
            isBlocking = false, isUltGlow = false, drawOutline = outline,
            overridePrimaryColor = menuPrimaryOverride, overrideAuraColor = menuAuraOverride,
            overrideOutfit = menuOutfitOverride, overrideHair = menuHairOverride
        )

        if (Random.nextFloat() < 0.3f * graphicsQuality.particleScale) {
            particles.spawnAuraWisp(0.35f, 0.3f, 0f, menuAuraOverride ?: menuFighter.visual.auraColor)
        }
        particles.update(dt)
        particles.draw(particleShader, vpMatrix)
    }

    private fun renderCharacterPreview(dt: Float, outline: Boolean) {
        previewYaw += dt * 28f
        setCamera(0.8f, 1.65f, 3.6f, 0.45f, 1.1f, 0f)
        arenaRenderer.drawSky(skyShader, menuArena, totalTimeSec)
        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, menuArena, totalTimeSec)
        rigP1.drawFighter(
            celShader, vpMatrix, cameraPos, lightDir, menuFighter,
            0.35f, 0f, 0f, previewYaw, FighterPoseState.VICTORY, 0.5f, totalTimeSec,
            isBlocking = false, isUltGlow = true, drawOutline = outline,
            overridePrimaryColor = menuPrimaryOverride, overrideAuraColor = menuAuraOverride,
            overrideOutfit = menuOutfitOverride, overrideHair = menuHairOverride
        )
        if (Random.nextFloat() < 0.4f * graphicsQuality.particleScale) {
            particles.spawnAuraWisp(0.35f, 0.3f, 0f, menuAuraOverride ?: menuFighter.visual.auraColor, 1.2f)
        }
        particles.update(dt)
        particles.draw(particleShader, vpMatrix)
    }

    private fun renderGachaSummon(dt: Float) {
        val arena = GameCatalog.arenas[9]
        val p = gachaProgress.coerceIn(0f, 1f)
        val camOrbit = totalTimeSec * (42f + p * 110f)
        val camDist = 5.4f - p * 2.1f + if (p > 0.78f) sin(p * 40f) * 0.18f else 0f
        val camX = sin(Math.toRadians(camOrbit.toDouble())).toFloat() * camDist * 0.45f
        val camZ = cos(Math.toRadians(camOrbit.toDouble())).toFloat() * camDist
        setCamera(camX, 1.9f + (1f - p) * 0.6f, camZ, 0f, 1.25f, 0f)

        arenaRenderer.drawSky(skyShader, arena, totalTimeSec)
        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, arena, totalTimeSec)

        // Bind celShader for 3D Summon Portal geometry
        celShader.use()
        GLES30.glUniform3fv(celShader.uniformLocation("uLightDir"), 1, lightDir, 0)
        GLES30.glUniform3fv(celShader.uniformLocation("uCameraPos"), 1, cameraPos, 0)
        val rimRgba = Math3D.colorToRgba(gachaBurstColor, 1f)
        GLES30.glUniform4fv(celShader.uniformLocation("uRimColor"), 1, rimRgba, 0)

        // Outer floor magic ring
        drawGachaPart(sharedMeshes.auraRing, gachaBurstColor, 0.9f, 0f, 0.08f, 0f, totalTimeSec * 140f, 0f, 0f, 2.8f + p * 0.6f)
        // Tilting mystic gyroscopic rings around the core
        drawGachaPart(sharedMeshes.haloRing, 0xFF00E5FF, 0.95f, 0f, 1.35f, 0f, totalTimeSec * 190f, 45f + p * 180f, totalTimeSec * 70f, 4.6f)
        drawGachaPart(sharedMeshes.haloRing, gachaBurstColor, 1.0f, 0f, 1.35f, 0f, -totalTimeSec * 220f, -40f, totalTimeSec * 95f, 3.6f + p * 1.4f)

        // Central ascending energy core orb
        val coreScale = 1.6f + p * 3.4f + sin(totalTimeSec * 14f) * 0.25f
        val coreColor = if (p > 0.72f) 0xFFFFFFFF else gachaBurstColor
        drawGachaPart(sharedMeshes.spiritOrb, coreColor, 1.0f, 0f, 1.35f, 0f, totalTimeSec * 180f, 0f, 0f, coreScale)

        // Orbiting crystal shards spiralling inward
        val shardCount = 6
        val orbitR = (1f - p * 0.65f) * 2.1f + 0.4f
        for (i in 0 until shardCount) {
            val ang = Math.toRadians((totalTimeSec * (110f + p * 220f) + i * (360f / shardCount)).toDouble())
            val sx = cos(ang).toFloat() * orbitR
            val sz = sin(ang).toFloat() * orbitR
            val sy = 0.75f + sin(totalTimeSec * 5f + i) * 0.35f + p * 0.65f
            drawGachaPart(sharedMeshes.spearHead, if (i % 2 == 0) gachaBurstColor else 0xFF00E5FF, 0.95f, sx, sy, sz, totalTimeSec * 200f, 25f, 0f, 1.5f)
        }

        // Dynamic multi-stage particle spiral + climax burst
        particles.spawnBurst(0f, 1.35f, 0f, gachaBurstColor, if (p > 0.68f) 14 else 7, speed = 3.5f + p * 9f, size = 105f + p * 55f)
        if (p > 0.35f && Random.nextFloat() < 0.75f) {
            particles.spawnBurst(0f, 1.35f, 0f, 0xFF00E5FF, 4, speed = 4f + p * 6f, size = 90f)
        }
        if (p > 0.75f) {
            particles.spawnBurst(0f, 1.35f, 0f, 0xFFFFFFFF, 10, speed = 10f, size = 140f)
        }
        particles.update(dt)
        particles.draw(particleShader, vpMatrix)
    }

    private fun drawGachaPart(
        mesh: Mesh3D,
        colorHex: Long,
        emissive: Float,
        tx: Float, ty: Float, tz: Float,
        ry: Float, rx: Float, rz: Float,
        scale: Float
    ) {
        val model = FloatArray(16)
        val mvp = FloatArray(16)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(model, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(model, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(model, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(model, 0, scale, scale, scale)
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, model, 0)

        GLES30.glUniformMatrix4fv(celShader.uniformLocation("uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(celShader.uniformLocation("uMVP"), 1, false, mvp, 0)
        val rgba = Math3D.colorToRgba(colorHex)
        GLES30.glUniform4fv(celShader.uniformLocation("uColor"), 1, rgba, 0)
        GLES30.glUniform1f(celShader.uniformLocation("uEmissive"), emissive)
        GLES30.glUniform1f(celShader.uniformLocation("uOutlineWidth"), 0f)
        GLES30.glUniform1f(celShader.uniformLocation("uIsOutline"), 0f)
        mesh.draw()
    }

    private fun renderFighting(dt: Float, outline: Boolean) {
        combatEngine.step(dt)

        val p1 = combatEngine.p1
        val p2 = combatEngine.p2

        // Dynamic Tekken-like 3D camera tracking midpoint + angle + Ultimate zoom
        val midX = (p1.x + p2.x) * 0.5f
        val midY = ((p1.y + p2.y) * 0.5f) + 1.12f
        val midZ = (p1.z + p2.z) * 0.5f

        val dx = p2.x - p1.x
        val dz = p2.z - p1.z
        val sep = sqrt(dx * dx + dz * dz).coerceIn(1.6f, 9.5f)

        // Perpendicular camera offset for true 3D side view that rotates as fighters sidestep
        val nx = -dz / sep.coerceAtLeast(0.1f)
        val nz = dx / sep.coerceAtLeast(0.1f)

        val shakeX = (Random.nextFloat() - 0.5f) * combatEngine.cameraShake * 0.65f
        val shakeY = (Random.nextFloat() - 0.5f) * combatEngine.cameraShake * 0.65f

        if (combatEngine.ultimateCutsceneTimer > 0f) {
            val att = if (combatEngine.ultimateAttackerIsP1) p1 else p2
            val orbitAng = totalTimeSec * 90f
            val ox = cos(Math.toRadians(orbitAng.toDouble())).toFloat() * 3.1f
            val oz = sin(Math.toRadians(orbitAng.toDouble())).toFloat() * 3.1f
            setCamera(att.x + ox + shakeX, att.y + 1.6f + shakeY, att.z + oz, att.x, att.y + 1.15f, att.z)
        } else {
            val camDist = (sep * 1.15f + 3.0f).coerceIn(4.4f, 9.2f)
            val camHeight = 1.95f + (sep * 0.14f)
            setCamera(
                midX + nx * camDist + shakeX,
                camHeight + shakeY,
                midZ + nz * camDist,
                midX,
                midY,
                midZ
            )
        }

        arenaRenderer.drawSky(skyShader, combatEngine.arena, totalTimeSec)
        arenaRenderer.drawArena(celShader, vpMatrix, cameraPos, lightDir, combatEngine.arena, totalTimeSec)

        val p1Prog = if (p1.stateDuration > 0f) (p1.stateTimer / p1.stateDuration).coerceIn(0f, 1f) else 0f
        val p2Prog = if (p2.stateDuration > 0f) (p2.stateTimer / p2.stateDuration).coerceIn(0f, 1f) else 0f

        rigP1.drawFighter(
            celShader, vpMatrix, cameraPos, lightDir, p1.def,
            p1.x, p1.y, p1.z, p1.facingYaw, p1.pose, p1Prog, totalTimeSec,
            isBlocking = p1.pose == FighterPoseState.GUARD,
            isUltGlow = p1.activeMoveIsUlt || p1.ultGauge >= 100f,
            drawOutline = outline,
            overridePrimaryColor = p1.overridePrimaryColor,
            overrideAuraColor = p1.overrideAuraColor,
            overrideOutfit = p1.overrideOutfitStyle,
            overrideHair = p1.overrideHairStyle
        )

        rigP2.drawFighter(
            celShader, vpMatrix, cameraPos, lightDir, p2.def,
            p2.x, p2.y, p2.z, p2.facingYaw, p2.pose, p2Prog, totalTimeSec,
            isBlocking = p2.pose == FighterPoseState.GUARD,
            isUltGlow = p2.activeMoveIsUlt || p2.bossPhase >= 2,
            drawOutline = outline
        )

        combatEngine.skillVfx.draw(celShader, vpMatrix, sharedMeshes)
        particles.draw(particleShader, vpMatrix)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.032f) {
            hudEmitAccum = 0f
            onHudUpdate(combatEngine.snapshot())
        }
    }

    private fun setCamera(eyeX: Float, eyeY: Float, eyeZ: Float, cx: Float, cy: Float, cz: Float) {
        cameraPos[0] = eyeX; cameraPos[1] = eyeY; cameraPos[2] = eyeZ
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, cx, cy, cz, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }
}
