package com.lumi.music.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.lumiDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumi_settings")

data class LumiSettings(
    val amoled: Boolean = false,
    val accent: Long = 0xFFFF2D87,
    val animations: Boolean = true,
    val animatedArtwork: Boolean = true,
    val audioQuality: String = "auto",
    val audioQualityCellular: String = "auto",
    val downloadQuality: String = "high",
    val autoPlay: Boolean = true,
    val gapless: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val skipSilence: Boolean = false,
    val spatialAudio: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val normalizeVolume: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val mobileDataDownloads: Boolean = false,
    val notificationArtwork: Boolean = true,
    val lockScreenControls: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Flat",
    val eqBands: String = "",
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val balance: Float = 0f,
    val sleepTimerMinutes: Int = 0,
    val jamendoClientId: String = "",
    val spotifyClientId: String = "",
    val spotifyClientSecret: String = "",
    val soundcloudClientId: String = "",
    val fmaApiKey: String = "",
    val autoDownloadFavorites: Boolean = false,
    val replayGainTarget: Int = 0,
    val headphoneOptimization: Boolean = false,
    val showVisualizer: Boolean = true,
    val preferUsbDac: Boolean = false,
    val playerTheme: String = "default",
    val disableBlend: Boolean = false,
    val djMode: Boolean = false,
    val artTransition: Boolean = true,
    val miniPlayerArtTransition: Boolean = true,
    val outputPcmMode: String = "pcm16",
    val losslessPreferred: Boolean = false,
    val lyricSource: String = "lrclib",
    val blockedTracks: String = "",
    val cacheLimitMb: Int = 512,
    val profileName: String = "Invitado"
) {
    val eqBandLevels: List<Int>
        get() = eqBands.split(",").mapNotNull { it.trim().toIntOrNull() }
}

class SettingsStore(private val context: Context) {

    private object Keys {
        val amoled = booleanPreferencesKey("amoled")
        val accent = longPreferencesKey("accent")
        val animations = booleanPreferencesKey("animations")
        val animatedArt = booleanPreferencesKey("animated_artwork")
        val audioQuality = stringPreferencesKey("audio_quality")
        val audioQualityCellular = stringPreferencesKey("audio_quality_cellular")
        val downloadQuality = stringPreferencesKey("download_quality")
        val autoPlay = booleanPreferencesKey("auto_play")
        val gapless = booleanPreferencesKey("gapless")
        val crossfade = intPreferencesKey("crossfade")
        val skipSilence = booleanPreferencesKey("skip_silence")
        val spatialAudio = booleanPreferencesKey("spatial_audio")
        val playbackSpeed = floatPreferencesKey("playback_speed")
        val normalize = booleanPreferencesKey("normalize")
        val wifiOnly = booleanPreferencesKey("wifi_only_downloads")
        val mobileDownloads = booleanPreferencesKey("mobile_downloads")
        val notifArt = booleanPreferencesKey("notification_artwork")
        val lockScreen = booleanPreferencesKey("lock_screen_controls")
        val eqEnabled = booleanPreferencesKey("eq_enabled")
        val eqPreset = stringPreferencesKey("eq_preset")
        val eqBands = stringPreferencesKey("eq_bands")
        val bassBoost = intPreferencesKey("bass_boost")
        val virtualizer = intPreferencesKey("virtualizer")
        val balance = floatPreferencesKey("balance")
        val sleepTimer = intPreferencesKey("sleep_timer")
        val jamendo = stringPreferencesKey("jamendo_client_id")
        val spotifyId = stringPreferencesKey("spotify_client_id")
        val spotifySecret = stringPreferencesKey("spotify_client_secret")
        val soundcloudId = stringPreferencesKey("soundcloud_client_id")
        val fmaKey = stringPreferencesKey("fma_api_key")
        val autoDownloadFav = booleanPreferencesKey("auto_download_favorites")
        val replayGain = intPreferencesKey("replay_gain")
        val headphoneOpt = booleanPreferencesKey("headphone_opt")
        val showVisualizer = booleanPreferencesKey("show_visualizer")
        val preferUsbDac = booleanPreferencesKey("prefer_usb_dac")
        val playerTheme = stringPreferencesKey("player_theme")
        val disableBlend = booleanPreferencesKey("disable_blend")
        val djMode = booleanPreferencesKey("dj_mode")
        val artTransition = booleanPreferencesKey("art_transition")
        val miniArtTransition = booleanPreferencesKey("mini_art_transition")
        val outputPcm = stringPreferencesKey("output_pcm")
        val lossless = booleanPreferencesKey("lossless_preferred")
        val lyricSource = stringPreferencesKey("lyric_source")
        val blocked = stringPreferencesKey("blocked_tracks")
        val cacheLimit = intPreferencesKey("cache_limit_mb")
        val profileName = stringPreferencesKey("profile_name")
    }

