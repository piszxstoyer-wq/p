package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.AudioSettingsState
import com.example.model.GraphicsQuality
import com.example.model.HairStyle3D
import com.example.model.OutfitStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.settingsDataStore by preferencesDataStore(name = "anime_clash_settings")

data class AdminModFlags(
    val godMode: Boolean = false,
    val unlimitedUlt: Boolean = false,
    val oneHitKo: Boolean = false,
    val unlimitedCurrency: Boolean = false,
    val unlockAllCharacters: Boolean = false
)

data class FighterWardrobeOverride(
    val outfitStyle: OutfitStyle? = null,
    val hairStyle: HairStyle3D? = null
)

data class AppSettingsData(
    val audio: AudioSettingsState = AudioSettingsState(),
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val hasSeenIntroOnce: Boolean = false,
    val loggedInUsernameKey: String? = null,
    val adminFlags: AdminModFlags = AdminModFlags(),
    val wardrobeOverrides: Map<String, FighterWardrobeOverride> = emptyMap()
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val VOICE_VOL = floatPreferencesKey("voice_vol")
        val ENV_VOL = floatPreferencesKey("env_vol")
        val UI_VOL = floatPreferencesKey("ui_vol")
        val MUTED = booleanPreferencesKey("muted")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val SEEN_INTRO = booleanPreferencesKey("seen_intro")
        val LOGGED_IN_USER = stringPreferencesKey("logged_in_user")
        val ADMIN_GOD_MODE = booleanPreferencesKey("admin_god_mode")
        val ADMIN_UNLIMITED_ULT = booleanPreferencesKey("admin_unlimited_ult")
        val ADMIN_ONE_HIT = booleanPreferencesKey("admin_one_hit")
        val ADMIN_UNLIMITED_MONEY = booleanPreferencesKey("admin_unlimited_money")
        val ADMIN_UNLOCK_ALL = booleanPreferencesKey("admin_unlock_all")
        val WARDROBE_OVERRIDES = stringPreferencesKey("wardrobe_overrides_json")
    }

    val settingsFlow: Flow<AppSettingsData> = context.settingsDataStore.data.map { prefs ->
        AppSettingsData(
            audio = AudioSettingsState(
                masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
                musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.72f,
                sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
                voiceVolume = prefs[Keys.VOICE_VOL] ?: 0.85f,
                environmentVolume = prefs[Keys.ENV_VOL] ?: 0.65f,
                uiVolume = prefs[Keys.UI_VOL] ?: 0.80f,
                muted = prefs[Keys.MUTED] ?: false
            ),
            graphicsQuality = prefs[Keys.GRAPHICS]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.HIGH,
            targetFps = prefs[Keys.TARGET_FPS] ?: 60,
            hasSeenIntroOnce = prefs[Keys.SEEN_INTRO] ?: false,
            loggedInUsernameKey = prefs[Keys.LOGGED_IN_USER],
            adminFlags = AdminModFlags(
                godMode = prefs[Keys.ADMIN_GOD_MODE] ?: false,
                unlimitedUlt = prefs[Keys.ADMIN_UNLIMITED_ULT] ?: false,
                oneHitKo = prefs[Keys.ADMIN_ONE_HIT] ?: false,
                unlimitedCurrency = prefs[Keys.ADMIN_UNLIMITED_MONEY] ?: false,
                unlockAllCharacters = prefs[Keys.ADMIN_UNLOCK_ALL] ?: false
            ),
            wardrobeOverrides = parseWardrobeJson(prefs[Keys.WARDROBE_OVERRIDES])
        )
    }

    private fun parseWardrobeJson(raw: String?): Map<String, FighterWardrobeOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, FighterWardrobeOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.optJSONObject(id) ?: continue
                val outfit = obj.optString("outfit").takeIf { it.isNotBlank() }?.let {
                    runCatching { OutfitStyle.valueOf(it) }.getOrNull()
                }
                val hair = obj.optString("hair").takeIf { it.isNotBlank() }?.let {
                    runCatching { HairStyle3D.valueOf(it) }.getOrNull()
                }
                if (outfit != null || hair != null) {
                    result[id] = FighterWardrobeOverride(outfit, hair)
                }
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    suspend fun updateAudio(audio: AudioSettingsState) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MASTER_VOL] = audio.masterVolume
            prefs[Keys.MUSIC_VOL] = audio.musicVolume
            prefs[Keys.SFX_VOL] = audio.sfxVolume
            prefs[Keys.VOICE_VOL] = audio.voiceVolume
            prefs[Keys.ENV_VOL] = audio.environmentVolume
            prefs[Keys.UI_VOL] = audio.uiVolume
            prefs[Keys.MUTED] = audio.muted
        }
    }

    suspend fun updateGraphics(quality: GraphicsQuality, fps: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS] = quality.name
            prefs[Keys.TARGET_FPS] = fps
        }
    }

    suspend fun markIntroSeen() {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SEEN_INTRO] = true
        }
    }

    suspend fun setLoggedInUser(usernameKey: String?) {
        context.settingsDataStore.edit { prefs ->
            if (usernameKey == null) prefs.remove(Keys.LOGGED_IN_USER)
            else prefs[Keys.LOGGED_IN_USER] = usernameKey
        }
    }

    suspend fun updateAdminFlags(flags: AdminModFlags) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ADMIN_GOD_MODE] = flags.godMode
            prefs[Keys.ADMIN_UNLIMITED_ULT] = flags.unlimitedUlt
            prefs[Keys.ADMIN_ONE_HIT] = flags.oneHitKo
            prefs[Keys.ADMIN_UNLIMITED_MONEY] = flags.unlimitedCurrency
            prefs[Keys.ADMIN_UNLOCK_ALL] = flags.unlockAllCharacters
        }
    }

    suspend fun setFighterWardrobe(fighterId: String, outfit: OutfitStyle?, hair: HairStyle3D?) {
        context.settingsDataStore.edit { prefs ->
            val current = parseWardrobeJson(prefs[Keys.WARDROBE_OVERRIDES]).toMutableMap()
            if (outfit == null && hair == null) {
                current.remove(fighterId)
            } else {
                current[fighterId] = FighterWardrobeOverride(outfit, hair)
            }
            val root = JSONObject()
            current.forEach { (id, ov) ->
                val obj = JSONObject()
                ov.outfitStyle?.let { obj.put("outfit", it.name) }
                ov.hairStyle?.let { obj.put("hair", it.name) }
                root.put(id, obj)
            }
            prefs[Keys.WARDROBE_OVERRIDES] = root.toString()
        }
    }
}
