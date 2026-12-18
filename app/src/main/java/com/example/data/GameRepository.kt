package com.example.data

import com.example.model.*
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import kotlin.random.Random

class GameRepository(private val dao: GameDao) {

    val walletFlow: Flow<PlayerWalletEntity?> = dao.observeWallet()
    val ownedFightersFlow: Flow<List<OwnedFighterEntity>> = dao.observeOwnedFighters()
    val shopInventoryFlow: Flow<List<ShopInventoryEntity>> = dao.observeShopInventory()
    val gachaHistoryFlow: Flow<List<GachaHistoryEntity>> = dao.observeGachaHistory()
    val pityFlow: Flow<List<GachaPityEntity>> = dao.observePity()
    val storyProgressFlow: Flow<List<StoryProgressEntity>> = dao.observeStoryProgress()
    val achievementsFlow: Flow<List<AchievementProgressEntity>> = dao.observeAchievements()

    private fun hashPassword(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("anime_clash_salt:$raw".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun ensureInitialized() {
        if (dao.getWalletOnce() == null) {
            dao.upsertWallet(PlayerWalletEntity())
        }
        val starters = listOf("ren_hayato", "fenrir_fang", "nova_prime")
        for (id in starters) {
            if (dao.getOwnedFighterOnce(id) == null) {
                dao.upsertOwnedFighter(OwnedFighterEntity(fighterId = id))
            }
        }
        // Seed Admin account: username Apis, password Apis123
        if (dao.getUserByKey("apis") == null) {
            dao.upsertUser(
                UserAccountEntity(
                    usernameKey = "apis",
                    displayUsername = "Apis",
                    passwordHash = hashPassword("Apis123"),
                    isAdmin = true
                )
            )
        }
    }

    suspend fun unlockDownloadedFighters(fighterIds: List<String>) {
        for (id in fighterIds) {
            if (dao.getOwnedFighterOnce(id) == null) {
                dao.upsertOwnedFighter(OwnedFighterEntity(fighterId = id))
            }
        }
    }

    suspend fun getUserByKey(usernameKey: String): UserAccountEntity? =
        dao.getUserByKey(usernameKey.trim().lowercase())

    suspend fun login(username: String, password: String): Result<UserAccountEntity> {
        val trimmedUser = username.trim()
        if (trimmedUser.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama pengguna dan kata sandi wajib diisi!"))
        }
        val key = trimmedUser.lowercase()
        val user = dao.getUserByKey(key)
            ?: return Result.failure(IllegalArgumentException("Akun '$trimmedUser' belum terdaftar."))
        if (user.passwordHash != hashPassword(password)) {
            return Result.failure(IllegalArgumentException("Kata sandi salah!"))
        }
        return Result.success(user)
    }

    suspend fun register(username: String, password: String): Result<UserAccountEntity> {
        val trimmedUser = username.trim()
        if (trimmedUser.length < 3) {
            return Result.failure(IllegalArgumentException("Nama pengguna minimal 3 karakter!"))
        }
        if (password.length < 4) {
            return Result.failure(IllegalArgumentException("Kata sandi minimal 4 karakter!"))
        }
        val key = trimmedUser.lowercase()
        if (dao.getUserByKey(key) != null) {
            return Result.failure(IllegalArgumentException("Nama pengguna '$trimmedUser' sudah digunakan!"))
        }
        val newUser = UserAccountEntity(
            usernameKey = key,
            displayUsername = trimmedUser,
            passwordHash = hashPassword(password),
            isAdmin = false
        )
        dao.upsertUser(newUser)
        return Result.success(newUser)
    }

    suspend fun selectFighterAndArena(fighterId: String, arenaId: String) {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        dao.upsertWallet(w.copy(selectedFighterId = fighterId, selectedArenaId = arenaId))
    }

    suspend fun addRewards(gold: Int, gems: Int, crystals: Int = 0) {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        dao.upsertWallet(
            w.copy(
                gold = w.gold + gold,
                gems = w.gems + gems,
                premiumCrystals = w.premiumCrystals + crystals
            )
        )
    }

    suspend fun grantFighterExp(fighterId: String, expGain: Int) {
        val owned = dao.getOwnedFighterOnce(fighterId) ?: return
        var newExp = owned.exp + expGain
        var newLvl = owned.level
        while (newExp >= newLvl * 100 && newLvl < 100) {
            newExp -= newLvl * 100
            newLvl++
        }
        dao.upsertOwnedFighter(owned.copy(level = newLvl, exp = newExp))
    }

    suspend fun upgradeFighterStat(
        fighterId: String,
        type: String,
        unlimitedCurrency: Boolean = false,
        unlockAllChars: Boolean = false
    ): Result<String> {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        var owned = dao.getOwnedFighterOnce(fighterId)
        if (owned == null) {
            if (unlockAllChars) {
                owned = OwnedFighterEntity(fighterId = fighterId)
                dao.upsertOwnedFighter(owned)
            } else {
                return Result.failure(IllegalStateException("Karakter belum dimiliki"))
            }
        }

        return when (type) {
            "LEVEL" -> {
                val cost = owned.level * 180
                if (!unlimitedCurrency && w.gold < cost) return Result.failure(IllegalStateException("Emas tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gold = w.gold - cost))
                dao.upsertOwnedFighter(owned.copy(level = (owned.level + 1).coerceAtMost(100)))
                Result.success("Level meningkat ke ${owned.level + 1}!")
            }
            "SKILL" -> {
                val cost = owned.skillLevel * 260
                if (!unlimitedCurrency && w.gold < cost) return Result.failure(IllegalStateException("Emas tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gold = w.gold - cost))
                dao.upsertOwnedFighter(owned.copy(skillLevel = (owned.skillLevel + 1).coerceAtMost(20)))
                Result.success("Level Jurus meningkat!")
            }
            "ULTIMATE" -> {
                val cost = owned.ultimateLevel * 40
                if (!unlimitedCurrency && w.gems < cost) return Result.failure(IllegalStateException("Permata tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gems = w.gems - cost))
                dao.upsertOwnedFighter(owned.copy(ultimateLevel = (owned.ultimateLevel + 1).coerceAtMost(15)))
                Result.success("Level Pamungkas meningkat!")
            }
            "AWAKENING" -> {
                if (!unlimitedCurrency && owned.copies < 2 && w.gems < 120) {
                    return Result.failure(IllegalStateException("Butuh duplikat atau 120 Permata"))
                }
                if (owned.copies >= 2) {
                    dao.upsertOwnedFighter(owned.copy(copies = owned.copies - 1, awakening = owned.awakening + 1))
                } else {
                    if (!unlimitedCurrency) dao.upsertWallet(w.copy(gems = w.gems - 120))
                    dao.upsertOwnedFighter(owned.copy(awakening = owned.awakening + 1))
                }
                Result.success("Kebangkitan Bintang ${owned.awakening + 1} berhasil!")
            }
            "EVOLUTION" -> {
                val cost = 600 + owned.evolution * 450
                if (!unlimitedCurrency && w.gold < cost) return Result.failure(IllegalStateException("Emas tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gold = w.gold - cost))
                dao.upsertOwnedFighter(owned.copy(evolution = (owned.evolution + 1).coerceAtMost(5)))
                Result.success("Evolusi Tahap ${owned.evolution + 1} tercapai!")
            }
            "MASTERY" -> {
                val cost = 350 + owned.mastery * 250
                if (!unlimitedCurrency && w.gold < cost) return Result.failure(IllegalStateException("Emas tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gold = w.gold - cost))
                dao.upsertOwnedFighter(owned.copy(mastery = (owned.mastery + 1).coerceAtMost(10)))
                Result.success("Penguasaan Teknik +1!")
            }
            else -> {
                val cost = 300 + owned.equipmentLevel * 200
                if (!unlimitedCurrency && w.gold < cost) return Result.failure(IllegalStateException("Emas tidak cukup ($cost)"))
                if (!unlimitedCurrency) dao.upsertWallet(w.copy(gold = w.gold - cost))
                dao.upsertOwnedFighter(owned.copy(equipmentLevel = (owned.equipmentLevel + 1).coerceAtMost(20)))
                Result.success("Perlengkapan ditempa ke Lv.${owned.equipmentLevel + 1}!")
            }
        }
    }

    suspend fun performGachaPull(
        banner: GachaBannerType,
        count: Int,
        currentPity: Int,
        unlimitedCurrency: Boolean = false
    ): Result<Pair<List<FighterDef>, Int>> {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        val totalCost = if (count == 10) banner.tenCost else banner.singleCost

        if (!unlimitedCurrency) {
            val updatedWallet = when (banner.currencyType) {
                CurrencyType.GOLD -> {
                    if (w.gold < totalCost) return Result.failure(IllegalStateException("Emas tidak cukup!"))
                    w.copy(gold = w.gold - totalCost)
                }
                CurrencyType.GEMS -> {
                    if (w.gems < totalCost) return Result.failure(IllegalStateException("Permata tidak cukup!"))
                    w.copy(gems = w.gems - totalCost)
                }
                CurrencyType.PREMIUM_CRYSTAL -> {
                    if (w.premiumCrystals < totalCost) return Result.failure(IllegalStateException("Kristal Premium tidak cukup!"))
                    w.copy(premiumCrystals = w.premiumCrystals - totalCost)
                }
            }
            dao.upsertWallet(updatedWallet)
        }

        val pulled = mutableListOf<FighterDef>()
        var pity = currentPity
        val pool = GameCatalog.fighters

        repeat(count) {
            pity++
            val hitPity = pity >= banner.pityThreshold
            val targetRarity = if (hitPity) {
                pity = 0
                banner.minGuaranteeRarity
            } else {
                rollRarity(banner)
            }

            val candidates = pool.filter { it.rarity == targetRarity }.ifEmpty {
                pool.filter { it.rarity.ordinal >= targetRarity.ordinal }.ifEmpty { pool }
            }
            val featuredCandidates = candidates.filter { it.id in banner.featuredIds }
            val chosen = if (featuredCandidates.isNotEmpty() && Random.nextFloat() < 0.60f) {
                featuredCandidates.random()
            } else {
                candidates.random()
            }

            pulled.add(chosen)
            val existing = dao.getOwnedFighterOnce(chosen.id)
            if (existing == null) {
                dao.upsertOwnedFighter(OwnedFighterEntity(fighterId = chosen.id))
            } else {
                dao.upsertOwnedFighter(existing.copy(copies = existing.copies + 1))
            }
            dao.insertGachaHistory(
                GachaHistoryEntity(
                    bannerId = banner.id,
                    fighterId = chosen.id,
                    rarityName = chosen.rarity.displayNameId
                )
            )
        }

        dao.upsertPity(GachaPityEntity(bannerId = banner.id, pityCount = pity))
        return Result.success(pulled to pity)
    }

    private fun rollRarity(banner: GachaBannerType): Rarity {
        val r = Random.nextFloat()
        return when (banner) {
            GachaBannerType.STANDARD -> when {
                r < 0.004f -> Rarity.SECRET
                r < 0.016f -> Rarity.DIVINE
                r < 0.040f -> Rarity.MYTHICAL
                r < 0.090f -> Rarity.LEGENDARY
                r < 0.180f -> Rarity.EPIC
                r < 0.350f -> Rarity.RARE
                r < 0.600f -> Rarity.UNCOMMON
                else -> Rarity.COMMON
            }
            GachaBannerType.LIMITED -> when {
                r < 0.012f -> Rarity.SECRET
                r < 0.040f -> Rarity.DIVINE
                r < 0.100f -> Rarity.MYTHICAL
                r < 0.220f -> Rarity.LEGENDARY
                r < 0.450f -> Rarity.EPIC
                r < 0.720f -> Rarity.RARE
                else -> Rarity.UNCOMMON
            }
            GachaBannerType.LEGENDARY -> when {
                r < 0.025f -> Rarity.SECRET
                r < 0.075f -> Rarity.DIVINE
                r < 0.180f -> Rarity.MYTHICAL
                r < 0.400f -> Rarity.LEGENDARY
                r < 0.720f -> Rarity.EPIC
                else -> Rarity.RARE
            }
            GachaBannerType.SECRET -> when {
                r < 0.100f -> Rarity.SECRET
                r < 0.280f -> Rarity.DIVINE
                r < 0.560f -> Rarity.MYTHICAL
                else -> Rarity.LEGENDARY
            }
        }
    }

    suspend fun buyOrEquipShopItem(item: ShopItemDef, alreadyOwned: Boolean, unlimitedCurrency: Boolean = false): Result<String> {
        if (!alreadyOwned && !unlimitedCurrency) {
            val w = dao.getWalletOnce() ?: PlayerWalletEntity()
            val newWallet = when (item.currency) {
                CurrencyType.GOLD -> {
                    if (w.gold < item.price) return Result.failure(IllegalStateException("Emas tidak cukup"))
                    w.copy(gold = w.gold - item.price)
                }
                CurrencyType.GEMS -> {
                    if (w.gems < item.price) return Result.failure(IllegalStateException("Permata tidak cukup"))
                    w.copy(gems = w.gems - item.price)
                }
                CurrencyType.PREMIUM_CRYSTAL -> {
                    if (w.premiumCrystals < item.price) return Result.failure(IllegalStateException("Kristal tidak cukup"))
                    w.copy(premiumCrystals = w.premiumCrystals - item.price)
                }
            }
            dao.upsertWallet(newWallet)
        }
        dao.upsertShopItem(ShopInventoryEntity(itemId = item.id, unlocked = true, equipped = true))
        return Result.success(if (alreadyOwned) "${item.name} dipasang!" else "${item.name} berhasil dibeli & dipasang!")
    }

    suspend fun markStoryChapterCompleted(chapterId: String) {
        dao.upsertStoryProgress(StoryProgressEntity(chapterId, completed = true))
    }

    suspend fun updateArcadeBest(stage: Int) {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        if (stage > w.arcadeBestStage) {
            dao.upsertWallet(w.copy(arcadeBestStage = stage))
        }
    }

    suspend fun updateSurvivalBest(wins: Int) {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        if (wins > w.survivalBestWins) {
            dao.upsertWallet(w.copy(survivalBestWins = wins))
        }
    }

    suspend fun claimDailyReward(): Result<String> {
        val w = dao.getWalletOnce() ?: PlayerWalletEntity()
        val today = System.currentTimeMillis() / 86_400_000L
        if (w.lastDailyClaimDay >= today) {
            return Result.failure(IllegalStateException("Hadiah harian hari ini sudah diklaim!"))
        }
        val nextStreak = (w.dailyStreak % 7) + 1
        val goldGain = 1000 + nextStreak * 300
        val gemGain = 80 + nextStreak * 20
        val crystalGain = if (nextStreak == 7) 2 else 0
        dao.upsertWallet(
            w.copy(
                gold = w.gold + goldGain,
                gems = w.gems + gemGain,
                premiumCrystals = w.premiumCrystals + crystalGain,
                lastDailyClaimDay = today,
                dailyStreak = nextStreak
            )
        )
        return Result.success("Hari ke-$nextStreak: +$goldGain Emas, +$gemGain Permata" + if (crystalGain > 0) ", +$crystalGain Kristal!" else "!")
    }

    suspend fun incrementAchievement(id: String, delta: Int = 1) {
        val list = GameCatalog.achievements.firstOrNull { it.id == id } ?: return
        dao.upsertAchievement(AchievementProgressEntity(id, progress = delta.coerceAtMost(list.targetCount), claimed = false))
    }

    suspend fun claimAchievement(ach: AchievementDef, currentProgress: Int, alreadyClaimed: Boolean): Result<String> {
        if (alreadyClaimed) return Result.failure(IllegalStateException("Sudah diklaim"))
        if (currentProgress < ach.targetCount) return Result.failure(IllegalStateException("Belum memenuhi syarat"))
        addRewards(ach.rewardGold, ach.rewardGems)
        dao.upsertAchievement(AchievementProgressEntity(ach.id, progress = currentProgress, claimed = true))
        return Result.success("Klaim berhasil: +${ach.rewardGold} Emas & +${ach.rewardGems} Permata!")
    }
}
