package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

private const val TAG = "ResourcePackManager"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ResourcePackSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryTag: String,
    val targetCount: Int,
    val promptBrief: String
)

data class ResourcePackStatus(
    val spec: ResourcePackSpec,
    val installed: Boolean,
    val sizeBytes: Long,
    val fighterCount: Int,
    val characterSummaries: List<String>
)

class ResourcePackManager(private val context: Context) {

    private val packsDir: File by lazy {
        File(context.filesDir, "resource_packs").apply { if (!exists()) mkdirs() }
    }

    val curatedPacks: List<ResourcePackSpec> = listOf(
        ResourcePackSpec(
            id = "pack_beast_kingdom",
            title = "Ekspansi Kerajaan Hewan & Buas 3D",
            subtitle = "Unduh 6 pejuang hewan unik: Rubah Kitsune Cewek, Singa Raja Surai Emas, Gadis Kucing Twintail, Panda Kimono, Elang Langit, & Hiu Baja.",
            categoryTag = "6 PEJUANG HEWAN",
            targetCount = 6,
            promptBrief = "Buatkan tepat 6 karakter pejuang bertema HEWAN/ANTHRO beragam untuk game fighting 3D Anime Clash:\n" +
                "1) Rubah Kitsune wanita lincah (bodyArchetype=BEAST_CREATURE, race=SPIRIT, outfitStyle=KIMONO_HAKAMA, hairStyle=LONG_FLOWING, genderLabel=Cewek Hewan)\n" +
                "2) Singa Raja buas bersurai emas (bodyArchetype=BEAST_CREATURE, race=BEAST, outfitStyle=ROYAL_ARMOR, hairStyle=WILD_MANE, genderLabel=Cowok Hewan)\n" +
                "3) Gadis Kucing Ninja gesit (bodyArchetype=BEAST_CREATURE, race=BEAST, outfitStyle=BATTLE_SKIRT, hairStyle=TWIN_TAILS, genderLabel=Cewek Hewan)\n" +
                "4) Panda Master bela diri (bodyArchetype=BEAST_CREATURE, race=MONSTER, outfitStyle=KIMONO_HAKAMA, hairStyle=WILD_MANE, genderLabel=Hewan)\n" +
                "5) Elang Garuda bersayap perkasa (bodyArchetype=BEAST_CREATURE, race=ANGEL, wingStyle=ANGEL_FEATHER, outfitStyle=ROYAL_ARMOR, hairStyle=HIGH_PONYTAIL, genderLabel=Hewan Sayap)\n" +
                "6) Hiu Laut Siber bertubuh kekar (bodyArchetype=BEAST_CREATURE, race=CYBER, outfitStyle=CYBER_SUIT, hairStyle=CYBER_CREST, genderLabel=Hewan Siber)"
        ),
        ResourcePackSpec(
            id = "pack_anime_srikandi",
            title = "Ekspansi Cewek & Cowok Anime Lengkap",
            subtitle = "Unduh 6 karakter anime beragam gaya: Srikandi Rok Tempur, Komandan Siber, Ksatria Berjubah, Ronin Kimono, Penyihir Twintail, & Ninja Kuncir Tinggi.",
            categoryTag = "6 CEWEK & COWOK",
            targetCount = 6,
            promptBrief = "Buatkan tepat 6 karakter anime dengan variasi gender, baju, dan rambut yang mencolok:\n" +
                "1) Cewek pendekar angin elegan (bodyArchetype=FEMALE_AGILE, outfitStyle=BATTLE_SKIRT, hairStyle=TWIN_TAILS, weaponStyle=KATANA, genderLabel=Cewek)\n" +
                "2) Cewek komandan malaikat/siber (bodyArchetype=FEMALE_AGILE, outfitStyle=CYBER_SUIT, hairStyle=SHORT_BOB, weaponStyle=PLASMA_BLADE, genderLabel=Cewek)\n" +
                "3) Cewek penyihir roh berkimono (bodyArchetype=FEMALE_AGILE, race=SPIRIT, outfitStyle=KIMONO_HAKAMA, hairStyle=LONG_FLOWING, weaponStyle=SPIRIT_ORB, genderLabel=Cewek)\n" +
                "4) Cowok ksatria misterius berjubah (bodyArchetype=MALE_WARRIOR, outfitStyle=HOODED_CLOAK, hairStyle=LONG_FLOWING, weaponStyle=DARK_SCYTHE, genderLabel=Cowok)\n" +
                "5) Cowok ronin samurai muda (bodyArchetype=MALE_WARRIOR, outfitStyle=KIMONO_HAKAMA, hairStyle=HIGH_PONYTAIL, weaponStyle=KATANA, genderLabel=Cowok)\n" +
                "6) Cowok ninja jalanan bertopi/jaket (bodyArchetype=MALE_WARRIOR, outfitStyle=STREET_JACKET, hairStyle=SPIKY_SHONEN, weaponStyle=CLAWS, genderLabel=Cowok)"
        ),
        ResourcePackSpec(
            id = "pack_wardrobe_dlc",
            title = "Ekspansi Kostum, Rambut & Elit",
            subtitle = "Unduh 6 pejuang elit langka lintas ras (Naga, Iblis, Malaikat, Monster) dengan kombinasi zirah emas, rok tempur, jubah & surai.",
            categoryTag = "6 KOSTUM ELIT",
            targetCount = 6,
            promptBrief = "Buatkan tepat 6 karakter elit rarity EPIC/LEGENDARY/MYTHICAL lintas ras dengan kostum dan gaya rambut yang bervariasi:\n" +
                "1) Cewek penyihir iblis berjubah (bodyArchetype=FEMALE_AGILE, race=DEMON, rarity=EPIC, outfitStyle=HOODED_CLOAK, hairStyle=LONG_FLOWING, genderLabel=Cewek)\n" +
                "2) Cewek ksatria naga rok tempur (bodyArchetype=FEMALE_AGILE, race=DRAGON, rarity=LEGENDARY, outfitStyle=BATTLE_SKIRT, hairStyle=HIGH_PONYTAIL, genderLabel=Cewek)\n" +
                "3) Cowok panglima malaikat berzirah emas (bodyArchetype=MALE_WARRIOR, race=ANGEL, rarity=LEGENDARY, outfitStyle=ROYAL_ARMOR, hairStyle=SPIKY_SHONEN, genderLabel=Cowok)\n" +
                "4) Raksasa buas berkostum siber (bodyArchetype=COLOSSUS_MONSTER, race=MONSTER, rarity=MYTHICAL, outfitStyle=CYBER_SUIT, hairStyle=CYBER_CREST, genderLabel=Monster)\n" +
                "5) Cewek ksatria neon twintail (bodyArchetype=FEMALE_AGILE, race=CYBER, rarity=EPIC, outfitStyle=CYBER_SUIT, hairStyle=TWIN_TAILS, genderLabel=Cewek)\n" +
                "6) Cowok pendekar roh kimono ungu (bodyArchetype=MALE_WARRIOR, race=SPIRIT, rarity=EPIC, outfitStyle=KIMONO_HAKAMA, hairStyle=SHORT_BOB, genderLabel=Cowok)"
        ),
        ResourcePackSpec(
            id = "pack_dragon_throne_lords",
            title = "Ekspansi Penguasa Tahta Naga",
            subtitle = "Unduh 6 penguasa ras terkuat (MYTHICAL & DIVINE): Putri Naga Es, Kaisar Langit, Titan Magma, Ratu Malam, Pendekar Tahta, & Jenderal Rubah.",
            categoryTag = "6 PENGUASA TAHTA",
            targetCount = 6,
            promptBrief = "Buatkan tepat 6 penguasa tertinggi antar ras untuk cerita perebutan Tahta Naga (rarity LEGENDARY/MYTHICAL):\n" +
                "1) Putri Naga Es anggun bersayap kristal (bodyArchetype=FEMALE_AGILE, race=DRAGON, wingStyle=DRAGON_LEATHER, rarity=MYTHICAL, outfitStyle=KIMONO_HAKAMA, hairStyle=LONG_FLOWING, genderLabel=Cewek)\n" +
                "2) Kaisar Langit Malaikat pelindung tahta (bodyArchetype=MALE_WARRIOR, race=ANGEL, wingStyle=ANGEL_FEATHER, rarity=MYTHICAL, outfitStyle=ROYAL_ARMOR, hairStyle=HIGH_PONYTAIL, genderLabel=Cowok)\n" +
                "3) Titan Magma raksasa penjaga kawah (bodyArchetype=COLOSSUS_MONSTER, race=MONSTER, rarity=LEGENDARY, outfitStyle=ROYAL_ARMOR, hairStyle=WILD_MANE, genderLabel=Monster)\n" +
                "4) Ratu Malam Iblis bertanduk (bodyArchetype=FEMALE_AGILE, race=DEMON, hornStyle=CURVED_DEMON, wingStyle=BAT_DEMON, rarity=MYTHICAL, outfitStyle=BATTLE_SKIRT, hairStyle=TWIN_TAILS, genderLabel=Cewek)\n" +
                "5) Pewaris Manusia Pedang Tahta (bodyArchetype=MALE_WARRIOR, race=HUMAN, rarity=LEGENDARY, outfitStyle=STREET_JACKET, hairStyle=SPIKY_SHONEN, weaponStyle=KATANA, genderLabel=Cowok)\n" +
                "6) Jenderal Serigala Tahta Rimba (bodyArchetype=BEAST_CREATURE, race=BEAST, rarity=LEGENDARY, outfitStyle=HOODED_CLOAK, hairStyle=WILD_MANE, genderLabel=Cowok Hewan)"
        )
    )

