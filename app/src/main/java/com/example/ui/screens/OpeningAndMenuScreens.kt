package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AdminModFlags
import com.example.data.GameCatalog
import com.example.data.PlayerWalletEntity
import com.example.data.UserAccountEntity
import com.example.engine3d.OpeningStateSnapshot
import com.example.model.GameMode
import com.example.ui.theme.*
import com.example.viewmodel.ScreenRoute

@Composable
fun OpeningCinematicOverlay(
    state: OpeningStateSnapshot,
    onSkip: () -> Unit
) {
    val progressFrac = (state.elapsedSec / state.totalDurationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val accentGlow = CyberCyan.copy(alpha = 0.45f + state.beatPulse * 0.50f)

    Box(modifier = Modifier.fillMaxSize()) {
        // Top Cinema Letterbox Bar + Act Title + Music Sync Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xEE04060B), Color(0xAA04060B), Color.Transparent)
                    )
                )
        )

        // Bottom Cinema Letterbox Bar + Lore Subtitle Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC04060B), Color(0xF504060B))
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Top-Left Act Card with Beat Pulse Border
            Surface(
                color = Color(0xBF0A0F1A),
                shape = CutCornerShape(6.dp),
                border = BorderStroke(1.2.dp, accentGlow),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = LegendaryGold.copy(alpha = 0.65f + state.beatPulse * 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.sceneTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LegendaryGold
                    )
                }
            }

            // Bottom Lore Narration Subtitle Card + Synced Progress Bar
            AnimatedVisibility(
                visible = state.sceneSubtitle.isNotBlank(),
                enter = fadeIn(tween(250)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 560.dp)
                ) {
                    Surface(
                        color = Color(0xCC070A12),
                        shape = CutCornerShape(8.dp),
                        border = BorderStroke(1.dp, LegendaryGold.copy(alpha = 0.45f + state.beatPulse * 0.35f))
                    ) {
                        Text(
                            text = state.sceneSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progressFrac },
                        modifier = Modifier
                            .width(260.dp)
                            .height(3.dp)
                            .clip(CutCornerShape(2.dp)),
                        color = LegendaryGold,
                        trackColor = Color(0x44FFFFFF)
                    )
                }
            }

            // Logo Reveal on Scene 6 (Royal World Throne Title Emblem)
            AnimatedVisibility(
                visible = state.showLogoReveal,
                enter = fadeIn(tween(800)) + scaleIn(initialScale = 0.85f),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CutCornerShape(14.dp),
                        color = Color(0xBB090C16),
                        border = BorderStroke(2.dp, LegendaryGold)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "ANIME CLASH",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = "LEGENDS OF RACES · REBUT TAHTA NAGA",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LegendaryGold
                            )
                        }
                    }
                }
            }

            // Skip Intro button after 2 seconds
            AnimatedVisibility(
                visible = state.canSkip,
                enter = fadeIn(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 6.dp)
            ) {
                ArcadeActionButton(
                    text = "LEWATI INTRO",
                    onClick = onSkip,
                    accent = CyberCyan,
                    icon = Icons.Default.FastForward,
                    testTag = "skip_intro_button"
                )
            }
        }

        // Full beat-synced energy explosion flash
        if (state.whiteFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = state.whiteFlashAlpha.coerceIn(0f, 1f)))
            )
        }
    }
}

