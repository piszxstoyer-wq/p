package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.SummonAnimState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GachaScreen(
    wallet: PlayerWalletEntity,
    pityMap: Map<String, Int>,
    history: List<GachaHistoryEntity>,
    summonState: SummonAnimState,
    pulledResults: List<FighterDef>?,
    unlimitedCurrency: Boolean = false,
    onPull: (GachaBannerType, Int) -> Unit,
    onDismissResult: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (summonState.active) return@BackHandler
        if (pulledResults != null) onDismissResult() else onBack()
    }

    var activeBanner by remember { mutableStateOf(GachaBannerType.STANDARD) }
    var showHistory by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!summonState.active) {
            Image(
                painter = painterResource(id = R.drawable.img_gacha_vortex_1797615677679),
                contentDescription = "Latar Portal Gacha",
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f),
                contentScale = ContentScale.Crop
            )
        }

        if (!summonState.active) {
            ArcadeScreenScaffold(
                title = "GACHA SUMMON · GERBANG RAS",
                wallet = wallet,
                onBack = onBack,
                unlimitedCurrency = unlimitedCurrency,
                trailingHeader = {
                    ArcadeActionButton(
                        text = if (showHistory) "Tutup Riwayat" else "Riwayat",
                        onClick = { showHistory = !showHistory },
                        accent = SpiritViolet,
                        icon = Icons.Default.History
                    )
                }
            ) {
                if (showHistory) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (history.isEmpty()) {
                            item {
                                Text("Belum ada riwayat penarikan.", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                            }
                        }
                        items(history, key = { it.id }) { h ->
                            val f = GameCatalog.findFighter(h.fighterId)
                            val timeStr = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(h.timestamp))
                            Surface(shape = CutCornerShape(8.dp), color = ObsidianCard) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RarityBadge(f.rarity)
                                        Text(f.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        RaceBadge(f.race)
                                    }
                                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Left: 4 Banners
                        Column(modifier = Modifier.weight(0.38f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GachaBannerType.entries.forEach { b ->
                                val sel = b == activeBanner
                                val curPity = pityMap[b.id] ?: 0
                                Surface(
                                    shape = CutCornerShape(10.dp),
                                    color = if (sel) ObsidianElevated else ObsidianCard,
                                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) LegendaryGold else BorderGlow),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeBanner = b }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(b.title, style = MaterialTheme.typography.titleMedium, color = if (sel) LegendaryGold else TextPrimary)
                                        Text(b.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                                        Text(
                                            "Pity: $curPity / ${b.pityThreshold} (Jaminan ${b.minGuaranteeRarity.displayNameId})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberCyan
                                        )
                                    }
                                }
                            }
                        }

                        // Right: Banner Details, Transparent Drop Rates, Pull Buttons
                        Surface(
                            shape = CutCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.5.dp, LegendaryGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(0.62f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(activeBanner.title, style = MaterialTheme.typography.headlineMedium, color = LegendaryGold)
                                    Text(activeBanner.subtitle, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)

                                    Text("PELUANG RARITY TRANSPARAN", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                                    val ratesText = when (activeBanner) {
                                        GachaBannerType.STANDARD -> "Rahasia 0.4% · Ilahi 1.2% · Mitikal 2.4% · Legendaris 5.0% · Epik 9.0% · Langka 17% · Tidak Umum 25% · Umum 40%"
                                        GachaBannerType.LIMITED -> "Rahasia 1.2% · Ilahi 2.8% · Mitikal 6.0% · Legendaris 12% · Epik 23% · Langka 27% · Tidak Umum 28%"
                                        GachaBannerType.LEGENDARY -> "Rahasia 2.5% · Ilahi 5.0% · Mitikal 10.5% · Legendaris 22% · Epik 32% · Langka 28%"
                                        GachaBannerType.SECRET -> "Rahasia 10% · Ilahi 18% · Mitikal 28% · Legendaris 44%"
                                    }
                                    Surface(shape = CutCornerShape(6.dp), color = ObsidianElevated) {
                                        Text(ratesText, style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.padding(10.dp))
                                    }

                                    val curPity = pityMap[activeBanner.id] ?: 0
                                    Text(
                                        "Progres Jaminan (Pity): $curPity / ${activeBanner.pityThreshold} tarikan menuju ${activeBanner.minGuaranteeRarity.displayNameId}+",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LegendaryGold
                                    )

                                    Text(
                                        "Pejuang Unggulan: " + activeBanner.featuredIds.joinToString { GameCatalog.findFighter(it).name },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SpiritViolet
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    val singleLabel = if (unlimitedCurrency) "TARIK 1x (GRATIS ∞)" else "TARIK 1x (${activeBanner.singleCost} ${activeBanner.currencyType.labelId})"
                                    val tenLabel = if (unlimitedCurrency) "TARIK 10x (GRATIS ∞)" else "TARIK 10x (${activeBanner.tenCost} ${activeBanner.currencyType.labelId})"
                                    ArcadeActionButton(
                                        text = singleLabel,
                                        onClick = { onPull(activeBanner, 1) },
                                        modifier = Modifier.weight(1f),
                                        accent = CyberCyan,
                                        icon = Icons.Default.AutoAwesome,
                                        testTag = "gacha_pull_1"
                                    )
                                    ArcadeActionButton(
                                        text = tenLabel,
                                        onClick = { onPull(activeBanner, 10) },
                                        modifier = Modifier.weight(1f),
                                        accent = LegendaryGold,
                                        icon = Icons.Default.AutoAwesome,
                                        testTag = "gacha_pull_10"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dramatic Multi-Stage 3D + Compose Summoning Animation Overlay
        if (summonState.active) {
            GachaSummonCinematicOverlay(summonState)
        }

        // Staggered Animated Pull Result Overlay
        if (pulledResults != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE0060810))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CutCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(2.dp, LegendaryGold),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val best = pulledResults.maxByOrNull { it.rarity.ordinal }?.rarity ?: Rarity.COMMON
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = best.color)
                            Text("HASIL PANGGILAN LEGENDA", style = MaterialTheme.typography.headlineMedium, color = LegendaryGold)
                            RarityBadge(best)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 155.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(pulledResults) { index, f ->
                                AnimatedSummonResultCard(fighter = f, index = index)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ArcadeActionButton("TERIMA SEMUA", onDismissResult, accent = EmeraldVictory, testTag = "gacha_accept_button")
                    }
                }
            }
        }
    }
}

