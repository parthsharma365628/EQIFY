package com.liteplane.eqify

import android.app.Application
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EqifyApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val repository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }
    val customEqProfiles: CustomEqProfileRepository by lazy { CustomEqProfileRepository(this) }
    val genreHistory: GenreHistoryRepository by lazy { GenreHistoryRepository(this) }
    val genreCoordinator: GenreCoordinator by lazy { GenreCoordinator(repository, genreHistory, appScope) }

    override fun onCreate() {
        super.onCreate()
        // First, so crashes during the rest of startup are captured (and scrubbed).
        CrashReporting.start(this)
        // Synchronous so the first frame uses the saved theme (no colour flash).
        com.liteplane.eqify.ui.theme.ThemeStore.init(this)
        appScope.launch { repository.lastFmApiKey.collect { CrashReporting.updateApiKey(it) } }
        registerGlobalReceivers()
        restorePersistedState()
        genreCoordinator
        DeviceSoundCoordinator.start(repository)
        appScope.launch { UpdateChecker.restore(repository) }
        checkForUpdatesIfDue()
        backUpIfDue()
        appScope.launch { PresetShortcutPublisher.run(this@EqifyApplication, repository) }
    }

    /** Called at start and whenever the app returns to the foreground; throttled to once a day. */
    fun checkForUpdatesIfDue() {
        appScope.launch {
            try { UpdateChecker.checkIfDue(repository) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { Log.w("EqifyApplication", "Update check skipped: ${e.message}") }
        }
    }

    /** Weekly, only with a folder chosen in Settings (FEATURES_BATCH17_PLAN.md C). */
    fun backUpIfDue() { appScope.launch { AutoBackup.runIfDue(this@EqifyApplication) } }

    internal suspend fun currentBackupData(): BackupData =
        repository.exportBackupData().copy(importedCorrections = customEqProfiles.profiles.value)

    /**
     * Keep these on the [Application] — not [MainActivity]. When the user leaves EQify to play
     * music in Spotify / YT Music, the activity is often destroyed; registering only there meant
     * we stopped receiving [AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION] and
     * [MainActivity.onDestroy] even called [EqEngine.releaseEqualizer], tearing down the effect.
     */
    private fun registerGlobalReceivers() {
        try {
            ContextCompat.registerReceiver(
                this,
                EqEngine.sessionReceiver,
                EqEngine.getSessionIntentFilter(),
                ContextCompat.RECEIVER_EXPORTED
            )
            // Bluetooth, USB-C and 3.5 mm outputs (connect and disconnect) via the audio device callback.
            HeadphoneDetector.start(this)
            Log.d("EqifyApplication", "Audio-session receiver and headphone detector registered")
        } catch (e: Exception) {
            Log.e("EqifyApplication", "registerReceiver failed: ${e.message}")
            CrashReporting.recordHandled(CrashReporting.Category.RECEIVER_REGISTRATION, e)
        }
    }

    private fun restorePersistedState() {
        appScope.launch {
            val repo = repository
            // Songs corrected to a renamed preset follow it too.
            repo.migrateLegacyCustomPresets().forEach { (old, new) ->
                runCatching { genreCoordinator.renamePreset(old, new) }
            }

            val eqEnabled = repo.isEqEnabled.first()
            EqState.setEnabled(eqEnabled)

            val headphone = repo.selectedHeadphone.first()
            NowPlayingState.updateSelectedHeadphone(headphone)

            val listenerEnabled = repo.mediaListenerEnabled.first()
            NowPlayingState.setMediaListenerEnabled(listenerEnabled)

            val bassBoost = repo.bassBoostLevel.first()
            EqState.setBassBoost(bassBoost)

            val lastPreset = repo.lastPreset.first()
            val presetGains = loadPresetGains(repo, lastPreset)
            EqState.restorePreset(lastPreset, presetGains)
        }
    }

    internal suspend fun loadPresetGains(repo: UserPreferencesRepository, name: String): FloatArray {
        repo.loadCustomPresetGains(name)?.let { return it }
        // A customised built-in restores the user's version (FEATURE_CUSTOM_GENRE_CURVES.md).
        val overrides = repo.genreOverrides.first()
        EqProfileManager.effectiveGains(name, overrides)?.let { return it }
        EqProfileManager.defaultProfiles.entries.find { it.key.equals(name, ignoreCase = true) }
            ?.value?.let { return it.copyOf() }
        return EqProfileManager.defaultProfiles["Flat"]!!.copyOf()
    }
}
