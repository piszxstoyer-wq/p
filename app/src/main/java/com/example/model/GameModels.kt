package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class Race(
    val displayNameId: String,
    val passiveTitle: String,
    val passiveDesc: String,
    val accentHex: Long
) {
    HUMAN("Manusia", "Tekad Baja", "Kecepatan kombo & teknik tangkis +10%", 0xFF38BDF8),
    BEAST("Buas", "Amarah Liar", "Serangan cakar & peluang kritis +12%", 0xFFF97316),
    DRAGON("Naga", "Sisik Api", "Kekuatan serangan berat & ketahanan +15%", 0xFFEF4444),
    DEMON("Iblis", "Aura Gelap", "Kerusakan jurus & penguras guard +14%", 0xFFA855F7),
    ANGEL("Malaikat", "Cahaya Suci", "Pemulihan stamina & kecepatan udara +12%", 0xFFFDE047),
    CYBER("Siber", "Overclock", "Cooldown jurus -15% & presisi dash +12%", 0xFF00E5FF),
    SPIRIT("Roh", "Langkah Bayangan", "Jendela Perfect Dodge lebih lebar +20%", 0xFFC084FC),
    MONSTER("Monster", "Tubuh Raksasa", "HP dasar +20% & ketahanan knockback", 0xFF22C55E)
}

enum class Rarity(
    val displayNameId: String,
    val statMultiplier: Float,
    val gachaRate: Float,
    val color: Color,
    val auraIntensity: Float
) {
    COMMON("Umum", 1.00f, 0.42f, RarityCommonColor, 0.15f),
    UNCOMMON("Tidak Umum", 1.08f, 0.25f, RarityUncommonColor, 0.30f),
    RARE("Langka", 1.18f, 0.15f, RarityRareColor, 0.45f),
    EPIC("Epik", 1.30f, 0.09f, RarityEpicColor, 0.65f),
    LEGENDARY("Legendaris", 1.45f, 0.05f, RarityLegendaryColor, 0.85f),
    MYTHICAL("Mitikal", 1.60f, 0.024f, RarityMythicalColor, 1.00f),
    DIVINE("Ilahi", 1.78f, 0.012f, RarityDivineColor, 1.20f),
    SECRET("Rahasia", 1.98f, 0.004f, RaritySecretColor, 1.40f)
}

enum class ElementType(val labelId: String, val colorHex: Long) {
    PHYSICAL("Fisik", 0xFFF8FAFC),
    FIRE("Api", 0xFFFF5722),
    DARK("Kegelapan", 0xFF9333EA),
    LIGHT("Cahaya", 0xFFFACC15),
    TECH("Teknologi", 0xFF00E5FF),
    SPIRIT("Spiritual", 0xFFC084FC),
    ICE("Es", 0xFF38BDF8),
    VOID("Kehampaan", 0xFFE879F9)
}

enum class WeaponStyle {
    BARE_FIST,
    KATANA,
    CLAWS,
    DRAGON_FANG,
    DARK_SCYTHE,
    LIGHT_SPEAR,
    PLASMA_BLADE,
    SPIRIT_ORB,
    TITAN_GAUNTLET
}

enum class WingStyle { NONE, DRAGON, DEMON, ANGEL, CYBER_JET, SPIRIT_WISPS }
enum class HornStyle { NONE, DRAGON_SWEEP, DEMON_CURVE, BEAST_EARS, CYBER_FIN, HALO_CROWN }

enum class BodyArchetype(val labelId: String) {
    MALE_WARRIOR("Cowok"),
    FEMALE_AGILE("Cewek"),
    BEAST_CREATURE("Hewan"),
    COLOSSUS_MONSTER("Monster")
}

enum class OutfitStyle(val labelId: String) {
    STREET_JACKET("Jaket Jalanan"),
    KIMONO_HAKAMA("Kimono Hakama"),
    BATTLE_SKIRT("Rok Tempur"),
    HOODED_CLOAK("Jubah Ksatria"),
    CYBER_SUIT("Kostum Siber"),
    ROYAL_ARMOR("Zirah Bangsawan")
}

