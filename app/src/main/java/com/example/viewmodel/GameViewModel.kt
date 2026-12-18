package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioSettingsState
import com.example.audio.MusicMood
import com.example.audio.OpeningAudioPlayer
import com.example.audio.SfxType
import com.example.audio.SoundEngine
import com.example.combat.CombatAction
import com.example.combat.CombatEngine
import com.example.combat.CombatHudSnapshot
import com.example.combat.PracticeAiMode
import com.example.data.*
import com.example.engine3d.*
import com.example.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ScreenRoute {
    AUTH,
    OPENING,
    MAIN_MENU,
    CHARACTER_ROSTER,
    PRE_MATCH_SETUP,
    BATTLE,
    GACHA,
    SHOP,
    STORY,
    ARCADE,
    BOSS_BATTLE,
    SURVIVAL,
    REWARDS,
    SETTINGS,
    AI_STUDIO,
    RESOURCE_CENTER
}

data class SummonAnimState(
    val active: Boolean = false,
    val progress: Float = 0f,
    val phaseLabel: String = "",
    val bestRarity: Rarity = Rarity.COMMON
)

data class ActiveMatchContext(
    val mode: GameMode,
    val p1Id: String,
    val p2Id: String,
    val arenaId: String,
    val difficulty: AiDifficulty,
    val arcadeStage: Int = 1,
    val survivalStreak: Int = 0,
    val storyChapter: StoryChapterDef? = null
)

