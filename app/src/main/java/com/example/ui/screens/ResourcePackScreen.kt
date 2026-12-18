package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PlayerWalletEntity
import com.example.data.ResourcePackManager
import com.example.data.ResourcePackSpec
import com.example.data.ResourcePackStatus
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun ResourcePackScreen(
    wallet: PlayerWalletEntity,
    packs: List<ResourcePackStatus>,
    customFighters: List<FighterDef>,
    downloadingPackId: String?,
    downloadError: String?,
    downloadedBytesTotal: Long,
    isOnline: Boolean,
    unlimitedCurrency: Boolean = false,
    onDownloadPack: (ResourcePackSpec) -> Unit,
    onDownloadCustomFighter: (String, BodyArchetype, OutfitStyle, HairStyle3D, Race) -> Unit,
    onDeletePack: (String) -> Unit,
    onGoToRoster: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var conceptInput by remember { mutableStateOf("") }
    var chosenBody by remember { mutableStateOf(BodyArchetype.BEAST_CREATURE) }
    var chosenOutfit by remember { mutableStateOf(OutfitStyle.KIMONO_HAKAMA) }
    var chosenHair by remember { mutableStateOf(HairStyle3D.TWIN_TAILS) }
    var chosenRace by remember { mutableStateOf(Race.BEAST) }

    val isDownloadingAny = downloadingPackId != null
    val sizeText = remember(downloadedBytesTotal) {
        if (downloadedBytesTotal < 1024L) "$downloadedBytesTotal B"
        else String.format(Locale.US, "%.1f KB", downloadedBytesTotal / 1024.0)
    }

    ArcadeScreenScaffold(
        title = "PUSAT UNDUHAN RESOURCE KARAKTER",
        wallet = wallet,
        onBack = onBack,
        unlimitedCurrency = unlimitedCurrency,
        trailingHeader = {
            ArcadeActionButton(
                text = "LIHAT ROSTER",
                onClick = onGoToRoster,
                accent = CyberCyan,
                testTag = "resource_open_roster"
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Curated Expansion Packs
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CutCornerShape(8.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, if (isOnline) EmeraldVictory else CrimsonStrike)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Default.Public else Icons.Default.WifiOff,
                                contentDescription = null,
                                tint = if (isOnline) EmeraldVictory else CrimsonStrike
                            )
                            Column {
                                Text(
                                    text = if (isOnline) "Terhubung ke Internet · Siap Unduh DLC" else "Offline · Butuh Internet untuk Mengunduh",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isOnline) EmeraldVictory else CrimsonStrike
                                )
                                Text(
                                    text = "APK inti tetap ringan. Data karakter ekstra disimpan di memori internal ($sizeText).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (!downloadError.isNullOrBlank()) {
                    Surface(
                        shape = CutCornerShape(8.dp),
                        color = CrimsonDark.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, CrimsonStrike)
                    ) {
                        Text(
                            text = downloadError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(packs, key = { it.spec.id }) { status ->
                        val isBusyThis = downloadingPackId == status.spec.id
                        val accent = when (status.spec.id) {
                            "pack_beast_kingdom" -> Color(0xFFF97316)
                            "pack_anime_srikandi" -> Color(0xFFEC4899)
                            "pack_dragon_throne_lords" -> CrimsonStrike
                            else -> LegendaryGold
                        }
                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.5.dp, if (status.installed) EmeraldVictory else accent.copy(alpha = 0.75f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CutCornerShape(4.dp),
                                        color = accent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, accent)
                                    ) {
                                        Text(
                                            text = status.spec.categoryTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = if (status.installed) {
                                            "TERPASANG · ${status.fighterCount} Pejuang (${String.format(Locale.US, "%.1f", status.sizeBytes / 1024.0)} KB)"
                                        } else {
                                            "${status.spec.targetCount} Karakter · Belum Diunduh"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (status.installed) EmeraldVictory else TextSecondary
                                    )
                                }

                                Text(status.spec.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(status.spec.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                                if (status.characterSummaries.isNotEmpty()) {
                                    Text(
                                        text = "Terpasang: ${status.characterSummaries.joinToString(" | ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArcadeActionButton(
                                        text = when {
                                            isBusyThis -> "MENGUNDUH..."
                                            status.installed -> "UNDUH ULANG"
                                            else -> "UNDUH VIA INTERNET"
                                        },
                                        onClick = { onDownloadPack(status.spec) },
                                        modifier = Modifier.weight(1f),
                                        accent = accent,
                                        icon = Icons.Default.CloudDownload,
                                        enabled = !isDownloadingAny,
                                        testTag = "download_pack_${status.spec.id}"
                                    )
                                    if (status.installed) {
                                        IconButton(
                                            onClick = { onDeletePack(status.spec.id) },
                                            enabled = !isDownloadingAny,
                                            modifier = Modifier.testTag("delete_pack_${status.spec.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Hapus paket ${status.spec.title}",
                                                tint = CrimsonStrike
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Custom Character Internet Generator & Downloader
            Surface(
                shape = CutCornerShape(12.dp),
                color = ObsidianCard,
                border = BorderStroke(1.5.dp, SpiritViolet.copy(alpha = 0.75f)),
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BUAT & UNDUH KARAKTER KUSTOM",
                        style = MaterialTheme.typography.titleMedium,
                        color = LegendaryGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pilih bentuk hewan, cewek, atau cowok beserta baju & rambutnya, lalu unduh paket 3D-nya lewat internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Text("1. Bentuk Karakter", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BodyArchetype.entries.forEach { body ->
                            FilterChip(
                                selected = chosenBody == body,
                                onClick = { chosenBody = body },
                                label = { Text(body.labelId) }
                            )
                        }
                    }

                    Text("2. Model Baju 3D", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutfitStyle.entries.forEach { outfit ->
                            FilterChip(
                                selected = chosenOutfit == outfit,
                                onClick = { chosenOutfit = outfit },
                                label = { Text(outfit.labelId) }
                            )
                        }
                    }

                    Text("3. Gaya Rambut / Surai 3D", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HairStyle3D.entries.forEach { hair ->
                            FilterChip(
                                selected = chosenHair == hair,
                                onClick = { chosenHair = hair },
                                label = { Text(hair.labelId) }
                            )
                        }
                    }

                    Text("4. Elemen & Ras", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Race.entries.forEach { race ->
                            FilterChip(
                                selected = chosenRace == race,
                                onClick = { chosenRace = race },
                                label = { Text(race.displayNameId) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = conceptInput,
                        onValueChange = { conceptInput = it },
                        label = { Text("Tema/Nama Ide Karakter (Opsional)") },
                        placeholder = { Text("Misal: Rubah ekor sembilan kimono merah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_resource_concept_input")
                    )

                    val isDownloadingCustom = downloadingPackId == ResourcePackManager.CUSTOM_PACK_ID
                    ArcadeActionButton(
                        text = if (isDownloadingCustom) "MENGUNDUH KARAKTER..." else "UNDUH KARAKTER KUSTOM",
                        onClick = {
                            onDownloadCustomFighter(conceptInput, chosenBody, chosenOutfit, chosenHair, chosenRace)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        accent = SpiritViolet,
                        icon = Icons.Default.CloudDownload,
                        enabled = !isDownloadingAny,
                        testTag = "download_custom_fighter_button"
                    )

                    if (customFighters.isNotEmpty()) {
                        HorizontalDivider(color = TextSecondary.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Karakter Kustom Terunduh (${customFighters.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldVictory
                            )
                            IconButton(
                                onClick = { onDeletePack(ResourcePackManager.CUSTOM_PACK_ID) },
                                enabled = !isDownloadingAny
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus karakter kustom", tint = CrimsonStrike)
                            }
                        }
                        customFighters.forEach { cf ->
                            Text(
                                text = "• ${cf.name} (${cf.visual.genderLabel} · ${cf.visual.outfitStyle.labelId} · ${cf.visual.hairStyle.labelId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