    val settings: Flow<LumiSettings> = context.lumiDataStore.data.map { p ->
        LumiSettings(
            amoled = p[Keys.amoled] ?: false,
            accent = p[Keys.accent] ?: 0xFFFF2D87,
            animations = p[Keys.animations] ?: true,
            animatedArtwork = p[Keys.animatedArt] ?: true,
            audioQuality = p[Keys.audioQuality] ?: "auto",
            audioQualityCellular = p[Keys.audioQualityCellular] ?: "auto",
            downloadQuality = p[Keys.downloadQuality] ?: "high",
            autoPlay = p[Keys.autoPlay] ?: true,
            gapless = p[Keys.gapless] ?: true,
            crossfadeSeconds = p[Keys.crossfade] ?: 0,
            skipSilence = p[Keys.skipSilence] ?: false,
            spatialAudio = p[Keys.spatialAudio] ?: false,
            playbackSpeed = p[Keys.playbackSpeed] ?: 1.0f,
            normalizeVolume = p[Keys.normalize] ?: false,
            wifiOnlyDownloads = p[Keys.wifiOnly] ?: true,
            mobileDataDownloads = p[Keys.mobileDownloads] ?: false,
            notificationArtwork = p[Keys.notifArt] ?: true,
            lockScreenControls = p[Keys.lockScreen] ?: true,
            eqEnabled = p[Keys.eqEnabled] ?: false,
            eqPreset = p[Keys.eqPreset] ?: "Flat",
            eqBands = p[Keys.eqBands] ?: "",
            bassBoost = p[Keys.bassBoost] ?: 0,
            virtualizer = p[Keys.virtualizer] ?: 0,
            balance = p[Keys.balance] ?: 0f,
            sleepTimerMinutes = p[Keys.sleepTimer] ?: 0,
            jamendoClientId = p[Keys.jamendo] ?: "",
            spotifyClientId = p[Keys.spotifyId] ?: "",
            spotifyClientSecret = p[Keys.spotifySecret] ?: "",
            soundcloudClientId = p[Keys.soundcloudId] ?: "",
            fmaApiKey = p[Keys.fmaKey] ?: "",
            autoDownloadFavorites = p[Keys.autoDownloadFav] ?: false,
            replayGainTarget = p[Keys.replayGain] ?: 0,
            headphoneOptimization = p[Keys.headphoneOpt] ?: false,
            showVisualizer = p[Keys.showVisualizer] ?: true,
            preferUsbDac = p[Keys.preferUsbDac] ?: false,
            playerTheme = p[Keys.playerTheme] ?: "default",
            disableBlend = p[Keys.disableBlend] ?: false,
            djMode = p[Keys.djMode] ?: false,
            artTransition = p[Keys.artTransition] ?: true,
            miniPlayerArtTransition = p[Keys.miniArtTransition] ?: true,
            outputPcmMode = p[Keys.outputPcm] ?: "pcm16",
            losslessPreferred = p[Keys.lossless] ?: false,
            lyricSource = p[Keys.lyricSource] ?: "lrclib",
            blockedTracks = p[Keys.blocked] ?: "",
            cacheLimitMb = p[Keys.cacheLimit] ?: 512,
            profileName = p[Keys.profileName] ?: "Invitado"
        )
    }

    suspend fun current(): LumiSettings = settings.first()

