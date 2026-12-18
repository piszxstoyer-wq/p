package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStudioViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface AiTextUiState {
    data object Idle : AiTextUiState
    data object Loading : AiTextUiState
    data class Streaming(val text: String) : AiTextUiState
    data class Success(val text: String) : AiTextUiState
    data class Error(val message: String) : AiTextUiState
}

sealed interface AiImageUiState {
    data object Idle : AiImageUiState
    data object Loading : AiImageUiState
    data class Success(val bitmap: Bitmap) : AiImageUiState
    data class Error(val message: String) : AiImageUiState
}

data class MusicConceptBlueprint(
    val title: String,
    val genre: String,
    val bpm: Int,
    val moodNote: String,
    val instruments: List<String>
)

class AiStudioViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "Kamu adalah Pelatih Ahli dan Sutradara Strategi untuk game fighting 3D 'ANIME CLASH: LEGENDS OF RACES'. " +
                "Selalu jawab dalam Bahasa Indonesia yang ringkas, taktis, dan akurat sesuai mekanik Tekken (Light/Heavy Punch & Kick, Low Sweep, Launcher, Air Combo, Guard Break, Perfect Dodge, Wall Impact, dan 8 Ras). " +
                "Jangan mengarang fitur yang tidak ada."
        )
    }

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val fastCoachModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val strategyPrimaryModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val strategyFallbackModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val musicSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Judul lagu tema pertarungan dalam Bahasa Indonesia"),
            "genre" to Schema.string("Genre musik (Anime Rock, Orchestral, Electronic, Dark Ambient)"),
            "bpm" to Schema.integer("Tempo BPM antara 80 hingga 180"),
            "moodNote" to Schema.string("Penjelasan singkat transisi musik dinamis"),
            "instruments" to Schema.array(Schema.string(), "Daftar instrumen utama")
        )
    )

    private fun musicConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = musicSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val musicPrimaryModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = musicConfig(ThinkingLevel.LOW))
    }

    private val musicFallbackModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = musicConfig(ThinkingLevel.MINIMAL))
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private val _coachState = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val coachState: StateFlow<AiTextUiState> = _coachState.asStateFlow()

    private val _voiceReplyState = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val voiceReplyState: StateFlow<AiTextUiState> = _voiceReplyState.asStateFlow()

    private val _musicBlueprint = MutableStateFlow<MusicConceptBlueprint?>(null)
    val musicBlueprint: StateFlow<MusicConceptBlueprint?> = _musicBlueprint.asStateFlow()

    private val _musicStatus = MutableStateFlow<AiTextUiState>(AiTextUiState.Idle)
    val musicStatus: StateFlow<AiTextUiState> = _musicStatus.asStateFlow()

    private val _imageState = MutableStateFlow<AiImageUiState>(AiImageUiState.Idle)
    val imageState: StateFlow<AiImageUiState> = _imageState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = strategyPrimaryModel,
        fallback: GenerativeModel = strategyFallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to Flash-Lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to Flash-Lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /** Low-latency combo & tactical coach using gemini-3.5-flash-lite. */
    fun askFastCoach(prompt: String) {
        viewModelScope.launch {
            _coachState.value = AiTextUiState.Loading
            try {
                val accumulated = StringBuilder()
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    fastCoachModel.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _coachState.value = AiTextUiState.Streaming(accumulated.toString())
                        }
                    }
                }
                val text = accumulated.toString()
                _coachState.value = if (text.isNotBlank()) AiTextUiState.Success(text)
                else AiTextUiState.Error("Model mengembalikan respons kosong.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Fast coach timed out", e)
                _coachState.value = AiTextUiState.Error("Permintaan pelatih cepat habis waktu. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fast coach failed", e)
                _coachState.value = AiTextUiState.Error(e.localizedMessage ?: "Gagal menghubungi pelatih AI.")
            }
        }
    }

    /** Deep strategy / boss phase analysis using gemini-4-hydrogen with Flash-Lite fallback. */
    fun askDeepStrategy(prompt: String) {
        viewModelScope.launch {
            _coachState.value = AiTextUiState.Loading
            try {
                val text = runWithFallback { model ->
                    val accumulated = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _coachState.value = AiTextUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }
                _coachState.value = if (text.isNotBlank()) AiTextUiState.Success(text)
                else AiTextUiState.Error("Model mengembalikan respons kosong.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep strategy timed out", e)
                _coachState.value = AiTextUiState.Error("Analisis strategi habis waktu. Silakan coba ulang.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep strategy failed", e)
                _coachState.value = AiTextUiState.Error(e.localizedMessage ?: "Gagal menjalankan analisis strategi.")
            }
        }
    }

    /** Voice conversation turn: streams tactical reply for speech synthesis playback. */
    fun sendVoiceTurn(userTranscript: String, onSpeakReady: (String) -> Unit) {
        viewModelScope.launch {
            _voiceReplyState.value = AiTextUiState.Loading
            try {
                val reply = runWithFallback(primary = fastCoachModel, fallback = strategyFallbackModel) { model ->
                    val chat = model.startChat(history = chatHistory.toList())
                    val buf = StringBuilder()
                    chat.sendMessageStream(
                        "Pertanyaan suara pemain: \"$userTranscript\". Jawab dalam 2-3 kalimat padat yang enak didengar."
                    ).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buf.append(delta)
                            _voiceReplyState.value = AiTextUiState.Streaming(buf.toString())
                        }
                    }
                    buf.toString()
                }
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(userTranscript) })
                    chatHistory.add(content("model") { text(reply) })
                    _voiceReplyState.value = AiTextUiState.Success(reply)
                    onSpeakReady(reply)
                } else {
                    _voiceReplyState.value = AiTextUiState.Error("Tidak ada balasan suara dari model.")
                }
            } catch (e: TimeoutCancellationException) {
                _voiceReplyState.value = AiTextUiState.Error("Percakapan suara habis waktu.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice turn failed", e)
                _voiceReplyState.value = AiTextUiState.Error(e.localizedMessage ?: "Gagal memproses obrolan suara.")
            }
        }
    }

    /** Generates structured JSON soundtrack blueprint for arena theme. */
    fun generateSoundtrackConcept(arenaName: String, moodDesc: String) {
        viewModelScope.launch {
            _musicStatus.value = AiTextUiState.Loading
            try {
                val jsonStr = runWithFallback(primary = musicPrimaryModel, fallback = musicFallbackModel) { model ->
                    val buf = StringBuilder()
                    model.generateContentStream(
                        "Buat konsep soundtrack orisinal untuk arena '$arenaName' dengan nuansa '$moodDesc'."
                    ).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                val obj = JSONObject(jsonStr)
                val arr = obj.getJSONArray("instruments")
                val instruments = (0 until arr.length()).map { arr.getString(it) }
                val bp = MusicConceptBlueprint(
                    title = obj.getString("title"),
                    genre = obj.getString("genre"),
                    bpm = obj.optInt("bpm", 140),
                    moodNote = obj.getString("moodNote"),
                    instruments = instruments
                )
                _musicBlueprint.value = bp
                _musicStatus.value = AiTextUiState.Success("Komposisi '${bp.title}' (${bp.bpm} BPM) siap diterapkan!")
            } catch (e: TimeoutCancellationException) {
                _musicStatus.value = AiTextUiState.Error("Pembuatan konsep musik habis waktu.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music blueprint failed", e)
                _musicStatus.value = AiTextUiState.Error(e.localizedMessage ?: "Gagal menyusun konsep soundtrack.")
            }
        }
    }

    /** Multimodal image analysis from Photo Picker + optional 16:9 concept art generation. */
    fun analyzeUploadedImage(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _coachState.value = AiTextUiState.Loading
            try {
                val text = runWithFallback { model ->
                    val buf = StringBuilder()
                    model.generateContentStream(
                        content {
                            image(bitmap)
                            text("Analisis gambar ini sebagai inspirasi desain petarung/arena 16:9 Anime Clash: $question")
                        }
                    ).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buf.append(delta)
                            _coachState.value = AiTextUiState.Streaming(buf.toString())
                        }
                    }
                    buf.toString()
                }
                _coachState.value = if (text.isNotBlank()) AiTextUiState.Success(text)
                else AiTextUiState.Error("Analisis gambar kosong.")
            } catch (e: TimeoutCancellationException) {
                _coachState.value = AiTextUiState.Error("Analisis gambar habis waktu.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image analysis failed", e)
                _coachState.value = AiTextUiState.Error(e.localizedMessage ?: "Gagal menganalisis gambar.")
            }
        }
    }

    fun generateConceptArt16x9(prompt: String, referenceBitmap: Bitmap? = null) {
        viewModelScope.launch {
            _imageState.value = AiImageUiState.Loading
            try {
                val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                    val response = if (referenceBitmap != null) {
                        imageModel.generateContent(
                            content {
                                image(referenceBitmap)
                                text("Transform into a 16:9 cel-shaded anime fighting arena / character splash art: $prompt")
                            }
                        )
                    } else {
                        imageModel.generateContent("16:9 cel-shaded anime fighting game concept art: $prompt")
                    }
                    response.candidates.firstOrNull()?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()?.image
                }
                if (bitmap != null) {
                    _imageState.value = AiImageUiState.Success(bitmap)
                } else {
                    _imageState.value = AiImageUiState.Error("Model tidak mengembalikan gambar.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageState.value = AiImageUiState.Error("Pembuatan gambar habis waktu setelah 60 detik.")
            } catch (e: QuotaExceededException) {
                _imageState.value = AiImageUiState.Error("Kuota gambar terlampaui atau paket Firebase Blaze diperlukan.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Concept art generation failed", e)
                _imageState.value = AiImageUiState.Error(e.localizedMessage ?: "Pembuatan konsep visual gagal.")
            }
        }
    }
}