@Composable
private fun GachaSummonCinematicOverlay(state: SummonAnimState) {
    val infiniteTransition = rememberInfiniteTransition(label = "gacha_vortex")
    val spinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val p = state.progress.coerceIn(0f, 1f)
    val activeAccent = if (p < 0.35f) CyberCyan else state.bestRarity.color
    val flashAlpha = if (p > 0.78f) ((p - 0.78f) / 0.22f).coerceIn(0f, 0.88f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        // Rotating radial energy beams & mystic portal rings over 3D OpenGL scene
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxR = size.minDimension * (0.34f + p * 0.16f) * pulse

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.42f),
                        activeAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * 1.45f
                ),
                radius = maxR * 1.45f,
                center = center
            )

            // Rotating mystic rings
            drawCircle(
                color = activeAccent.copy(alpha = 0.85f),
                radius = maxR,
                center = center,
                style = Stroke(width = 4f)
            )
            drawCircle(
                color = CyberCyan.copy(alpha = 0.7f),
                radius = maxR * 0.76f,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // Orbiting star points / energy rays
            val rays = 12
            for (i in 0 until rays) {
                val angleRad = Math.toRadians((spinDeg + i * (360f / rays)).toDouble())
                val inner = Offset(
                    center.x + cos(angleRad).toFloat() * (maxR * 0.52f),
                    center.y + sin(angleRad).toFloat() * (maxR * 0.52f)
                )
                val outer = Offset(
                    center.x + cos(angleRad).toFloat() * (maxR * (1.15f + p * 0.35f)),
                    center.y + sin(angleRad).toFloat() * (maxR * (1.15f + p * 0.35f))
                )
                drawLine(
                    color = if (i % 2 == 0) activeAccent else Color.White,
                    start = inner,
                    end = outer,
                    strokeWidth = if (p > 0.65f) 5f else 3f
                )
            }
        }

        // Bottom banner phase status
        Surface(
            shape = CutCornerShape(14.dp),
            color = ObsidianSurface.copy(alpha = 0.88f),
            border = BorderStroke(2.dp, activeAccent),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .widthIn(min = 360.dp, max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = state.phaseLabel.ifBlank { "MEMANGGIL PEJUANG LEGENDA..." },
                    style = MaterialTheme.typography.titleLarge,
                    color = activeAccent,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { p },
                    color = activeAccent,
                    trackColor = ObsidianElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
        }

        if (flashAlpha > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha))
            )
        }
    }
}

