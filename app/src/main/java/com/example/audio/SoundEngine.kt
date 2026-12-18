package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.example.R
import com.example.model.ArenaThemeType
import com.example.model.ElementType
import com.example.model.VoiceProfile
import com.example.model.WeaponStyle
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

class OpeningAudioPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    @Volatile private var startTimeMs: Long = 0L
    @Volatile private var isPrepared: Boolean = false
    @Volatile private var isPausedState: Boolean = false

    fun start(settings: AudioSettingsState) {
        stopAndRelease()
        try {
            val mp = MediaPlayer.create(context, R.raw.claim_the_dragons_throne)
            if (mp == null) {
                Log.w("OpeningAudioPlayer", "Failed to create MediaPlayer for claim_the_dragons_throne")
                return
            }
            mp.isLooping = false
            applyVolumeToPlayer(mp, settings)
            mp.setOnCompletionListener {
                isPrepared = false
            }
            mp.start()
            mediaPlayer = mp
            startTimeMs = System.currentTimeMillis()
            isPrepared = true
            isPausedState = false
        } catch (e: Exception) {
            Log.e("OpeningAudioPlayer", "Error starting opening MP3", e)
            stopAndRelease()
        }
    }

    fun applyVolume(settings: AudioSettingsState) {
        val mp = mediaPlayer ?: return
        try {
            applyVolumeToPlayer(mp, settings)
        } catch (_: IllegalStateException) {
        }
    }

    private fun applyVolumeToPlayer(mp: MediaPlayer, settings: AudioSettingsState) {
        val vol = if (settings.muted) 0f else (settings.masterVolume * settings.musicVolume).coerceIn(0f, 1f)
        mp.setVolume(vol, vol)
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                isPausedState = true
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun resume(settings: AudioSettingsState) {
        val mp = mediaPlayer ?: return
        try {
            applyVolumeToPlayer(mp, settings)
            if (isPausedState && !mp.isPlaying) {
                mp.start()
                isPausedState = false
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun getPositionSec(): Float {
        val mp = mediaPlayer ?: return -1f
        if (!isPrepared) return -1f
        return try {
            mp.currentPosition / 1000f
        } catch (_: IllegalStateException) {
            -1f
        }
    }

    fun stopAndRelease() {
        isPrepared = false
        isPausedState = false
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }
}

enum class MusicMood {
    OPENING,
    MAIN_MENU,
    CHAR_SELECT,
    GACHA,
    SHOP,
    BATTLE_CALM,
    BATTLE_INTENSE,
    BATTLE_LOW_HP,
    BOSS_PHASE_1,
    BOSS_PHASE_2,
    ULTIMATE_CLIMAX,
    VICTORY,
    DEFEAT
}

enum class SfxType {
    LIGHT_PUNCH,
    HEAVY_PUNCH,
    LIGHT_KICK,
    HEAVY_KICK,
    SWORD_SLASH_LIGHT,
    SWORD_SLASH_HEAVY,
    CLAW_RIP,
    HIT_IMPACT_LIGHT,
    HIT_IMPACT_HEAVY,
    HIT_IMPACT_BLADE,
    JUMP_WHOOSH,
    LAND_THUD,
    BLOCK_CLANG,
    GUARD_BREAK,
    DODGE_WHOOSH,
    WALL_IMPACT,
    KNOCKDOWN_THUD,
    SKILL_CAST,
    ULTIMATE_BURST,
    FINISHER_KO,
    UI_CLICK,
    UI_CONFIRM,
    GACHA_SUMMON
}

data class AudioSettingsState(
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.78f,
    val sfxVolume: Float = 0.92f,
    val voiceVolume: Float = 0.85f,
    val environmentVolume: Float = 0.65f,
    val uiVolume: Float = 0.80f,
    val muted: Boolean = false
)

private class ActiveSynthVoice(
    val freqStart: Float,
    val freqEnd: Float,
    var phase: Double = 0.0,
    var age: Float = 0f,
    val duration: Float,
    val gain: Float,
    val noiseMix: Float,
    val waveType: Int, // 0=sine, 1=saw, 2=square, 3=formant voice, 4=metallic ring
    val channel: Int // 0=sfx, 1=voice, 2=ui
)

class SoundEngine {
    private val sampleRate = 22050
    private var audioTrack: AudioTrack? = null
    @Volatile private var running = false
    private var thread: Thread? = null

    @Volatile var settings = AudioSettingsState()
    @Volatile var currentMood = MusicMood.OPENING
    @Volatile var currentArenaTheme = ArenaThemeType.DRAGON_TEMPLE

    private val activeVoices = mutableListOf<ActiveSynthVoice>()
    private val pendingVoices = ConcurrentLinkedQueue<ActiveSynthVoice>()

    private var musicPhase = 0.0
    private var chordPhase = 0.0
    private var bassPhase = 0.0
    private var leadPhase = 0.0
    private var kickPhase = 0.0
    private var kickEnv = 0f
    private var snareEnv = 0f
    private var hatEnv = 0f
    private var envPhase = 0.0
    private var beatTimer = 0.0
    private var stepIndex = 0
    private var smoothIntensity = 0.55f

    fun start() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (audioTrack?.state == AudioTrack.STATE_INITIALIZED) {
            audioTrack?.play()
        } else {
            audioTrack?.release()
            audioTrack = null
        }

        thread = Thread({
            val chunkSize = 512
            val buffer = ShortArray(chunkSize)
            val dt = 1.0f / sampleRate

            while (running) {
                while (pendingVoices.isNotEmpty() && activeVoices.size < 22) {
                    pendingVoices.poll()?.let { activeVoices.add(it) }
                }

                val s = settings
                val master = if (s.muted) 0f else s.masterVolume

                val targetIntensity = when (currentMood) {
                    MusicMood.OPENING -> 0.90f
                    MusicMood.MAIN_MENU -> 0.58f
                    MusicMood.CHAR_SELECT, MusicMood.GACHA, MusicMood.SHOP -> 0.65f
                    MusicMood.BATTLE_CALM -> 0.78f
                    MusicMood.BATTLE_INTENSE -> 0.92f
                    MusicMood.BATTLE_LOW_HP -> 1.0f
                    MusicMood.BOSS_PHASE_1 -> 0.92f
                    MusicMood.BOSS_PHASE_2, MusicMood.ULTIMATE_CLIMAX -> 1.0f
                    MusicMood.VICTORY, MusicMood.DEFEAT -> 0.72f
                }
                smoothIntensity += (targetIntensity - smoothIntensity) * 0.03f

                val bpm = when (currentMood) {
                    MusicMood.OPENING -> 150.0
                    MusicMood.MAIN_MENU -> 112.0
                    MusicMood.CHAR_SELECT, MusicMood.SHOP -> 118.0
                    MusicMood.GACHA -> 124.0
                    MusicMood.BATTLE_CALM -> 142.0
                    MusicMood.BATTLE_INTENSE -> 156.0
                    MusicMood.BATTLE_LOW_HP -> 168.0
                    MusicMood.BOSS_PHASE_1 -> 154.0
                    MusicMood.BOSS_PHASE_2, MusicMood.ULTIMATE_CLIMAX -> 174.0
                    MusicMood.VICTORY -> 128.0
                    MusicMood.DEFEAT -> 84.0
                }
                // Sixteenth-note steps for energetic anime rock drum groove
                val stepDur = 60.0 / bpm / 4.0

                for (i in 0 until chunkSize) {
                    beatTimer += dt
                    if (beatTimer >= stepDur) {
                        beatTimer -= stepDur
                        stepIndex = (stepIndex + 1) % 16
                        if (stepIndex == 0 || stepIndex == 6 || stepIndex == 8 || stepIndex == 14) {
                            kickEnv = 1.0f
                            kickPhase = 0.0
                        }
                        if (stepIndex == 4 || stepIndex == 12) {
                            snareEnv = 1.0f
                        }
                        if (stepIndex % 2 == 0) {
                            hatEnv = 0.75f
                        }
                    }

                    // 1. Synth BGM (silenced during OPENING because real MP3 song plays via OpeningAudioPlayer)
                    val musicSample = if (currentMood == MusicMood.OPENING) {
                        0f
                    } else {
                        synthesizeMusicSample(dt, stepIndex, smoothIntensity) * s.musicVolume
                    }

                    // 2. Arena Environmental Ambience (silenced during OPENING)
                    val envSample = if (currentMood == MusicMood.OPENING) {
                        0f
                    } else {
                        synthesizeAmbienceSample(dt) * s.environmentVolume
                    }

                    // 3. SFX + Voice + UI Voices
                    var sfxAcc = 0f
                    val iter = activeVoices.iterator()
                    while (iter.hasNext()) {
                        val v = iter.next()
                        v.age += dt
                        if (v.age >= v.duration) {
                            iter.remove()
                            continue
                        }
                        val t = (v.age / v.duration).coerceIn(0f, 1f)
                        val env = if (t < 0.08f) t / 0.08f else (1f - t).pow(0.75f)
                        val freq = v.freqStart + (v.freqEnd - v.freqStart) * t
                        v.phase += 2.0 * PI * freq * dt
                        val tone = when (v.waveType) {
                            0 -> sin(v.phase).toFloat()
                            1 -> (((v.phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0).toFloat()
                            2 -> if (sin(v.phase) >= 0) 1f else -1f
                            3 -> {
                                val f1 = sin(v.phase).toFloat()
                                val f2 = sin(v.phase * 2.4).toFloat() * 0.5f
                                val f3 = sin(v.phase * 3.8).toFloat() * 0.25f
                                (f1 + f2 + f3) * 0.65f
                            }
                            else -> {
                                // Metallic blade ring: inharmonic partials
                                val m1 = sin(v.phase).toFloat()
                                val m2 = sin(v.phase * 2.73).toFloat() * 0.55f
                                val m3 = sin(v.phase * 4.18).toFloat() * 0.30f
                                (m1 + m2 + m3) * 0.58f
                            }
                        }
                        val noise = (Random.nextFloat() * 2f - 1f) * v.noiseMix
                        val chGain = when (v.channel) {
                            1 -> s.voiceVolume
                            2 -> s.uiVolume
                            else -> s.sfxVolume
                        }
                        sfxAcc += (tone * (1f - v.noiseMix * 0.45f) + noise) * env * v.gain * chGain
                    }

                    val mixed = ((musicSample + envSample + sfxAcc) * master).coerceIn(-0.96f, 0.96f)
                    buffer[i] = (mixed * 32767f).toInt().toShort()
                }

                try {
                    val track = audioTrack
                    if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
                        Thread.sleep(24)
                    } else {
                        val written = track.write(buffer, 0, chunkSize)
                        if (written <= 0) {
                            Thread.sleep(16)
                        }
                    }
                } catch (_: IllegalStateException) {
                    break
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "AnimeClashAudioThread").apply {
            priority = Thread.NORM_PRIORITY + 1
            start()
        }
    }

    private fun synthesizeMusicSample(dt: Float, step: Int, intensity: Float): Float {
        val minorProg = floatArrayOf(110.0f, 130.81f, 146.83f, 164.81f, 196.0f, 220.0f, 261.63f, 293.66f)
        val epicProg = floatArrayOf(130.81f, 146.83f, 164.81f, 196.0f, 220.0f, 261.63f, 329.63f, 392.0f)
        val scale = if (currentMood == MusicMood.VICTORY || currentMood == MusicMood.MAIN_MENU || currentArenaTheme == ArenaThemeType.SKY_ISLAND) epicProg else minorProg

        val chordPattern = intArrayOf(0, 3, 4, 2)
        val rootIdx = chordPattern[(step / 4) % 4]
        val rootFreq = scale[rootIdx]

        // Driving octave bass guitar
        val bassMult = if (step % 2 == 0) 0.5f else 1.0f
        bassPhase += 2.0 * PI * (rootFreq * bassMult) * dt
        val bassSaw = (((bassPhase / (2.0 * PI)) % 1.0) * 2.0 - 1.0).toFloat()
        val bass = (sin(bassPhase).toFloat() * 0.65f + bassSaw * 0.35f) * 0.16f

        // Distorted power chord (root + fifth)
        musicPhase += 2.0 * PI * rootFreq * dt
        chordPhase += 2.0 * PI * (rootFreq * 1.498f) * dt
        val chordWave = tanh((sin(musicPhase) + sin(chordPhase) * 0.85) * 2.1).toFloat()
        val chugGate = if (step % 2 == 0) 1.0f else 0.55f
        val chord = chordWave * 0.085f * intensity * chugGate

        // Anime lead synth riff
        val riffOrder = intArrayOf(0, 2, 4, 5, 4, 3, 6, 4, 7, 5, 4, 2, 5, 4, 3, 1)
        val leadNote = scale[(riffOrder[step] + rootIdx) % scale.size] * (if (currentMood == MusicMood.ULTIMATE_CLIMAX) 2.0f else 1.5f)
        leadPhase += 2.0 * PI * leadNote * dt
        val leadSaw = (((leadPhase / (2.0 * PI)) % 1.0) * 2.0 - 1.0).toFloat()
        val lead = (sin(leadPhase).toFloat() * 0.45f + leadSaw * 0.55f) * 0.11f * intensity

        // Real accumulated-phase Kick, Snare & Hi-hat drums
        var drums = 0f
        if (kickEnv > 0.005f) {
            val kFreq = 46.0 + 125.0 * kickEnv
            kickPhase += 2.0 * PI * kFreq * dt
            drums += sin(kickPhase).toFloat() * kickEnv * 0.30f * intensity
            kickEnv *= (1f - 18f * dt).coerceAtLeast(0f)
        }
        if (snareEnv > 0.005f) {
            val snapNoise = (Random.nextFloat() * 2f - 1f) * 0.78f + sin(kickPhase * 2.5).toFloat() * 0.22f
            drums += snapNoise * snareEnv * 0.22f * intensity
            snareEnv *= (1f - 24f * dt).coerceAtLeast(0f)
        }
        if (hatEnv > 0.005f) {
            drums += (Random.nextFloat() * 2f - 1f) * hatEnv * 0.08f * intensity
            hatEnv *= (1f - 55f * dt).coerceAtLeast(0f)
        }

        return bass + chord + lead + drums
    }

    private fun synthesizeAmbienceSample(dt: Float): Float {
        if (currentMood == MusicMood.MAIN_MENU || currentMood == MusicMood.GACHA || currentMood == MusicMood.SHOP) {
            return 0f
        }
        envPhase += dt * 1.3
        val windSweep = (0.5 + 0.5 * sin(envPhase)).toFloat()
        val white = Random.nextFloat() * 2f - 1f
        return when (currentArenaTheme) {
            ArenaThemeType.VOLCANO_ARENA, ArenaThemeType.DRAGON_TEMPLE -> white * 0.035f * windSweep + sin(envPhase * 45.0).toFloat() * 0.02f
            ArenaThemeType.CYBER_CITY -> sin(envPhase * 110.0).toFloat() * 0.018f + white * 0.015f
            ArenaThemeType.ICE_PALACE, ArenaThemeType.SKY_ISLAND -> white * 0.045f * windSweep
            ArenaThemeType.ANCIENT_FOREST -> (sin(envPhase * 920.0).toFloat() * if (sin(envPhase * 3.0) > 0.85) 0.03f else 0f) + white * 0.02f
            else -> white * 0.028f * windSweep
        }
    }

    fun playWeaponSwing(weapon: WeaponStyle, isHeavy: Boolean, pitchVar: Float = 1f) {
        when (weapon) {
            WeaponStyle.KATANA, WeaponStyle.PLASMA_BLADE, WeaponStyle.DARK_SCYTHE, WeaponStyle.LIGHT_SPEAR, WeaponStyle.DRAGON_FANG -> {
                playSfx(if (isHeavy) SfxType.SWORD_SLASH_HEAVY else SfxType.SWORD_SLASH_LIGHT, pitchVar)
            }
            WeaponStyle.CLAWS -> playSfx(SfxType.CLAW_RIP, pitchVar)
            WeaponStyle.SPIRIT_ORB -> {
                pendingVoices.offer(ActiveSynthVoice(680f * pitchVar, 1280f * pitchVar, duration = 0.18f, gain = 0.36f, noiseMix = 0.25f, waveType = 4, channel = 0))
            }
            WeaponStyle.BARE_FIST, WeaponStyle.TITAN_GAUNTLET -> {
                playSfx(if (isHeavy) SfxType.HEAVY_PUNCH else SfxType.LIGHT_PUNCH, pitchVar)
            }
        }
    }

    fun playHitConnect(weapon: WeaponStyle, isHeavy: Boolean, isUlt: Boolean) {
        when (weapon) {
            WeaponStyle.KATANA, WeaponStyle.PLASMA_BLADE, WeaponStyle.DARK_SCYTHE, WeaponStyle.LIGHT_SPEAR, WeaponStyle.CLAWS -> {
                playSfx(SfxType.HIT_IMPACT_BLADE, if (isHeavy) 0.85f else 1.05f)
                if (isHeavy || isUlt) playSfx(SfxType.HIT_IMPACT_HEAVY, 0.9f)
            }
            else -> {
                playSfx(if (isHeavy || isUlt) SfxType.HIT_IMPACT_HEAVY else SfxType.HIT_IMPACT_LIGHT, if (isUlt) 0.82f else 1.0f)
            }
        }
    }

    fun playSfx(type: SfxType, pitchVar: Float = 1f) {
        val v = when (type) {
            SfxType.LIGHT_PUNCH -> ActiveSynthVoice(260f * pitchVar, 92f, duration = 0.12f, gain = 0.42f, noiseMix = 0.62f, waveType = 1, channel = 0)
            SfxType.HEAVY_PUNCH -> ActiveSynthVoice(200f * pitchVar, 48f, duration = 0.24f, gain = 0.56f, noiseMix = 0.65f, waveType = 2, channel = 0)
            SfxType.LIGHT_KICK -> ActiveSynthVoice(310f * pitchVar, 105f, duration = 0.15f, gain = 0.44f, noiseMix = 0.56f, waveType = 1, channel = 0)
            SfxType.HEAVY_KICK -> ActiveSynthVoice(240f * pitchVar, 55f, duration = 0.26f, gain = 0.58f, noiseMix = 0.60f, waveType = 2, channel = 0)
            SfxType.SWORD_SLASH_LIGHT -> ActiveSynthVoice(1550f * pitchVar, 620f, duration = 0.17f, gain = 0.48f, noiseMix = 0.42f, waveType = 4, channel = 0)
            SfxType.SWORD_SLASH_HEAVY -> ActiveSynthVoice(1280f * pitchVar, 310f, duration = 0.28f, gain = 0.60f, noiseMix = 0.48f, waveType = 4, channel = 0)
            SfxType.CLAW_RIP -> ActiveSynthVoice(1900f * pitchVar, 460f, duration = 0.16f, gain = 0.50f, noiseMix = 0.62f, waveType = 4, channel = 0)
            SfxType.HIT_IMPACT_LIGHT -> ActiveSynthVoice(185f * pitchVar, 55f, duration = 0.13f, gain = 0.58f, noiseMix = 0.55f, waveType = 2, channel = 0)
            SfxType.HIT_IMPACT_HEAVY -> ActiveSynthVoice(150f * pitchVar, 36f, duration = 0.26f, gain = 0.72f, noiseMix = 0.62f, waveType = 2, channel = 0)
            SfxType.HIT_IMPACT_BLADE -> ActiveSynthVoice(1780f * pitchVar, 740f, duration = 0.20f, gain = 0.62f, noiseMix = 0.45f, waveType = 4, channel = 0)
            SfxType.JUMP_WHOOSH -> ActiveSynthVoice(240f * pitchVar, 620f, duration = 0.15f, gain = 0.34f, noiseMix = 0.68f, waveType = 0, channel = 0)
            SfxType.LAND_THUD -> ActiveSynthVoice(135f * pitchVar, 45f, duration = 0.14f, gain = 0.38f, noiseMix = 0.72f, waveType = 0, channel = 0)
            SfxType.BLOCK_CLANG -> ActiveSynthVoice(1050f * pitchVar, 620f, duration = 0.16f, gain = 0.46f, noiseMix = 0.22f, waveType = 4, channel = 0)
            SfxType.GUARD_BREAK -> ActiveSynthVoice(720f, 95f, duration = 0.40f, gain = 0.64f, noiseMix = 0.68f, waveType = 1, channel = 0)
            SfxType.DODGE_WHOOSH -> ActiveSynthVoice(560f, 240f, duration = 0.16f, gain = 0.32f, noiseMix = 0.80f, waveType = 0, channel = 0)
            SfxType.WALL_IMPACT -> ActiveSynthVoice(130f, 38f, duration = 0.34f, gain = 0.64f, noiseMix = 0.75f, waveType = 2, channel = 0)
            SfxType.KNOCKDOWN_THUD -> ActiveSynthVoice(120f, 42f, duration = 0.26f, gain = 0.50f, noiseMix = 0.70f, waveType = 0, channel = 0)
            SfxType.SKILL_CAST -> ActiveSynthVoice(360f * pitchVar, 860f, duration = 0.34f, gain = 0.50f, noiseMix = 0.36f, waveType = 1, channel = 0)
            SfxType.ULTIMATE_BURST -> ActiveSynthVoice(190f, 1080f, duration = 0.75f, gain = 0.66f, noiseMix = 0.45f, waveType = 1, channel = 0)
            SfxType.FINISHER_KO -> ActiveSynthVoice(440f, 45f, duration = 0.85f, gain = 0.72f, noiseMix = 0.55f, waveType = 2, channel = 0)
            SfxType.UI_CLICK -> ActiveSynthVoice(720f, 960f, duration = 0.06f, gain = 0.24f, noiseMix = 0.05f, waveType = 0, channel = 2)
            SfxType.UI_CONFIRM -> ActiveSynthVoice(540f, 1080f, duration = 0.14f, gain = 0.30f, noiseMix = 0.05f, waveType = 0, channel = 2)
            SfxType.GACHA_SUMMON -> ActiveSynthVoice(320f, 1320f, duration = 0.65f, gain = 0.44f, noiseMix = 0.15f, waveType = 0, channel = 2)
        }
        pendingVoices.offer(v)
    }

    fun playElementSkillSound(element: ElementType) {
        val (f0, f1, noise) = when (element) {
            ElementType.FIRE -> Triple(160f, 460f, 0.75f)
            ElementType.ICE -> Triple(1280f, 1920f, 0.30f)
            ElementType.TECH -> Triple(920f, 360f, 0.22f)
            ElementType.DARK, ElementType.VOID -> Triple(115f, 60f, 0.58f)
            ElementType.LIGHT -> Triple(680f, 1380f, 0.16f)
            ElementType.SPIRIT -> Triple(460f, 920f, 0.26f)
            ElementType.PHYSICAL -> Triple(240f, 80f, 0.68f)
        }
        pendingVoices.offer(ActiveSynthVoice(f0, f1, duration = 0.38f, gain = 0.54f, noiseMix = noise, waveType = 1, channel = 0))
    }

    fun playCharacterVoice(voice: VoiceProfile, isAttack: Boolean, isHurt: Boolean = false, isUlt: Boolean = false) {
        val base = 210f * voice.pitchBase
        val (f0, f1, dur) = when {
            isUlt -> Triple(base * 1.15f, base * 1.65f, 0.55f)
            isHurt -> Triple(base * 1.25f, base * 0.70f, 0.22f)
            isAttack -> Triple(base * 0.95f, base * 1.30f, 0.18f)
            else -> Triple(base, base * 1.10f, 0.30f)
        }
        pendingVoices.offer(
            ActiveSynthVoice(
                freqStart = f0,
                freqEnd = f1,
                duration = dur,
                gain = if (isUlt) 0.52f else 0.38f,
                noiseMix = 0.15f,
                waveType = 3,
                channel = 1
            )
        )
    }

    fun stop() {
        running = false
        thread?.join(250)
        thread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
