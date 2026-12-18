package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combat.CombatAction
import com.example.combat.CombatHudSnapshot
import com.example.combat.PracticeAiMode
import com.example.data.AdminModFlags
import com.example.data.GameCatalog
import com.example.model.GameMode
import com.example.ui.theme.*
import com.example.viewmodel.ActiveMatchContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BattleScreen(
    matchContext: ActiveMatchContext,
    hud: CombatHudSnapshot,
    whiteFlashAlpha: Float,
    practiceAiMode: PracticeAiMode,
    practiceUnlimitedHp: Boolean,
    isPaused: Boolean,
    isAdmin: Boolean = false,
    adminFlags: AdminModFlags = AdminModFlags(),
    onOpenAdminPanel: () -> Unit = {},
    onJoystickMove: (Boolean, Float, Float) -> Unit,
    onAction: (Boolean, CombatAction) -> Unit,
    onGuardChange: (Boolean, Boolean) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onPracticeAiChange: (PracticeAiMode) -> Unit,
    onPracticeUnlimitedToggle: (Boolean) -> Unit,
    onPracticeReset: () -> Unit,
    onPracticeFillUlt: () -> Unit,
    onNextArcade: () -> Unit,
    onNextSurvival: () -> Unit,
    onRematch: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val p1Def = remember(matchContext.p1Id) { GameCatalog.findFighter(matchContext.p1Id) }
    val p2Def = remember(matchContext.p2Id) { GameCatalog.findFighter(matchContext.p2Id) }
    val arenaDef = remember(matchContext.arenaId) { GameCatalog.findArena(matchContext.arenaId) }

    BackHandler {
        onTogglePause(!isPaused)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // 1. TOP FIGHTING HUD
        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // P1 Bar
                FighterHealthBar(
                    name = p1Def.name,
                    subtitle = "${p1Def.race.displayNameId} · Lv",
                    hp = hud.p1Hp,
                    maxHp = hud.p1MaxHp,
                    guard = hud.p1Guard,
                    accent = CyberCyan,
                    alignRight = false,
                    modifier = Modifier.weight(1f)
                )

                // Timer & Pause
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Surface(
                        shape = CutCornerShape(8.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.5.dp, LegendaryGold)
                    ) {
                        Text(
                            text = if (matchContext.mode == GameMode.PRACTICE) "∞" else hud.timeRemaining.roundToInt().toString().padStart(2, '0'),
                            style = MaterialTheme.typography.headlineMedium,
                            color = LegendaryGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { onTogglePause(true) },
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Jeda Pertarungan", tint = TextPrimary)
                    }
                }

                // P2 / Boss Bar
                FighterHealthBar(
                    name = p2Def.name,
                    subtitle = if (p2Def.isBossOnly) "BOS · FASE ${hud.p2BossPhase}" else p2Def.race.displayNameId,
                    hp = hud.p2Hp,
                    maxHp = hud.p2MaxHp,
                    guard = hud.p2Guard,
                    accent = if (hud.p2BossPhase >= 2) SpiritViolet else CrimsonStrike,
                    alignRight = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Mode badge + Admin active badges + Practice bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${matchContext.mode.titleId} · ${arenaDef.name}" +
                            if (matchContext.mode == GameMode.ARCADE) " · Tahap ${matchContext.arcadeStage}/8"
                            else if (matchContext.mode == GameMode.SURVIVAL) " · Gelombang ${matchContext.survivalStreak + 1}"
                            else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (isAdmin) {
                        val activeList = buildList {
                            if (adminFlags.godMode) add("KEBAL")
                            if (adminFlags.unlimitedUlt) add("ULTI ∞")
                            if (adminFlags.oneHitKo) add("1-HIT")
                        }
                        if (activeList.isNotEmpty()) {
                            Surface(
                                shape = CutCornerShape(4.dp),
                                color = LegendaryGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, LegendaryGold)
                            ) {
                                Text(
                                    text = "ADMIN: ${activeList.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LegendaryGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (matchContext.mode == GameMode.PRACTICE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        val nextMode = PracticeAiMode.entries[(practiceAiMode.ordinal + 1) % PracticeAiMode.entries.size]
                        SmallPracticeChip("AI: ${practiceAiMode.labelId}") { onPracticeAiChange(nextMode) }
                        SmallPracticeChip(if (practiceUnlimitedHp) "HP: Tak Terbatas" else "HP: Normal") {
                            onPracticeUnlimitedToggle(!practiceUnlimitedHp)
                        }
                        SmallPracticeChip("Reset") { onPracticeReset() }
                        SmallPracticeChip("Isi Ult") { onPracticeFillUlt() }
                    }
                }
            }
        }

        // 2. COMBO COUNTER & DAMAGE RANKING (Left-mid)
        AnimatedVisibility(
            visible = hud.comboCount >= 2,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, bottom = 75.dp)
        ) {
            Surface(
                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                color = ObsidianCard,
                border = BorderStroke(1.5.dp, LegendaryGold)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${hud.comboCount} HIT",
                            style = MaterialTheme.typography.headlineMedium,
                            color = LegendaryGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "PERINGKAT ${hud.comboRank}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonStrike
                        )
                    }
                    Text(
                        text = "${hud.comboDamage} KERUSAKAN (x${"%.2f".format(hud.comboMultiplier)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberCyan
                    )
                    if (hud.comboLabel.isNotBlank()) {
                        Text(
                            text = hud.comboLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // 3. CALLOUT BANNER & ULTIMATE CINEMATIC BANNER
        if (hud.bannerText.isNotBlank()) {
            Surface(
                shape = CutCornerShape(12.dp),
                color = Color(0xCC090B12),
                border = BorderStroke(2.dp, LegendaryGold),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = hud.bannerText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = LegendaryGold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }

        if (hud.ultimateBannerText.isNotBlank()) {
            Surface(
                shape = CutCornerShape(10.dp),
                color = CrimsonDark.copy(alpha = 0.9f),
                border = BorderStroke(2.dp, LegendaryGold),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 88.dp)
            ) {
                Text(
                    text = hud.ultimateBannerText,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
        }

        // 4. LEFT VIRTUAL JOYSTICK (Maju, Mundur, Gerak Samping 3D)
        VirtualJoystick3D(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 10.dp),
            onMove = { x, y -> onJoystickMove(true, x, y) }
        )

        // 5. RIGHT ERGONOMIC ARCADE FIGHTING CLUSTER
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Top Row: 3 Jurus Spesial + Pamungkas
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkillPadButton(
                    label = "J1",
                    sub = p1Def.skills[0].name.take(7),
                    slotIndex = 0,
                    cooldown = hud.p1Cooldowns.getOrElse(0) { 0f },
                    accent = CyberCyan,
                    onClick = { onAction(true, CombatAction.SKILL_1) },
                    testTag = "btn_skill_1"
                )
                SkillPadButton(
                    label = "J2",
                    sub = p1Def.skills[1].name.take(7),
                    slotIndex = 1,
                    cooldown = hud.p1Cooldowns.getOrElse(1) { 0f },
                    accent = SpiritViolet,
                    onClick = { onAction(true, CombatAction.SKILL_2) },
                    testTag = "btn_skill_2"
                )
                SkillPadButton(
                    label = "J3",
                    sub = p1Def.skills[2].name.take(7),
                    slotIndex = 2,
                    cooldown = hud.p1Cooldowns.getOrElse(2) { 0f },
                    accent = Color(0xFFF97316),
                    onClick = { onAction(true, CombatAction.SKILL_3) },
                    testTag = "btn_skill_3"
                )

                val ultReady = hud.p1Ult >= 100f
                val currentUltClick by rememberUpdatedState { onAction(true, CombatAction.ULTIMATE) }
                var ultPressed by remember { mutableStateOf(false) }
                Surface(
                    shape = CircleShape,
                    color = if (ultReady) LegendaryGold else ObsidianCard.copy(alpha = 0.90f),
                    border = BorderStroke(
                        if (ultReady) 2.5.dp else 1.5.dp,
                        if (ultReady) Color.White else LegendaryGold.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .size(58.dp)
                        .scale(if (ultPressed && ultReady) 0.91f else 1f)
                        .clip(CircleShape)
                        .testTag("btn_ultimate")
                        .semantics {
                            onClick {
                                if (ultReady) currentUltClick()
                                true
                            }
                        }
                        .pointerInput(ultReady) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (ultReady) {
                                    down.consume()
                                    ultPressed = true
                                    currentUltClick()
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        ultPressed = false
                                    }
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        UltimateBurstIcon(
                            color = if (ultReady) ObsidianVoid else LegendaryGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (ultReady) "ULTI" else "${hud.p1Ult.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ultReady) ObsidianVoid else LegendaryGold
                        )
                    }
                }
            }

            // Middle Arc Row: Loncat, Pukulan Berat, Tendang Berat
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 18.dp)
            ) {
                CombatIconButton(
                    label = "LONCAT",
                    accent = Color(0xFF38BDF8),
                    sizeDp = 52.dp,
                    testTag = "btn_jump",
                    onClick = { onAction(true, CombatAction.JUMP) }
                ) { tint ->
                    JumpIcon(color = tint, modifier = Modifier.size(22.dp))
                }

                CombatIconButton(
                    label = "TINJU+",
                    accent = Color(0xFFF97316),
                    sizeDp = 54.dp,
                    testTag = "btn_heavy",
                    onClick = { onAction(true, CombatAction.HEAVY_PUNCH) }
                ) { tint ->
                    FistIcon(color = tint, isHeavy = true, modifier = Modifier.size(23.dp))
                }

                CombatIconButton(
                    label = "TENDANG+",
                    accent = Color(0xFFEC4899),
                    sizeDp = 54.dp,
                    testTag = "btn_heavy_kick",
                    onClick = { onAction(true, CombatAction.HEAVY_KICK) }
                ) { tint ->
                    KickIcon(color = tint, isHeavy = true, modifier = Modifier.size(23.dp))
                }
            }

            // Bottom Primary Thumb Home Row: Melesat, Tangkis (Shield), Tendang, Pukul (Fist)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                CombatIconButton(
                    label = "MELESAT",
                    accent = Color(0xFF22C55E),
                    sizeDp = 50.dp,
                    testTag = "btn_dash",
                    onClick = { onAction(true, CombatAction.DASH) }
                ) { tint ->
                    DashIcon(color = tint, modifier = Modifier.size(21.dp))
                }

                // Holdable Guard Button with Tactical Shield Icon
                val currentGuardChange by rememberUpdatedState(onGuardChange)
                var guardPressed by remember { mutableStateOf(false) }
                Surface(
                    shape = CircleShape,
                    color = if (guardPressed) CyberCyan.copy(alpha = 0.48f) else Color(0xB80E1624),
                    border = BorderStroke(if (guardPressed) 2.5.dp else 2.dp, if (guardPressed) Color.White else CyberCyan),
                    modifier = Modifier
                        .size(56.dp)
                        .scale(if (guardPressed) 0.92f else 1f)
                        .clip(CircleShape)
                        .testTag("btn_guard")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                guardPressed = true
                                currentGuardChange(true, true)
                                try {
                                    waitForUpOrCancellation()
                                } finally {
                                    guardPressed = false
                                    currentGuardChange(true, false)
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ShieldIcon(
                            color = CyberCyan,
                            isActive = guardPressed,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "TANGKIS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = if (guardPressed) Color.White else CyberCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                CombatIconButton(
                    label = "TENDANG",
                    accent = Color(0xFFA855F7),
                    sizeDp = 58.dp,
                    testTag = "btn_kick",
                    onClick = { onAction(true, CombatAction.LIGHT_KICK) }
                ) { tint ->
                    KickIcon(color = tint, isHeavy = false, modifier = Modifier.size(25.dp))
                }

                CombatIconButton(
                    label = "PUKUL",
                    accent = CrimsonStrike,
                    sizeDp = 64.dp,
                    testTag = "btn_punch",
                    onClick = { onAction(true, CombatAction.LIGHT_PUNCH) }
                ) { tint ->
                    FistIcon(color = tint, isHeavy = false, modifier = Modifier.size(28.dp))
                }
            }
        }

        // Local 2-Player Controls Strip (only in VERSUS_PVP)
        if (matchContext.mode == GameMode.VERSUS_PVP) {
            Surface(
                shape = CutCornerShape(8.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, CrimsonStrike),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 86.dp)
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("P2:", style = MaterialTheme.typography.labelSmall, color = CrimsonStrike)
                    HoldMoveChip("Maju") { held -> onJoystickMove(false, if (held) 0.9f else 0f, 0f) }
                    HoldMoveChip("Mundur") { held -> onJoystickMove(false, if (held) -0.9f else 0f, 0f) }
                    SmallPracticeChip("Loncat") { onAction(false, CombatAction.JUMP) }
                    SmallPracticeChip("Pukul") { onAction(false, CombatAction.LIGHT_PUNCH) }
                    SmallPracticeChip("Tendang") { onAction(false, CombatAction.LIGHT_KICK) }
                    SmallPracticeChip("Jurus") { onAction(false, CombatAction.SKILL_1) }
                    SmallPracticeChip("Ult") { onAction(false, CombatAction.ULTIMATE) }
                }
            }
        }

        // White Finisher / Ultimate Flash
        if (whiteFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = whiteFlashAlpha.coerceIn(0f, 1f)))
            )
        }

        // PAUSE OVERLAY
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB05070C)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CutCornerShape(14.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(2.dp, CyberCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PERTARUNGAN DIJEDA", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ArcadeActionButton("LANJUTKAN", { onTogglePause(false) }, accent = CyberCyan, icon = Icons.Default.PlayArrow)
                            if (isAdmin) {
                                ArcadeActionButton("PANEL ADMIN", onOpenAdminPanel, accent = EmeraldVictory, icon = Icons.Default.AdminPanelSettings, testTag = "battle_admin_button")
                            }
                            ArcadeActionButton("ULANGI", { onTogglePause(false); onRematch() }, accent = LegendaryGold, icon = Icons.Default.Refresh)
                            ArcadeActionButton("MENU UTAMA", onExitToMenu, accent = CrimsonStrike)
                        }
                    }
                }
            }
        }

        // MATCH RESULT OVERLAY
        if (hud.isFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xB8060810)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CutCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(2.dp, if (hud.playerWon) LegendaryGold else CrimsonStrike)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (hud.playerWon) "KEMENANGAN!" else "KALAH",
                            style = MaterialTheme.typography.displayLarge,
                            color = if (hud.playerWon) LegendaryGold else CrimsonStrike
                        )
                        Text(
                            text = if (hud.playerWon) p1Def.voice.victoryLine else p1Def.voice.defeatLine,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Kombo Tertinggi: ${hud.maxComboAchieved} Hit · Total Kerusakan: ${hud.totalDamageDealt}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (hud.playerWon && matchContext.mode == GameMode.ARCADE) {
                                ArcadeActionButton(
                                    text = if (matchContext.arcadeStage >= 8) "LIHAT ENDING" else "TAHAP BERIKUTNYA",
                                    onClick = onNextArcade,
                                    accent = LegendaryGold
                                )
                            } else if (hud.playerWon && matchContext.mode == GameMode.SURVIVAL) {
                                ArcadeActionButton("GELOMBANG BERIKUTNYA", onNextSurvival, accent = LegendaryGold)
                            }
                            ArcadeActionButton("BERTARUNG LAGI", onRematch, accent = CyberCyan)
                            ArcadeActionButton("MENU UTAMA", onExitToMenu, accent = CrimsonStrike)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterHealthBar(
    name: String,
    subtitle: String,
    hp: Float,
    maxHp: Float,
    guard: Float,
    accent: Color,
    alignRight: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFrac = (hp / maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val guardFrac = (guard / 100f).coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = accent)
        }
        Spacer(modifier = Modifier.height(3.dp))
        // HP Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(CutCornerShape(4.dp))
                .background(Color(0xAA1E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(hpFrac)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, if (hpFrac < 0.28f) CrimsonStrike else LegendaryGold)
                        )
                    )
            )
            Text(
                text = "${hp.roundToInt()} / ${maxHp.roundToInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        // Guard Track
        Box(
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .height(5.dp)
                .background(Color(0x881E293B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(guardFrac)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(CyberCyan)
            )
        }
    }
}