enum class HairStyle3D(val labelId: String) {
    SPIKY_SHONEN("Rambut Spiky"),
    TWIN_TAILS("Twintail Panjang"),
    LONG_FLOWING("Rambut Panjang"),
    HIGH_PONYTAIL("Kuncir Samurai"),
    SHORT_BOB("Bob Pendek"),
    WILD_MANE("Surai Buas"),
    CYBER_CREST("Mahkota Siber")
}

enum class CameraUltimateStyle {
    DRAGON_ASCENT,
    DARK_DIMENSION,
    BEAST_FRENZY,
    HEAVEN_JUDGMENT,
    CYBER_OVERDRIVE,
    SPIRIT_ILLUSION,
    BLITZ_METEOR,
    VOID_COLLAPSE
}

data class VisualProfile3D(
    val skinColor: Long,
    val primaryColor: Long,
    val secondaryColor: Long,
    val accentColor: Long,
    val hairColor: Long,
    val auraColor: Long,
    val weaponStyle: WeaponStyle,
    val wingStyle: WingStyle,
    val hornStyle: HornStyle,
    val hasTail: Boolean,
    val heightScale: Float = 1.0f,
    val bulkScale: Float = 1.0f,
    val bodyArchetype: BodyArchetype = BodyArchetype.MALE_WARRIOR,
    val outfitStyle: OutfitStyle = OutfitStyle.STREET_JACKET,
    val hairStyle: HairStyle3D = HairStyle3D.SPIKY_SHONEN,
    val genderLabel: String = bodyArchetype.labelId
)

data class VoiceProfile(
    val pitchBase: Float,
    val timbreSharpness: Float,
    val battleCry: String,
    val victoryLine: String,
    val defeatLine: String
)

data class SkillDef(
    val slot: Int,
    val name: String,
    val element: ElementType,
    val damageMultiplier: Float,
    val cooldownSeconds: Float,
    val range: Float,
    val isLauncher: Boolean = false,
    val isLowAttack: Boolean = false,
    val isGuardBreak: Boolean = false,
    val description: String
)

data class UltimateDef(
    val name: String,
    val element: ElementType,
    val damageMultiplier: Float,
    val hitCount: Int,
    val cameraStyle: CameraUltimateStyle,
    val quote: String,
    val description: String
)

data class FighterDef(
    val id: String,
    val name: String,
    val title: String,
    val race: Race,
    val rarity: Rarity,
    val baseHp: Int,
    val baseAttack: Int,
    val baseDefense: Int,
    val baseSpeed: Int,
    val baseCrit: Float,
    val visual: VisualProfile3D,
    val voice: VoiceProfile,
    val skills: List<SkillDef>,
    val ultimate: UltimateDef,
    val lore: String,
    val isBossOnly: Boolean = false
)

enum class ArenaThemeType {
    DRAGON_TEMPLE,
    DEMON_CASTLE,
    SKY_ISLAND,
    CYBER_CITY,
    ANCIENT_FOREST,
    VOLCANO_ARENA,
    ICE_PALACE,
    COLISEUM,
    SPIRIT_WORLD,
    FINAL_DIMENSION
}

data class ArenaDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val themeType: ArenaThemeType,
    val skyTopColor: Long,
    val skyBottomColor: Long,
    val floorPrimaryColor: Long,
    val floorAccentColor: Long,
    val pillarColor: Long,
    val glowColor: Long,
    val musicGenre: String,
    val ambienceDesc: String
)

enum class GameMode(val titleId: String) {
    ARCADE("ARCADE"),
    STORY("CERITA"),
    PRACTICE("LATIHAN"),
    BOSS_BATTLE("PERTARUNGAN BOS"),
    SURVIVAL("BERTAHAN"),
    VERSUS_AI("LAWAN AI"),
    VERSUS_PVP("LAWAN 2 PEMAIN")
}

