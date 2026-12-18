package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val usernameKey: String,
    val displayUsername: String,
    val passwordHash: String,
    val isAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "player_wallet")
data class PlayerWalletEntity(
    @PrimaryKey val id: Int = 1,
    val gold: Int = 6000,
    val gems: Int = 640,
    val premiumCrystals: Int = 3,
    val selectedFighterId: String = "ren_hayato",
    val selectedArenaId: String = "arena_dragon_temple",
    val arcadeBestStage: Int = 0,
    val survivalBestWins: Int = 0,
    val lastDailyClaimDay: Long = 0L,
    val dailyStreak: Int = 0
)

@Entity(tableName = "owned_fighters")
data class OwnedFighterEntity(
    @PrimaryKey val fighterId: String,
    val copies: Int = 1,
    val level: Int = 1,
    val exp: Int = 0,
    val skillLevel: Int = 1,
    val ultimateLevel: Int = 1,
    val awakening: Int = 0,
    val evolution: Int = 0,
    val mastery: Int = 0,
    val equipmentLevel: Int = 1,
    val equippedSkinItemId: String? = null
)

@Entity(tableName = "shop_inventory")
data class ShopInventoryEntity(
    @PrimaryKey val itemId: String,
    val unlocked: Boolean = true,
    val equipped: Boolean = false
)

@Entity(tableName = "gacha_history")
data class GachaHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bannerId: String,
    val fighterId: String,
    val rarityName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "gacha_pity")
data class GachaPityEntity(
    @PrimaryKey val bannerId: String,
    val pityCount: Int = 0
)

@Entity(tableName = "story_progress")
data class StoryProgressEntity(
    @PrimaryKey val chapterId: String,
    val completed: Boolean = false
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val achievementId: String,
    val progress: Int = 0,
    val claimed: Boolean = false
)

@Dao
interface GameDao {
    @Query("SELECT * FROM user_accounts WHERE usernameKey = :key")
    suspend fun getUserByKey(key: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserAccountEntity)

    @Query("SELECT * FROM player_wallet WHERE id = 1")
    fun observeWallet(): Flow<PlayerWalletEntity?>

    @Query("SELECT * FROM player_wallet WHERE id = 1")
    suspend fun getWalletOnce(): PlayerWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: PlayerWalletEntity)

    @Query("SELECT * FROM owned_fighters")
    fun observeOwnedFighters(): Flow<List<OwnedFighterEntity>>

    @Query("SELECT * FROM owned_fighters WHERE fighterId = :id")
    suspend fun getOwnedFighterOnce(id: String): OwnedFighterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnedFighter(fighter: OwnedFighterEntity)

    @Query("SELECT * FROM shop_inventory")
    fun observeShopInventory(): Flow<List<ShopInventoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopItem(item: ShopInventoryEntity)

    @Query("SELECT * FROM gacha_history ORDER BY timestamp DESC LIMIT 40")
    fun observeGachaHistory(): Flow<List<GachaHistoryEntity>>

    @Insert
    suspend fun insertGachaHistory(entry: GachaHistoryEntity)

    @Query("SELECT * FROM gacha_pity")
    fun observePity(): Flow<List<GachaPityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPity(pity: GachaPityEntity)

    @Query("SELECT * FROM story_progress")
    fun observeStoryProgress(): Flow<List<StoryProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStoryProgress(progress: StoryProgressEntity)

    @Query("SELECT * FROM achievement_progress")
    fun observeAchievements(): Flow<List<AchievementProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(progress: AchievementProgressEntity)
}

@Database(
    entities = [
        UserAccountEntity::class,
        PlayerWalletEntity::class,
        OwnedFighterEntity::class,
        ShopInventoryEntity::class,
        GachaHistoryEntity::class,
        GachaPityEntity::class,
        StoryProgressEntity::class,
        AchievementProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "anime_clash_db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
