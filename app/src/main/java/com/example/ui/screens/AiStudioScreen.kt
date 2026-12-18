package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiImageUiState
import com.example.ai.AiStudioViewModel
import com.example.ai.AiTextUiState
import com.example.data.GameCatalog
import com.example.data.PlayerWalletEntity
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun AiStudioScreen(
    wallet: PlayerWalletEntity,
    aiViewModel: AiStudioViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val coachState by aiViewModel.coachState.collectAsStateWithLifecycle()
    val voiceReplyState by aiViewModel.voiceReplyState.collectAsStateWithLifecycle()
    val musicBlueprint by aiViewModel.musicBlueprint.collectAsStateWithLifecycle()
    val musicStatus by aiViewModel.musicStatus.collectAsStateWithLifecycle()
    val imageState by aiViewModel.imageState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var promptInput by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusMsg by remember { mutableStateOf("Tekan mikrofon untuk bertanya dengan suara Bahasa Indonesia.") }

    // Android TextToSpeech for spoken AI replies
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("id", "ID")
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(Unit) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun beginListening() {
        val sr = speechRecognizer
        if (sr == null) {
            voiceStatusMsg = "Pengenalan suara tidak tersedia di perangkat ini. Gunakan kolom teks di bawah."
            return
        }
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceStatusMsg = "Mendengarkan suara Anda..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                voiceStatusMsg = "Gagal menangkap suara (kode $error). Coba lagi."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    voiceStatusMsg = "Anda: \"$spoken\""
                    aiViewModel.sendVoiceTurn(spoken) { reply ->
                        if (ttsReady) {
                            tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "ai_voice_reply")
                        }
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
        }
        sr.startListening(intent)
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginListening()
        else voiceStatusMsg = "Izin mikrofon ditolak. Anda tetap dapat mengetik pertanyaan di bawah."
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            pickedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
        }
    }

    val activeFighter = remember(wallet.selectedFighterId) { GameCatalog.findFighter(wallet.selectedFighterId) }
    val activeArena = remember(wallet.selectedArenaId) { GameCatalog.findArena(wallet.selectedArenaId) }

    ArcadeScreenScaffold("STUDIO AI OPSIONAL · GEMINI", wallet, onBack) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Pelatih Cepat", "Strategi & Bos", "Obrolan Suara", "Musik & Konsep").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) }
                    )
                }
            }

            when (selectedTab) {
                0, 1 -> {
                    val isFast = selectedTab == 0
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isFast) "Pelatih Latensi Rendah (Flash-Lite)" else "Analisis Strategi Mendalam (Hydrogen)",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyberCyan
                            )
                            OutlinedTextField(
                                value = promptInput,
                                onValueChange = { promptInput = it },
                                label = { Text("Tanya kombo, counter, atau build...") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArcadeActionButton(
                                    text = if (isFast) "TANYA CEPAT" else "ANALISIS MENDALAM",
                                    onClick = {
                                        val q = promptInput.ifBlank {
                                            "Berikan rute kombo Launcher -> Air Combo terbaik untuk ${activeFighter.name} melawan Bos!"
                                        }
                                        if (isFast) aiViewModel.askFastCoach(q) else aiViewModel.askDeepStrategy(q)
                                    },
                                    accent = if (isFast) CyberCyan else LegendaryGold,
                                    icon = Icons.Default.Bolt
                                )
                                ArcadeActionButton(
                                    text = "Saran ${activeFighter.name.split(" ").first()}",
                                    onClick = {
                                        val q = "Bagaimana strategi terbaik memakai ${activeFighter.name} (${activeFighter.race.displayNameId}) di arena ${activeArena.name}?"
                                        if (isFast) aiViewModel.askFastCoach(q) else aiViewModel.askDeepStrategy(q)
                                    },
                                    accent = SpiritViolet
                                )
                            }
                        }

                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, BorderGlow),
                            modifier = Modifier.weight(0.55f).fillMaxHeight()
                        ) {
                            Box(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
                                AiTextResultBox(coachState)
                            }
                        }
                    }
                }

                2 -> {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, SpiritViolet),
                            modifier = Modifier.weight(0.45f).fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("ASISTEN SUARA PERTARUNGAN", style = MaterialTheme.typography.titleLarge, color = SpiritViolet)
                                Text(voiceStatusMsg, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                ArcadeActionButton(
                                    text = if (isListening) "MENDENGARKAN..." else "BICARA SEKARANG",
                                    onClick = {
                                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) beginListening()
                                        else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    accent = CrimsonStrike,
                                    icon = Icons.Default.Mic
                                )
                                OutlinedTextField(
                                    value = promptInput,
                                    onValueChange = { promptInput = it },
                                    label = { Text("Atau ketik pertanyaan suara...") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ArcadeActionButton(
                                    text = "KIRIM & BACAKAN BALASAN",
                                    onClick = {
                                        if (promptInput.isNotBlank()) {
                                            aiViewModel.sendVoiceTurn(promptInput) { reply ->
                                                if (ttsReady) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "ai_voice_reply")
                                            }
                                        }
                                    },
                                    accent = CyberCyan
                                )
                            }
                        }
                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, BorderGlow),
                            modifier = Modifier.weight(0.55f).fillMaxHeight()
                        ) {
                            Box(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
                                AiTextResultBox(voiceReplyState)
                            }
                        }
                    }
                }

                else -> {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Left: Soundtrack Concept Blueprint + Photo Picker
                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, LegendaryGold),
                            modifier = Modifier.weight(0.48f).fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("KONSEP MUSIK & VISUAL 16:9", style = MaterialTheme.typography.titleMedium, color = LegendaryGold)
                                ArcadeActionButton(
                                    text = "BUAT KONSEP MUSIK ${activeArena.name.uppercase()}",
                                    onClick = { aiViewModel.generateSoundtrackConcept(activeArena.name, activeArena.musicGenre) },
                                    accent = CyberCyan,
                                    icon = Icons.Default.MusicNote,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AiTextResultBox(musicStatus)
                                musicBlueprint?.let { bp ->
                                    Surface(shape = CutCornerShape(8.dp), color = ObsidianElevated) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("${bp.title} (${bp.genre} · ${bp.bpm} BPM)", style = MaterialTheme.typography.labelLarge, color = LegendaryGold)
                                            Text(bp.moodNote, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                            Text("Instrumen: ${bp.instruments.joinToString()}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ArcadeActionButton(
                                        text = "PILIH FOTO (PHOTO PICKER)",
                                        onClick = {
                                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        accent = SpiritViolet,
                                        icon = Icons.Default.Image
                                    )
                                    ArcadeActionButton(
                                        text = "KONSEP ARENA 16:9",
                                        onClick = {
                                            aiViewModel.generateConceptArt16x9(
                                                "Epic anime 3D fighting stage ${activeArena.name}, ${activeFighter.name} aura energy",
                                                pickedBitmap
                                            )
                                        },
                                        accent = LegendaryGold
                                    )
                                }
                            }
                        }

                        // Right: Image Result / Photo Preview
                        Surface(
                            shape = CutCornerShape(10.dp),
                            color = ObsidianCard,
                            border = BorderStroke(1.dp, BorderGlow),
                            modifier = Modifier.weight(0.52f).fillMaxHeight()
                        ) {
                            Box(modifier = Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
                                when (val st = imageState) {
                                    is AiImageUiState.Loading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = LegendaryGold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Membuat konsep visual 16:9 (30–60 dtk)...", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                    is AiImageUiState.Success -> Image(
                                        bitmap = st.bitmap.asImageBitmap(),
                                        contentDescription = "Konsep Visual AI 16:9",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                    is AiImageUiState.Error -> Text(st.message, style = MaterialTheme.typography.bodyMedium, color = CrimsonStrike)
                                    is AiImageUiState.Idle -> {
                                        val bmp = pickedBitmap
                                        if (bmp != null) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Foto Terpilih",
                                                    modifier = Modifier.weight(1f),
                                                    contentScale = ContentScale.Fit
                                                )
                                                ArcadeActionButton("ANALISIS FOTO", {
                                                    aiViewModel.analyzeUploadedImage(bmp, "Desainkan karakter & efek arena yang cocok")
                                                    selectedTab = 1
                                                }, accent = CyberCyan)
                                            }
                                        } else {
                                            Text("Pilih foto dari galeri atau tekan 'Konsep Arena 16:9' (memerlukan paket Blaze).", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTextResultBox(state: AiTextUiState) {
    when (state) {
        is AiTextUiState.Idle -> Text("Siap menerima pertanyaan Anda.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        is AiTextUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyberCyan)
            Text("Menghubungi Gemini AI...", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
        }
        is AiTextUiState.Streaming -> Text(state.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        is AiTextUiState.Success -> Text(state.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        is AiTextUiState.Error -> Text("Kesalahan: ${state.message}", style = MaterialTheme.typography.bodyMedium, color = CrimsonStrike)
    }
}
