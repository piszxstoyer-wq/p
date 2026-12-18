package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminModFlags
import com.example.model.Race
import com.example.ui.theme.*

@Composable
fun LoginRegisterScreen(
    authError: String?,
    onClearError: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit
) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val submitAction = {
        if (isRegisterMode) onRegister(username, password) else onLogin(username, password)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Atmospheric anime clash artwork layered over live 3D arena
        Image(
            painter = painterResource(id = R.drawable.img_clash_backdrop_1797615677973),
            contentDescription = "Latar Anime Clash",
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.42f),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xEB070A12),
                        0.48f to Color(0xBA090D18),
                        1.0f to Color(0xDE070A12)
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Brand Showcase
                Column(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CutCornerShape(12.dp),
                            color = ObsidianCard,
                            border = BorderStroke(2.dp, LegendaryGold),
                            modifier = Modifier.size(66.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.launcher_crest_1797615676303),
                                contentDescription = "Lambang Anime Clash",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = "ANIME CLASH",
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "LEGENDS OF RACES",
                                style = MaterialTheme.typography.titleLarge,
                                color = LegendaryGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = CutCornerShape(10.dp),
                        color = ObsidianCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ARENA PERTARUNGAN 3D ANIME DELAPAN RAS",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberCyan
                            )
                            Text(
                                text = "Kuasai kombo udara, jurus elemen, penghindaran sempurna, dan Jurus Pamungkas sinematik di sepuluh arena 3D.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Race.entries.take(4).forEach { r -> RaceBadge(r) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Race.entries.drop(4).forEach { r -> RaceBadge(r) }
                            }
                        }
                    }
                }

                // Right Login / Register Panel
                Surface(
                    shape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
                    color = ObsidianSurface.copy(alpha = 0.94f),
                    border = BorderStroke(2.dp, if (isRegisterMode) LegendaryGold else CyberCyan),
                    modifier = Modifier
                        .weight(0.52f)
                        .widthIn(max = 460.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Mode Tabs: Masuk / Daftar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuthTabChip(
                                title = "MASUK",
                                selected = !isRegisterMode,
                                accent = CyberCyan,
                                testTag = "tab_login",
                                modifier = Modifier.weight(1f)
                            ) {
                                isRegisterMode = false
                                onClearError()
                            }
                            AuthTabChip(
                                title = "DAFTAR",
                                selected = isRegisterMode,
                                accent = LegendaryGold,
                                testTag = "tab_register",
                                modifier = Modifier.weight(1f)
                            ) {
                                isRegisterMode = true
                                onClearError()
                            }
                        }

                        Text(
                            text = if (isRegisterMode) "Buat Akun Pejuang Baru" else "Masuk ke Arena Pertarungan",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isRegisterMode)
                                "Isi nama pengguna dan kata sandi bebas pilihanmu."
                            else
                                "Masukkan nama pengguna dan kata sandi untuk mulai bermain.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                if (authError != null) onClearError()
                            },
                            label = { Text("Nama Pengguna") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CyberCyan) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_username")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                if (authError != null) onClearError()
                            },
                            label = { Text("Kata Sandi") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = LegendaryGold) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Sembunyikan sandi" else "Tampilkan sandi",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitAction() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_password")
                        )

                        if (!authError.isNullOrBlank()) {
                            Surface(
                                shape = CutCornerShape(6.dp),
                                color = CrimsonDark.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, CrimsonStrike),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFD6D6),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        ArcadeActionButton(
                            text = if (isRegisterMode) "DAFTAR & MASUK" else "MASUK SEKARANG",
                            onClick = submitAction,
                            accent = if (isRegisterMode) LegendaryGold else CyberCyan,
                            icon = if (isRegisterMode) Icons.Default.PersonAdd else Icons.Default.Login,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "auth_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthTabChip(
    title: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
    Surface(
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.28f) else ObsidianCard,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else BorderGlow),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AdminPanelDialog(
    username: String,
    flags: AdminModFlags,
    onUpdateFlags: (AdminModFlags) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905070E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp),
            color = ObsidianSurface,
            border = BorderStroke(2.dp, LegendaryGold),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Panel Admin",
                            tint = LegendaryGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "PENGATURAN KHUSUS ADMIN",
                                style = MaterialTheme.typography.headlineMedium,
                                color = LegendaryGold
                            )
                            Text(
                                text = "Akun: $username · Nyalakan atau matikan kekuatan spesial kapan saja",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberCyan
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_close_icon")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup Panel Admin", tint = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Toggle Rows
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminToggleRow(
                        title = "Kebal (God Mode)",
                        subtitle = "HP & pertahanan tidak pernah berkurang; kebal serangan, stun, dan benturan dinding.",
                        icon = Icons.Default.Shield,
                        accent = CyberCyan,
                        checked = flags.godMode,
                        testTag = "admin_toggle_god_mode"
                    ) {
                        onUpdateFlags(flags.copy(godMode = it))
                    }

                    AdminToggleRow(
                        title = "Ultimate Tak Terbatas",
                        subtitle = "Energi Pamungkas selalu 100% dan seluruh waktu tunggu jurus (J1-J3) langsung pulih.",
                        icon = Icons.Default.Bolt,
                        accent = LegendaryGold,
                        checked = flags.unlimitedUlt,
                        testTag = "admin_toggle_unlimited_ult"
                    ) {
                        onUpdateFlags(flags.copy(unlimitedUlt = it))
                    }

                    AdminToggleRow(
                        title = "Serangan 1-Hit KO",
                        subtitle = "Setiap serangan P1 langsung menghasilkan 99.999 kerusakan ke lawan.",
                        icon = Icons.Default.Whatshot,
                        accent = CrimsonStrike,
                        checked = flags.oneHitKo,
                        testTag = "admin_toggle_one_hit"
                    ) {
                        onUpdateFlags(flags.copy(oneHitKo = it))
                    }

                    AdminToggleRow(
                        title = "Uang & DM Unlimited",
                        subtitle = "Emas, Permata (DM), dan Kristal tidak terbatas saat Gacha, Belanja, maupun Upgrade.",
                        icon = Icons.Default.AllInclusive,
                        accent = EmeraldVictory,
                        checked = flags.unlimitedCurrency,
                        testTag = "admin_toggle_unlimited_money"
                    ) {
                        onUpdateFlags(flags.copy(unlimitedCurrency = it))
                    }

                    AdminToggleRow(
                        title = "Buka Semua Karakter",
                        subtitle = "Seluruh 16 Pejuang dan 5 Bos langsung terbuka untuk dipilih, ditingkatkan, dan dimainkan.",
                        icon = Icons.Default.LockOpen,
                        accent = SpiritViolet,
                        checked = flags.unlockAllCharacters,
                        testTag = "admin_toggle_unlock_all"
                    ) {
                        onUpdateFlags(flags.copy(unlockAllCharacters = it))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArcadeActionButton(
                        text = "NYALAKAN SEMUA",
                        onClick = {
                            onUpdateFlags(
                                AdminModFlags(
                                    godMode = true,
                                    unlimitedUlt = true,
                                    oneHitKo = true,
                                    unlimitedCurrency = true,
                                    unlockAllCharacters = true
                                )
                            )
                        },
                        accent = EmeraldVictory,
                        modifier = Modifier.weight(1f),
                        testTag = "admin_enable_all"
                    )
                    ArcadeActionButton(
                        text = "MATIKAN SEMUA",
                        onClick = { onUpdateFlags(AdminModFlags()) },
                        accent = CrimsonStrike,
                        modifier = Modifier.weight(1f),
                        testTag = "admin_disable_all"
                    )
                    ArcadeActionButton(
                        text = "TUTUP",
                        onClick = onDismiss,
                        accent = CyberCyan,
                        modifier = Modifier.weight(0.8f),
                        testTag = "admin_close_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = CutCornerShape(10.dp),
        color = if (checked) accent.copy(alpha = 0.16f) else ObsidianCard,
        border = BorderStroke(1.dp, if (checked) accent else BorderGlow),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (checked) accent else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