@Composable
private fun VirtualJoystick3D(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isTouching by remember { mutableStateOf(false) }
    val currentOnMove by rememberUpdatedState(onMove)

    Box(
        modifier = modifier
            .size(140.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = (size.width.coerceAtMost(size.height) * 0.36f).coerceAtLeast(32f)

                fun applyPosition(pos: Offset) {
                    val raw = pos - center
                    val dist = hypot(raw.x, raw.y)
                    val clamped = if (dist > maxRadius) {
                        val ang = atan2(raw.y, raw.x)
                        Offset(cos(ang) * maxRadius, sin(ang) * maxRadius)
                    } else {
                        raw
                    }
                    knobOffset = clamped
                    val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                    val ny = (-clamped.y / maxRadius).coerceIn(-1f, 1f)
                    currentOnMove(nx, ny)
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isTouching = true
                    applyPosition(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                            change.consume()
                            applyPosition(change.position)
                        }
                    } finally {
                        isTouching = false
                        knobOffset = Offset.Zero
                        currentOnMove(0f, 0f)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.45f
            drawCircle(color = Color(0x700E1624), radius = outerR, center = center)
            drawCircle(
                color = if (isTouching) CyberCyan else CyberCyan.copy(alpha = 0.65f),
                radius = outerR,
                center = center,
                style = Stroke(width = if (isTouching) 4.5f else 3f)
            )
            drawCircle(
                color = CyberCyan.copy(alpha = 0.22f),
                radius = outerR * 0.42f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Crisp cardinal chevrons inside ring
            val tickDist = outerR * 0.78f
            val tickSize = 7.5f
            val tickColor = if (isTouching) Color.White.copy(alpha = 0.85f) else CyberCyan.copy(alpha = 0.58f)
            // Up / Down / Left / Right markers
            drawCircle(tickColor, radius = tickSize * 0.55f, center = Offset(center.x, center.y - tickDist))
            drawCircle(tickColor, radius = tickSize * 0.55f, center = Offset(center.x, center.y + tickDist))
            drawCircle(tickColor, radius = tickSize * 0.55f, center = Offset(center.x - tickDist, center.y))
            drawCircle(tickColor, radius = tickSize * 0.55f, center = Offset(center.x + tickDist, center.y))

            // Thumbstick Knob
            drawCircle(
                color = if (isTouching) Color.White.copy(alpha = 0.95f) else CyberCyan.copy(alpha = 0.88f),
                radius = if (isTouching) 30f else 26f,
                center = center + knobOffset
            )
            drawCircle(
                color = CyberCyan,
                radius = 18f,
                center = center + knobOffset
            )
        }
    }
}

@Composable
private fun CombatIconButton(
    label: String,
    accent: Color,
    sizeDp: Dp,
    testTag: String,
    onClick: () -> Unit,
    iconContent: @Composable (Color) -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        shape = CircleShape,
        color = if (pressed) accent.copy(alpha = 0.55f) else Color(0xBD0E1624),
        border = BorderStroke(if (pressed) 2.5.dp else 2.dp, if (pressed) Color.White else accent),
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(48.dp))
            .scale(if (pressed) 0.90f else 1f)
            .clip(CircleShape)
            .testTag(testTag)
            .semantics {
                onClick {
                    currentOnClick()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    currentOnClick()
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            iconContent(if (pressed) Color.White else accent)
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.8.sp),
                fontWeight = FontWeight.ExtraBold,
                color = if (pressed) Color.White else TextPrimary
            )
        }
    }
}

