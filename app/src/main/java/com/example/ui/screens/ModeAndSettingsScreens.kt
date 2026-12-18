package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSettingsState
import com.example.data.*
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.StoryDialogueOverlayState

@Composable
fun ArcadeScreen(
    wallet: PlayerWalletEntity,
    endingVisible: Boolean,
    unlimitedCurrency: Boolean = false,
    onStartArcade: () -> Unit,
    onDismissEnding: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    ArcadeScreenScaffold("MODE ARCADE · 8 TAHAP", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, LegendaryGold),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TURNAMEN ARCADE DELAPAN RAS", style = MaterialTheme.typography.headlineMedium, color = LegendaryGold)
                        Text(
                            "Hadapi 8 petarung beruntun dengan tingkat kesulitan AI yang terus meningkat, diakhiri oleh Penghancur Kehampaan di Tahap 8 dan Ending Sinematik!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text("Rekor Tahap Terbaik: ${wallet.arcadeBestStage} / 8", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                        Text("Pejuang Aktif: ${GameCatalog.findFighter(wallet.selectedFighterId).name}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }

                    ArcadeActionButton(
                        text = "MULAI TURNAMEN ARCADE",
                        onClick = onStartArcade,
                        accent = LegendaryGold,
                        icon = Icons.Default.EmojiEvents,
                        testTag = "start_arcade_button"
                    )
                }
            }
        }

        if (endingVisible) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xE605070D)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CutCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(2.dp, LegendaryGold),
                    modifier = Modifier.widthIn(max = 560.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ENDING SINEMATIK ARCADE", style = MaterialTheme.typography.headlineMedium, color = LegendaryGold)
                        Text(
                            "Dengan runtuhnya Penghancur Kehampaan di Dimensi Akhir, ${GameCatalog.findFighter(wallet.selectedFighterId).name} berdiri di puncak menara delapan ras. Seluruh dunia merayakan perdamaian baru sambil mengenang sang Juara Legenda!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        Text("Hadiah Juara: +2500 Emas · +180 Permata", style = MaterialTheme.typography.labelLarge, color = EmeraldVictory)
                        ArcadeActionButton("SELESAI", onDismissEnding, accent = CyberCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun StoryScreen(
    wallet: PlayerWalletEntity,
    completedChapters: Set<String>,
    unlimitedCurrency: Boolean = false,
    onStartChapter: (StoryChapterDef) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    ArcadeScreenScaffold("MODE CERITA · PEPERANGAN ANTAR RAS", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GameCatalog.storyChapters, key = { it.id }) { ch ->
                val done = ch.id in completedChapters
                val enemy = GameCatalog.findFighter(ch.enemyId)
                val arena = GameCatalog.findArena(ch.arenaId)
                Surface(
                    shape = CutCornerShape(10.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, if (done) EmeraldVictory else SpiritViolet)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, style = MaterialTheme.typography.titleLarge, color = if (done) EmeraldVictory else TextPrimary)
                            Text("Arena: ${arena.name} · Lawan: ${enemy.name} (${ch.difficulty.labelId})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("Hadiah: +${ch.rewardGold} Emas · +${ch.rewardGems} Permata", style = MaterialTheme.typography.labelSmall, color = LegendaryGold)
                        }
                        ArcadeActionButton(
                            text = if (done) "MAINKAN ULANG" else "MULAI BAB",
                            onClick = { onStartChapter(ch) },
                            accent = if (done) EmeraldVictory else SpiritViolet,
                            icon = Icons.Default.PlayArrow
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StoryDialogueModal(
    state: StoryDialogueOverlayState,
    onAdvance: () -> Unit
) {
    val (speaker, line) = state.lines[state.lineIndex]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060810))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = CutCornerShape(14.dp),
            color = ObsidianSurface,
            border = BorderStroke(2.dp, CyberCyan),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAdvance)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(state.chapter.title, style = MaterialTheme.typography.labelMedium, color = LegendaryGold)
                Text(speaker, style = MaterialTheme.typography.headlineMedium, color = CyberCyan)
                Text(line, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = if (state.lineIndex + 1 < state.lines.size) "Ketuk untuk lanjut ▶" else if (state.isPostMatch) "Selesai ▶" else "Mulai Pertarungan ⚔",
                        style = MaterialTheme.typography.labelLarge,
                        color = LegendaryGold
                    )
                }
            }
        }
    }
}