    suspend fun setAmoled(value: Boolean) = edit { it[Keys.amoled] = value }
    suspend fun setAccent(value: Long) = edit { it[Keys.accent] = value }
    suspend fun setAnimations(value: Boolean) = edit { it[Keys.animations] = value }
    suspend fun setAnimatedArtwork(value: Boolean) = edit { it[Keys.animatedArt] = value }
    suspend fun setAudioQuality(value: String) = edit { it[Keys.audioQuality] = value }
    suspend fun setAudioQualityCellular(value: String) = edit { it[Keys.audioQualityCellular] = value }
    suspend fun setDownloadQuality(value: String) = edit { it[Keys.downloadQuality] = value }
    suspend fun setAutoPlay(value: Boolean) = edit { it[Keys.autoPlay] = value }
    suspend fun setGapless(value: Boolean) = edit { it[Keys.gapless] = value }
    suspend fun setCrossfade(seconds: Int) = edit { it[Keys.crossfade] = seconds }
    suspend fun setSkipSilence(value: Boolean) = edit { it[Keys.skipSilence] = value }
    suspend fun setSpatialAudio(value: Boolean) = edit { it[Keys.spatialAudio] = value }
    suspend fun setPlaybackSpeed(value: Float) = edit { it[Keys.playbackSpeed] = value }
    suspend fun setNormalize(value: Boolean) = edit { it[Keys.normalize] = value }
    suspend fun setWifiOnlyDownloads(value: Boolean) = edit { it[Keys.wifiOnly] = value }
    suspend fun setMobileDownloads(value: Boolean) = edit { it[Keys.mobileDownloads] = value }
    suspend fun setNotificationArtwork(value: Boolean) = edit { it[Keys.notifArt] = value }
    suspend fun setLockScreenControls(value: Boolean) = edit { it[Keys.lockScreen] = value }
    suspend fun setEqEnabled(value: Boolean) = edit { it[Keys.eqEnabled] = value }
    suspend fun setEqPreset(value: String) = edit { it[Keys.eqPreset] = value }
    suspend fun setEqBands(value: String) = edit { it[Keys.eqBands] = value }
    suspend fun setBassBoost(value: Int) = edit { it[Keys.bassBoost] = value }
    suspend fun setVirtualizer(value: Int) = edit { it[Keys.virtualizer] = value }
    suspend fun setBalance(value: Float) = edit { it[Keys.balance] = value }
    suspend fun setSleepTimer(minutes: Int) = edit { it[Keys.sleepTimer] = minutes }
    suspend fun setJamendoClientId(value: String) = edit { it[Keys.jamendo] = value }
    suspend fun setSpotifyClientId(value: String) = edit { it[Keys.spotifyId] = value }
    suspend fun setSpotifyClientSecret(value: String) = edit { it[Keys.spotifySecret] = value }
    suspend fun setSoundcloudClientId(value: String) = edit { it[Keys.soundcloudId] = value }
    suspend fun setFmaApiKey(value: String) = edit { it[Keys.fmaKey] = value }
    suspend fun setAutoDownloadFavorites(value: Boolean) = edit { it[Keys.autoDownloadFav] = value }
    suspend fun setReplayGainTarget(value: Int) = edit { it[Keys.replayGain] = value }
    suspend fun setHeadphoneOptimization(value: Boolean) = edit { it[Keys.headphoneOpt] = value }
    suspend fun setShowVisualizer(value: Boolean) = edit { it[Keys.showVisualizer] = value }
    suspend fun setPreferUsbDac(value: Boolean) = edit { it[Keys.preferUsbDac] = value }
    suspend fun setPlayerTheme(value: String) = edit { it[Keys.playerTheme] = value }
    suspend fun setDisableBlend(value: Boolean) = edit { it[Keys.disableBlend] = value }
    suspend fun setDjMode(value: Boolean) = edit { it[Keys.djMode] = value }
    suspend fun setArtTransition(value: Boolean) = edit { it[Keys.artTransition] = value }
    suspend fun setMiniPlayerArtTransition(value: Boolean) = edit { it[Keys.miniArtTransition] = value }
    suspend fun setOutputPcmMode(value: String) = edit { it[Keys.outputPcm] = value }
    suspend fun setLosslessPreferred(value: Boolean) = edit { it[Keys.lossless] = value }
    suspend fun setLyricSource(value: String) = edit { it[Keys.lyricSource] = value }
    suspend fun setBlockedTracks(value: String) = edit { it[Keys.blocked] = value }
    suspend fun setCacheLimitMb(value: Int) = edit { it[Keys.cacheLimit] = value }
    suspend fun setProfileName(value: String) = edit { it[Keys.profileName] = value }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.lumiDataStore.edit { block(it) }
    }
}
