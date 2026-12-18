package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiStudioViewModel
import com.example.ai.configureAppCheck
import com.example.engine3d.ClashGLSurfaceView
import com.example.ui.screens.*
import com.example.ui.theme.AnimeClashTheme
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.ScreenRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        window.decorView.post { hideSystemBarsForWidescreen() }

        setContent {
            AnimeClashTheme {
                val gameVm: GameViewModel = viewModel()
                val aiVm: AiStudioViewModel = viewModel()

                val route by gameVm.currentRoute.collectAsStateWithLifecycle()
                val currentUser by gameVm.currentUser.collectAsStateWithLifecycle()
                val authError by gameVm.authError.collectAsStateWithLifecycle()
                val adminFlags by gameVm.effectiveAdminFlags.collectAsStateWithLifecycle()
                val wallet by gameVm.wallet.collectAsStateWithLifecycle()
                val ownedFighters by gameVm.ownedFighters.collectAsStateWithLifecycle()
                val shopInventory by gameVm.shopInventory.collectAsStateWithLifecycle()
                val gachaHistory by gameVm.gachaHistory.collectAsStateWithLifecycle()
                val pityMap by gameVm.pityMap.collectAsStateWithLifecycle()
                val storyProgress by gameVm.storyProgress.collectAsStateWithLifecycle()
                val achievements by gameVm.achievementProgress.collectAsStateWithLifecycle()
                val appSettings by gameVm.appSettings.collectAsStateWithLifecycle()
                val hudState by gameVm.hudState.collectAsStateWithLifecycle()
                val openingState by gameVm.openingState.collectAsStateWithLifecycle()
                val toastMessage by gameVm.toastMessage.collectAsStateWithLifecycle()
                val gachaResult by gameVm.gachaResult.collectAsStateWithLifecycle()
                val summonState by gameVm.summonState.collectAsStateWithLifecycle()
                val setupMode by gameVm.selectedModeForSetup.collectAsStateWithLifecycle()
                val selectedOpponent by gameVm.selectedOpponentId.collectAsStateWithLifecycle()
                val selectedDiff by gameVm.selectedDifficulty.collectAsStateWithLifecycle()
                val matchCtx by gameVm.matchContext.collectAsStateWithLifecycle()
                val storyDialogue by gameVm.storyDialogue.collectAsStateWithLifecycle()
                val arcadeEnding by gameVm.arcadeEndingShown.collectAsStateWithLifecycle()
                val resourcePacks by gameVm.resourcePacks.collectAsStateWithLifecycle()
                val customPackFighters by gameVm.customPackFighters.collectAsStateWithLifecycle()
                val downloadingPackId by gameVm.downloadingPackId.collectAsStateWithLifecycle()
                val resourceError by gameVm.resourceDownloadError.collectAsStateWithLifecycle()
                val downloadedBytesTotal by gameVm.downloadedBytesTotal.collectAsStateWithLifecycle()

                var practiceAiMode by remember { mutableStateOf(gameVm.combatEngine.practiceAiMode) }
                var practiceUnlimitedHp by remember { mutableStateOf(gameVm.combatEngine.practiceUnlimitedHp) }
                var isMatchPaused by remember { mutableStateOf(false) }
                var showAdminPanel by remember { mutableStateOf(false) }

                val isAdmin = currentUser?.isAdmin == true
                val unlimitedMoney = adminFlags.unlimitedCurrency
                val unlockAllChars = adminFlags.unlockAllCharacters

                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent OpenGL ES 3.0 3D Engine Layer (TextureView-backed)
                    val lifecycleOwner = LocalLifecycleOwner.current
                    var glViewRef by remember { mutableStateOf<ClashGLSurfaceView?>(null) }

                    DisposableEffect(lifecycleOwner, glViewRef) {
                        val view = glViewRef
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> {
                                    view?.onResume()
                                    gameVm.handleAppResume()
                                }
                                Lifecycle.Event.ON_PAUSE -> {
                                    view?.onPause()
                                    gameVm.handleAppPause()
                                }
                                else -> {}
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    AndroidView(
                        factory = { ctx ->
                            ClashGLSurfaceView(ctx, gameVm.glRenderer).also { glViewRef = it }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Active 16:9 Screen Overlay
                    when (route) {
                        ScreenRoute.AUTH -> LoginRegisterScreen(
                            authError = authError,
                            onClearError = { gameVm.clearAuthError() },
                            onLogin = { u, p -> gameVm.login(u, p) },
                            onRegister = { u, p -> gameVm.register(u, p) }
                        )

                        ScreenRoute.OPENING -> OpeningCinematicOverlay(
                            state = openingState,
                            onSkip = { gameVm.finishOpeningToMenu() }
                        )

                        ScreenRoute.MAIN_MENU -> MainMenuScreen(
                            wallet = wallet,
                            currentUser = currentUser,
                            adminFlags = adminFlags,
                            onNavigate = { gameVm.navigateTo(it) },
                            onStartMode = { gameVm.openMatchSetup(it) },
                            onOpenAdminPanel = { showAdminPanel = true },
                            onLogout = {
                                showAdminPanel = false
                                gameVm.logout()
                            },
                            onExitApp = { finish() }
                        )

                        ScreenRoute.CHARACTER_ROSTER -> CharacterRosterScreen(
                            wallet = wallet,
                            ownedFighters = ownedFighters,
                            wardrobeOverrides = appSettings.wardrobeOverrides,
                            unlockAllCharacters = unlockAllChars,
                            unlimitedCurrency = unlimitedMoney,
                            onSelectActive = { fId -> gameVm.selectFighterAndArena(fId, wallet.selectedArenaId) },
                            onPreviewFighter = { fId -> gameVm.previewInspectedFighter(fId) },
                            onCustomizeLook = { fId, outfit, hair -> gameVm.setFighterWardrobe(fId, outfit, hair) },
                            onUpgrade = { fId, type -> gameVm.upgradeFighter(fId, type) },
                            onOpenResourceCenter = { gameVm.navigateTo(ScreenRoute.RESOURCE_CENTER) },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.PRE_MATCH_SETUP -> PreMatchSetupScreen(
                            wallet = wallet,
                            ownedFighters = ownedFighters,
                            mode = setupMode,
                            selectedOpponentId = selectedOpponent,
                            selectedDifficulty = selectedDiff,
                            unlockAllCharacters = unlockAllChars,
                            unlimitedCurrency = unlimitedMoney,
                            onSelectPlayerAndArena = { fId, aId -> gameVm.selectFighterAndArena(fId, aId) },
                            onSelectOpponent = { gameVm.selectOpponent(it) },
                            onSelectDifficulty = { gameVm.selectDifficulty(it) },
                            onSwitchMode = { gameVm.openMatchSetup(it) },
                            onStartBattle = {
                                isMatchPaused = false
                                gameVm.launchConfiguredMatch()
                            },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.BATTLE -> {
                            val activeCtx = matchCtx
                            if (activeCtx != null) {
                                BattleScreen(
                                    matchContext = activeCtx,
                                    hud = hudState,
                                    whiteFlashAlpha = gameVm.combatEngine.whiteFlashAlpha,
                                    practiceAiMode = practiceAiMode,
                                    practiceUnlimitedHp = practiceUnlimitedHp,
                                    isPaused = isMatchPaused,
                                    isAdmin = isAdmin,
                                    adminFlags = adminFlags,
                                    onOpenAdminPanel = { showAdminPanel = true },
                                    onJoystickMove = { isP1, x, y -> gameVm.setJoystick(isP1, x, y) },
                                    onAction = { isP1, act -> gameVm.sendCombatAction(isP1, act) },
                                    onGuardChange = { isP1, held -> gameVm.setGuard(isP1, held) },
                                    onTogglePause = { p ->
                                        isMatchPaused = p
                                        gameVm.togglePause(p)
                                    },
                                    onPracticeAiChange = { m ->
                                        practiceAiMode = m
                                        gameVm.setPracticeAiMode(m)
                                    },
                                    onPracticeUnlimitedToggle = { u ->
                                        practiceUnlimitedHp = u
                                        gameVm.togglePracticeUnlimitedHp(u)
                                    },
                                    onPracticeReset = { gameVm.combatEngine.resetPracticePositions() },
                                    onPracticeFillUlt = { gameVm.combatEngine.fillPracticeUltimate() },
                                    onNextArcade = { gameVm.advanceArcadeStage() },
                                    onNextSurvival = { gameVm.continueSurvivalNextWave() },
                                    onRematch = { gameVm.launchConfiguredMatch() },
                                    onExitToMenu = {
                                        isMatchPaused = false
                                        gameVm.togglePause(false)
                                        gameVm.navigateTo(ScreenRoute.MAIN_MENU)
                                    }
                                )
                            }
                        }

                        ScreenRoute.GACHA -> GachaScreen(
                            wallet = wallet,
                            pityMap = pityMap,
                            history = gachaHistory,
                            summonState = summonState,
                            pulledResults = gachaResult,
                            unlimitedCurrency = unlimitedMoney,
                            onPull = { banner, count -> gameVm.pullGacha(banner, count) },
                            onDismissResult = { gameVm.dismissGachaResult() },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.SHOP -> ShopScreen(
                            wallet = wallet,
                            inventory = shopInventory,
                            unlimitedCurrency = unlimitedMoney,
                            onBuyOrEquip = { item, owned -> gameVm.buyOrEquipShopItem(item, owned) },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.ARCADE -> ArcadeScreen(
                            wallet = wallet,
                            endingVisible = arcadeEnding,
                            unlimitedCurrency = unlimitedMoney,
                            onStartArcade = { gameVm.startArcadeRun() },
                            onDismissEnding = { gameVm.dismissArcadeEnding() },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.STORY -> StoryScreen(
                            wallet = wallet,
                            completedChapters = storyProgress,
                            unlimitedCurrency = unlimitedMoney,
                            onStartChapter = { ch -> gameVm.startStoryChapter(ch) },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.BOSS_BATTLE -> BossBattleScreen(
                            wallet = wallet,
                            unlimitedCurrency = unlimitedMoney,
                            onStartBoss = { bossId, arenaId -> gameVm.startBossBattle(bossId, arenaId) },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.SURVIVAL -> SurvivalScreen(
                            wallet = wallet,
                            unlimitedCurrency = unlimitedMoney,
                            onStartSurvival = { gameVm.startSurvivalRun() },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.REWARDS -> RewardsAchievementsScreen(
                            wallet = wallet,
                            achievementProgress = achievements,
                            unlimitedCurrency = unlimitedMoney,
                            onClaimDaily = { gameVm.claimDaily() },
                            onClaimAchievement = { ach -> gameVm.claimAchievement(ach) },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.SETTINGS -> SettingsScreen(
                            wallet = wallet,
                            settings = appSettings,
                            isAdmin = isAdmin,
                            unlimitedCurrency = unlimitedMoney,
                            onUpdateAudio = { gameVm.updateAudioSettings(it) },
                            onUpdateGraphics = { q, fps -> gameVm.updateGraphicsSettings(q, fps) },
                            onReplayIntro = { gameVm.replayOpening() },
                            onOpenAdminPanel = { showAdminPanel = true },
                            onLogout = {
                                showAdminPanel = false
                                gameVm.logout()
                            },
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.AI_STUDIO -> AiStudioScreen(
                            wallet = wallet,
                            aiViewModel = aiVm,
                            onBack = { gameVm.navigateBack() }
                        )

                        ScreenRoute.RESOURCE_CENTER -> ResourcePackScreen(
                            wallet = wallet,
                            packs = resourcePacks,
                            customFighters = customPackFighters,
                            downloadingPackId = downloadingPackId,
                            downloadError = resourceError,
                            downloadedBytesTotal = downloadedBytesTotal,
                            isOnline = gameVm.resourcePackManager.isOnline(),
                            unlimitedCurrency = unlimitedMoney,
                            onDownloadPack = { spec -> gameVm.downloadCuratedResourcePack(spec) },
                            onDownloadCustomFighter = { concept, body, outfit, hair, race ->
                                gameVm.downloadCustomResourceFighter(concept, body, outfit, hair, race)
                            },
                            onDeletePack = { packId -> gameVm.deleteResourcePack(packId) },
                            onGoToRoster = { gameVm.navigateTo(ScreenRoute.CHARACTER_ROSTER) },
                            onBack = { gameVm.navigateBack() }
                        )
                    }

                    // Admin Special Settings Panel Overlay (restricted to Admin accounts)
                    if (showAdminPanel && isAdmin && currentUser != null) {
                        AdminPanelDialog(
                            username = currentUser!!.displayUsername,
                            flags = adminFlags,
                            onUpdateFlags = { gameVm.updateAdminFlags(it) },
                            onDismiss = { showAdminPanel = false }
                        )
                    }

                    // Story Cutscene Dialogue Overlay
                    storyDialogue?.let { dlg ->
                        StoryDialogueModal(
                            state = dlg,
                            onAdvance = { gameVm.advanceStoryDialogue() }
                        )
                    }

                    // Toast Banner
                    AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = 16.dp)
                    ) {
                        Surface(
                            shape = CutCornerShape(8.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.5.dp, CyberCyan)
                        ) {
                            Text(
                                text = toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsForWidescreen()
        }
    }

    private fun hideSystemBarsForWidescreen() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
