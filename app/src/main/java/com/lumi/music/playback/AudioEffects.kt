package com.lumi.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.lumi.music.data.LumiSettings

/**
 * Wraps the platform audiofx chain around ExoPlayer's audio session.
 * Every effect is feature-detected: if the device or output does not expose it,
 * the UI is told so instead of showing a control that does nothing.
 */
object AudioEffects {
    private const val TAG = "AudioEffects"

    private var sessionId = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    val equalizerAvailable: Boolean get() = equalizer != null
    val bassBoostAvailable: Boolean get() = bassBoost?.strengthSupported == true
    val virtualizerAvailable: Boolean get() = virtualizer?.strengthSupported == true
    val normalizationAvailable: Boolean get() = loudness != null

    data class Band(
        val index: Int,
        val centerHz: Int,
        val levelMb: Int,
        val minMb: Int,
        val maxMb: Int
    )

    fun attach(id: Int) {
        if (id == sessionId && equalizer != null) return
        release()
        sessionId = id
        if (id == 0) return
        equalizer = runCatching { Equalizer(0, id) }.onFailure { Log.w(TAG, "eq unavailable: ${it.message}") }.getOrNull()
        bassBoost = runCatching { BassBoost(0, id) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, id) }.getOrNull()
        loudness = runCatching { LoudnessEnhancer(id) }.getOrNull()
        equalizer?.enabled = false
        bassBoost?.enabled = false
        virtualizer?.enabled = false
        loudness?.enabled = false
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudness = null
        sessionId = 0
    }

    fun bands(): List<Band> {
        val eq = equalizer ?: return emptyList()
        return runCatching {
            val range = eq.bandLevelRange
            (0 until eq.numberOfBands.toInt()).map { i ->
                Band(
                    index = i,
                    centerHz = eq.getCenterFreq(i.toShort()) / 1000,
                    levelMb = eq.getBandLevel(i.toShort()).toInt(),
                    minMb = range[0].toInt(),
                    maxMb = range[1].toInt()
                )
            }
        }.getOrElse { emptyList() }
    }

    fun presets(): List<String> = runCatching {
        val eq = equalizer ?: return emptyList()
        (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
    }.getOrElse { emptyList() }

    /** Applies every stored setting to the live audio session. */
    fun apply(settings: LumiSettings) {
        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = settings.eqEnabled
                if (settings.eqEnabled) {
                    val levels = settings.eqBandLevels
                    if (levels.isNotEmpty()) {
                        levels.forEachIndexed { index, level ->
                            if (index < eq.numberOfBands.toInt()) {
                                eq.setBandLevel(index.toShort(), level.coerceIn(-1500, 1500).toShort())
                            }
                        }
                    } else if (settings.eqPreset.isNotBlank()) {
                        presets().indexOfFirst { it.equals(settings.eqPreset, ignoreCase = true) }
                            .takeIf { it >= 0 }
                            ?.let { eq.usePreset(it.toShort()) }
                    }
                }
            }.onFailure { Log.w(TAG, "eq apply failed: ${it.message}") }
        }

        val headphoneOpt = settings.headphoneOptimization
        val spatial = settings.spatialAudio
        val bassStrength = when {
            headphoneOpt && settings.bassBoost <= 0 -> 400
            else -> settings.bassBoost
        }
        bassBoost?.let { effect ->
            runCatching {
                effect.enabled = (bassStrength > 0 || headphoneOpt) && effect.strengthSupported
                if (effect.strengthSupported) effect.setStrength(bassStrength.coerceIn(0, 1000).toShort())
            }
        }

        val virtStrength = when {
            spatial && settings.virtualizer <= 0 -> 600
            headphoneOpt && settings.virtualizer <= 0 -> 500
            else -> settings.virtualizer
        }
        virtualizer?.let { effect ->
            runCatching {
                effect.enabled = (virtStrength > 0) && effect.strengthSupported
                if (effect.strengthSupported) effect.setStrength(virtStrength.coerceIn(0, 1000).toShort())
            }
        }

        loudness?.let { effect ->
            runCatching {
                effect.enabled = settings.normalizeVolume
                effect.setTargetGain(if (settings.normalizeVolume) settings.replayGainTarget.coerceIn(0, 1500) else 0)
            }
        }
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        runCatching { equalizer?.setBandLevel(index.toShort(), levelMb.toShort()) }
    }

    fun setPreset(name: String) {
        runCatching {
            val eq = equalizer ?: return
            val index = presets().indexOfFirst { it.equals(name, ignoreCase = true) }
            if (index >= 0) eq.usePreset(index.toShort())
        }
    }
}