data class StoryDialogueOverlayState(
    val chapter: StoryChapterDef,
    val isPostMatch: Boolean,
    val lines: List<Pair<String, String>>,
    val lineIndex: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repo = GameRepository(db.gameDao())
    private val settingsStore = SettingsDataStore(application)
    val resourcePackManager = ResourcePackManager(application)

    val soundEngine = SoundEngine()
    private val openingAudioPlayer = OpeningAudioPlayer(application)
    val particles = ParticleSystem3D()
    val combatEngine = CombatEngine(soundEngine, particles)

    private val _currentRoute = MutableStateFlow(ScreenRoute.AUTH)
    val currentRoute: StateFlow<ScreenRoute> = _currentRoute.asStateFlow()

    private val _currentUser = MutableStateFlow<UserAccountEntity?>(null)
    val currentUser: StateFlow<UserAccountEntity?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _hudState = MutableStateFlow(CombatHudSnapshot())
    val hudState: StateFlow<CombatHudSnapshot> = _hudState.asStateFlow()

    private val _openingState = MutableStateFlow(OpeningStateSnapshot())
    val openingState: StateFlow<OpeningStateSnapshot> = _openingState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _gachaResult = MutableStateFlow<List<FighterDef>?>(null)
    val gachaResult: StateFlow<List<FighterDef>?> = _gachaResult.asStateFlow()

    private val _summonState = MutableStateFlow(SummonAnimState())
    val summonState: StateFlow<SummonAnimState> = _summonState.asStateFlow()
    val isSummoningAnim: StateFlow<Boolean> = _summonState.map { it.active }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _selectedModeForSetup = MutableStateFlow(GameMode.VERSUS_AI)
    val selectedModeForSetup: StateFlow<GameMode> = _selectedModeForSetup.asStateFlow()

    private val _selectedOpponentId = MutableStateFlow("fenrir_fang")
    val selectedOpponentId: StateFlow<String> = _selectedOpponentId.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(AiDifficulty.NORMAL)
    val selectedDifficulty: StateFlow<AiDifficulty> = _selectedDifficulty.asStateFlow()

    private val _matchContext = MutableStateFlow<ActiveMatchContext?>(null)
    val matchContext: StateFlow<ActiveMatchContext?> = _matchContext.asStateFlow()

    private val _storyDialogue = MutableStateFlow<StoryDialogueOverlayState?>(null)
    val storyDialogue: StateFlow<StoryDialogueOverlayState?> = _storyDialogue.asStateFlow()

    private val _arcadeEndingShown = MutableStateFlow(false)
    val arcadeEndingShown: StateFlow<Boolean> = _arcadeEndingShown.asStateFlow()

    val wallet = repo.walletFlow.map { it ?: PlayerWalletEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerWalletEntity())

    val ownedFighters = repo.ownedFightersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopInventory = repo.shopInventoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gachaHistory = repo.gachaHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pityMap = repo.pityFlow.map { list -> list.associate { it.bannerId to it.pityCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val storyProgress = repo.storyProgressFlow.map { list -> list.filter { it.completed }.map { it.chapterId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val achievementProgress = repo.achievementsFlow.map { list -> list.associateBy { it.achievementId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val appSettings = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsData())

    val effectiveAdminFlags: StateFlow<AdminModFlags> = combine(_currentUser, appSettings) { user, settings ->
        if (user?.isAdmin == true) settings.adminFlags else AdminModFlags()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminModFlags())

    val glRenderer: ClashGLRenderer = ClashGLRenderer(
        combatEngine = combatEngine,
        particles = particles,
        onHudUpdate = { snap ->
            _hudState.value = snap
        },
        onOpeningUpdate = { snap ->
            _openingState.value = snap
        },
        onOpeningComplete = {
            viewModelScope.launch {
                finishOpeningToMenu()
            }
        }
    )

    val resourcePacks = resourcePackManager.packsState
    val customPackFighters = resourcePackManager.customFighters
    val downloadingPackId = resourcePackManager.downloadingPackId
    val resourceDownloadError = resourcePackManager.downloadError
    val downloadedBytesTotal = resourcePackManager.downloadedBytesTotal

    private var matchRewardProcessed = false

    init {
        soundEngine.start()
        soundEngine.currentMood = MusicMood.MAIN_MENU
        glRenderer.sceneMode = RenderSceneMode.MAIN_MENU

        glRenderer.openingTimeProvider = { openingAudioPlayer.getPositionSec() }

        viewModelScope.launch {
            repo.ensureInitialized()
            val cachedIds = resourcePackManager.loadAllCachedPacks()
            if (cachedIds.isNotEmpty()) {
                repo.unlockDownloadedFighters(cachedIds)
            }
        }

        viewModelScope.launch {
            appSettings.collect { settings ->
                soundEngine.settings = settings.audio
                openingAudioPlayer.applyVolume(settings.audio)
                glRenderer.graphicsQuality = settings.graphicsQuality
                glRenderer.targetFps = settings.targetFps
            }
        }

        viewModelScope.launch {
            effectiveAdminFlags.collect { flags ->
                combatEngine.adminGodMode = flags.godMode
                combatEngine.adminUnlimitedUlt = flags.unlimitedUlt
                combatEngine.adminOneHitKo = flags.oneHitKo
            }
        }

        viewModelScope.launch {
            combine(wallet, shopInventory, appSettings, GameCatalog.catalogVersionFlow) { w, inv, settings, _ ->
                Triple(w, inv, settings)
            }.collect { (w, inv, settings) ->
                val fighter = GameCatalog.findFighter(w.selectedFighterId)
                val arena = GameCatalog.findArena(w.selectedArenaId)
                val equippedSkins = inv.filter { it.equipped }.mapNotNull { e ->
                    GameCatalog.shopItems.firstOrNull { it.id == e.itemId }
                }
                val skinOverride = equippedSkins.firstOrNull {
                    it.targetFighterId == null || it.targetFighterId == fighter.id
                }
                val wardrobe = settings.wardrobeOverrides[fighter.id]
                glRenderer.menuFighter = fighter
                glRenderer.menuArena = arena
                glRenderer.menuPrimaryOverride = skinOverride?.overridePrimaryColor
                glRenderer.menuAuraOverride = skinOverride?.overrideAuraColor
                glRenderer.menuOutfitOverride = wardrobe?.outfitStyle
                glRenderer.menuHairOverride = wardrobe?.hairStyle
                soundEngine.currentArenaTheme = arena.themeType
            }
        }

        // Observe match completion to grant rewards & track achievements
        viewModelScope.launch {
            _hudState.collect { snap ->
                if (snap.isFinished && !matchRewardProcessed) {
                    matchRewardProcessed = true
                    handleMatchCompleted(snap)
                }
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            repo.login(username, password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _authError.value = null
                    settingsStore.setLoggedInUser(user.usernameKey)
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    if (user.isAdmin) {
                        showToast("Masuk sebagai Admin (${user.displayUsername}) — Panel Admin tersedia!")
                    } else {
                        showToast("Selamat datang kembali, ${user.displayUsername}!")
                    }
                    if (!appSettings.value.hasSeenIntroOnce) {
                        startOpeningSequence()
                    } else {
                        navigateTo(ScreenRoute.MAIN_MENU)
                    }
                }
                .onFailure {
                    soundEngine.playSfx(SfxType.UI_CLICK)
                    _authError.value = it.message ?: "Gagal masuk ke akun"
                }
        }
    }

    fun register(username: String, password: String) {
        viewModelScope.launch {
            repo.register(username, password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _authError.value = null
                    settingsStore.setLoggedInUser(user.usernameKey)
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast("Akun ${user.displayUsername} berhasil didaftarkan!")
                    if (!appSettings.value.hasSeenIntroOnce) {
                        startOpeningSequence()
                    } else {
                        navigateTo(ScreenRoute.MAIN_MENU)
                    }
                }
                .onFailure {
                    soundEngine.playSfx(SfxType.UI_CLICK)
                    _authError.value = it.message ?: "Gagal mendaftarkan akun"
                }
        }
    }

    fun logout() {
        _currentUser.value = null
        _authError.value = null
        combatEngine.matchPaused = false
        combatEngine.adminGodMode = false
        combatEngine.adminUnlimitedUlt = false
        combatEngine.adminOneHitKo = false
        openingAudioPlayer.stopAndRelease()
        viewModelScope.launch {
            settingsStore.setLoggedInUser(null)
        }
        navigateTo(ScreenRoute.AUTH)
        showToast("Berhasil keluar akun.")
    }

    fun updateAdminFlags(flags: AdminModFlags) {
        if (_currentUser.value?.isAdmin != true) return
        soundEngine.playSfx(SfxType.UI_CONFIRM)
        viewModelScope.launch {
            settingsStore.updateAdminFlags(flags)
        }
    }

    private fun startOpeningSequence() {
        _currentRoute.value = ScreenRoute.OPENING
        soundEngine.currentMood = MusicMood.OPENING
        glRenderer.restartOpening()
        openingAudioPlayer.start(appSettings.value.audio)
    }

    fun finishOpeningToMenu() {
        openingAudioPlayer.stopAndRelease()
        viewModelScope.launch {
            settingsStore.markIntroSeen()
            _currentRoute.value = ScreenRoute.MAIN_MENU
            glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
            soundEngine.currentMood = MusicMood.MAIN_MENU
            soundEngine.playSfx(SfxType.UI_CONFIRM)
        }
    }

    fun replayOpening() {
        soundEngine.playSfx(SfxType.UI_CONFIRM)
        startOpeningSequence()
    }

    fun handleAppPause() {
        if (_currentRoute.value == ScreenRoute.OPENING) {
            openingAudioPlayer.pause()
        }
    }

    fun handleAppResume() {
        if (_currentRoute.value == ScreenRoute.OPENING) {
            openingAudioPlayer.resume(appSettings.value.audio)
        }
    }

    fun navigateTo(route: ScreenRoute) {
        if (route != ScreenRoute.OPENING) {
            openingAudioPlayer.stopAndRelease()
        }
        soundEngine.playSfx(SfxType.UI_CLICK)
        _currentRoute.value = route
        when (route) {
            ScreenRoute.AUTH -> {
                glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
                soundEngine.currentMood = MusicMood.MAIN_MENU
            }
            ScreenRoute.OPENING -> {
                glRenderer.restartOpening()
                soundEngine.currentMood = MusicMood.OPENING
                openingAudioPlayer.start(appSettings.value.audio)
            }
            ScreenRoute.MAIN_MENU -> {
                glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
                soundEngine.currentMood = MusicMood.MAIN_MENU
            }
            ScreenRoute.CHARACTER_ROSTER, ScreenRoute.PRE_MATCH_SETUP -> {
                glRenderer.sceneMode = RenderSceneMode.CHARACTER_PREVIEW
                soundEngine.currentMood = MusicMood.CHAR_SELECT
            }
            ScreenRoute.GACHA -> {
                glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
                soundEngine.currentMood = MusicMood.GACHA
            }
            ScreenRoute.SHOP -> {
                glRenderer.sceneMode = RenderSceneMode.CHARACTER_PREVIEW
                soundEngine.currentMood = MusicMood.SHOP
            }
            ScreenRoute.BATTLE -> {
                glRenderer.sceneMode = RenderSceneMode.FIGHTING
            }
            else -> {
                glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
                soundEngine.currentMood = MusicMood.MAIN_MENU
            }
        }
    }

    fun navigateBack() {
        when (_currentRoute.value) {
            ScreenRoute.AUTH -> {}
            ScreenRoute.OPENING -> finishOpeningToMenu()
            ScreenRoute.BATTLE -> {
                combatEngine.matchPaused = false
                navigateTo(ScreenRoute.MAIN_MENU)
            }
            ScreenRoute.MAIN_MENU -> {}
            else -> navigateTo(ScreenRoute.MAIN_MENU)
        }
    }

    fun openMatchSetup(mode: GameMode) {
        _selectedModeForSetup.value = mode
        navigateTo(ScreenRoute.PRE_MATCH_SETUP)
    }

    fun selectFighterAndArena(fighterId: String, arenaId: String) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        viewModelScope.launch {
            repo.selectFighterAndArena(fighterId, arenaId)
        }
    }

    fun selectOpponent(opponentId: String) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        _selectedOpponentId.value = opponentId
    }

    fun selectDifficulty(diff: AiDifficulty) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        _selectedDifficulty.value = diff
    }

    fun launchConfiguredMatch() {
        val w = wallet.value
        val mode = _selectedModeForSetup.value
        startFight(
            ActiveMatchContext(
                mode = mode,
                p1Id = w.selectedFighterId,
                p2Id = _selectedOpponentId.value,
                arenaId = w.selectedArenaId,
                difficulty = _selectedDifficulty.value
            )
        )
    }

    fun startArcadeRun() {
        val w = wallet.value
        val arcadePool = GameCatalog.fighters.shuffled()
        val firstOpponent = arcadePool.first().id
        startFight(
            ActiveMatchContext(
                mode = GameMode.ARCADE,
                p1Id = w.selectedFighterId,
                p2Id = firstOpponent,
                arenaId = GameCatalog.arenas[0].id,
                difficulty = AiDifficulty.EASY,
                arcadeStage = 1
            )
        )
    }

    fun advanceArcadeStage() {
        val ctx = _matchContext.value ?: return
        val nextStage = ctx.arcadeStage + 1
        if (nextStage > 8) {
            _arcadeEndingShown.value = true
            return
        }
        val nextDiff = when {
            nextStage <= 2 -> AiDifficulty.EASY
            nextStage <= 4 -> AiDifficulty.NORMAL
            nextStage <= 6 -> AiDifficulty.HARD
            nextStage == 7 -> AiDifficulty.EXPERT
            else -> AiDifficulty.NIGHTMARE
        }
        val nextOpp = if (nextStage == 8) {
            GameCatalog.bosses.last().id
        } else {
            GameCatalog.fighters[(nextStage * 2) % GameCatalog.fighters.size].id
        }
        val nextArena = GameCatalog.arenas[(nextStage - 1) % GameCatalog.arenas.size].id
        startFight(
            ctx.copy(
                p2Id = nextOpp,
                arenaId = nextArena,
                difficulty = nextDiff,
                arcadeStage = nextStage
            )
        )
    }

    fun dismissArcadeEnding() {
        _arcadeEndingShown.value = false
        navigateTo(ScreenRoute.MAIN_MENU)
    }

    fun startBossBattle(bossId: String, arenaId: String) {
        val w = wallet.value
        startFight(
            ActiveMatchContext(
                mode = GameMode.BOSS_BATTLE,
                p1Id = w.selectedFighterId,
                p2Id = bossId,
                arenaId = arenaId,
                difficulty = AiDifficulty.HARD
            )
        )
    }

    fun startSurvivalRun() {
        val w = wallet.value
        startFight(
            ActiveMatchContext(
                mode = GameMode.SURVIVAL,
                p1Id = w.selectedFighterId,
                p2Id = GameCatalog.fighters.random().id,
                arenaId = w.selectedArenaId,
                difficulty = AiDifficulty.NORMAL,
                survivalStreak = 0
            )
        )
    }

    fun continueSurvivalNextWave() {
        val ctx = _matchContext.value ?: return
        val streak = ctx.survivalStreak + 1
        val carryHpPct = (combatEngine.p1.hp / combatEngine.p1.maxHp + 0.28f).coerceAtMost(1f)
        val diff = when {
            streak < 3 -> AiDifficulty.NORMAL
            streak < 6 -> AiDifficulty.HARD
            streak < 9 -> AiDifficulty.EXPERT
            else -> AiDifficulty.NIGHTMARE
        }
        startFight(
            ctx.copy(
                p2Id = GameCatalog.fighters.random().id,
                arenaId = GameCatalog.arenas.random().id,
                difficulty = diff,
                survivalStreak = streak
            ),
            p1HpCarryPct = carryHpPct
        )
    }

    fun startStoryChapter(chapter: StoryChapterDef) {
        _storyDialogue.value = StoryDialogueOverlayState(
            chapter = chapter,
            isPostMatch = false,
            lines = chapter.preDialogue,
            lineIndex = 0
        )
    }

    fun advanceStoryDialogue() {
        val st = _storyDialogue.value ?: return
        soundEngine.playSfx(SfxType.UI_CLICK)
        if (st.lineIndex + 1 < st.lines.size) {
            _storyDialogue.value = st.copy(lineIndex = st.lineIndex + 1)
        } else {
            val ch = st.chapter
            _storyDialogue.value = null
            if (!st.isPostMatch) {
                val unlockAll = effectiveAdminFlags.value.unlockAllCharacters
                val p1 = if (unlockAll || ownedFighters.value.any { it.fighterId == ch.playerSuggestedId }) ch.playerSuggestedId else wallet.value.selectedFighterId
                startFight(
                    ActiveMatchContext(
                        mode = GameMode.STORY,
                        p1Id = p1,
                        p2Id = ch.enemyId,
                        arenaId = ch.arenaId,
                        difficulty = ch.difficulty,
                        storyChapter = ch
                    )
                )
            } else {
                navigateTo(ScreenRoute.STORY)
            }
        }
    }

    private fun startFight(ctx: ActiveMatchContext, p1HpCarryPct: Float = 1f) {
        matchRewardProcessed = false
        _matchContext.value = ctx

        val p1Def = GameCatalog.findFighter(ctx.p1Id)
        val p2Def = GameCatalog.findFighter(ctx.p2Id)
        val arenaDef = GameCatalog.findArena(ctx.arenaId)
        val owned = ownedFighters.value.firstOrNull { it.fighterId == ctx.p1Id }
        val p1Level = owned?.level ?: 1
        val p1Awaken = owned?.awakening ?: 0

        val inv = shopInventory.value.filter { it.equipped }.mapNotNull { e ->
            GameCatalog.shopItems.firstOrNull { it.id == e.itemId }
        }
        val skinOverride = inv.firstOrNull { it.targetFighterId == null || it.targetFighterId == p1Def.id }

        val p2Level = when (ctx.mode) {
            GameMode.ARCADE -> (ctx.arcadeStage * 3).coerceAtLeast(1)
            GameMode.SURVIVAL -> (ctx.survivalStreak * 2 + 2)
            GameMode.BOSS_BATTLE -> 18
            else -> p1Level
        }

        val wardrobe = appSettings.value.wardrobeOverrides[p1Def.id]

        combatEngine.startMatch(
            p1Def = p1Def,
            p1Level = p1Level,
            p1Awakening = p1Awaken,
            p1SkinColor = skinOverride?.overridePrimaryColor,
            p1AuraColor = skinOverride?.overrideAuraColor,
            p2Def = p2Def,
            p2Level = p2Level,
            arenaDef = arenaDef,
            gameMode = ctx.mode,
            aiDiff = ctx.difficulty,
            p1OutfitOverride = wardrobe?.outfitStyle,
            p1HairOverride = wardrobe?.hairStyle
        )
        if (p1HpCarryPct < 1f) {
            combatEngine.p1.hp = (combatEngine.p1.maxHp * p1HpCarryPct).coerceAtLeast(100f)
        }
        _hudState.value = combatEngine.snapshot()
        navigateTo(ScreenRoute.BATTLE)
    }

    private suspend fun handleMatchCompleted(snap: CombatHudSnapshot) {
        val ctx = _matchContext.value ?: return
        if (!snap.playerWon) return

        val (goldGain, gemGain, expGain) = when (ctx.mode) {
            GameMode.ARCADE -> {
                repo.updateArcadeBest(ctx.arcadeStage)
                if (ctx.arcadeStage >= 8) {
                    repo.incrementAchievement("ach_arcade_clear", 1)
                    Triple(2500, 180, 300)
                } else {
                    Triple(500 + ctx.arcadeStage * 120, 25, 110)
                }
            }
            GameMode.STORY -> {
                val ch = ctx.storyChapter
                if (ch != null) {
                    repo.markStoryChapterCompleted(ch.id)
                    _storyDialogue.value = StoryDialogueOverlayState(
                        chapter = ch,
                        isPostMatch = true,
                        lines = ch.postDialogue,
                        lineIndex = 0
                    )
                    Triple(ch.rewardGold, ch.rewardGems, 240)
                } else Triple(600, 40, 120)
            }
            GameMode.BOSS_BATTLE -> {
                val prev = achievementProgress.value["ach_boss_slayer"]?.progress ?: 0
                repo.incrementAchievement("ach_boss_slayer", prev + 1)
                Triple(1600, 110, 260)
            }
            GameMode.SURVIVAL -> {
                val wins = ctx.survivalStreak + 1
                repo.updateSurvivalBest(wins)
                Triple(450 + wins * 80, 20, 100)
            }
            else -> Triple(450, 20, 90)
        }

        repo.addRewards(goldGain, gemGain)
        repo.grantFighterExp(ctx.p1Id, expGain)
        repo.incrementAchievement("ach_first_win", 1)
        if (snap.maxComboAchieved >= 10) {
            repo.incrementAchievement("ach_combo_10", 1)
        }
        if (snap.ultimatesLanded > 0) {
            val prevUlt = achievementProgress.value["ach_ultimate_hit"]?.progress ?: 0
            repo.incrementAchievement("ach_ultimate_hit", prevUlt + snap.ultimatesLanded)
        }
    }

    fun sendCombatAction(isP1: Boolean, action: CombatAction) {
        combatEngine.triggerAction(isP1, action)
    }

    fun setJoystick(isP1: Boolean, x: Float, y: Float) {
        val inp = if (isP1) combatEngine.p1Input else combatEngine.p2Input
        inp.joyX = x
        inp.joyY = y
    }

    fun setGuard(isP1: Boolean, held: Boolean) {
        val inp = if (isP1) combatEngine.p1Input else combatEngine.p2Input
        inp.guardHeld = held
    }

    fun togglePause(paused: Boolean) {
        combatEngine.matchPaused = paused
        soundEngine.playSfx(SfxType.UI_CLICK)
    }

    fun setPracticeAiMode(mode: PracticeAiMode) {
        combatEngine.practiceAiMode = mode
        soundEngine.playSfx(SfxType.UI_CLICK)
    }

    fun togglePracticeUnlimitedHp(enabled: Boolean) {
        combatEngine.practiceUnlimitedHp = enabled
        soundEngine.playSfx(SfxType.UI_CLICK)
    }

    fun upgradeFighter(fighterId: String, type: String) {
        val flags = effectiveAdminFlags.value
        viewModelScope.launch {
            val res = repo.upgradeFighterStat(
                fighterId = fighterId,
                type = type,
                unlimitedCurrency = flags.unlimitedCurrency,
                unlockAllChars = flags.unlockAllCharacters
            )
            res.onSuccess {
                soundEngine.playSfx(SfxType.UI_CONFIRM)
                showToast(it)
            }.onFailure {
                showToast(it.message ?: "Gagal meningkatkan karakter")
            }
        }
    }

    fun pullGacha(banner: GachaBannerType, count: Int) {
        val flags = effectiveAdminFlags.value
        viewModelScope.launch {
            val curPity = pityMap.value[banner.id] ?: 0
            val res = repo.performGachaPull(
                banner = banner,
                count = count,
                currentPity = curPity,
                unlimitedCurrency = flags.unlimitedCurrency
            )
            res.onFailure {
                showToast(it.message ?: "Penarikan gagal")
            }.onSuccess { (pulled, _) ->
                val bestRarity = pulled.maxByOrNull { it.rarity.ordinal }?.rarity ?: Rarity.COMMON
                val rarityColorHex = when (bestRarity) {
                    Rarity.SECRET -> 0xFFE879F9
                    Rarity.DIVINE -> 0xFFFDE047
                    Rarity.MYTHICAL -> 0xFFF43F5E
                    Rarity.LEGENDARY -> 0xFFF59E0B
                    Rarity.EPIC -> 0xFFA855F7
                    else -> 0xFF38BDF8
                }
                glRenderer.gachaBurstColor = 0xFF00E5FF
                glRenderer.gachaProgress = 0f
                glRenderer.sceneMode = RenderSceneMode.GACHA_SUMMON
                _summonState.value = SummonAnimState(
                    active = true,
                    progress = 0f,
                    phaseLabel = "MEMBUKA GERBANG DIMENSI...",
                    bestRarity = bestRarity
                )
                soundEngine.playSfx(SfxType.GACHA_SUMMON)
                val totalSteps = 30
                for (step in 1..totalSteps) {
                    val prog = step / totalSteps.toFloat()
                    glRenderer.gachaProgress = prog
                    val phaseText = when {
                        prog < 0.35f -> "MEMBUKA GERBANG DIMENSI..."
                        prog < 0.72f -> {
                            glRenderer.gachaBurstColor = rarityColorHex
                            "MENARIK JIWA ${bestRarity.displayNameId.uppercase()}!"
                        }
                        else -> {
                            glRenderer.gachaBurstColor = rarityColorHex
                            if (step == 22) soundEngine.playSfx(SfxType.ULTIMATE_BURST)
                            "CAHAYA LEGENDA MELEDAK!"
                        }
                    }
                    _summonState.value = SummonAnimState(
                        active = true,
                        progress = prog,
                        phaseLabel = phaseText,
                        bestRarity = bestRarity
                    )
                    delay(68)
                }
                _summonState.value = SummonAnimState(active = false, progress = 1f, phaseLabel = "", bestRarity = bestRarity)
                glRenderer.sceneMode = RenderSceneMode.MAIN_MENU
                _gachaResult.value = pulled
                repo.incrementAchievement("ach_collector", ownedFighters.value.size)
            }
        }
    }

    fun dismissGachaResult() {
        soundEngine.playSfx(SfxType.UI_CLICK)
        _gachaResult.value = null
    }

    fun buyOrEquipShopItem(item: ShopItemDef, alreadyOwned: Boolean) {
        val flags = effectiveAdminFlags.value
        viewModelScope.launch {
            repo.buyOrEquipShopItem(item, alreadyOwned, unlimitedCurrency = flags.unlimitedCurrency)
                .onSuccess {
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast(it)
                }
                .onFailure { showToast(it.message ?: "Pembelian gagal") }
        }
    }

    fun claimDaily() {
        viewModelScope.launch {
            repo.claimDailyReward()
                .onSuccess {
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast(it)
                }
                .onFailure { showToast(it.message ?: "Sudah diklaim") }
        }
    }

    fun claimAchievement(ach: AchievementDef) {
        viewModelScope.launch {
            val st = achievementProgress.value[ach.id]
            repo.claimAchievement(ach, st?.progress ?: 0, st?.claimed ?: false)
                .onSuccess {
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast(it)
                }
                .onFailure { showToast(it.message ?: "Belum selesai") }
        }
    }

    fun updateAudioSettings(audio: AudioSettingsState) {
        soundEngine.settings = audio
        viewModelScope.launch { settingsStore.updateAudio(audio) }
    }

    fun updateGraphicsSettings(quality: GraphicsQuality, fps: Int) {
        viewModelScope.launch { settingsStore.updateGraphics(quality, fps) }
    }

    fun setFighterWardrobe(fighterId: String, outfit: OutfitStyle?, hair: HairStyle3D?) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        viewModelScope.launch {
            settingsStore.setFighterWardrobe(fighterId, outfit, hair)
            showToast("Kostum & gaya rambut 3D diperbarui!")
        }
    }

    fun previewInspectedFighter(fighterId: String) {
        val f = GameCatalog.findFighter(fighterId)
        val wardrobe = appSettings.value.wardrobeOverrides[f.id]
        glRenderer.menuFighter = f
        glRenderer.menuOutfitOverride = wardrobe?.outfitStyle
        glRenderer.menuHairOverride = wardrobe?.hairStyle
    }

    fun downloadCuratedResourcePack(spec: ResourcePackSpec) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        viewModelScope.launch {
            resourcePackManager.downloadCuratedPack(spec)
                .onSuccess { list ->
                    repo.unlockDownloadedFighters(list.map { it.id })
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast("${spec.title}: ${list.size} pejuang berhasil diunduh!")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Gagal mengunduh resource")
                }
        }
    }

    fun downloadCustomResourceFighter(
        concept: String,
        bodyArchetype: BodyArchetype,
        outfitStyle: OutfitStyle,
        hairStyle: HairStyle3D,
        race: Race
    ) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        viewModelScope.launch {
            resourcePackManager.downloadCustomFighter(concept, bodyArchetype, outfitStyle, hairStyle, race)
                .onSuccess { fighter ->
                    repo.unlockDownloadedFighters(listOf(fighter.id))
                    repo.selectFighterAndArena(fighter.id, wallet.value.selectedArenaId)
                    soundEngine.playSfx(SfxType.UI_CONFIRM)
                    showToast("${fighter.name} (${fighter.visual.genderLabel}) diunduh & diaktifkan!")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Gagal mengunduh karakter kustom")
                }
        }
    }

    fun deleteResourcePack(packId: String) {
        soundEngine.playSfx(SfxType.UI_CLICK)
        viewModelScope.launch {
            resourcePackManager.deletePack(packId)
            val w = wallet.value
            val stillExists = GameCatalog.allCharacters.any { it.id == w.selectedFighterId }
            if (!stillExists) {
                repo.selectFighterAndArena("ren_hayato", w.selectedArenaId)
            }
            showToast("Paket resource lokal dihapus.")
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
        viewModelScope.launch {
            delay(2600)
            if (_toastMessage.value == msg) _toastMessage.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        openingAudioPlayer.stopAndRelease()
        soundEngine.stop()
    }
}