@Composable
private fun AnimatedSummonResultCard(fighter: FighterDef, index: Int) {
    val scale = remember { Animatable(0.55f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(fighter.id, index) {
        delay((index * 70L).coerceAtMost(600L))
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    LaunchedEffect(fighter.id, index) {
        delay((index * 70L).coerceAtMost(600L))
        alphaAnim.animateTo(1f, tween(220))
    }

    Surface(
        shape = CutCornerShape(10.dp),
        color = ObsidianElevated,
        border = BorderStroke(2.dp, fighter.rarity.color),
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = alphaAnim.value
        }
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RarityBadge(fighter.rarity)
                if (fighter.rarity.ordinal >= Rarity.LEGENDARY.ordinal) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = fighter.rarity.color, modifier = Modifier.size(16.dp))
                }
            }
            Text(fighter.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
            RaceBadge(fighter.race)
            Text(fighter.title, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
fun ShopScreen(
    wallet: PlayerWalletEntity,
    inventory: List<ShopInventoryEntity>,
    unlimitedCurrency: Boolean = false,
    onBuyOrEquip: (ShopItemDef, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedCat by remember { mutableStateOf<ShopCategory?>(null) }
    val invMap = remember(inventory) { inventory.associateBy { it.itemId } }
    val itemsList = remember(selectedCat) {
        if (selectedCat == null) GameCatalog.shopItems
        else GameCatalog.shopItems.filter { it.category == selectedCat }
    }

    ArcadeScreenScaffold(
        title = "TOKO KOSMETIK & ARENA",
        wallet = wallet,
        onBack = onBack,
        unlimitedCurrency = unlimitedCurrency
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = selectedCat == null, onClick = { selectedCat = null }, label = { Text("Semua") })
                ShopCategory.entries.forEach { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat.labelId) })
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 230.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(itemsList, key = { it.id }) { item ->
                    val entry = invMap[item.id]
                    val owned = entry?.unlocked == true
                    val equipped = entry?.equipped == true
                    Surface(
                        shape = CutCornerShape(10.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, if (equipped) EmeraldVictory else CyberCyan.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.category.labelId.uppercase(), style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                            Spacer(modifier = Modifier.height(2.dp))
                            ArcadeActionButton(
                                text = when {
                                    equipped -> "TERPASANG"
                                    owned -> "PASANG"
                                    unlimitedCurrency -> "BELI GRATIS (∞)"
                                    else -> "BELI · ${item.price} ${item.currency.labelId}"
                                },
                                onClick = { onBuyOrEquip(item, owned) },
                                accent = if (equipped) EmeraldVictory else if (item.currency == CurrencyType.GOLD) LegendaryGold else CyberCyan,
                                icon = if (equipped) Icons.Default.Check else Icons.Default.ShoppingCart,
                                enabled = !equipped,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