@Composable
fun BossBattleScreen(
    wallet: PlayerWalletEntity,
    unlimitedCurrency: Boolean = false,
    onStartBoss: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val bossArenas = listOf(
        "arena_dragon_temple", "arena_demon_castle", "arena_ancient_forest",
        "arena_sky_island", "arena_final_dimension"
    )

    ArcadeScreenScaffold("PERTARUNGAN BOS MULTI-FASE", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(GameCatalog.bosses.indices.toList()) { idx ->
                val boss = GameCatalog.bosses[idx]
                val arena = GameCatalog.findArena(bossArenas[idx])
                Surface(
                    shape = CutCornerShape(10.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.5.dp, CrimsonStrike.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RaceBadge(boss.race)
                                RarityBadge(boss.rarity)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(boss.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${boss.title} · HP Dasar ${boss.baseHp} · Arena: ${arena.name}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("Pamungkas: ${boss.ultimate.name}", style = MaterialTheme.typography.labelSmall, color = LegendaryGold)
                        }
                        ArcadeActionButton(
                            text = "TANTANG BOS",
                            onClick = { onStartBoss(boss.id, arena.id) },
                            accent = CrimsonStrike,
                            icon = Icons.Default.Whatshot
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SurvivalScreen(
    wallet: PlayerWalletEntity,
    unlimitedCurrency: Boolean = false,
    onStartSurvival: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    ArcadeScreenScaffold("MODE BERTAHAN", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        Surface(
            shape = CutCornerShape(12.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, CyberCyan),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GELOMBANG BERTAHAN TANPA BATAS", style = MaterialTheme.typography.headlineMedium, color = CyberCyan)
                    Text(
                        "Hadapi musuh acak dari delapan ras secara beruntun. Sebagian kecil HP dipulihkan setiap kemenangan, dan tingkat AI terus meningkat!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Text("Rekor Kemenangan Beruntun: ${wallet.survivalBestWins}", style = MaterialTheme.typography.titleLarge, color = LegendaryGold)
                }
                ArcadeActionButton("MULAI BERTAHAN", onStartSurvival, accent = CyberCyan, icon = Icons.Default.Shield)
            }
        }
    }
}

@Composable
fun RewardsAchievementsScreen(
    wallet: PlayerWalletEntity,
    achievementProgress: Map<String, AchievementProgressEntity>,
    unlimitedCurrency: Boolean = false,
    onClaimDaily: () -> Unit,
    onClaimAchievement: (AchievementDef) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    ArcadeScreenScaffold("HADIAH HARIAN & PENCAPAIAN", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, LegendaryGold),
                modifier = Modifier.weight(0.38f).fillMaxHeight()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HADIAH HARIAN", style = MaterialTheme.typography.headlineMedium, color = LegendaryGold)
                        Text("Streak Harian Saat Ini: Hari ke-${wallet.dailyStreak}", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                        Text("Masuk setiap hari untuk memperoleh Emas, Permata, serta Kristal Premium pada Hari ke-7.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    ArcadeActionButton("KLAIM HADIAH HARIAN", onClaimDaily, accent = LegendaryGold, icon = Icons.Default.CardGiftcard, modifier = Modifier.fillMaxWidth())
                }
            }

            LazyColumn(modifier = Modifier.weight(0.62f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GameCatalog.achievements, key = { it.id }) { ach ->
                    val st = achievementProgress[ach.id]
                    val cur = st?.progress ?: 0
                    val claimed = st?.claimed == true
                    val ready = cur >= ach.targetCount && !claimed
                    Surface(shape = CutCornerShape(10.dp), color = ObsidianCard, border = BorderStroke(1.dp, if (ready) EmeraldVictory else BorderGlow)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ach.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${ach.description} ($cur/${ach.targetCount})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Hadiah: +${ach.rewardGold} Emas · +${ach.rewardGems} Permata", style = MaterialTheme.typography.labelSmall, color = LegendaryGold)
                            }
                            ArcadeActionButton(
                                text = when {
                                    claimed -> "DIKLAIM"
                                    ready -> "KLAIM"
                                    else -> "$cur/${ach.targetCount}"
                                },
                                onClick = { onClaimAchievement(ach) },
                                enabled = ready,
                                accent = EmeraldVictory
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    wallet: PlayerWalletEntity,
    settings: AppSettingsData,
    isAdmin: Boolean = false,
    unlimitedCurrency: Boolean = false,
    onUpdateAudio: (AudioSettingsState) -> Unit,
    onUpdateGraphics: (GraphicsQuality, Int) -> Unit,
    onReplayIntro: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    onLogout: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val audio = settings.audio

    ArcadeScreenScaffold("PENGATURAN AUDIO & GRAFIS 3D", wallet, onBack, unlimitedCurrency = unlimitedCurrency) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Audio Mixer (7 controls)
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("MIXER AUDIO LENGKAP", style = MaterialTheme.typography.titleLarge, color = CyberCyan)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bisukan Semua", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(checked = audio.muted, onCheckedChange = { onUpdateAudio(audio.copy(muted = it)) })
                        }
                    }
                    VolumeSliderRow("Volume Utama (Master)", audio.masterVolume) { onUpdateAudio(audio.copy(masterVolume = it)) }
                    VolumeSliderRow("Volume Musik Dinamis", audio.musicVolume) { onUpdateAudio(audio.copy(musicVolume = it)) }
                    VolumeSliderRow("Efek Bertarung (SFX)", audio.sfxVolume) { onUpdateAudio(audio.copy(sfxVolume = it)) }
                    VolumeSliderRow("Suara Vokal Karakter", audio.voiceVolume) { onUpdateAudio(audio.copy(voiceVolume = it)) }
                    VolumeSliderRow("Atmosfer Arena", audio.environmentVolume) { onUpdateAudio(audio.copy(environmentVolume = it)) }
                    VolumeSliderRow("Suara Antarmuka (UI)", audio.uiVolume) { onUpdateAudio(audio.copy(uiVolume = it)) }
                }
            }

            // Graphics, FPS & Intro Replay + Admin/Account
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, LegendaryGold.copy(alpha = 0.6f)),
                modifier = Modifier.weight(0.85f).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("OPTIMASI GRAFIS 3D ANDROID", style = MaterialTheme.typography.titleLarge, color = LegendaryGold)
                    Text("Kualitas Rendering & Outline", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = settings.graphicsQuality == q,
                                onClick = { onUpdateGraphics(q, settings.targetFps) },
                                label = { Text(q.labelId) }
                            )
                        }
                    }

                    Text("Target Frame Rate (FPS)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60).forEach { fps ->
                            FilterChip(
                                selected = settings.targetFps == fps,
                                onClick = { onUpdateGraphics(settings.graphicsQuality, fps) },
                                label = { Text("$fps FPS") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (isAdmin) {
                        ArcadeActionButton(
                            text = "BUKA PANEL KHUSUS ADMIN",
                            onClick = onOpenAdminPanel,
                            accent = LegendaryGold,
                            icon = Icons.Default.AdminPanelSettings,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "settings_admin_button"
                        )
                    }

                    ArcadeActionButton(
                        text = "PUTAR ULANG OPENING CINEMATIC 3D",
                        onClick = onReplayIntro,
                        accent = CrimsonStrike,
                        icon = Icons.Default.Movie,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "replay_intro_button"
                    )

                    ArcadeActionButton(
                        text = "KELUAR AKUN / GANTI AKUN",
                        onClick = onLogout,
                        accent = CyberCyan,
                        icon = Icons.Default.Logout,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_logout_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeSliderRow(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.width(175.dp))
        Slider(value = value, onValueChange = onValueChange, modifier = Modifier.weight(1f))
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = CyberCyan, modifier = Modifier.width(38.dp))
    }
}
