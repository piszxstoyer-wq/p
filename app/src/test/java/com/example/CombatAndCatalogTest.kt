package com.example

import com.example.audio.SoundEngine
import com.example.combat.CombatAction
import com.example.combat.CombatEngine
import com.example.data.GameCatalog
import com.example.engine3d.ParticleSystem3D
import com.example.model.AiDifficulty
import com.example.model.GameMode
import com.example.model.Race
import com.example.model.Rarity
import org.junit.Assert.*
import org.junit.Test

class CombatAndCatalogTest {

    @Test
    fun catalogHasAllEightRacesEightRaritiesTenArenasAndFiveBosses() {
        val racesPresent = GameCatalog.fighters.map { it.race }.toSet()
        assertEquals(Race.entries.toSet(), racesPresent)
        val raritiesPresent = GameCatalog.fighters.map { it.rarity }.toSet()
        assertEquals(Rarity.entries.toSet(), raritiesPresent)
        assertEquals(10, GameCatalog.arenas.size)
        assertEquals(5, GameCatalog.bosses.size)
        assertTrue(GameCatalog.fighters.all { it.skills.size == 3 })
    }

    @Test
    fun combatEngineDealsDamageAndBuildsCombo() {
        val sound = SoundEngine()
        val particles = ParticleSystem3D()
        val engine = CombatEngine(sound, particles)
        val p1 = GameCatalog.findFighter("ren_hayato")
        val p2 = GameCatalog.findFighter("fenrir_fang")
        val arena = GameCatalog.arenas.first()

        engine.startMatch(p1, 1, 0, null, null, p2, 1, arena, GameMode.PRACTICE, AiDifficulty.EASY)
        // Skip countdown
        repeat(40) { engine.step(0.016f) }
        // Close distance and strike
        engine.p1.x = -0.6f
        engine.p2.x = 0.6f
        val startHp = engine.p2.hp
        engine.triggerAction(true, CombatAction.HEAVY_PUNCH)
        repeat(35) { engine.step(0.016f) }

        assertTrue("Expected opponent HP to decrease after heavy punch", engine.p2.hp < startHp)
        assertTrue("Expected combo count >= 1", engine.p1MaxCombo >= 1)
    }

    @Test
    fun adminCheatsProvideGodModeUnlimitedUltAndOneHitKo() {
        val sound = SoundEngine()
        val particles = ParticleSystem3D()
        val engine = CombatEngine(sound, particles)
        val p1 = GameCatalog.findFighter("ren_hayato")
        val p2 = GameCatalog.findFighter("fenrir_fang")
        val arena = GameCatalog.arenas.first()

        engine.adminGodMode = true
        engine.adminUnlimitedUlt = true
        engine.adminOneHitKo = true

        engine.startMatch(p1, 1, 0, null, null, p2, 1, arena, GameMode.VERSUS_AI, AiDifficulty.HARD)
        repeat(150) { engine.step(0.016f) }

        // Unlimited Ult keeps gauge at 100 and allows instant Ultimate trigger
        assertEquals(100f, engine.p1.ultGauge, 0.01f)
        engine.p1.x = -0.6f
        engine.p2.x = 0.6f

        // Enemy attacks P1 while God Mode is enabled -> P1 takes zero damage
        engine.triggerAction(false, CombatAction.HEAVY_PUNCH)
        repeat(35) { engine.step(0.016f) }
        assertEquals(engine.p1.maxHp, engine.p1.hp, 0.01f)

        // P1 attacks enemy with 1-Hit KO enabled -> instant KO
        engine.triggerAction(true, CombatAction.LIGHT_PUNCH)
        repeat(35) { engine.step(0.016f) }
        assertEquals(0f, engine.p2.hp, 0.01f)
        assertTrue(engine.isFinished)
        assertTrue(engine.playerWon)
    }

    @Test
    fun jumpAirAttackSkillVfxAndDeadzoneWorkProperly() {
        val sound = SoundEngine()
        val particles = ParticleSystem3D()
        val engine = CombatEngine(sound, particles)
        val p1 = GameCatalog.findFighter("ren_hayato")
        val p2 = GameCatalog.findFighter("fenrir_fang")
        val arena = GameCatalog.arenas.first()

        engine.startMatch(p1, 1, 0, null, null, p2, 1, arena, GameMode.PRACTICE, AiDifficulty.EASY)
        repeat(40) { engine.step(0.016f) }

        // Stationary deadzone: slight joystick noise does not move fighter
        val initialX = engine.p1.x
        engine.p1Input.joyX = 0.10f
        engine.p1Input.joyY = -0.08f
        repeat(15) { engine.step(0.016f) }
        assertEquals(initialX, engine.p1.x, 0.001f)

        // Jump action lifts P1 off ground
        engine.triggerAction(true, CombatAction.JUMP)
        repeat(8) { engine.step(0.016f) }
        assertTrue("Expected fighter y > 0.3f after jumping", engine.p1.y > 0.3f)

        // Air attack executes cleanly while airborne
        engine.triggerAction(true, CombatAction.LIGHT_KICK)
        assertEquals(com.example.engine3d.FighterPoseState.AIR_COMBO, engine.p1.pose)

        // Land back down and trigger SKILL_1 -> cooldown activates & match keeps running smoothly
        repeat(60) { engine.step(0.016f) }
        assertEquals(0f, engine.p1.y, 0.001f)
        engine.triggerAction(true, CombatAction.SKILL_1)
        assertTrue("Expected SKILL_1 cooldown to start", engine.p1.skillCooldowns[0] > 0f)
    }

    @Test
    fun catalogIncludesAllBodyArchetypesOutfitsAndHairstylesAndSupportsDynamicPacks() {
        val archetypes = GameCatalog.baseFighters.map { it.visual.bodyArchetype }.toSet()
        assertEquals(com.example.model.BodyArchetype.entries.toSet(), archetypes)

        val outfits = GameCatalog.baseFighters.map { it.visual.outfitStyle }.toSet()
        assertTrue("Expected at least 5 distinct outfits in base roster", outfits.size >= 5)

        val hairs = GameCatalog.baseFighters.map { it.visual.hairStyle }.toSet()
        assertTrue("Expected at least 5 distinct hairstyles in base roster", hairs.size >= 5)

        val samplePackFighter = GameCatalog.findFighter("lilith_veil").copy(
            id = "dlc_test_kitsune",
            name = "Kitsune Uji",
            visual = GameCatalog.findFighter("lilith_veil").visual.copy(
                bodyArchetype = com.example.model.BodyArchetype.BEAST_CREATURE,
                outfitStyle = com.example.model.OutfitStyle.KIMONO_HAKAMA,
                hairStyle = com.example.model.HairStyle3D.TWIN_TAILS
            )
        )
        GameCatalog.registerPackFighters("test_pack", listOf(samplePackFighter))
        assertTrue(GameCatalog.fighters.any { it.id == "dlc_test_kitsune" })
        GameCatalog.unregisterPackFighters("test_pack")
        assertFalse(GameCatalog.fighters.any { it.id == "dlc_test_kitsune" })
    }
}