@Composable
private fun SkillPadButton(
    label: String,
    sub: String,
    slotIndex: Int,
    cooldown: Float,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val ready = cooldown <= 0.05f
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }

    Surface(
        shape = CutCornerShape(10.dp),
        color = when {
            !ready -> Color(0xBB0A0F19)
            pressed -> accent.copy(alpha = 0.48f)
            else -> Color(0xC8101827)
        },
        border = BorderStroke(1.5.dp, if (ready) accent else TextSecondary.copy(alpha = 0.4f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 66.dp)
            .scale(if (pressed && ready) 0.92f else 1f)
            .testTag(testTag)
            .semantics {
                onClick {
                    if (ready) currentOnClick()
                    true
                }
            }
            .pointerInput(ready) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (ready) {
                        down.consume()
                        pressed = true
                        currentOnClick()
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            pressed = false
                        }
                    }
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SkillBoltIcon(
                color = if (ready) accent else TextSecondary.copy(alpha = 0.5f),
                slotIndex = slotIndex,
                modifier = Modifier.size(16.dp)
            )
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = if (ready) label else "${"%.1f".format(cooldown)}s",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (ready) accent else TextSecondary
                )
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HoldMoveChip(label: String, onHoldChange: (Boolean) -> Unit) {
    val currentCallback by rememberUpdatedState(onHoldChange)
    var held by remember { mutableStateOf(false) }
    Surface(
        shape = CutCornerShape(6.dp),
        color = if (held) CyberCyan.copy(alpha = 0.35f) else ObsidianElevated,
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    held = true
                    currentCallback(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        held = false
                        currentCallback(false)
                    }
                }
            }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SmallPracticeChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CutCornerShape(6.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