    private val _packsState = MutableStateFlow<List<ResourcePackStatus>>(emptyList())
    val packsState: StateFlow<List<ResourcePackStatus>> = _packsState.asStateFlow()

    private val _customFighters = MutableStateFlow<List<FighterDef>>(emptyList())
    val customFighters: StateFlow<List<FighterDef>> = _customFighters.asStateFlow()

    private val _downloadingPackId = MutableStateFlow<String?>(null)
    val downloadingPackId: StateFlow<String?> = _downloadingPackId.asStateFlow()

    private val _downloadError = MutableStateFlow<String?>(null)
    val downloadError: StateFlow<String?> = _downloadError.asStateFlow()

    private val _downloadedBytesTotal = MutableStateFlow(0L)
    val downloadedBytesTotal: StateFlow<Long> = _downloadedBytesTotal.asStateFlow()

    private val packSchema: Schema = Schema.obj(
        properties = mapOf(
            "fighters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string("ID unik lowercase snake_case, misal: kitsune_sakura"),
                        "name" to Schema.string("Nama karakter anime yang keren"),
                        "title" to Schema.string("Gelar singkat 2-4 kata dalam Bahasa Indonesia"),
                        "race" to Schema.enumeration(Race.entries.map { it.name }),
                        "rarity" to Schema.enumeration(
                            listOf("UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHICAL")
                        ),
                        "bodyArchetype" to Schema.enumeration(BodyArchetype.entries.map { it.name }),
                        "outfitStyle" to Schema.enumeration(OutfitStyle.entries.map { it.name }),
                        "hairStyle" to Schema.enumeration(HairStyle3D.entries.map { it.name }),
                        "genderLabel" to Schema.string("Cowok / Cewek / Cewek Hewan / Cowok Hewan / Monster"),
                        "weaponStyle" to Schema.enumeration(WeaponStyle.entries.map { it.name }),
                        "wingStyle" to Schema.enumeration(WingStyle.entries.map { it.name }),
                        "hornStyle" to Schema.enumeration(HornStyle.entries.map { it.name }),
                        "hasTail" to Schema.boolean(),
                        "skinHex" to Schema.string("Hex 6 digit tanpa 0x, misal: F5D0B5"),
                        "primaryHex" to Schema.string("Hex 6 digit warna kostum utama, misal: E11D48"),
                        "secondaryHex" to Schema.string("Hex 6 digit warna sekunder, misal: 1E1B4B"),
                        "accentHex" to Schema.string("Hex 6 digit warna aksen terang, misal: FACC15"),
                        "hairHex" to Schema.string("Hex 6 digit warna rambut/bulu, misal: F472B6"),
                        "auraHex" to Schema.string("Hex 6 digit warna aura, misal: 00E5FF"),
                        "baseHp" to Schema.integer("Nilai antara 980 hingga 1480"),
                        "baseAttack" to Schema.integer("Nilai antara 108 hingga 164"),
                        "baseDefense" to Schema.integer("Nilai antara 92 hingga 142"),
                        "baseSpeed" to Schema.integer("Nilai antara 98 hingga 138"),
                        "battleCry" to Schema.string("Seruan bertarung Bahasa Indonesia"),
                        "victoryLine" to Schema.string("Kalimat kemenangan Bahasa Indonesia"),
                        "defeatLine" to Schema.string("Kalimat kekalahan Bahasa Indonesia"),
                        "skills" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "name" to Schema.string("Nama jurus Bahasa Indonesia"),
                                    "element" to Schema.enumeration(ElementType.entries.map { it.name }),
                                    "damageMultiplier" to Schema.double("Antara 1.35 dan 2.0"),
                                    "cooldownSeconds" to Schema.double("Antara 2.2 dan 5.2"),
                                    "range" to Schema.double("Antara 2.0 dan 3.0"),
                                    "isLauncher" to Schema.boolean(),
                                    "isLowAttack" to Schema.boolean(),
                                    "isGuardBreak" to Schema.boolean(),
                                    "description" to Schema.string("Deskripsi singkat jurus Bahasa Indonesia")
                                )
                            ),
                            description = "Tepat 3 jurus unik (slot 1, 2, 3)"
                        ),
                        "ultimateName" to Schema.string("Nama Jurus Pamungkas epik"),
                        "ultimateElement" to Schema.enumeration(ElementType.entries.map { it.name }),
                        "ultimateQuote" to Schema.string("Kalimat sinematik saat mengaktifkan Ultimate"),
                        "ultimateDesc" to Schema.string("Deskripsi singkat Ultimate Bahasa Indonesia"),
                        "lore" to Schema.string("Latar belakang singkat karakter dalam 1-2 kalimat Bahasa Indonesia")
                    )
                ),
                description = "Daftar pejuang baru untuk paket resource game"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = packSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildConfig(ThinkingLevel.LOW))
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildConfig(ThinkingLevel.MINIMAL))
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun clearError() {
        _downloadError.value = null
    }

    suspend fun loadAllCachedPacks(): List<String> = withContext(Dispatchers.IO) {
        GameCatalog.clearDownloadedPacks()
        val unlockedIds = mutableListOf<String>()

        curatedPacks.forEach { spec ->
            val file = packFile(spec.id)
            if (file.exists()) {
                runCatching {
                    val list = parseFightersFromJson(file.readText(), spec.id)
                    if (list.isNotEmpty()) {
                        GameCatalog.registerPackFighters(spec.id, list)
                        unlockedIds.addAll(list.map { it.id })
                    }
                }.onFailure {
                    Log.w(TAG, "Gagal memuat paket cache ${spec.id}", it)
                }
            }
        }

        val customFile = packFile(CUSTOM_PACK_ID)
        if (customFile.exists()) {
            runCatching {
                val list = parseFightersFromJson(customFile.readText(), CUSTOM_PACK_ID)
                _customFighters.value = list
                if (list.isNotEmpty()) {
                    GameCatalog.registerPackFighters(CUSTOM_PACK_ID, list)
                    unlockedIds.addAll(list.map { it.id })
                }
            }.onFailure {
                Log.w(TAG, "Gagal memuat paket kustom", it)
            }
        } else {
            _customFighters.value = emptyList()
        }

        refreshPackStates()
        unlockedIds
    }

    suspend fun downloadCuratedPack(spec: ResourcePackSpec): Result<List<FighterDef>> {
        if (!isOnline()) {
            val msg = "Tidak ada koneksi internet aktif! Aktifkan Wi-Fi atau data seluler untuk mengunduh resource karakter."
            _downloadError.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        _downloadError.value = null
        _downloadingPackId.value = spec.id
        return try {
            val prompt = "Kamu adalah generator paket resource resmi untuk game fighting 3D 'ANIME CLASH: LEGENDS OF RACES'.\n" +
                "${spec.promptBrief}\n" +
                "ATURAN KETAT:\n" +
                "- Tepat ${spec.targetCount} karakter di array 'fighters'.\n" +
                "- Gunakan warna hex yang kontras dan menarik (bukan hitam polos semua).\n" +
                "- Setiap karakter wajib memiliki tepat 3 skills (dengan salah satunya isLauncher=true) dan 1 ultimate.\n" +
                "- Semua teks (title, battleCry, victoryLine, defeatLine, skills, lore) dalam Bahasa Indonesia alami."

            val jsonText = requestJsonFromCloud(prompt)
            val parsed = parseFightersFromJson(jsonText, spec.id)
            if (parsed.isEmpty()) {
                val err = "Data resource dari server tidak valid. Coba unduh ulang."
                _downloadError.value = err
                return Result.failure(IllegalStateException(err))
            }

            withContext(Dispatchers.IO) {
                writeAtomicJson(packFile(spec.id), serializeFightersToJson(parsed))
            }
            GameCatalog.registerPackFighters(spec.id, parsed)
            refreshPackStates()
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            val msg = "Unduhan resource melebihi batas waktu. Periksa kestabilan internet Anda lalu coba lagi."
            _downloadError.value = msg
            Log.e(TAG, "Timeout downloading pack ${spec.id}", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = "Gagal mengunduh resource dari internet: ${e.localizedMessage ?: "Kesalahan jaringan"}"
            _downloadError.value = msg
            Log.e(TAG, "Failed downloading pack ${spec.id}", e)
            Result.failure(e)
        } finally {
            _downloadingPackId.value = null
        }
    }

    suspend fun downloadCustomFighter(
        concept: String,
        bodyArchetype: BodyArchetype,
        outfitStyle: OutfitStyle,
        hairStyle: HairStyle3D,
        raceHint: Race
    ): Result<FighterDef> {
        if (!isOnline()) {
            val msg = "Koneksi internet dibutuhkan untuk mengunduh karakter kustom baru!"
            _downloadError.value = msg
            return Result.failure(IllegalStateException(msg))
        }
        val cleanConcept = concept.trim().ifEmpty {
            when (bodyArchetype) {
                BodyArchetype.BEAST_CREATURE -> "Pejuang Rubah Kilat Rimba"
                BodyArchetype.FEMALE_AGILE -> "Srikandi Pedang Sakura"
                BodyArchetype.COLOSSUS_MONSTER -> "Penjaga Kristal Gunung"
                BodyArchetype.MALE_WARRIOR -> "Pendekar Bayangan Neon"
            }
        }

        _downloadError.value = null
        _downloadingPackId.value = CUSTOM_PACK_ID
        return try {
            val prompt = "Buat tepat 1 karakter baru untuk game fighting 3D 'ANIME CLASH' berdasarkan permintaan pemain.\n" +
                "Konsep pemain: \"$cleanConcept\"\n" +
                "Wajib ikuti atribut visual ini: bodyArchetype=${bodyArchetype.name}, outfitStyle=${outfitStyle.name}, hairStyle=${hairStyle.name}, race=${raceHint.name}, genderLabel=${bodyArchetype.labelId}.\n" +
                "Jika bodyArchetype=BEAST_CREATURE, set hornStyle=BEAST_EARS dan hasTail=true.\n" +
                "Wajib tepat 3 skill (1 isLauncher=true) dan 1 ultimate dalam Bahasa Indonesia."

            val jsonText = requestJsonFromCloud(prompt)
            val parsedList = parseFightersFromJson(jsonText, "${CUSTOM_PACK_ID}_${System.currentTimeMillis() % 100000}")
            val created = parsedList.firstOrNull()?.let { f ->
                // Guarantee user-chosen 3D anatomy, outfit, hair, and race are honored accurately
                f.copy(
                    race = raceHint,
                    visual = f.visual.copy(
                        bodyArchetype = bodyArchetype,
                        outfitStyle = outfitStyle,
                        hairStyle = hairStyle,
                        genderLabel = bodyArchetype.labelId,
                        hornStyle = if (bodyArchetype == BodyArchetype.BEAST_CREATURE) HornStyle.BEAST_EARS else f.visual.hornStyle,
                        hasTail = if (bodyArchetype == BodyArchetype.BEAST_CREATURE) true else f.visual.hasTail
                    )
                )
            } ?: return Result.failure(IllegalStateException("Respons server kosong."))

            val updatedCustomList = withContext(Dispatchers.IO) {
                val existing = if (packFile(CUSTOM_PACK_ID).exists()) {
                    runCatching { parseFightersFromJson(packFile(CUSTOM_PACK_ID).readText(), CUSTOM_PACK_ID) }
                        .getOrDefault(emptyList())
                } else emptyList()
                val combined = (existing.filterNot { it.id == created.id } + created)
                writeAtomicJson(packFile(CUSTOM_PACK_ID), serializeFightersToJson(combined))
                combined
            }

            _customFighters.value = updatedCustomList
            GameCatalog.registerPackFighters(CUSTOM_PACK_ID, updatedCustomList)
            refreshPackStates()
            Result.success(created)
        } catch (e: TimeoutCancellationException) {
            val msg = "Waktu unduhan habis. Coba lagi saat koneksi stabil."
            _downloadError.value = msg
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = "Gagal mengunduh karakter kustom: ${e.localizedMessage ?: "Kesalahan jaringan"}"
            _downloadError.value = msg
            Result.failure(e)
        } finally {
            _downloadingPackId.value = null
        }
    }

    suspend fun deletePack(packId: String) {
        withContext(Dispatchers.IO) {
            packFile(packId).delete()
        }
        if (packId == CUSTOM_PACK_ID) {
            _customFighters.value = emptyList()
        }
        GameCatalog.unregisterPackFighters(packId)
        refreshPackStates()
    }

    private suspend fun requestJsonFromCloud(prompt: String): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val buf = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    buf.append(chunk.text.orEmpty())
                }
                buf.toString()
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out, failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error, failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buf = StringBuilder()
            fallbackModel.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun refreshPackStates() {
        var totalBytes = 0L
        val statuses = curatedPacks.map { spec ->
            val file = packFile(spec.id)
            if (file.exists()) {
                val bytes = file.length()
                totalBytes += bytes
                val fighters = runCatching { parseFightersFromJson(file.readText(), spec.id) }.getOrDefault(emptyList())
                ResourcePackStatus(
                    spec = spec,
                    installed = fighters.isNotEmpty(),
                    sizeBytes = bytes,
                    fighterCount = fighters.size,
                    characterSummaries = fighters.map {
                        "${it.name} (${it.visual.genderLabel} · ${it.visual.outfitStyle.labelId})"
                    }
                )
            } else {
                ResourcePackStatus(spec, installed = false, sizeBytes = 0L, fighterCount = 0, characterSummaries = emptyList())
            }
        }
        val customFile = packFile(CUSTOM_PACK_ID)
        if (customFile.exists()) totalBytes += customFile.length()

        _packsState.value = statuses
        _downloadedBytesTotal.value = totalBytes
    }

    private fun packFile(packId: String): File = File(packsDir, "$packId.json")

    private fun writeAtomicJson(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }

    companion object {
        const val CUSTOM_PACK_ID = "pack_custom_creations"

        fun parseFightersFromJson(rawJson: String, idPrefix: String): List<FighterDef> {
            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("fighters") ?: return emptyList()
            val out = mutableListOf<FighterDef>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "Pejuang $i").ifBlank { "Pejuang $i" }
                val rawId = obj.optString("id", "dlc_${idPrefix}_$i")
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]+"), "_")
                    .trim('_')
                val safeId = "dlc_${idPrefix}_${rawId.ifBlank { "unit_$i" }}"

                val race = enumOrDefault(obj.optString("race"), Race.HUMAN)
                val rarity = enumOrDefault(obj.optString("rarity"), Rarity.RARE)
                val body = enumOrDefault(obj.optString("bodyArchetype"), BodyArchetype.MALE_WARRIOR)
                val outfit = enumOrDefault(obj.optString("outfitStyle"), OutfitStyle.STREET_JACKET)
                val hair = enumOrDefault(obj.optString("hairStyle"), HairStyle3D.SPIKY_SHONEN)
                val weapon = enumOrDefault(obj.optString("weaponStyle"), WeaponStyle.KATANA)
                val wings = enumOrDefault(obj.optString("wingStyle"), WingStyle.NONE)
                val horns = enumOrDefault(
                    obj.optString("hornStyle"),
                    if (body == BodyArchetype.BEAST_CREATURE) HornStyle.BEAST_EARS else HornStyle.NONE
                )

                val skillsArr = obj.optJSONArray("skills") ?: JSONArray()
                val skills = (0 until 3).map { sIdx ->
                    val sObj = skillsArr.optJSONObject(sIdx)
                    val elem = enumOrDefault(sObj?.optString("element"), ElementType.PHYSICAL)
                    SkillDef(
                        slot = sIdx + 1,
                        name = sObj?.optString("name")?.ifBlank { "Jurus ${sIdx + 1}" } ?: "Jurus ${sIdx + 1}",
                        element = elem,
                        damageMultiplier = (sObj?.optDouble("damageMultiplier", 1.45 + sIdx * 0.12) ?: 1.5).toFloat().coerceIn(1.25f, 2.2f),
                        cooldownSeconds = (sObj?.optDouble("cooldownSeconds", 2.6 + sIdx * 0.8) ?: 3.0).toFloat().coerceIn(2.0f, 6.0f),
                        range = (sObj?.optDouble("range", 2.4) ?: 2.4).toFloat().coerceIn(1.8f, 3.2f),
                        isLauncher = sObj?.optBoolean("isLauncher", sIdx == 1) ?: (sIdx == 1),
                        isLowAttack = sObj?.optBoolean("isLowAttack", false) ?: false,
                        isGuardBreak = sObj?.optBoolean("isGuardBreak", sIdx == 2) ?: (sIdx == 2),
                        description = sObj?.optString("description")?.ifBlank { "Serangan khusus elemen ${elem.labelId}." }
                            ?: "Serangan khusus elemen ${elem.labelId}."
                    )
                }

                val ultElem = enumOrDefault(obj.optString("ultimateElement"), skills.first().element)
                val camStyle = when (race) {
                    Race.DRAGON -> CameraUltimateStyle.DRAGON_ASCENT
                    Race.DEMON -> CameraUltimateStyle.DARK_DIMENSION
                    Race.BEAST -> CameraUltimateStyle.BEAST_FRENZY
                    Race.ANGEL -> CameraUltimateStyle.HEAVEN_JUDGMENT
                    Race.CYBER -> CameraUltimateStyle.CYBER_OVERDRIVE
                    Race.SPIRIT -> CameraUltimateStyle.SPIRIT_ILLUSION
                    Race.MONSTER -> CameraUltimateStyle.VOID_COLLAPSE
                    Race.HUMAN -> CameraUltimateStyle.BLITZ_METEOR
                }

                val heightScale = when (body) {
                    BodyArchetype.FEMALE_AGILE -> 0.96f
                    BodyArchetype.COLOSSUS_MONSTER -> 1.14f
                    else -> 1.0f
                }
                val bulkScale = when (body) {
                    BodyArchetype.FEMALE_AGILE -> 0.92f
                    BodyArchetype.COLOSSUS_MONSTER -> 1.20f
                    else -> 1.0f
                }

                out.add(
                    FighterDef(
                        id = safeId,
                        name = name,
                        title = obj.optString("title", "Pejuang Ekspansi").ifBlank { "Pejuang Ekspansi" },
                        race = race,
                        rarity = rarity,
                        baseHp = obj.optInt("baseHp", 1120).coerceIn(920, 1650),
                        baseAttack = obj.optInt("baseAttack", 128).coerceIn(98, 185),
                        baseDefense = obj.optInt("baseDefense", 108).coerceIn(88, 160),
                        baseSpeed = obj.optInt("baseSpeed", 118).coerceIn(90, 145),
                        baseCrit = 0.16f + (abs(safeId.hashCode() % 12) * 0.01f),
                        visual = VisualProfile3D(
                            skinColor = parseHexColor(obj.optString("skinHex"), 0xFFF3C6A5),
                            primaryColor = parseHexColor(obj.optString("primaryHex"), 0xFF0EA5E9),
                            secondaryColor = parseHexColor(obj.optString("secondaryHex"), 0xFF1E293B),
                            accentColor = parseHexColor(obj.optString("accentHex"), 0xFFFACC15),
                            hairColor = parseHexColor(obj.optString("hairHex"), 0xFF1E293B),
                            auraColor = parseHexColor(obj.optString("auraHex"), race.accentHex),
                            weaponStyle = weapon,
                            wingStyle = wings,
                            hornStyle = horns,
                            hasTail = obj.optBoolean("hasTail", body == BodyArchetype.BEAST_CREATURE),
                            heightScale = heightScale,
                            bulkScale = bulkScale,
                            bodyArchetype = body,
                            outfitStyle = outfit,
                            hairStyle = hair,
                            genderLabel = obj.optString("genderLabel", body.labelId).ifBlank { body.labelId }
                        ),
                        voice = VoiceProfile(
                            pitchBase = if (body == BodyArchetype.FEMALE_AGILE) 1.15f else if (body == BodyArchetype.COLOSSUS_MONSTER) 0.72f else 0.96f,
                            timbreSharpness = 0.78f,
                            battleCry = obj.optString("battleCry", "Rasakan kekuatanku!"),
                            victoryLine = obj.optString("victoryLine", "Kemenangan ini milikku!"),
                            defeatLine = obj.optString("defeatLine", "Pertarungan yang luar biasa...")
                        ),
                        skills = skills,
                        ultimate = UltimateDef(
                            name = obj.optString("ultimateName", "Ledakan Cahaya Ras").ifBlank { "Ledakan Cahaya Ras" },
                            element = ultElem,
                            damageMultiplier = 4.1f,
                            hitCount = 7,
                            cameraStyle = camStyle,
                            quote = obj.optString("ultimateQuote", "Inilah puncak kekuatanku!"),
                            description = obj.optString("ultimateDesc", "Serangan pamungkas beruntun berenergi elemen.")
                        ),
                        lore = obj.optString("lore", "Pejuang tambahan yang diunduh dari Paket Resource Ekspansi.")
                    )
                )
            }
            return out
        }

        fun serializeFightersToJson(fighters: List<FighterDef>): String {
            val arr = JSONArray()
            fighters.forEach { f ->
                val obj = JSONObject()
                obj.put("id", f.id.substringAfterLast("dlc_").ifBlank { f.id })
                obj.put("name", f.name)
                obj.put("title", f.title)
                obj.put("race", f.race.name)
                obj.put("rarity", f.rarity.name)
                obj.put("bodyArchetype", f.visual.bodyArchetype.name)
                obj.put("outfitStyle", f.visual.outfitStyle.name)
                obj.put("hairStyle", f.visual.hairStyle.name)
                obj.put("genderLabel", f.visual.genderLabel)
                obj.put("weaponStyle", f.visual.weaponStyle.name)
                obj.put("wingStyle", f.visual.wingStyle.name)
                obj.put("hornStyle", f.visual.hornStyle.name)
                obj.put("hasTail", f.visual.hasTail)
                obj.put("skinHex", formatHex6(f.visual.skinColor))
                obj.put("primaryHex", formatHex6(f.visual.primaryColor))
                obj.put("secondaryHex", formatHex6(f.visual.secondaryColor))
                obj.put("accentHex", formatHex6(f.visual.accentColor))
                obj.put("hairHex", formatHex6(f.visual.hairColor))
                obj.put("auraHex", formatHex6(f.visual.auraColor))
                obj.put("baseHp", f.baseHp)
                obj.put("baseAttack", f.baseAttack)
                obj.put("baseDefense", f.baseDefense)
                obj.put("baseSpeed", f.baseSpeed)
                obj.put("battleCry", f.voice.battleCry)
                obj.put("victoryLine", f.voice.victoryLine)
                obj.put("defeatLine", f.voice.defeatLine)

                val skArr = JSONArray()
                f.skills.forEach { sk ->
                    val s = JSONObject()
                    s.put("name", sk.name)
                    s.put("element", sk.element.name)
                    s.put("damageMultiplier", sk.damageMultiplier.toDouble())
                    s.put("cooldownSeconds", sk.cooldownSeconds.toDouble())
                    s.put("range", sk.range.toDouble())
                    s.put("isLauncher", sk.isLauncher)
                    s.put("isLowAttack", sk.isLowAttack)
                    s.put("isGuardBreak", sk.isGuardBreak)
                    s.put("description", sk.description)
                    skArr.put(s)
                }
                obj.put("skills", skArr)
                obj.put("ultimateName", f.ultimate.name)
                obj.put("ultimateElement", f.ultimate.element.name)
                obj.put("ultimateQuote", f.ultimate.quote)
                obj.put("ultimateDesc", f.ultimate.description)
                obj.put("lore", f.lore)
                arr.put(obj)
            }
            return JSONObject().put("fighters", arr).toString(2)
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
            if (raw.isNullOrBlank()) return fallback
            return enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: fallback
        }

        private fun parseHexColor(raw: String?, fallback: Long): Long {
            val cleaned = raw.orEmpty().trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
            val parsed = cleaned.toLongOrNull(16) ?: return fallback
            return if (cleaned.length <= 6) (0xFF000000L or parsed) else parsed
        }

        private fun formatHex6(color: Long): String = "%06X".format(color and 0xFFFFFFL)
    }
}
