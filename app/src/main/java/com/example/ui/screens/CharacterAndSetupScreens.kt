package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FighterWardrobeOverride
import com.example.data.GameCatalog
import com.example.data.OwnedFighterEntity
import com.example.data.PlayerWalletEntity
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun CharacterRosterScreen(
    wallet: PlayerWalletEntity,
    ownedFighters: List<OwnedFighterEntity>,
    wardrobeOverrides: Map<String, FighterWardrobeOverride> = emptyMap(),
    unlockAllCharacters: Boolean = false,
    unlimitedCurrency: Boolean = false,
    onSelectActive: (String) -> Unit,
    onPreviewFighter: (String) -> Unit = {},
    onCustomizeLook: (String, OutfitStyle?, HairStyle3D?) -> Unit = { _, _, _ -> },
    onUpgrade: (String, String) -> Unit,
    onOpenResourceCenter: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val catalogVersion by GameCatalog.catalogVersionFlow.collectAsStateWithLifecycle()
    var selectedRace by remember { mutableStateOf<Race?>(null) }
    var selectedBody by remember { mutableStateOf<BodyArchetype?>(null) }
    var inspectedId by remember { mutableStateOf(wallet.selectedFighterId) }

    val ownedMap = remember(ownedFighters) { ownedFighters.associateBy { it.fighterId } }
    val sourcePool = remember(unlockAllCharacters, catalogVersion) {
        if (unlockAllCharacters) GameCatalog.allCharacters else GameCatalog.fighters
    }
    val filtered = remember(selectedRace, selectedBody, sourcePool) {
        sourcePool.filter { f ->
            (selectedRace == null || f.race == selectedRace) &&
                (selectedBody == null || f.visual.bodyArchetype == selectedBody)
        }
    }
    val inspected = remember(inspectedId, catalogVersion) { GameCatalog.findFighter(inspectedId) }
    val ownedEntity = ownedMap[inspected.id]
    val isInspectedUnlocked = ownedEntity != null || unlockAllCharacters
    val activeOverride = wardrobeOverrides[inspected.id]
    val currentOutfit = activeOverride?.outfitStyle ?: inspected.visual.outfitStyle
    val currentHair = activeOverride?.hairStyle ?: inspected.visual.hairStyle

    ArcadeScreenScaffold(
        title = "KOLEKSI & KOSTUM KARAKTER",
        wallet = wallet,
        onBack = onBack,
        unlimitedCurrency = unlimitedCurrency,
        trailingHeader = {
            ArcadeActionButton(
                text = "UNDUH DLC",
                onClick = onOpenResourceCenter,
                accent = Color(0xFFEC4899),
                icon = Icons.Default.CloudDownload,
                testTag = "roster_download_dlc_button"
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Body Type & Race Filter + Fighter Roster List
            Column(modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FilterChip(
                        selected = selectedBody == null,
                        onClick = { selectedBody = null },
                        label = { Text("Semua Bentuk (${sourcePool.size})") }
                    )
                    BodyArchetype.entries.forEach { body ->
                        FilterChip(
                            selected = selectedBody == body,
                            onClick = { selectedBody = body },
                            label = { Text(body.labelId) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FilterChip(
                        selected = selectedRace == null,
                        onClick = { selectedRace = null },
                        label = { Text("Semua Ras") }
                    )
                    Race.entries.forEach { race ->
                        FilterChip(
                            selected = selectedRace == race,
                            onClick = { selectedRace = race },
                            label = { Text(race.displayNameId) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { fighter ->
                        val owned = ownedMap[fighter.id]
                        val isUnlocked = owned != null || unlockAllCharacters
                        val isSelected = fighter.id == inspected.id
                        val isActive = fighter.id == wallet.selectedFighterId
                        Surface(
                            shape = CutCornerShape(8.dp),
                            color = if (isSelected) ObsidianElevated else ObsidianCard,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) CyberCyan else fighter.rarity.color.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    inspectedId = fighter.id
                                    onPreviewFighter(fighter.id)
                                    if (isUnlocked) onSelectActive(fighter.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        RaceBadge(fighter.race)
                                        RarityBadge(fighter.rarity)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(fighter.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${fighter.visual.genderLabel} · ${fighter.visual.outfitStyle.labelId} · ${fighter.visual.hairStyle.labelId}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (isUnlocked) {
                                        Text(
                                            text = "Lv.${owned?.level ?: 1} ★${owned?.awakening ?: 0}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LegendaryGold
                                        )
                                        if (isActive) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "Aktif", tint = EmeraldVictory, modifier = Modifier.size(18.dp))
                                        } else if (owned == null) {
                                            Text("Admin", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                        }
                                    } else {
                                        Icon(Icons.Default.Lock, contentDescription = "Terkunci", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        Text("Dari Gacha", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Fighter Detail + Stats + Skills + 7 Progression Systems
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, inspected.rarity.color.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(inspected.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("${inspected.title} · Ras ${inspected.race.displayNameId}", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                        }
                        if (isInspectedUnlocked && wallet.selectedFighterId != inspected.id) {
                            ArcadeActionButton("PILIH PEJUANG", { onSelectActive(inspected.id) }, accent = EmeraldVictory)
                        }
                    }

                    Text(inspected.lore, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("Pasif Ras (${inspected.race.passiveTitle}): ${inspected.race.passiveDesc}", style = MaterialTheme.typography.labelSmall, color = LegendaryGold)

                    val lvl = ownedEntity?.level ?: 1
                    val statScale = inspected.rarity.statMultiplier * (1f + (lvl - 1) * 0.04f + (ownedEntity?.awakening ?: 0) * 0.08f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadge("HP", (inspected.baseHp * statScale).roundToInt().toString(), Modifier.weight(1f))
                        StatBadge("SER", (inspected.baseAttack * statScale).roundToInt().toString(), Modifier.weight(1f))
                        StatBadge("TFS", (inspected.baseDefense * statScale).roundToInt().toString(), Modifier.weight(1f))
                        StatBadge("KEC", inspected.baseSpeed.toString(), Modifier.weight(1f))
                        StatBadge("KRIT", "${(inspected.baseCrit * 100).roundToInt()}%", Modifier.weight(1f))
                    }

                    // 3 Skills & 1 Ultimate
                    Text("JURUS & PAMUNGKAS", style = MaterialTheme.typography.labelLarge, color = LegendaryGold)
                    inspected.skills.forEach { sk ->
                        Surface(shape = CutCornerShape(6.dp), color = ObsidianElevated) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("J${sk.slot}: ${sk.name} (${sk.element.labelId})", style = MaterialTheme.typography.labelLarge, color = Color(sk.element.colorHex))
                                    Text(sk.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Text("${(sk.damageMultiplier * 100).roundToInt()}% DMG", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                    Surface(
                        shape = CutCornerShape(8.dp),
                        color = CrimsonDark.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, LegendaryGold)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                            Text("PAMUNGKAS: ${inspected.ultimate.name}", style = MaterialTheme.typography.labelLarge, color = LegendaryGold)
                            Text(inspected.ultimate.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }

                    Text(
                        "${inspected.title} · ${inspected.visual.genderLabel} · Ras ${inspected.race.displayNameId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberCyan
                    )

                    // 3D Outfit & Hairstyle Customizer
                    Surface(
                        shape = CutCornerShape(8.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("GANTI BAJU & RAMBUT 3D (LANGSUNG BERUBAH)", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                OutfitStyle.entries.forEach { outfit ->
                                    FilterChip(
                                        selected = currentOutfit == outfit,
                                        onClick = { onCustomizeLook(inspected.id, outfit, currentHair) },
                                        label = { Text(outfit.labelId) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                HairStyle3D.entries.forEach { hair ->
                                    FilterChip(
                                        selected = currentHair == hair,
                                        onClick = { onCustomizeLook(inspected.id, currentOutfit, hair) },
                                        label = { Text(hair.labelId) }
                                    )
                                }
                            }
                        }
                    }

                    // Progression Upgrades
                    if (isInspectedUnlocked) {
                        val lvlVal = ownedEntity?.level ?: 1
                        val skVal = ownedEntity?.skillLevel ?: 1
                        val ultVal = ownedEntity?.ultimateLevel ?: 1
                        val awkVal = ownedEntity?.awakening ?: 0
                        val evoVal = ownedEntity?.evolution ?: 0
                        val masVal = ownedEntity?.mastery ?: 0
                        val eqVal = ownedEntity?.equipmentLevel ?: 1
                        Text(
                            "PROGRESI: Lv.$lvlVal · Jurus Lv.$skVal · Ult Lv.$ultVal · Bangkit ★$awkVal · Evolusi $evoVal · Penguasaan $masVal · Equip Lv.$eqVal",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ArcadeActionButton("Level +1", { onUpgrade(inspected.id, "LEVEL") }, Modifier.weight(1f), CyberCyan, Icons.Default.Upgrade)
                            ArcadeActionButton("Jurus +1", { onUpgrade(inspected.id, "SKILL") }, Modifier.weight(1f), SpiritViolet)
                            ArcadeActionButton("Ult +1", { onUpgrade(inspected.id, "ULTIMATE") }, Modifier.weight(1f), LegendaryGold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ArcadeActionButton("Bangkit ★", { onUpgrade(inspected.id, "AWAKENING") }, Modifier.weight(1f), CrimsonStrike)
                            ArcadeActionButton("Evolusi", { onUpgrade(inspected.id, "EVOLUTION") }, Modifier.weight(1f), EmeraldVictory)
                            ArcadeActionButton("Kuasai", { onUpgrade(inspected.id, "MASTERY") }, Modifier.weight(1f), Color(0xFFF97316))
                            ArcadeActionButton("Equip", { onUpgrade(inspected.id, "EQUIPMENT") }, Modifier.weight(1f), TextSecondary)
                        }
                    } else {
                        Text("Buka pejuang ini melalui Gacha untuk membuka peningkatan kekuatan.", style = MaterialTheme.typography.bodyMedium, color = LegendaryGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = CutCornerShape(6.dp), color = ObsidianElevated, modifier = modifier) {
        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PreMatchSetupScreen(
    wallet: PlayerWalletEntity,
    ownedFighters: List<OwnedFighterEntity>,
    mode: GameMode,
    selectedOpponentId: String,
    selectedDifficulty: AiDifficulty,
    unlockAllCharacters: Boolean = false,
    unlimitedCurrency: Boolean = false,
    onSelectPlayerAndArena: (String, String) -> Unit,
    onSelectOpponent: (String) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSwitchMode: (GameMode) -> Unit,
    onStartBattle: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val catalogVersion by GameCatalog.catalogVersionFlow.collectAsStateWithLifecycle()
    val ownedIds = remember(ownedFighters) { ownedFighters.map { it.fighterId }.toSet() }
    val playerPool = remember(ownedIds, unlockAllCharacters, catalogVersion) {
        if (unlockAllCharacters) GameCatalog.allCharacters
        else GameCatalog.fighters.filter { it.id in ownedIds }.ifEmpty { listOf(GameCatalog.fighters.first()) }
    }
    val allCharsSnapshot = remember(catalogVersion) { GameCatalog.allCharacters }
    val currentArena = remember(wallet.selectedArenaId) { GameCatalog.findArena(wallet.selectedArenaId) }

    ArcadeScreenScaffold(
        title = "PERSIAPAN PERTARUNGAN · ${mode.titleId}",
        wallet = wallet,
        onBack = onBack,
        unlimitedCurrency = unlimitedCurrency
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Mode Switcher + Difficulty
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(GameMode.VERSUS_AI, GameMode.VERSUS_PVP, GameMode.PRACTICE).forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { onSwitchMode(m) },
                            label = { Text(m.titleId) }
                        )
                    }
                }
                if (mode != GameMode.VERSUS_PVP) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AiDifficulty.entries.forEach { d ->
                            FilterChip(
                                selected = selectedDifficulty == d,
                                onClick = { onSelectDifficulty(d) },
                                label = { Text(d.labelId) }
                            )
                        }
                    }
                }
            }

            // Pick Player + Pick Opponent
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PEJUANG ANDA", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(playerPool, key = { it.id }) { f ->
                            val sel = f.id == wallet.selectedFighterId
                            Surface(
                                shape = CutCornerShape(8.dp),
                                color = if (sel) CyberCyan.copy(alpha = 0.25f) else ObsidianCard,
                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) CyberCyan else f.rarity.color),
                                modifier = Modifier.width(142.dp).clickable { onSelectPlayerAndArena(f.id, wallet.selectedArenaId) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    RaceBadge(f.race)
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(f.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                                    Text(f.rarity.displayNameId, style = MaterialTheme.typography.labelSmall, color = f.rarity.color)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("PILIH ARENA 3D (10 MAP)", style = MaterialTheme.typography.labelLarge, color = LegendaryGold)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GameCatalog.arenas, key = { it.id }) { arena ->
                            val sel = arena.id == wallet.selectedArenaId
                            Surface(
                                shape = CutCornerShape(8.dp),
                                color = if (sel) Color(arena.glowColor).copy(alpha = 0.25f) else ObsidianCard,
                                border = BorderStroke(if (sel) 2.dp else 1.dp, Color(arena.glowColor)),
                                modifier = Modifier.width(168.dp).clickable { onSelectPlayerAndArena(wallet.selectedFighterId, arena.id) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(arena.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                                    Text(arena.musicGenre, style = MaterialTheme.typography.labelSmall, color = Color(arena.glowColor), maxLines = 1)
                                }
                            }
                        }
                    }
                    Text(
                        text = "Atmosfer ${currentArena.name}: ${currentArena.ambienceDesc}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                // Opponent selector
                Column(modifier = Modifier.weight(0.9f)) {
                    Text("PILIH LAWAN", style = MaterialTheme.typography.labelLarge, color = CrimsonStrike)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(allCharsSnapshot, key = { it.id }) { opp ->
                            val sel = opp.id == selectedOpponentId
                            Surface(
                                shape = CutCornerShape(8.dp),
                                color = if (sel) CrimsonStrike.copy(alpha = 0.25f) else ObsidianCard,
                                border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) CrimsonStrike else opp.rarity.color.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().clickable { onSelectOpponent(opp.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(opp.name, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        Text("${opp.race.displayNameId} · ${opp.title}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    RarityBadge(opp.rarity)
                                }
                            }
                        }
                    }
                }
            }

            // Launch Button
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ArcadeActionButton(
                    text = "MULAI PERTARUNGAN!",
                    onClick = onStartBattle,
                    accent = CrimsonStrike,
                    icon = Icons.Default.SportsMma,
                    testTag = "launch_match_button"
                )
            }
        }
    }
}