enum class AiDifficulty(val labelId: String, val reactionRate: Float, val aggression: Float, val defenseRate: Float) {
    EASY("Mudah", 0.25f, 0.35f, 0.20f),
    NORMAL("Normal", 0.48f, 0.55f, 0.40f),
    HARD("Sulit", 0.72f, 0.72f, 0.60f),
    EXPERT("Ahli", 0.88f, 0.84f, 0.76f),
    NIGHTMARE("Mimpi Buruk", 0.97f, 0.94f, 0.88f)
}

enum class GraphicsQuality(val labelId: String, val particleScale: Float, val shadowEnabled: Boolean, val outlineEnabled: Boolean) {
    LOW("Rendah", 0.35f, false, false),
    MEDIUM("Sedang", 0.65f, true, false),
    HIGH("Tinggi", 1.0f, true, true),
    ULTRA("Ultra", 1.35f, true, true)
}

enum class GachaBannerType(
    val id: String,
    val title: String,
    val subtitle: String,
    val currencyType: CurrencyType,
    val singleCost: Int,
    val tenCost: Int,
    val pityThreshold: Int,
    val minGuaranteeRarity: Rarity,
    val featuredIds: List<String>
) {
    STANDARD(
        "banner_standard",
        "Panggilan Standar",
        "Peluang seimbang seluruh pejuang 8 Ras",
        CurrencyType.GOLD,
        1200,
        10800,
        40,
        Rarity.EPIC,
        listOf("ryu_kaizer", "lyra_zephyr", "nova_prime")
    ),
    LIMITED(
        "banner_limited",
        "Panggilan Terbatas: Gerhana Ras",
        "Tingkat tinggi pejuang Epik, Legendaris & Mitikal",
        CurrencyType.GEMS,
        160,
        1440,
        30,
        Rarity.LEGENDARY,
        listOf("ignis_draco", "malakor_abyss", "seraphina_lux")
    ),
    LEGENDARY(
        "banner_legendary",
        "Panggilan Legendaris",
        "Jaminan Legendaris pada 25 tarikan",
        CurrencyType.GEMS,
        240,
        2160,
        25,
        Rarity.MYTHICAL,
        listOf("ignis_draco", "seraphina_lux", "kurogane_zero")
    ),
    SECRET(
        "banner_secret",
        "Panggilan Rahasia: Takhta Dimensi",
        "Hanya menggunakan Kristal Premium — Peluang Ilahi & Rahasia",
        CurrencyType.PREMIUM_CRYSTAL,
        1,
        9,
        15,
        Rarity.SECRET,
        listOf("void_astrea", "chronos_valkyrie")
    )
}

enum class CurrencyType(val labelId: String) {
    GOLD("Emas"),
    GEMS("Permata"),
    PREMIUM_CRYSTAL("Kristal Premium")
}

enum class ShopCategory(val labelId: String) {
    SKIN("Skin Karakter"),
    COSTUME("Kostum"),
    WEAPON("Tampilan Senjata"),
    VICTORY_ANIM("Animasi Menang"),
    SPECIAL_EFFECT("Efek Khusus"),
    EMOTE("Emote"),
    ARENA_THEME("Tema Arena")
}

data class ShopItemDef(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val description: String,
    val currency: CurrencyType,
    val price: Int,
    val targetFighterId: String? = null,
    val overridePrimaryColor: Long? = null,
    val overrideAuraColor: Long? = null
)

data class StoryChapterDef(
    val id: String,
    val chapterNumber: Int,
    val title: String,
    val arenaId: String,
    val playerSuggestedId: String,
    val enemyId: String,
    val difficulty: AiDifficulty,
    val isBossFight: Boolean,
    val preDialogue: List<Pair<String, String>>,
    val postDialogue: List<Pair<String, String>>,
    val rewardGold: Int,
    val rewardGems: Int
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val targetCount: Int,
    val rewardGold: Int,
    val rewardGems: Int
)
