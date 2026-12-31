package com.liteplane.eqify

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EqifyApplication
    private val repository = app.repository
    private val history = app.genreHistory

    val genreUiState = app.genreCoordinator.genreUiState
    val currentTrack = NowPlayingState.track
    val currentArtist = NowPlayingState.artist
    val selectedHeadphone = NowPlayingState.selectedHeadphone
    val mediaListenerEnabled = NowPlayingState.mediaListenerEnabled
    val recentTracks = history.recent().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val weekStats = history.weekStats().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000),
        ListeningStats.compute(emptyList(), emptyList(), 0L))
    val genreMix = history.mix().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GenreMix(0, emptyList()))
    val correctionGenres get() = EqProfileManager.correctionGenres
    /** The user's own presets, offered in the genre-correction sheet next to the built-in genres. */
    val customPresetNames = repository.customPresetNames
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _testToneMessage = MutableStateFlow<String?>(null)
    val testToneMessage = _testToneMessage.asStateFlow()
    private val _correctionMessage = MutableStateFlow<String?>(null)
    val correctionMessage = _correctionMessage.asStateFlow()

    fun correctGenre(title: String, artist: String, genre: String?) {
        viewModelScope.launch {
            try { app.genreCoordinator.setCorrection(title, artist, genre) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { _correctionMessage.value = "Could not save genre correction: ${e.message ?: "unknown error"}" }
        }
    }

    fun dismissCorrectionMessage() { _correctionMessage.value = null }

    fun setGenreStrength(value: Float) {
        viewModelScope.launch { DeviceSoundCoordinator.setGenreStrength(value) }
    }

    /** Newer release not yet dismissed by the user (FEATURES_NEXT_PLAN.md §1). */
    val updateBanner = kotlinx.coroutines.flow.combine(UpdateChecker.latest, repository.dismissedUpdateTag) { latest, dismissed ->
        latest?.takeIf { it.tag != dismissed }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** What changed since the version the user last saw; empty when there is nothing to tell. */
    val whatsNew = repository.whatsNewSeen.map { WhatsNew.since(WhatsNew.seen(it, BuildConfig.VERSION_CODE, wasUpdated)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val wasUpdated by lazy {
        runCatching { app.packageManager.getPackageInfo(app.packageName, 0).let { it.lastUpdateTime > it.firstInstallTime } }
            .getOrDefault(false)
    }
    fun dismissWhatsNew() { viewModelScope.launch { repository.setWhatsNewSeen(BuildConfig.VERSION_CODE) } }

    init {
        // A new install starts from this version, so the first update can say what changed.
        viewModelScope.launch { if (repository.whatsNewSeen.first() == null && !wasUpdated) dismissWhatsNew() }
    }

    fun dismissUpdate(tag: String) {
        viewModelScope.launch { repository.dismissUpdate(tag) }
    }

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            EqState.setEnabled(enabled)
            repository.setEqEnabled(enabled)
        }
    }

    /** Edits the connected device's bass when it has its own (FEATURES_NEXT_PLAN.md §4). */
    fun setBassBoost(level: Float) {
        viewModelScope.launch { DeviceSoundCoordinator.setBass(level) }
    }

    val deviceSound = DeviceSoundCoordinator.state

    /** Favourites that still exist, for the row on Home (FEATURES_BATCH19_PLAN.md B). */
    val favoritePresets = kotlinx.coroutines.flow.combine(repository.favoritePresets, repository.customPresetNames) { favs, custom ->
        PresetFavorites.present(favs, custom + EqProfileManager.defaultProfiles.keys)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The same command as the presets widget. */
    fun usePreset(name: String) = sendToService {
        action = EqProcessingService.ACTION_SET_PRESET
        putExtra(EqProcessingService.EXTRA_NAME, name)
    }

    // ── Test sounds and sleep timer (FEATURES_BATCH3_PLAN.md §C, §D) ──
    val playingTone = EqTestTonePlayer.current
    val forceMono = repository.forceMono
    val sleepTimer = SleepTimer.state
    // Batch 4 (FEATURES_BATCH4_PLAN.md S6, L)
    val changes = ChangeLog.entries
    val safeListeningEnabled = repository.safeListeningEnabled
    val miniSpectrum = repository.miniSpectrum
    val listeningDose = repository.listeningDose

    fun playTestTone(tone: TestTone) {
        viewModelScope.launch {
            _testToneMessage.value = if (EqTestTonePlayer.play(tone)) null
                else "Test sound unavailable on this device"
        }
    }

    /** The app is in the foreground, so it may start the service command directly. */
    private fun sendToService(configure: android.content.Intent.() -> Unit) {
        val intent = android.content.Intent(app, EqProcessingService::class.java).apply(configure)
        runCatching { androidx.core.content.ContextCompat.startForegroundService(app, intent) }
    }

    fun startSleepTimer(minutes: Int) = sendToService {
        action = EqProcessingService.ACTION_SLEEP_START
        putExtra(EqProcessingService.EXTRA_MINUTES, minutes)
    }

    fun extendSleepTimer() = sendToService { action = EqProcessingService.ACTION_SLEEP_EXTEND }
    val sleepFade = repository.sleepFade
    fun setSleepFade(fade: SleepFade) { viewModelScope.launch { repository.setSleepFade(fade) } }

    fun cancelSleepTimer() = sendToService { action = EqProcessingService.ACTION_SLEEP_CANCEL }
}

sealed class GenreUiState {
    object Idle : GenreUiState()
    object Detecting : GenreUiState()
    object DetectionOff : GenreUiState()
    data class Detected(
        val genre: String,
        val source: String,
        val confidence: String,
        val isFallback: Boolean = false
    ) : GenreUiState()
    object Error : GenreUiState()
}
