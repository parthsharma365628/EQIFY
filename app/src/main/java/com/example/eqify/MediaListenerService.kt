// Kept at its original class name on purpose: Android ties a user's grant to the full
// class name (notification access for the listener, the added tile for the QS tile).
// Renaming it would silently undo that for people who installed an earlier build.
package com.example.eqify

import com.liteplane.eqify.*

import android.app.Notification
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Listens to status-bar notifications from streaming apps (Spotify, YouTube Music)
 * and extracts track/artist metadata from the notification extras.
 *
 * Changes in this version:
 *  1. [onNotificationRemoved] now calls [NowPlayingState.clearSong] so the UI
 *     and EQ service properly reset when music stops.
 *  2. Artist string de-duplication: Spotify sometimes posts the same
 *     notification twice when pausing/resuming — we guard against redundant
 *     API calls by checking if the track actually changed.
 */
class MediaListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "MediaListenerService"

        // Package names we care about
        private val SUPPORTED_PACKAGES = AppSound.APPS.map { it.first }.toSet()
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var isFeatureEnabled = false
    private var isConnected = false

    // Track the last posted song to avoid redundant API calls on duplicate notifications
    private var lastTrack  = ""
    private var lastArtist = ""

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    override fun onCreate() {
        super.onCreate()
        // Observe the feature toggle so we can stop processing without
        // destroying the service (destroying requires a permission re-grant)
        serviceScope.launch {
            (application as EqifyApplication).repository.mediaListenerEnabled.collectLatest { enabled ->
                isFeatureEnabled = enabled
                NowPlayingState.setMediaListenerEnabled(enabled)
                if (!enabled) {
                    // Clear state when user disables the listener
                    NowPlayingState.clearSong()
                    lastTrack  = ""
                    lastArtist = ""
                } else readCurrentPlayer()
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        readCurrentPlayer()
    }

    /** Android can drop the connection (updates, low memory): ask for it back. */
    override fun onListenerDisconnected() {
        isConnected = false
        runCatching { requestRebind(ComponentName(this, MediaListenerService::class.java)) }
            .onFailure { Log.w(TAG, "Could not ask to reconnect", it) }
        super.onListenerDisconnected()
    }

    /** Music that was already playing posts nothing new, so look at what's showing now. */
    private fun readCurrentPlayer() {
        if (!isConnected || !isFeatureEnabled) return
        val players = runCatching { activeNotifications }.getOrNull().orEmpty().filter(::isPlayer)
        val current = MediaNotificationRules.pick(players, isPlaying = {
            runCatching { controller(it)?.playbackState?.state == PlaybackState.STATE_PLAYING }.getOrDefault(false)
        }, postedAt = { it.postTime })
        if (current != null) onNotificationPosted(current)
    }

    private fun isPlayer(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification
        return sbn.packageName in SUPPORTED_PACKAGES && MediaNotificationRules.isPlayer(
            n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION), n.category,
            n.extras.getString(Notification.EXTRA_TEMPLATE))
    }

    // ------------------------------------------------------------------
    // Notification events
    // ------------------------------------------------------------------

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isFeatureEnabled) return
        if (!isPlayer(sbn)) return // alerts and offers from the same app aren't songs

        val extras     = sbn.notification.extras
        val trackName  = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val artistName = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()  ?: return

        if (trackName.isBlank() || artistName.isBlank()) return

        // De-duplicate: ignore if this is exactly the same song we already reported
        if (trackName == lastTrack && artistName == lastArtist) return

        lastTrack  = trackName
        lastArtist = artistName

        // shortcut: speed read at track start only; re-check on PlaybackState change if users ask
        val facts = readFacts(sbn)
        Log.d(TAG, "Now playing: '$trackName' by '$artistName' (${sbn.packageName}), " +
            "speed=${facts.speed} duration=${facts.durationMs}")
        NowPlayingState.updateSong(trackName, artistName, facts)
    }

    private fun controller(sbn: StatusBarNotification): MediaController? = runCatching {
        val extras = sbn.notification.extras
        @Suppress("DEPRECATION")
        val token = if (Build.VERSION.SDK_INT >= 33)
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        else extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
        token?.let { MediaController(this, it) }
    }.getOrNull()

    /** Duration and playback speed from the app's media session. Never lets a bad session stop detection. */
    private fun readFacts(sbn: StatusBarNotification): PlaybackFacts {
        val controller = controller(sbn)
        val duration = runCatching {
            controller?.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
        }.getOrNull()
        val speed = runCatching { controller?.playbackState?.playbackSpeed?.takeIf { it > 0f } }.getOrNull()
        return PlaybackFacts(sbn.packageName, speed, duration)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (!isFeatureEnabled) return
        if (sbn.packageName !in SUPPORTED_PACKAGES) return

        // When the media notification disappears (music stopped / paused and dismissed),
        // reset the Now Playing state so the UI and EQ service go back to idle.
        // We only clear if the removed notification was for the track we're tracking.
        val extras    = sbn.notification.extras
        val trackName = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()

        if (trackName == lastTrack) {
            Log.d(TAG, "Music stopped — clearing Now Playing state")
            NowPlayingState.clearSong()
            lastTrack  = ""
            lastArtist = ""
        }
    }
}
