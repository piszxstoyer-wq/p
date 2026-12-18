package com.example.data

import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object GameCatalog {

    private val downloadedPacks = linkedMapOf<String, List<FighterDef>>()
    private val _catalogVersion = MutableStateFlow(0)
    val catalogVersionFlow: StateFlow<Int> = _catalogVersion.asStateFlow()

    val baseFighters: List<FighterDef> = listOf(
        // 1. HUMAN - Common (Starter)
        FighterDef(
            id = "ren_hayato",
            name = "Ren Hayato",
            title = "Pendekar Kilat",
            race = Race.HUMAN,
            rarity = Rarity.COMMON,
            baseHp = 1000,
            baseAttack = 105,
            baseDefense = 95,
            baseSpeed = 112,
            baseCrit = 0.14f,
            visual = VisualProfile3D(
                skinColor = 0xFFF3C6A5,
                primaryColor = 0xFF1D4ED8,
                secondaryColor = 0xFF0F172A,
                accentColor = 0xFF38BDF8,
                hairColor = 0xFF1E293B,
                auraColor = 0xFF38BDF8,
                weaponStyle = WeaponStyle.KATANA,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.NONE,
                hasTail = false,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.KIMONO_HAKAMA,
                hairStyle = HairStyle3D.HIGH_PONYTAIL
            ),
            voice = VoiceProfile(1.02f, 0.7f, "Rasakan tebasan angin!", "Latihan tak pernah mengkhianati hasil.", "Aku harus bangkit lebih kuat..."),
            skills = listOf(
                SkillDef(1, "Tebasan Cepat", ElementType.PHYSICAL, 1.35f, 2.5f, 2.2f, description = "Tebasan katana beruntun jarak dekat."),
                SkillDef(2, "Tendangan Naga Terbang", ElementType.PHYSICAL, 1.6f, 4.0f, 2.5f, isLauncher = true, description = "Melontarkan lawan ke udara untuk Air Combo."),
                SkillDef(3, "Sabetan Kaki Rendah", ElementType.PHYSICAL, 1.4f, 3.5f, 2.1f, isLowAttack = true, description = "Menyapu pertahanan bawah lawan.")
            ),
            ultimate = UltimateDef(
                "Badai Seribu Pedang",
                ElementType.LIGHT,
                3.4f,
                7,
                CameraUltimateStyle.BLITZ_METEOR,
                "Satu garis cahaya, seribu tebasan!",
                "Melesat menembus dimensi dan menebas lawan 7 kali dari berbagai sudut."
            ),
            lore = "Ahli bela diri kuno yang memadukan ilmu pedang tradisional dengan gerakan kaki secepat kilat."
        ),

        // 2. HUMAN - Rare
        FighterDef(
            id = "ryu_kaizer",
            name = "Ryu Kaizer",
            title = "Juara Bela Diri Jalanan",
            race = Race.HUMAN,
            rarity = Rarity.RARE,
            baseHp = 1120,
            baseAttack = 122,
            baseDefense = 104,
            baseSpeed = 116,
            baseCrit = 0.18f,
            visual = VisualProfile3D(
                skinColor = 0xFFE8B48E,
                primaryColor = 0xFFDC2626,
                secondaryColor = 0xFF1E1B4B,
                accentColor = 0xFFFFB800,
                hairColor = 0xFF451A03,
                auraColor = 0xFFFF5722,
                weaponStyle = WeaponStyle.BARE_FIST,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.NONE,
                hasTail = false,
                bulkScale = 1.06f,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.STREET_JACKET,
                hairStyle = HairStyle3D.SPIKY_SHONEN
            ),
            voice = VoiceProfile(0.92f, 0.8f, "Hantaman penuh tenaga!", "Kekuatan sejati lahir dari pertarungan!", "Sial... pukulanku meleset!"),
            skills = listOf(
                SkillDef(1, "Tinju Meteor", ElementType.FIRE, 1.5f, 3.0f, 2.0f, description = "Pukulan keras berlapis bara api."),
                SkillDef(2, "Pukulan Langit", ElementType.PHYSICAL, 1.7f, 4.5f, 2.1f, isLauncher = true, description = "Uppercut dahsyat pelontar udara."),
                SkillDef(3, "Hantaman Penghancur", ElementType.PHYSICAL, 1.85f, 5.5f, 2.3f, isGuardBreak = true, description = "Menghancurkan pertahanan blok lawan.")
            ),
            ultimate = UltimateDef(
                "Tinju Legenda Tak Terkalahkan",
                ElementType.FIRE,
                3.8f,
                5,
                CameraUltimateStyle.BLITZ_METEOR,
                "Ini akhir dari pertarungan kita!",
                "Kombo tinju Tekken berkecepatan supersonik diakhiri pukulan ledakan emas."
            ),
            lore = "Petarung turnamen bawah tanah yang menguasai gaya bela diri campuran penuh hentakan."
        ),

        // 3. BEAST - Uncommon (Starter 2)
        FighterDef(
            id = "fenrir_fang",
            name = "Fenrir Fang",
            title = "Serigala Perak",
            race = Race.BEAST,
            rarity = Rarity.UNCOMMON,
            baseHp = 1080,
            baseAttack = 118,
            baseDefense = 96,
            baseSpeed = 124,
            baseCrit = 0.22f,
            visual = VisualProfile3D(
                skinColor = 0xFFD6C7B2,
                primaryColor = 0xFFEA580C,
                secondaryColor = 0xFF27272A,
                accentColor = 0xFFFACC15,
                hairColor = 0xFFE2E8F0,
                auraColor = 0xFFF97316,
                weaponStyle = WeaponStyle.CLAWS,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.BEAST_EARS,
                hasTail = true,
                bodyArchetype = BodyArchetype.BEAST_CREATURE,
                outfitStyle = OutfitStyle.STREET_JACKET,
                hairStyle = HairStyle3D.WILD_MANE
            ),
            voice = VoiceProfile(0.95f, 0.9f, "Cakaranku takkan meleset!", "Naluri pemburu selalu menang!", "Grr... aku belum selesai!"),
            skills = listOf(
                SkillDef(1, "Cakar Silang", ElementType.PHYSICAL, 1.45f, 2.4f, 2.1f, description = "Tiga cakaran cepat beruntun."),
                SkillDef(2, "Lompatan Serigala", ElementType.PHYSICAL, 1.65f, 3.8f, 2.6f, isLauncher = true, description = "Menerkam dari bawah ke udara."),
                SkillDef(3, "Sapu Ekor Ganas", ElementType.PHYSICAL, 1.5f, 3.6f, 2.3f, isLowAttack = true, description = "Sapuan kaki dan ekor berputar.")
            ),
            ultimate = UltimateDef(
                "Transformasi Bulan Merah",
                ElementType.FIRE,
                3.6f,
                6,
                CameraUltimateStyle.BEAST_FRENZY,
                "Auuu! Saksikan amarah rimba!",
                "Berubah menjadi wujud buas bersinar merah dan mencabik lawan bertubi-tubi."
            ),
            lore = "Ksatria klan serigala dengan cakar baja dan insting tempur luar biasa."
        ),

        // 4. BEAST - Epic
        FighterDef(
            id = "byakko_tora",
            name = "Byakko Tora",
            title = "Harimau Petir",
            race = Race.BEAST,
            rarity = Rarity.EPIC,
            baseHp = 1180,
            baseAttack = 132,
            baseDefense = 108,
            baseSpeed = 128,
            baseCrit = 0.25f,
            visual = VisualProfile3D(
                skinColor = 0xFFF5D0A9,
                primaryColor = 0xFFF8FAFC,
                secondaryColor = 0xFF0F172A,
                accentColor = 0xFF38BDF8,
                hairColor = 0xFFF8FAFC,
                auraColor = 0xFF00E5FF,
                weaponStyle = WeaponStyle.CLAWS,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.BEAST_EARS,
                hasTail = true,
                bulkScale = 1.08f,
                bodyArchetype = BodyArchetype.BEAST_CREATURE,
                outfitStyle = OutfitStyle.KIMONO_HAKAMA,
                hairStyle = HairStyle3D.WILD_MANE
            ),
            voice = VoiceProfile(0.88f, 0.85f, "Guntur mengaum!", "Kecepatan adalah raja!", "Petirku padam..."),
            skills = listOf(
                SkillDef(1, "Cakar Guntur", ElementType.TECH, 1.55f, 2.8f, 2.3f, description = "Serangan petir menyambar instan."),
                SkillDef(2, "Tendangan Badai", ElementType.TECH, 1.75f, 4.2f, 2.5f, isLauncher = true, description = "Tendangan memutar ke angkasa."),
                SkillDef(3, "Auman Penghancur", ElementType.PHYSICAL, 1.9f, 5.2f, 2.7f, isGuardBreak = true, description = "Gelombang kejut peretak pertahanan.")
            ),
            ultimate = UltimateDef(
                "Amukan Harimau Putih",
                ElementType.TECH,
                4.1f,
                8,
                CameraUltimateStyle.BEAST_FRENZY,
                "Tak ada yang bisa lari dari kilat!",
                "Mengepung lawan dengan bayangan listrik sebelum menghantam tanah."
            ),
            lore = "Penjaga gunung suci berwujud harimau putih penguasa petir."
        ),

        // 5. DRAGON - Legendary
        FighterDef(
            id = "ignis_draco",
            name = "Ignis Draco",
            title = "Pewaris Api Naga",
            race = Race.DRAGON,
            rarity = Rarity.LEGENDARY,
            baseHp = 1350,
            baseAttack = 148,
            baseDefense = 126,
            baseSpeed = 108,
            baseCrit = 0.20f,
            visual = VisualProfile3D(
                skinColor = 0xFFE6B89C,
                primaryColor = 0xFFB91C1C,
                secondaryColor = 0xFF450A0A,
                accentColor = 0xFFFFB800,
                hairColor = 0xFF991B1B,
                auraColor = 0xFFFF4500,
                weaponStyle = WeaponStyle.DRAGON_FANG,
                wingStyle = WingStyle.DRAGON,
                hornStyle = HornStyle.DRAGON_SWEEP,
                hasTail = true,
                heightScale = 1.06f,
                bulkScale = 1.12f,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.SPIKY_SHONEN
            ),
            voice = VoiceProfile(0.80f, 0.75f, "Terbakarlah oleh api purba!", "Naga sejati takkan pernah tunduk!", "Api ini... meredup..."),
            skills = listOf(
                SkillDef(1, "Napas Naga Merah", ElementType.FIRE, 1.65f, 3.0f, 3.1f, description = "Semburan api jarak menengah."),
                SkillDef(2, "Kepakan Sayap Langit", ElementType.FIRE, 1.85f, 4.5f, 2.5f, isLauncher = true, description = "Pukulan naga melambung tinggi."),
                SkillDef(3, "Hantaman Ekor Magma", ElementType.FIRE, 2.0f, 5.5f, 2.6f, isGuardBreak = true, description = "Menghancurkan perisai lawan.")
            ),
            ultimate = UltimateDef(
                "Naga Api Raksasa: Inferno",
                ElementType.FIRE,
                4.5f,
                6,
                CameraUltimateStyle.DRAGON_ASCENT,
                "Bangkitlah, Naga Api Purba!",
                "Memanggil naga api kolosal yang menelan arena dalam ledakan magma."
            ),
            lore = "Ksatria berdarah naga merah yang mampu memanifestasikan sayap dan naga api raksasa."
        ),

        // 6. DRAGON - Rare
        FighterDef(
            id = "glacies_ryu",
            name = "Glacies Ryu",
            title = "Naga Salju Abadi",
            race = Race.DRAGON,
            rarity = Rarity.RARE,
            baseHp = 1220,
            baseAttack = 126,
            baseDefense = 120,
            baseSpeed = 104,
            baseCrit = 0.17f,
            visual = VisualProfile3D(
                skinColor = 0xFFE2E8F0,
                primaryColor = 0xFF0284C7,
                secondaryColor = 0xFF0F172A,
                accentColor = 0xFFE0F2FE,
                hairColor = 0xFFBAE6FD,
                auraColor = 0xFF38BDF8,
                weaponStyle = WeaponStyle.DRAGON_FANG,
                wingStyle = WingStyle.DRAGON,
                hornStyle = HornStyle.DRAGON_SWEEP,
                hasTail = true,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.HOODED_CLOAK,
                hairStyle = HairStyle3D.LONG_FLOWING
            ),
            voice = VoiceProfile(0.86f, 0.72f, "Membekulah dalam es!", "Dingin yang tenang menaklukkan badai.", "Es pun dapat retak..."),
            skills = listOf(
                SkillDef(1, "Taring Es", ElementType.ICE, 1.45f, 2.8f, 2.6f, description = "Tusukan kristal es tajam."),
                SkillDef(2, "Pilar Glasier", ElementType.ICE, 1.7f, 4.4f, 2.4f, isLauncher = true, description = "Melontarkan lawan ke atas pilar es."),
                SkillDef(3, "Lantai Beku", ElementType.ICE, 1.55f, 3.8f, 2.8f, isLowAttack = true, description = "Membekukan pijakan lawan.")
            ),
            ultimate = UltimateDef(
                "Zaman Es Naga Langit",
                ElementType.ICE,
                3.9f,
                5,
                CameraUltimateStyle.DRAGON_ASCENT,
                "Seluruh dunia akan membeku!",
                "Menciptakan badai kristal es raksasa yang membekukan lalu meledakkan lawan."
            ),
            lore = "Naga penjaga Istana Es dengan serangan dingin presisi tinggi."
        ),

        // 7. DEMON - Mythical
        FighterDef(
            id = "malakor_abyss",
            name = "Malakor Abyss",
            title = "Penguasa Dimensi Gelap",
            race = Race.DEMON,
            rarity = Rarity.MYTHICAL,
            baseHp = 1360,
            baseAttack = 158,
            baseDefense = 122,
            baseSpeed = 118,
            baseCrit = 0.24f,
            visual = VisualProfile3D(
                skinColor = 0xFFB8A9C9,
                primaryColor = 0xFF581C87,
                secondaryColor = 0xFF09090B,
                accentColor = 0xFFFF3358,
                hairColor = 0xFF1E1B4B,
                auraColor = 0xFF9333EA,
                weaponStyle = WeaponStyle.DARK_SCYTHE,
                wingStyle = WingStyle.DEMON,
                hornStyle = HornStyle.DEMON_CURVE,
                hasTail = true,
                heightScale = 1.05f,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.HOODED_CLOAK,
                hairStyle = HairStyle3D.LONG_FLOWING
            ),
            voice = VoiceProfile(0.76f, 0.85f, "Tenggelamlah dalam kegelapan!", "Ketakutanmu adalah makananku.", "Mustahil... cahayamu menembusku!"),
            skills = listOf(
                SkillDef(1, "Sabit Bayangan", ElementType.DARK, 1.65f, 2.9f, 2.8f, description = "Tebasan sabit sabit gelap berjarak jauh."),
                SkillDef(2, "Pusaran Neraka", ElementType.DARK, 1.85f, 4.3f, 2.4f, isLauncher = true, description = "Menarik lalu melambungkan lawan."),
                SkillDef(3, "Kutukan Tanah Hitam", ElementType.DARK, 1.95f, 5.0f, 2.5f, isGuardBreak = true, description = "Ledakan kutukan penghancur guard.")
            ),
            ultimate = UltimateDef(
                "Dimensi Gelap: Gerhana Abadi",
                ElementType.DARK,
                4.8f,
                7,
                CameraUltimateStyle.DARK_DIMENSION,
                "Selamat datang di dimensi kehampaan!",
                "Menyeret lawan ke dimensi gelap dan membelah ruang dengan sabit raksasa."
            ),
            lore = "Jenderal iblis tertinggi yang mampu membuka gerbang dimensi gelap di tengah medan tempur."
        ),

        // 8. DEMON - Uncommon
        FighterDef(
            id = "lilith_veil",
            name = "Lilith Veil",
            title = "Penari Api Kelam",
            race = Race.DEMON,
            rarity = Rarity.UNCOMMON,
            baseHp = 1040,
            baseAttack = 122,
            baseDefense = 94,
            baseSpeed = 126,
            baseCrit = 0.21f,
            visual = VisualProfile3D(
                skinColor = 0xFFE9D5FF,
                primaryColor = 0xFF9D174D,
                secondaryColor = 0xFF18181B,
                accentColor = 0xFFF472B6,
                hairColor = 0xFF4C1D95,
                auraColor = 0xFFEC4899,
                weaponStyle = WeaponStyle.DARK_SCYTHE,
                wingStyle = WingStyle.DEMON,
                hornStyle = HornStyle.DEMON_CURVE,
                hasTail = true,
                heightScale = 0.96f,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.BATTLE_SKIRT,
                hairStyle = HairStyle3D.SHORT_BOB
            ),
            voice = VoiceProfile(1.16f, 0.78f, "Tarian bayangan dimulai!", "Indah, namun mematikan.", "Ah... tarian ini terhenti..."),
            skills = listOf(
                SkillDef(1, "Ciuman Kegelapan", ElementType.DARK, 1.4f, 2.5f, 2.6f, description = "Proyektil energi kelam cepat."),
                SkillDef(2, "Tendangan Sayap Malam", ElementType.DARK, 1.65f, 3.9f, 2.3f, isLauncher = true, description = "Tendangan akrobatik ke udara."),
                SkillDef(3, "Jerat Bayangan", ElementType.DARK, 1.5f, 3.8f, 2.5f, isLowAttack = true, description = "Menyerang kaki dari bayangan.")
            ),
            ultimate = UltimateDef(
                "Simfoni Mawar Hitam",
                ElementType.DARK,
                3.7f,
                6,
                CameraUltimateStyle.DARK_DIMENSION,
                "Menarilah sampai nafas terakhir!",
                "Badai kelopak energi kelam yang mengunci dan meledakkan lawan."
            ),
            lore = "Iblis bangsawan lincah yang bertarung dengan gerakan tari mematikan."
        ),

        // 9. ANGEL - Divine
        FighterDef(
            id = "seraphina_lux",
            name = "Seraphina Lux",
            title = "Malaikat Penghakiman",
            race = Race.ANGEL,
            rarity = Rarity.DIVINE,
            baseHp = 1420,
            baseAttack = 162,
            baseDefense = 138,
            baseSpeed = 122,
            baseCrit = 0.25f,
            visual = VisualProfile3D(
                skinColor = 0xFFFFE4C4,
                primaryColor = 0xFFF8FAFC,
                secondaryColor = 0xFFD97706,
                accentColor = 0xFFFDE047,
                hairColor = 0xFFFEF08A,
                auraColor = 0xFFFDE047,
                weaponStyle = WeaponStyle.LIGHT_SPEAR,
                wingStyle = WingStyle.ANGEL,
                hornStyle = HornStyle.HALO_CROWN,
                hasTail = false,
                heightScale = 1.02f,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.LONG_FLOWING
            ),
            voice = VoiceProfile(1.12f, 0.65f, "Cahaya suci menghukummu!", "Kedamaian hanya milik yang murni.", "Cahaya... akan selalu kembali..."),
            skills = listOf(
                SkillDef(1, "Tombak Fajar", ElementType.LIGHT, 1.7f, 2.7f, 2.9f, description = "Tusukan tombak cahaya berjarak jauh."),
                SkillDef(2, "Sayap Surgawi", ElementType.LIGHT, 1.9f, 4.0f, 2.6f, isLauncher = true, description = "Pilar cahaya pelontar langit."),
                SkillDef(3, "Hukuman Suci", ElementType.LIGHT, 2.05f, 5.2f, 2.7f, isGuardBreak = true, description = "Sinar vertikal penghancur blok.")
            ),
            ultimate = UltimateDef(
                "Penghakiman Cahaya Surgawi",
                ElementType.LIGHT,
                5.1f,
                8,
                CameraUltimateStyle.HEAVEN_JUDGMENT,
                "Langit terbuka! Terima penghakiman suci!",
                "Enam sayap cahaya bersinar penuh dan menurunkan tombak sinar raksasa dari langit."
            ),
            lore = "Komandan pasukan malaikat yang menjaga keseimbangan langit dengan tombak fajar."
        ),

        // 10. ANGEL - Epic
        FighterDef(
            id = "aether_michael",
            name = "Aether Mikhail",
            title = "Penjaga Langit",
            race = Race.ANGEL,
            rarity = Rarity.EPIC,
            baseHp = 1240,
            baseAttack = 136,
            baseDefense = 124,
            baseSpeed = 114,
            baseCrit = 0.19f,
            visual = VisualProfile3D(
                skinColor = 0xFFFAD7B8,
                primaryColor = 0xFF0EA5E9,
                secondaryColor = 0xFFF8FAFC,
                accentColor = 0xFFFACC15,
                hairColor = 0xFFE2E8F0,
                auraColor = 0xFF7DD3FC,
                weaponStyle = WeaponStyle.LIGHT_SPEAR,
                wingStyle = WingStyle.ANGEL,
                hornStyle = HornStyle.HALO_CROWN,
                hasTail = false,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.HIGH_PONYTAIL
            ),
            voice = VoiceProfile(0.94f, 0.68f, "Tombak langit bersiap!", "Takkan kubiarkan kegelapan melangkah.", "Aku gagal menjaga gerbang..."),
            skills = listOf(
                SkillDef(1, "Sinar Pelindung", ElementType.LIGHT, 1.5f, 2.8f, 2.5f, description = "Serangan tombak berputar."),
                SkillDef(2, "Angin Aether", ElementType.LIGHT, 1.75f, 4.1f, 2.4f, isLauncher = true, description = "Gelombang udara pengangkat lawan."),
                SkillDef(3, "Pukulan Perisai Cahaya", ElementType.LIGHT, 1.85f, 4.8f, 2.2f, isGuardBreak = true, description = "Mendobrak pertahanan musuh.")
            ),
            ultimate = UltimateDef(
                "Kubah Cahaya Abadi",
                ElementType.LIGHT,
                4.2f,
                6,
                CameraUltimateStyle.HEAVEN_JUDGMENT,
                "Bersinarlah dalam keabadian!",
                "Menghujani arena dengan bilah cahaya emas."
            ),
            lore = "Ksatria pelindung Pulau Langit yang ahli dalam serangan jarak menengah."
        ),

        // 11. CYBER - Legendary
        FighterDef(
            id = "kurogane_zero",
            name = "Kurogane Zero",
            title = "Cybernaut Overdrive",
            race = Race.CYBER,
            rarity = Rarity.LEGENDARY,
            baseHp = 1280,
            baseAttack = 152,
            baseDefense = 118,
            baseSpeed = 134,
            baseCrit = 0.26f,
            visual = VisualProfile3D(
                skinColor = 0xFFDADDE2,
                primaryColor = 0xFF0F172A,
                secondaryColor = 0xFF1E293B,
                accentColor = 0xFF00E5FF,
                hairColor = 0xFF00E5FF,
                auraColor = 0xFF00E5FF,
                weaponStyle = WeaponStyle.PLASMA_BLADE,
                wingStyle = WingStyle.CYBER_JET,
                hornStyle = HornStyle.CYBER_FIN,
                hasTail = false,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.CYBER_SUIT,
                hairStyle = HairStyle3D.CYBER_CREST
            ),
            voice = VoiceProfile(0.88f, 0.95f, "Sistem tempur: Overdrive aktif!", "Kalkulasi selesai. Kemenangan 100%.", "Peringatan... inti daya kritis..."),
            skills = listOf(
                SkillDef(1, "Bilah Plasma", ElementType.TECH, 1.6f, 2.2f, 2.6f, description = "Tebasan laser frekuensi tinggi."),
                SkillDef(2, "Roket Pelontar", ElementType.TECH, 1.8f, 3.6f, 2.5f, isLauncher = true, description = "Tendangan pendorong jet ke udara."),
                SkillDef(3, "Tembakan EMP", ElementType.TECH, 1.9f, 4.5f, 3.0f, isGuardBreak = true, description = "Gelombang elektromagnetik perusak guard.")
            ),
            ultimate = UltimateDef(
                "Cyber Overdrive: Orbital Strike",
                ElementType.TECH,
                4.6f,
                9,
                CameraUltimateStyle.CYBER_OVERDRIVE,
                "Melewati batas sistem! Overdrive Maksimal!",
                "Mempercepat waktu pemrosesan, menebas 8 kali lalu menembakkan laser orbital."
            ),
            lore = "Prajurit sibernetik mutakhir dari Kota Siber dengan reaktor energi kuantum."
        ),

        // 12. CYBER - Common
        FighterDef(
            id = "nova_prime",
            name = "Nova Prime",
            title = "Penembak Neon",
            race = Race.CYBER,
            rarity = Rarity.COMMON,
            baseHp = 980,
            baseAttack = 110,
            baseDefense = 92,
            baseSpeed = 120,
            baseCrit = 0.16f,
            visual = VisualProfile3D(
                skinColor = 0xFFE5C8B0,
                primaryColor = 0xFF0369A1,
                secondaryColor = 0xFF111827,
                accentColor = 0xFF22D3EE,
                hairColor = 0xFF38BDF8,
                auraColor = 0xFF22D3EE,
                weaponStyle = WeaponStyle.PLASMA_BLADE,
                wingStyle = WingStyle.CYBER_JET,
                hornStyle = HornStyle.CYBER_FIN,
                hasTail = false,
                heightScale = 0.98f,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.CYBER_SUIT,
                hairStyle = HairStyle3D.TWIN_TAILS
            ),
            voice = VoiceProfile(1.06f, 0.88f, "Target terkunci!", "Misi tuntas tanpa cacat.", "Koneksi sistem terputus..."),
            skills = listOf(
                SkillDef(1, "Laser Pulsa", ElementType.TECH, 1.35f, 2.3f, 2.9f, description = "Tembakan energi cepat."),
                SkillDef(2, "Tendangan Turbin", ElementType.TECH, 1.6f, 3.8f, 2.3f, isLauncher = true, description = "Tendangan jet vertikal."),
                SkillDef(3, "Sapu Hologram", ElementType.TECH, 1.45f, 3.4f, 2.4f, isLowAttack = true, description = "Tebasan bawah dengan bayangan digital.")
            ),
            ultimate = UltimateDef(
                "Hujan Rudal Neon",
                ElementType.TECH,
                3.5f,
                7,
                CameraUltimateStyle.CYBER_OVERDRIVE,
                "Semua meriam, tembak serentak!",
                "Mengunci lawan dan meluncurkan rentetan energi foton."
            ),
            lore = "Agen pengintai Kota Siber dengan mobilitas tinggi."
        ),

        // 13. SPIRIT - Secret
        FighterDef(
            id = "void_astrea",
            name = "Astrea Kage",
            title = "Roh Bayangan Ilusi",
            race = Race.SPIRIT,
            rarity = Rarity.SECRET,
            baseHp = 1480,
            baseAttack = 175,
            baseDefense = 135,
            baseSpeed = 140,
            baseCrit = 0.30f,
            visual = VisualProfile3D(
                skinColor = 0xFFD8D4F2,
                primaryColor = 0xFF31105E,
                secondaryColor = 0xFF090514,
                accentColor = 0xFFE879F9,
                hairColor = 0xFFF0ABFC,
                auraColor = 0xFFE879F9,
                weaponStyle = WeaponStyle.SPIRIT_ORB,
                wingStyle = WingStyle.SPIRIT_WISPS,
                hornStyle = HornStyle.NONE,
                hasTail = false,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.HOODED_CLOAK,
                hairStyle = HairStyle3D.LONG_FLOWING
            ),
            voice = VoiceProfile(1.08f, 0.74f, "Yang mana diriku yang asli?", "Semua hanyalah ilusi semata.", "Ilusi ini... pecah..."),
            skills = listOf(
                SkillDef(1, "Bola Roh Ganda", ElementType.SPIRIT, 1.75f, 2.3f, 3.1f, description = "Melepaskan bola roh pengejar."),
                SkillDef(2, "Ledakan Astral", ElementType.SPIRIT, 1.95f, 3.9f, 2.7f, isLauncher = true, description = "Melontarkan jiwa lawan ke udara."),
                SkillDef(3, "Tusukan Bayangan", ElementType.VOID, 2.1f, 4.7f, 2.8f, isGuardBreak = true, description = "Menembus blok melalui ruang roh.")
            ),
            ultimate = UltimateDef(
                "Ilusi Bayangan: Seribu Cermin",
                ElementType.VOID,
                5.5f,
                10,
                CameraUltimateStyle.SPIRIT_ILLUSION,
                "Lihatlah pantulan takdirmu!",
                "Menciptakan labirin cermin spiritual dan menyerang dari segala arah sekaligus."
            ),
            lore = "Entitas rahasia dari Dunia Roh yang mengendalikan ilusi ruang dan waktu."
        ),

        // 14. SPIRIT - Rare
        FighterDef(
            id = "lyra_zephyr",
            name = "Lyra Zephyr",
            title = "Penari Roh Angin",
            race = Race.SPIRIT,
            rarity = Rarity.RARE,
            baseHp = 1090,
            baseAttack = 124,
            baseDefense = 100,
            baseSpeed = 130,
            baseCrit = 0.22f,
            visual = VisualProfile3D(
                skinColor = 0xFFEDE9FE,
                primaryColor = 0xFF7C3AED,
                secondaryColor = 0xFF1E1B4B,
                accentColor = 0xFFA78BFA,
                hairColor = 0xFFC4B5FD,
                auraColor = 0xFFA855F7,
                weaponStyle = WeaponStyle.SPIRIT_ORB,
                wingStyle = WingStyle.SPIRIT_WISPS,
                hornStyle = HornStyle.NONE,
                hasTail = false,
                heightScale = 0.96f,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.KIMONO_HAKAMA,
                hairStyle = HairStyle3D.HIGH_PONYTAIL
            ),
            voice = VoiceProfile(1.18f, 0.7f, "Angin roh berhembus!", "Ringan seperti kabut, tajam seperti bilah.", "Angin berhenti berbisik..."),
            skills = listOf(
                SkillDef(1, "Cakram Spiritual", ElementType.SPIRIT, 1.45f, 2.5f, 2.8f, description = "Proyektil cincin roh berputar."),
                SkillDef(2, "Tornado Roh", ElementType.SPIRIT, 1.7f, 4.0f, 2.4f, isLauncher = true, description = "Angin puyuh pengangkat lawan."),
                SkillDef(3, "Sapu Kabut", ElementType.SPIRIT, 1.5f, 3.5f, 2.5f, isLowAttack = true, description = "Serangan rendah yang sulit terbaca.")
            ),
            ultimate = UltimateDef(
                "Tarian Roh Abadi",
                ElementType.SPIRIT,
                3.95f,
                7,
                CameraUltimateStyle.SPIRIT_ILLUSION,
                "Hanyutlah bersama roh langit!",
                "Badai cahaya ungu yang mengangkat dan menghantamkan lawan."
            ),
            lore = "Roh pelindung Hutan Purba dengan serangan ilusi yang anggun."
        ),

        // 15. MONSTER - Divine
        FighterDef(
            id = "chronos_valkyrie",
            name = "Behemoth Rex",
            title = "Monster Kristal Purba",
            race = Race.MONSTER,
            rarity = Rarity.DIVINE,
            baseHp = 1650,
            baseAttack = 164,
            baseDefense = 150,
            baseSpeed = 96,
            baseCrit = 0.18f,
            visual = VisualProfile3D(
                skinColor = 0xFF334155,
                primaryColor = 0xFF15803D,
                secondaryColor = 0xFF0F172A,
                accentColor = 0xFFFDE047,
                hairColor = 0xFF22C55E,
                auraColor = 0xFF22C55E,
                weaponStyle = WeaponStyle.TITAN_GAUNTLET,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.DRAGON_SWEEP,
                hasTail = true,
                heightScale = 1.16f,
                bulkScale = 1.28f,
                bodyArchetype = BodyArchetype.COLOSSUS_MONSTER,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.WILD_MANE
            ),
            voice = VoiceProfile(0.65f, 0.92f, "RAAAGH! Hancurkan semuanya!", "Tak ada baja yang menahanku!", "ROOOAR... retak..."),
            skills = listOf(
                SkillDef(1, "Hantaman Batu", ElementType.PHYSICAL, 1.75f, 3.2f, 2.5f, description = "Pukulan lengan titan raksasa."),
                SkillDef(2, "Ledakan Tanah", ElementType.PHYSICAL, 1.95f, 4.6f, 2.8f, isLauncher = true, description = "Mengangkat tanah melontarkan lawan."),
                SkillDef(3, "Tubrukan Raksasa", ElementType.PHYSICAL, 2.15f, 5.5f, 2.9f, isGuardBreak = true, description = "Serangan penuh yang meremukkan blok.")
            ),
            ultimate = UltimateDef(
                "Gempa Kehancuran Titan",
                ElementType.PHYSICAL,
                5.0f,
                5,
                CameraUltimateStyle.VOID_COLLAPSE,
                "GRAAAHH! BUMI AKAN TERBELAH!",
                "Melompat setinggi awan lalu menghantam arena dengan gelombang kejut tektonik."
            ),
            lore = "Makhluk purba berkulit batu permata hidup dengan daya tahan tak tertandingi."
        ),

        // 16. MONSTER - Uncommon
        FighterDef(
            id = "gorgon_crush",
            name = "Gorgon Crush",
            title = "Golem Besi Abyss",
            race = Race.MONSTER,
            rarity = Rarity.UNCOMMON,
            baseHp = 1320,
            baseAttack = 128,
            baseDefense = 128,
            baseSpeed = 92,
            baseCrit = 0.14f,
            visual = VisualProfile3D(
                skinColor = 0xFF475569,
                primaryColor = 0xFF047857,
                secondaryColor = 0xFF1E293B,
                accentColor = 0xFF4ADE80,
                hairColor = 0xFF16A34A,
                auraColor = 0xFF10B981,
                weaponStyle = WeaponStyle.TITAN_GAUNTLET,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.DEMON_CURVE,
                hasTail = false,
                heightScale = 1.12f,
                bulkScale = 1.22f,
                bodyArchetype = BodyArchetype.COLOSSUS_MONSTER,
                outfitStyle = OutfitStyle.CYBER_SUIT,
                hairStyle = HairStyle3D.CYBER_CREST
            ),
            voice = VoiceProfile(0.68f, 0.88f, "Hancur berkeping!", "Aku takkan goyah!", "Sistem inti rusak..."),
            skills = listOf(
                SkillDef(1, "Tinju Baja", ElementType.PHYSICAL, 1.55f, 3.0f, 2.3f, description = "Tinju ganda bertenaga besar."),
                SkillDef(2, "Lemparan Golem", ElementType.PHYSICAL, 1.75f, 4.4f, 2.2f, isLauncher = true, description = "Mengangkat dan melempar lawan."),
                SkillDef(3, "Injakan Gempa", ElementType.PHYSICAL, 1.85f, 4.8f, 2.6f, isGuardBreak = true, description = "Getaran kaki pemecah guard.")
            ),
            ultimate = UltimateDef(
                "Meriam Gravitasi Golem",
                ElementType.PHYSICAL,
                3.85f,
                4,
                CameraUltimateStyle.VOID_COLLAPSE,
                "Hancurkan target! Daya maksimal!",
                "Menyatukan kedua lengan menjadi palu energi raksasa."
            ),
            lore = "Monster buatan kuno penjaga reruntuhan Koloseum."
        )
    )

    // 5 Dedicated Multi-Phase Bosses
    val bosses: List<FighterDef> = listOf(
        FighterDef(
            id = "boss_king_dragons",
            name = "Raja Naga Bahamut",
            title = "BOS · King of Dragons",
            race = Race.DRAGON,
            rarity = Rarity.MYTHICAL,
            baseHp = 2800,
            baseAttack = 175,
            baseDefense = 145,
            baseSpeed = 114,
            baseCrit = 0.24f,
            visual = VisualProfile3D(
                skinColor = 0xFF991B1B,
                primaryColor = 0xFFDC2626,
                secondaryColor = 0xFF1E1B4B,
                accentColor = 0xFFFFB800,
                hairColor = 0xFFFACC15,
                auraColor = 0xFFFF4500,
                weaponStyle = WeaponStyle.DRAGON_FANG,
                wingStyle = WingStyle.DRAGON,
                hornStyle = HornStyle.DRAGON_SWEEP,
                hasTail = true,
                heightScale = 1.24f,
                bulkScale = 1.26f,
                bodyArchetype = BodyArchetype.COLOSSUS_MONSTER,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.WILD_MANE
            ),
            voice = VoiceProfile(0.65f, 0.85f, "Berlututlah di hadapan Raja Naga!", "Takhta langit tetap milikku!", "Bagaimana mungkin... seorang fana..."),
            skills = listOf(
                SkillDef(1, "Cakar Raja Naga", ElementType.FIRE, 1.75f, 2.6f, 2.8f, description = "Cakaran api area luas."),
                SkillDef(2, "Badai Sayap Inferno", ElementType.FIRE, 1.95f, 4.0f, 3.0f, isLauncher = true, description = "Pukulan gelombang api pelontar."),
                SkillDef(3, "Meteor Naga", ElementType.FIRE, 2.2f, 5.0f, 3.2f, isGuardBreak = true, description = "Hantaman meteor penghancur guard.")
            ),
            ultimate = UltimateDef(
                "Murka Raja Naga: Supernova",
                ElementType.FIRE,
                5.2f,
                8,
                CameraUltimateStyle.DRAGON_ASCENT,
                "Semua ras akan menjadi abu!",
                "Semburan api naga raksasa membakar seluruh arena."
            ),
            lore = "Penguasa tertinggi ras Naga yang mendiami puncak Kuil Naga.",
            isBossOnly = true
        ),
        FighterDef(
            id = "boss_demon_emperor",
            name = "Kaisar Iblis Azazel",
            title = "BOS · Demon Emperor",
            race = Race.DEMON,
            rarity = Rarity.MYTHICAL,
            baseHp = 3000,
            baseAttack = 185,
            baseDefense = 140,
            baseSpeed = 122,
            baseCrit = 0.26f,
            visual = VisualProfile3D(
                skinColor = 0xFF6B21A8,
                primaryColor = 0xFF3B0764,
                secondaryColor = 0xFF09090B,
                accentColor = 0xFFFF3358,
                hairColor = 0xFFF8FAFC,
                auraColor = 0xFFDC2626,
                weaponStyle = WeaponStyle.DARK_SCYTHE,
                wingStyle = WingStyle.DEMON,
                hornStyle = HornStyle.DEMON_CURVE,
                hasTail = true,
                heightScale = 1.22f,
                bulkScale = 1.20f,
                bodyArchetype = BodyArchetype.MALE_WARRIOR,
                outfitStyle = OutfitStyle.HOODED_CLOAK,
                hairStyle = HairStyle3D.LONG_FLOWING
            ),
            voice = VoiceProfile(0.62f, 0.9f, "Dunia akan tunduk pada malam abadi!", "Kekuatanmu terlalu lemah!", "Kerajaan gelapku... runtuh..."),
            skills = listOf(
                SkillDef(1, "Pedang Kegelapan", ElementType.DARK, 1.8f, 2.5f, 3.0f, description = "Tebasan sabit dimensi."),
                SkillDef(2, "Cengkeraman Neraka", ElementType.DARK, 2.0f, 4.0f, 2.8f, isLauncher = true, description = "Menyeret lawan ke udara."),
                SkillDef(3, "Pilar Abyss", ElementType.DARK, 2.25f, 5.2f, 3.1f, isGuardBreak = true, description = "Ledakan energi gelap area.")
            ),
            ultimate = UltimateDef(
                "Dekrit Kaisar Iblis",
                ElementType.DARK,
                5.4f,
                8,
                CameraUltimateStyle.DARK_DIMENSION,
                "Hancurlah di dalam jurang kegelapan!",
                "Memanggil gerhana iblis yang meledakkan seluruh medan tempur."
            ),
            lore = "Kaisar penguasa Kastil Iblis dengan kekuatan sihir gelap kuno.",
            isBossOnly = true
        ),
        FighterDef(
            id = "boss_ancient_beast",
            name = "Buas Purba Fenriria",
            title = "BOS · Ancient Beast",
            race = Race.BEAST,
            rarity = Rarity.LEGENDARY,
            baseHp = 2650,
            baseAttack = 172,
            baseDefense = 132,
            baseSpeed = 132,
            baseCrit = 0.28f,
            visual = VisualProfile3D(
                skinColor = 0xFF78350F,
                primaryColor = 0xFFEA580C,
                secondaryColor = 0xFF1C1917,
                accentColor = 0xFFFACC15,
                hairColor = 0xFFFDE047,
                auraColor = 0xFFF97316,
                weaponStyle = WeaponStyle.CLAWS,
                wingStyle = WingStyle.NONE,
                hornStyle = HornStyle.BEAST_EARS,
                hasTail = true,
                heightScale = 1.18f,
                bulkScale = 1.25f,
                bodyArchetype = BodyArchetype.BEAST_CREATURE,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.WILD_MANE
            ),
            voice = VoiceProfile(0.70f, 0.95f, "GRAAAH! Mangsa baru tiba!", "Raja hutan tak pernah kalah!", "Auuu... kekuatanmu mengagumkan..."),
            skills = listOf(
                SkillDef(1, "Cabikan Purba", ElementType.PHYSICAL, 1.7f, 2.2f, 2.6f, description = "Rentetan cakar super cepat."),
                SkillDef(2, "Terjangan Ganas", ElementType.PHYSICAL, 1.9f, 3.6f, 2.9f, isLauncher = true, description = "Menerkam lawan ke angkasa."),
                SkillDef(3, "Hentakan Rimba", ElementType.PHYSICAL, 2.1f, 4.8f, 3.0f, isGuardBreak = true, description = "Menghancurkan perisai lawan.")
            ),
            ultimate = UltimateDef(
                "Amukan Buas Purba",
                ElementType.FIRE,
                4.9f,
                9,
                CameraUltimateStyle.BEAST_FRENZY,
                "TIDAK ADA YANG SELAMAT DARI BURUAN INI!",
                "Transformasi buas raksasa dengan serangan cakar meteor."
            ),
            lore = "Leluhur seluruh ras Buas yang tertidur di jantung Hutan Purba.",
            isBossOnly = true
        ),
        FighterDef(
            id = "boss_divine_guardian",
            name = "Penjaga Ilahi Solarius",
            title = "BOS · Divine Guardian",
            race = Race.ANGEL,
            rarity = Rarity.DIVINE,
            baseHp = 3200,
            baseAttack = 188,
            baseDefense = 158,
            baseSpeed = 124,
            baseCrit = 0.25f,
            visual = VisualProfile3D(
                skinColor = 0xFFFEF3C7,
                primaryColor = 0xFFF8FAFC,
                secondaryColor = 0xFFD97706,
                accentColor = 0xFF00E5FF,
                hairColor = 0xFFFDE047,
                auraColor = 0xFFFDE047,
                weaponStyle = WeaponStyle.LIGHT_SPEAR,
                wingStyle = WingStyle.ANGEL,
                hornStyle = HornStyle.HALO_CROWN,
                hasTail = false,
                heightScale = 1.24f,
                bulkScale = 1.18f,
                bodyArchetype = BodyArchetype.FEMALE_AGILE,
                outfitStyle = OutfitStyle.ROYAL_ARMOR,
                hairStyle = HairStyle3D.HIGH_PONYTAIL
            ),
            voice = VoiceProfile(0.78f, 0.7f, "Ujian kesucian dimulai!", "Hanya yang layak yang boleh melintas.", "Engkau memang layak mewarisi cahaya..."),
            skills = listOf(
                SkillDef(1, "Tombak Surya", ElementType.LIGHT, 1.8f, 2.4f, 3.1f, description = "Serangan tombak cahaya suci."),
                SkillDef(2, "Pilar Fajar", ElementType.LIGHT, 2.0f, 3.9f, 2.8f, isLauncher = true, description = "Sinar suci melambungkan musuh."),
                SkillDef(3, "Hukum Langit", ElementType.LIGHT, 2.2f, 5.0f, 3.2f, isGuardBreak = true, description = "Ledakan cahaya pemecah guard.")
            ),
            ultimate = UltimateDef(
                "Supernova Keadilan Ilahi",
                ElementType.LIGHT,
                5.6f,
                8,
                CameraUltimateStyle.HEAVEN_JUDGMENT,
                "Bersiaplah menghadapi penghakiman mutlak!",
                "Mengumpulkan energi matahari menjadi tombak cahaya kolosal."
            ),
            lore = "Malaikat agung penjaga gerbang Pulau Langit dan Dimensi Ilahi.",
            isBossOnly = true
        ),
        FighterDef(
            id = "boss_void_destroyer",
            name = "Penghancur Kehampaan",
            title = "BOS AKHIR · Void Destroyer",
            race = Race.SPIRIT,
            rarity = Rarity.SECRET,
            baseHp = 3600,
            baseAttack = 205,
            baseDefense = 160,
            baseSpeed = 132,
            baseCrit = 0.30f,
            visual = VisualProfile3D(
                skinColor = 0xFF1E1B4B,
                primaryColor = 0xFF090B12,
                secondaryColor = 0xFF4C1D95,
                accentColor = 0xFFE879F9,
                hairColor = 0xFF00E5FF,
                auraColor = 0xFFE879F9,
                weaponStyle = WeaponStyle.SPIRIT_ORB,
                wingStyle = WingStyle.SPIRIT_WISPS,
                hornStyle = HornStyle.DRAGON_SWEEP,
                hasTail = true,
                heightScale = 1.28f,
                bulkScale = 1.24f,
                bodyArchetype = BodyArchetype.COLOSSUS_MONSTER,
                outfitStyle = OutfitStyle.HOODED_CLOAK,
                hairStyle = HairStyle3D.CYBER_CREST
            ),
            voice = VoiceProfile(0.58f, 0.92f, "Semua eksistensi akan kembali hampa!", "Tak ada harapan di dimensi akhir.", "Cahaya persatuan ras... mengalahkanku?!"),
            skills = listOf(
                SkillDef(1, "Bilah Kehampaan", ElementType.VOID, 1.9f, 2.3f, 3.3f, description = "Robekan ruang yang menghantam cepat."),
                SkillDef(2, "Singularitas", ElementType.VOID, 2.15f, 3.8f, 3.0f, isLauncher = true, description = "Pusaran gravitasi pelontar."),
                SkillDef(3, "Runtuhnya Ruang", ElementType.VOID, 2.4f, 4.9f, 3.3f, isGuardBreak = true, description = "Gelombang kejut penghancur blok.")
            ),
            ultimate = UltimateDef(
                "Kehancuran Dimensi Akhir",
                ElementType.VOID,
                6.0f,
                10,
                CameraUltimateStyle.VOID_COLLAPSE,
                "SEGALANYA LENYAP DALAM KEHAMPAAN!",
                "Meruntuhkan realitas di sekitar lawan dalam ledakan bintang gelap raksasa."
            ),
            lore = "Ancaman kosmik pamungkas yang memaksa kedelapan ras bersatu.",
            isBossOnly = true
        )
    )

    @Volatile
    var fighters: List<FighterDef> = baseFighters
        private set

    val allCharacters: List<FighterDef>
        get() = fighters + bosses

    fun findFighter(id: String): FighterDef =
        allCharacters.firstOrNull { it.id == id } ?: fighters.first()

    @Synchronized
    fun registerPackFighters(packId: String, packFighters: List<FighterDef>) {
        if (packFighters.isEmpty()) return
        downloadedPacks[packId] = packFighters
        rebuildFightersList()
    }

    @Synchronized
    fun unregisterPackFighters(packId: String) {
        if (downloadedPacks.remove(packId) != null) {
            rebuildFightersList()
        }
    }

    @Synchronized
    fun clearDownloadedPacks() {
        if (downloadedPacks.isNotEmpty()) {
            downloadedPacks.clear()
            rebuildFightersList()
        }
    }

    private fun rebuildFightersList() {
        val baseIds = baseFighters.map { it.id }.toSet()
        val merged = baseFighters.toMutableList()
        val seen = baseIds.toMutableSet()
        downloadedPacks.values.forEach { packList ->
            packList.forEach { f ->
                if (seen.add(f.id)) {
                    merged.add(f)
                }
            }
        }
        fighters = merged
        _catalogVersion.value++
    }

    // 10 Distinct 3D Arenas
    val arenas: List<ArenaDef> = listOf(
        ArenaDef(
            "arena_dragon_temple", "Kuil Naga", "Puncak Api Purba",
            ArenaThemeType.DRAGON_TEMPLE,
            0xFF7C1D14, 0xFFEA580C, 0xFF3F2B24, 0xFFFF7A18, 0xFF7C2D12, 0xFFFF5722,
            "Epic Fantasy Rock", "Angin pegunungan, derak api obor, & raungan naga jauh"
        ),
        ArenaDef(
            "arena_demon_castle", "Kastil Iblis", "Tahta Malam Abadi",
            ArenaThemeType.DEMON_CASTLE,
            0xFF2E1065, 0xFF9333EA, 0xFF251A36, 0xFFFF3358, 0xFF4C1D95, 0xFFC084FC,
            "Dark Orchestral Metal", "Angin gelap & gema lonceng misterius"
        ),
        ArenaDef(
            "arena_sky_island", "Pulau Langit", "Gerbang Awan Suci",
            ArenaThemeType.SKY_ISLAND,
            0xFF0284C7, 0xFFE0F2FE, 0xFFF1F5F9, 0xFFFACC15, 0xFFCBD5E1, 0xFFFDE047,
            "Celestial Orchestral", "Hembusan angin langit tinggi & gemerincing cahaya"
        ),
        ArenaDef(
            "arena_cyber_city", "Kota Siber", "Distrik Neon 2099",
            ArenaThemeType.CYBER_CITY,
            0xFF0C234B, 0xFF0891B2, 0xFF172554, 0xFF00E5FF, 0xFF1E3A8A, 0xFF22D3EE,
            "Cyberpunk Electronic", "Dengung mesin hover & lalu lintas futuristik"
        ),
        ArenaDef(
            "arena_ancient_forest", "Hutan Purba", "Kuil Pohon Dunia",
            ArenaThemeType.ANCIENT_FOREST,
            0xFF065F46, 0xFF4ADE80, 0xFF1E3A2F, 0xFF86EFAC, 0xFF5C4033, 0xFF22C55E,
            "Mystic Folk Action", "Kicau burung purba & desiran dedaunan"
        ),
        ArenaDef(
            "arena_volcano", "Arena Vulkano", "Kawah Magma",
            ArenaThemeType.VOLCANO_ARENA,
            0xFF5C110A, 0xFFF97316, 0xFF292524, 0xFFFB923C, 0xFF44403C, 0xFFEF4444,
            "Heavy Anime Rock", "Gemuruh kawah & letupan lava panas"
        ),
        ArenaDef(
            "arena_ice_palace", "Istana Es", "Aula Kristal Beku",
            ArenaThemeType.ICE_PALACE,
            0xFF0369A1, 0xFFBAE6FD, 0xFF0E7490, 0xFFE0F2FE, 0xFF38BDF8, 0xFF7DD3FC,
            "Crystalline Synth", "Angin dingin menusuk & retakan kristal es"
        ),
        ArenaDef(
            "arena_coliseum", "Koloseum", "Gelanggang Para Juara",
            ArenaThemeType.COLISEUM,
            0xFF3730A3, 0xFFF59E0B, 0xFF57534E, 0xFFFFB800, 0xFFA8A29E, 0xFFFBBF24,
            "Heroic Arena Rock", "Sorak penonton koloseum & angin malam"
        ),
        ArenaDef(
            "arena_spirit_world", "Dunia Roh", "Lautan Lampion Astral",
            ArenaThemeType.SPIRIT_WORLD,
            0xFF4C1D95, 0xFFE879F9, 0xFF2E1065, 0xFFF0ABFC, 0xFF6D28D9, 0xFFD8B4FE,
            "Ethereal Action", "Bisikan roh & denting lonceng astral"
        ),
        ArenaDef(
            "arena_final_dimension", "Dimensi Akhir", "Retakan Realitas",
            ArenaThemeType.FINAL_DIMENSION,
            0xFF1E1B4B, 0xFF7C3AED, 0xFF171336, 0xFFFF3358, 0xFF312E81, 0xFFE879F9,
            "Final Boss Symphonic", "Getaran ruang hampa & badai kosmik"
        )
    )

    fun findArena(id: String): ArenaDef =
        arenas.firstOrNull { it.id == id } ?: arenas.first()

    val shopItems: List<ShopItemDef> = listOf(
        ShopItemDef("skin_ren_crimson", "Skin Samurai Merah", ShopCategory.SKIN, "Kostum tempur klan merah untuk Ren Hayato", CurrencyType.GOLD, 2500, "ren_hayato", 0xFFDC2626, 0xFFFF3358),
        ShopItemDef("skin_ignis_blue", "Skin Naga Api Biru", ShopCategory.SKIN, "Sisik naga api biru bersuhu tinggi untuk Ignis Draco", CurrencyType.GEMS, 180, "ignis_draco", 0xFF0284C7, 0xFF00E5FF),
        ShopItemDef("skin_zero_gold", "Skin Prototipe Emas", ShopCategory.SKIN, "Lapisan armor titanium emas untuk Kurogane Zero", CurrencyType.GEMS, 220, "kurogane_zero", 0xFFD97706, 0xFFFDE047),
        ShopItemDef("costume_cyber_jacket", "Jaket Neon Jalanan", ShopCategory.COSTUME, "Kostum gaya modern beraksen siber", CurrencyType.GOLD, 1800, null, 0xFF0EA5E9, null),
        ShopItemDef("costume_royal_cloak", "Jubah Bangsawan Ras", ShopCategory.COSTUME, "Jubah kehormatan turnamen antar ras", CurrencyType.GOLD, 3200, null, 0xFF7C3AED, null),
        ShopItemDef("weapon_obsidian_katana", "Bilah Obsidian", ShopCategory.WEAPON, "Tampilan senjata hitam legam dengan tepi neon", CurrencyType.GOLD, 2200),
        ShopItemDef("weapon_solar_spear", "Tombak Matahari", ShopCategory.WEAPON, "Senjata berkilau cahaya keemasan", CurrencyType.GEMS, 150),
        ShopItemDef("victory_meteor_pose", "Pose Kemenangan Meteor", ShopCategory.VICTORY_ANIM, "Animasi berputar dramatis dengan ledakan partikel", CurrencyType.GOLD, 1500),
        ShopItemDef("victory_throne_pose", "Pose Takhta Juara", ShopCategory.VICTORY_ANIM, "Animasi kemenangan aura penuh wibawa", CurrencyType.GEMS, 140),
        ShopItemDef("fx_crimson_lightning", "Efek Petir Merah", ShopCategory.SPECIAL_EFFECT, "Memancarkan kilatan petir merah pada setiap kombo", CurrencyType.GEMS, 160),
        ShopItemDef("fx_sakura_spirit", "Efek Kelopak Astral", ShopCategory.SPECIAL_EFFECT, "Partikel bercahaya saat melakukan Dash & Guard", CurrencyType.GOLD, 2000),
        ShopItemDef("emote_bow", "Emote Hormat Pendekar", ShopCategory.EMOTE, "Ekspresi hormat sebelum bertarung", CurrencyType.GOLD, 800),
        ShopItemDef("emote_taunt", "Emote Tantangan Juara", ShopCategory.EMOTE, "Ekspresi menantang lawan di arena", CurrencyType.GOLD, 1000),
        ShopItemDef("theme_eclipse", "Tema Arena Gerhana", ShopCategory.ARENA_THEME, "Menambahkan pendar gerhana ekstra di seluruh arena", CurrencyType.GEMS, 200)
    )

    val storyChapters: List<StoryChapterDef> = listOf(
        StoryChapterDef(
            "ch_1", 1, "Bab 1: Kebangkitan di Koloseum", "arena_coliseum",
            "ren_hayato", "fenrir_fang", AiDifficulty.EASY, false,
            listOf(
                "Ren Hayato" to "Kabar tentang retaknya batas antar ras telah sampai ke timur. Aku harus menguji kekuatanku!",
                "Fenrir Fang" to "Heh, manusia biasa berani menantang klan Serigala Perak? Tunjukkan taringmu!"
            ),
            listOf(
                "Fenrir Fang" to "Cukup cepat untuk manusia! Sepertinya ancaman di Hutan Purba memang nyata.",
                "Ren Hayato" to "Ayo bersatu sebelum sesuatu yang lebih gelap terbangun."
            ),
            1200, 80
        ),
        StoryChapterDef(
            "ch_2", 2, "Bab 2: Penjaga Hutan Purba", "arena_ancient_forest",
            "fenrir_fang", "boss_ancient_beast", AiDifficulty.NORMAL, true,
            listOf(
                "Fenrir Fang" to "Aura di Hutan Purba bergetar... Leluhur ras Buas telah bangkit karena energi gelap!",
                "Buas Purba Fenriria" to "RAAAGH! Hanya yang kuat yang berhak menginjak hutan suci ini!"
            ),
            listOf(
                "Buas Purba Fenriria" to "Auuu... kabut gelap di kepalaku memudar. Pergilah ke Kota Siber!",
                "Fenrir Fang" to "Kami akan menghentikan sumber kekacauan ini!"
            ),
            2000, 140
        ),
        StoryChapterDef(
            "ch_3", 3, "Bab 3: Sinyal Overdrive Kota Siber", "arena_cyber_city",
            "kurogane_zero", "byakko_tora", AiDifficulty.NORMAL, false,
            listOf(
                "Kurogane Zero" to "Anomali dimensi terdeteksi pada sektor pusat. Bersihkan jalan!",
                "Byakko Tora" to "Petirku merasakan aliran energi asing dari menara utara!"
            ),
            listOf(
                "Byakko Tora" to "Reaktor kotamu diretas oleh energi Kastil Iblis!",
                "Kurogane Zero" to "Koordinat terkonfirmasi. Menuju Kuil Naga dan Kastil Iblis."
            ),
            1800, 120
        ),
        StoryChapterDef(
            "ch_4", 4, "Bab 4: Tahta Api Kuil Naga", "arena_dragon_temple",
            "ignis_draco", "boss_king_dragons", AiDifficulty.HARD, true,
            listOf(
                "Ignis Draco" to "Yang Mulia Raja Naga! Api kehampaan meracuni gunung suci kita!",
                "Raja Naga Bahamut" to "Buktikan bahwa darah naga di tubuhmu layak memimpin barisan depan!"
            ),
            listOf(
                "Raja Naga Bahamut" to "Api sejati bersinar terang. Klan Naga mendukung aliansi delapan ras!",
                "Ignis Draco" to "Sekarang saatnya menyerbu Kastil Iblis!"
            ),
            2600, 180
        ),
        StoryChapterDef(
            "ch_5", 5, "Bab 5: Gerhana Kastil Iblis", "arena_demon_castle",
            "seraphina_lux", "boss_demon_emperor", AiDifficulty.HARD, true,
            listOf(
                "Seraphina Lux" to "Azazel! Hentikan pembukaan gerbang dimensi sebelum terlambat!",
                "Kaisar Iblis Azazel" to "Terlambat, malaikat! Lihatlah langit yang mulai retak!"
            ),
            listOf(
                "Kaisar Iblis Azazel" to "Cih... bahkan kekuatanku bukan tandingan entitas di balik retakan itu. Pergilah ke Dimensi Akhir!",
                "Seraphina Lux" to "Seluruh pejuang delapan ras, bersatulah!"
            ),
            3200, 240
        ),
        StoryChapterDef(
            "ch_6", 6, "Bab 6: Takdir Dimensi Akhir", "arena_final_dimension",
            "void_astrea", "boss_void_destroyer", AiDifficulty.EXPERT, true,
            listOf(
                "Astrea Kage" to "Ini adalah puncak segala pertarungan. Seluruh kekuatan ras menyatu di sini!",
                "Penghancur Kehampaan" to "SEGALA DUNIA AKAN LENYAP BERSAMA CAHAYA TERAKHIR!"
            ),
            listOf(
                "Penghancur Kehampaan" to "Mustahil... tekad delapan ras menembus kehampaan abadi...",
                "Astrea Kage" to "Kedamaian telah kembali, namun legenda pertarungan kita akan terus abadi."
            ),
            5000, 400
        )
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("ach_first_win", "Kemenangan Pertama", "Menangkan 1 pertarungan di mode apa saja", 1, 800, 50),
        AchievementDef("ach_combo_10", "Ahli Kombo", "Capai minimal 10 hit kombo dalam satu rangkaian", 1, 1000, 75),
        AchievementDef("ach_ultimate_hit", "Seni Pamungkas", "Daratkan serangan Ultimate pada lawan", 3, 1200, 90),
        AchievementDef("ach_arcade_clear", "Penakluk Arcade", "Selesaikan seluruh 8 pertarungan mode Arcade", 1, 3000, 200),
        AchievementDef("ach_boss_slayer", "Pemburu Bos", "Kalahkan 3 Bos multi-fase", 3, 2500, 180),
        AchievementDef("ach_collector", "Kolektor Ras", "Kumpulkan 6 karakter berbeda melalui Gacha", 6, 2000, 150)
    )
}