private data class MenuNavItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun MainMenuScreen(
    wallet: PlayerWalletEntity,
    currentUser: UserAccountEntity?,
    adminFlags: AdminModFlags,
    onNavigate: (ScreenRoute) -> Unit,
    onStartMode: (GameMode) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit,
    onExitApp: () -> Unit
) {
    val catalogVersion by GameCatalog.catalogVersionFlow.collectAsStateWithLifecycle()
    val activeFighter = remember(wallet.selectedFighterId, catalogVersion) { GameCatalog.findFighter(wallet.selectedFighterId) }
    val activeArena = remember(wallet.selectedArenaId) { GameCatalog.findArena(wallet.selectedArenaId) }
    val isAdmin = currentUser?.isAdmin == true

    val menuItems = remember(isAdmin, currentUser?.displayUsername, onNavigate, onStartMode, onOpenAdminPanel, onLogout, onExitApp) {
        buildList {
            if (isAdmin) {
                add(
                    MenuNavItem(
                        "PANEL ADMIN KHUSUS",
                        "Kebal · Ulti ∞ · 1-Hit · Uang ∞ · Buka Semua",
                        Icons.Default.AdminPanelSettings,
                        LegendaryGold,
                        "menu_admin_panel",
                        onOpenAdminPanel
                    )
                )
            }
            add(
                MenuNavItem("MULAI PERTARUNGAN", "Lawan AI atau 2 Pemain Lokal", Icons.Default.SportsMma, CrimsonStrike, "menu_start") {
                    onStartMode(GameMode.VERSUS_AI)
                }
            )
            add(
                MenuNavItem("KARAKTER & UPGRADE", "8 Ras · Ganti Kostum · Rambut · Evolusi", Icons.Default.Groups, CyberCyan, "menu_character") {
                    onNavigate(ScreenRoute.CHARACTER_ROSTER)
                }
            )
            add(
                MenuNavItem("UNDUH RESOURCE (DLC)", "Unduh Hewan, Cewek/Cowok & Kostum via Internet", Icons.Default.CloudDownload, Color(0xFFEC4899), "menu_resource_center") {
                    onNavigate(ScreenRoute.RESOURCE_CENTER)
                }
            )
            add(
                MenuNavItem("GACHA SUMMON", "Panggilan Standar, Terbatas, Legendaris, Rahasia", Icons.Default.AutoAwesome, LegendaryGold, "menu_gacha") {
                    onNavigate(ScreenRoute.GACHA)
                }
            )
            add(
                MenuNavItem("TOKO", "Skin, Senjata, Emote & Tema Arena", Icons.Default.Storefront, Color(0xFF22C55E), "menu_shop") {
                    onNavigate(ScreenRoute.SHOP)
                }
            )
            add(
                MenuNavItem("ARCADE", "8 Pertarungan Menanjak + Bos Akhir", Icons.Default.EmojiEvents, Color(0xFFF97316), "menu_arcade") {
                    onNavigate(ScreenRoute.ARCADE)
                }
            )
            add(
                MenuNavItem("CERITA", "Peperangan Antar Ras & Cutscene", Icons.Default.MenuBook, SpiritViolet, "menu_story") {
                    onNavigate(ScreenRoute.STORY)
                }
            )
            add(
                MenuNavItem("PERTARUNGAN BOS", "5 Bos Khusus Multi-Fase", Icons.Default.Whatshot, CrimsonStrike, "menu_boss") {
                    onNavigate(ScreenRoute.BOSS_BATTLE)
                }
            )
            add(
                MenuNavItem("LATIHAN", "Boneka Latihan, Kombo & Uji Pamungkas", Icons.Default.FitnessCenter, CyberCyan, "menu_practice") {
                    onStartMode(GameMode.PRACTICE)
                }
            )
            add(
                MenuNavItem("BERTAHAN", "Lawan Gelombang Musuh Tanpa Batas", Icons.Default.Shield, Color(0xFF38BDF8), "menu_survival") {
                    onNavigate(ScreenRoute.SURVIVAL)
                }
            )
            add(
                MenuNavItem("HADIAH & PENCAPAIAN", "Klaim Hadiah Harian & Misi", Icons.Default.CardGiftcard, LegendaryGold, "menu_rewards") {
                    onNavigate(ScreenRoute.REWARDS)
                }
            )
            add(
                MenuNavItem("STUDIO AI (OPSIONAL)", "Pelatih Gemini, Suara & Konsep Arena", Icons.Default.Psychology, SpiritViolet, "menu_ai_studio") {
                    onNavigate(ScreenRoute.AI_STUDIO)
                }
            )
            add(
                MenuNavItem("PENGATURAN", "Audio 7 Kanal, Grafis, FPS & Putar Intro", Icons.Default.Settings, TextSecondary, "menu_settings") {
                    onNavigate(ScreenRoute.SETTINGS)
                }
            )
            add(
                MenuNavItem("GANTI AKUN", "Akun aktif: ${currentUser?.displayUsername ?: "Tamu"}", Icons.Default.Logout, CyberCyan, "menu_logout", onLogout)
            )
            add(
                MenuNavItem("KELUAR", "Tutup permainan", Icons.Default.ExitToApp, CrimsonDark, "menu_exit", onExitApp)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0xE6090B12),
                    0.46f to Color(0x99090B12),
                    1.0f to Color.Transparent
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Top header: Title + Currencies
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ANIME CLASH",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "LEGENDS OF RACES · 3D ARENA",
                        style = MaterialTheme.typography.labelMedium,
                        color = LegendaryGold
                    )
                    if (currentUser != null) {
                        Surface(
                            shape = CutCornerShape(4.dp),
                            color = if (isAdmin) LegendaryGold.copy(alpha = 0.22f) else CyberCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, if (isAdmin) LegendaryGold else CyberCyan)
                        ) {
                            Text(
                                text = if (isAdmin) "ADMIN: ${currentUser.displayUsername}" else "PEJUANG: ${currentUser.displayUsername}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdmin) LegendaryGold else CyberCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CurrencyPill(Icons.Default.MonetizationOn, if (adminFlags.unlimitedCurrency) "∞" else wallet.gold.toString(), LegendaryGold, "Emas")
                CurrencyPill(Icons.Default.Diamond, if (adminFlags.unlimitedCurrency) "∞" else wallet.gems.toString(), CyberCyan, "Permata")
                CurrencyPill(Icons.Default.AutoAwesome, if (adminFlags.unlimitedCurrency) "∞" else wallet.premiumCrystals.toString(), SpiritViolet, "Kristal")
            }
        }

        // Left scrollable arcade menu panel
        LazyColumn(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(top = 64.dp)
                .widthIn(min = 290.dp, max = 350.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(menuItems, key = { it.title }) { item ->
                val shape = CutCornerShape(topStart = 8.dp, bottomEnd = 10.dp)
                Surface(
                    shape = shape,
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, item.accent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .testTag(item.testTag)
                        .clickable { item.onClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Bottom-right active hero card over live 3D view
        Surface(
            shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
            color = ObsidianCard,
            border = BorderStroke(1.dp, activeFighter.rarity.color.copy(alpha = 0.75f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RaceBadge(activeFighter.race)
                    RarityBadge(activeFighter.rarity)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activeFighter.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${activeFighter.title} · Arena: ${activeArena.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArcadeActionButton(
                        text = "LAWAN CEPAT",
                        onClick = { onStartMode(GameMode.VERSUS_AI) },
                        accent = CrimsonStrike,
                        testTag = "quick_fight_button"
                    )
                    ArcadeActionButton(
                        text = "2 PEMAIN",
                        onClick = { onStartMode(GameMode.VERSUS_PVP) },
                        accent = CyberCyan,
                        testTag = "pvp_fight_button"
                    )
                }
            }
        }
    }
}
