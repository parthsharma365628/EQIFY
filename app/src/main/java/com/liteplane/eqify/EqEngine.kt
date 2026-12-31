package com.liteplane.eqify

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns the hardware [Equalizer] AudioEffect.
 *
 * EQify owns eight logical frequency bands. Android devices expose different
 * hardware band layouts, so gains are mapped to the closest reported center
 * frequency before being converted from dB to millibels.
 */
object EqEngine {

    private const val TAG = "EqEngine"
    private const val LIMITER_CHANNEL_COUNT = 2
    private const val LIMITER_LINK_GROUP = 0
    private const val LIMITER_ATTACK_MS = 3f
    private const val LIMITER_RELEASE_MS = 100f
    private const val LIMITER_RATIO = 20f
    private const val LIMITER_THRESHOLD_DB = -1f
    private const val LIMITER_POST_GAIN_DB = 0f
    private const val LIMITER_FRAME_DURATION_MS = 10f
    private const val UNUSED_STAGE_BAND_COUNT = 2

    var equalizer: Equalizer? = null
        private set

    private var dynamicsProcessor: DynamicsProcessing? = null
    // Read-only copy of the session the EQ is on, for the spectrum (FEATURES_BATCH6_PLAN.md).
    private val _sessionId = MutableStateFlow(0)
    val sessionId = _sessionId.asStateFlow()
    private var currentSessionId = 0
        set(value) { field = value; _sessionId.value = value }
    private var attachmentEpoch = 0L
    private var currentGains = FloatArray(8)
    private var appliedLevels: IntArray? = null
    private var limiterProtectionRequested = false
    private var orbitGainsDirty = false
    // Stereo balance (FEATURES_BATCH4_PLAN.md §1): per-channel input gain on the same
    // processor as Orbit. Every channel write adds balance + orbit in one place.
    private var balanceLeftDb = 0f
    private var balanceRightDb = 0f
    // Night mode (FEATURES_BATCH14_PLAN.md A): a compressor stage, configured only while requested.
    private var nightModeRequested = false
    private var nightStageInConfig = false
    private val _nightModeActive = MutableStateFlow(false)
    val nightModeActive = _nightModeActive.asStateFlow()
    private val _nightModeUnsupported = MutableStateFlow(false)
    val nightModeUnsupported = _nightModeUnsupported.asStateFlow()

    private val _limiterDiagnosticStatus = MutableStateFlow(initialLimiterStatus())
    val limiterDiagnosticStatus = _limiterDiagnosticStatus.asStateFlow()

    private val _isEqualizerAttached = MutableStateFlow(false)
    val isEqualizerAttached = _isEqualizerAttached.asStateFlow()

    // ── Session broadcast receiver ────────────────────────────────────

    val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    val sessionId   = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
                    val packageName = intent.getStringExtra(AudioEffect.EXTRA_PACKAGE_NAME)
                    Log.d(TAG, "Session opened: $sessionId from $packageName")
                    if (sessionId != 0) attachToSession(sessionId)
                    else trySessionZeroFallback()
                }
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
                    if (sessionId == currentSessionId) {
                        Log.d(TAG, "Session closed: $sessionId — re-attaching to session 0")
                        releaseEqualizer()
                        trySessionZeroFallback()
                    }
                }
            }
        }
    }

    fun getSessionIntentFilter() = IntentFilter().apply {
        addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
        addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
    }

    // ── Session management ────────────────────────────────────────────

    private fun attachToSession(sessionId: Int) {
        releaseEqualizer()
        try {
            currentSessionId = sessionId
            equalizer = Equalizer(0, sessionId).apply { enabled = true }
            attachmentEpoch++
            _isEqualizerAttached.value = true
            attachLimiterToSession(sessionId)
            Log.d(TAG, "Attached to session $sessionId — ${equalizer?.numberOfBands} bands")
            applyCurrentGains()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach to session $sessionId: ${e.message}")
            CrashReporting.recordHandled(CrashReporting.Category.EQUALIZER_ATTACH, e)
            trySessionZeroFallback()
        }
    }

    fun trySessionZeroFallback() {
        releaseEqualizer()
        try {
            currentSessionId = 0
            equalizer = Equalizer(0, 0).apply { enabled = true }
            attachmentEpoch++
            _isEqualizerAttached.value = true
            attachLimiterToSession(0)
            Log.d(TAG, "Session 0 attached — ${equalizer?.numberOfBands} bands")
            applyCurrentGains()
        } catch (e: Exception) {
            Log.e(TAG, "Session 0 fallback failed: ${e.message}")
            CrashReporting.recordHandled(CrashReporting.Category.SESSION_ZERO_FALLBACK, e)
            releaseEqualizer()
        }
    }

    fun initSessionZero() {
        if (equalizer == null) trySessionZeroFallback()
    }

    // DynamicsProcessing limiter prototype

    /**
     * Enables the prototype when output protection is requested. If the effect
     * is unavailable, callers keep using EQify's existing safe gain scaling.
     */
    fun setLimiterProtectionEnabled(enabled: Boolean) {
        limiterProtectionRequested = enabled

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = LimiterDiagnosticState.UNSUPPORTED,
                    available = false,
                    attached = false,
                    enabled = false,
                    detail = "DynamicsProcessing requires Android 9 (API 28); Safe fallback active"
                )
            )
            return
        }

        val processor = dynamicsProcessor ?: return
        try {
            if (!enabled) resetOrbitGains()
            processor.enabled = enabled
            val effectEnabled = processor.enabled
            if (enabled && !effectEnabled && nightStageInConfig) {
                dropNightMode(IllegalStateException("DynamicsProcessing refused the enable request"))
                return
            }
            _nightModeActive.value = nightStageInConfig && effectEnabled
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = if (effectEnabled) {
                        LimiterDiagnosticState.ENABLED
                    } else {
                        LimiterDiagnosticState.ATTACHED
                    },
                    available = true,
                    attached = true,
                    enabled = effectEnabled,
                    sessionId = currentSessionId,
                    detail = if (effectEnabled) {
                        "Linked-stereo limiter enabled"
                    } else {
                        "Limiter attached but disabled"
                    }
                )
            )
        } catch (e: Exception) {
            if (nightStageInConfig) {
                dropNightMode(e)
                return
            }
            releaseLimiter()
            publishLimiterFailure(currentSessionId, "Could not change enabled state", e)
        }
    }

    fun isLimiterProtectionActive(): Boolean =
        _limiterDiagnosticStatus.value.enabled && dynamicsProcessor?.enabled == true

    /** Re-attaches the processor with or without the compressor stage. */
    fun setNightMode(on: Boolean) {
        if (on == nightModeRequested) return
        nightModeRequested = on
        if (on) _nightModeUnsupported.value = false   // turning it on again is a fresh try
        if (dynamicsProcessor != null) attachLimiterToSession(currentSessionId)
    }

    /** Protection must never be lost because of night mode: attach again without the stage. */
    private fun dropNightMode(error: Exception) {
        Log.w(TAG, "Night mode stage failed; attaching without it", error)
        _nightModeUnsupported.value = true
        attachLimiterToSession(currentSessionId)
    }

    private fun attachLimiterToSession(sessionId: Int) {
        releaseLimiter()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = LimiterDiagnosticState.UNSUPPORTED,
                    available = false,
                    attached = false,
                    enabled = false,
                    sessionId = sessionId,
                    detail = "DynamicsProcessing requires Android 9 (API 28); Safe fallback active"
                )
            )
            return
        }

        val advertised = try {
            val effects = AudioEffect.queryEffects()
            effects == null || effects.any {
                it.type == AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING
            }
        } catch (e: Exception) {
            Log.w(TAG, "Limiter capability query failed; attempting attachment: ${e.message}")
            true
        }

        if (!advertised) {
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = LimiterDiagnosticState.UNSUPPORTED,
                    available = false,
                    attached = false,
                    enabled = false,
                    sessionId = sessionId,
                    detail = "DynamicsProcessing is not advertised by this device; Safe fallback active"
                )
            )
            return
        }

        publishLimiterStatus(
            LimiterDiagnosticStatus(
                state = LimiterDiagnosticState.AVAILABLE,
                available = true,
                attached = false,
                enabled = false,
                sessionId = sessionId,
                detail = "DynamicsProcessing is available; attaching limiter"
            )
        )

        val night = nightModeRequested && !_nightModeUnsupported.value
        var phase = "creating limiter parameters"
        try {
            val limiter = DynamicsProcessing.Limiter(
                true,
                true,
                LIMITER_LINK_GROUP,
                LIMITER_ATTACK_MS,
                LIMITER_RELEASE_MS,
                LIMITER_RATIO,
                LIMITER_THRESHOLD_DB,
                LIMITER_POST_GAIN_DB
            )
            phase = "building DynamicsProcessing configuration"
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                LIMITER_CHANNEL_COUNT,
                false,
                UNUSED_STAGE_BAND_COUNT,
                night,
                if (night) 1 else UNUSED_STAGE_BAND_COUNT,
                false,
                UNUSED_STAGE_BAND_COUNT,
                true
            )
                .setPreferredFrameDuration(LIMITER_FRAME_DURATION_MS)
                .setLimiterAllChannelsTo(limiter)
                .apply { if (night) setMbcAllChannelsTo(nightModeStage()) }
                .build()

            phase = "creating DynamicsProcessing effect"
            val processor = DynamicsProcessing(0, sessionId, config)
            phase = "checking DynamicsProcessing control"
            if (!processor.hasControl()) {
                processor.release()
                throw IllegalStateException("DynamicsProcessing attached without effect control")
            }
            phase = "validating limiter channel count"
            if (processor.channelCount != LIMITER_CHANNEL_COUNT) {
                processor.release()
                throw IllegalStateException(
                    "Expected $LIMITER_CHANNEL_COUNT limiter channels, got ${processor.channelCount}"
                )
            }
            dynamicsProcessor = processor
            nightStageInConfig = night
            // If another client took control, neutralize old Orbit gains and put the
            // balance back as soon as we can write to this attachment again.
            processor.setControlStatusListener { _, hasControl ->
                if (hasControl && dynamicsProcessor === processor) {
                    resetOrbitGains()
                    writeBalance()
                }
            }
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = LimiterDiagnosticState.ATTACHED,
                    available = true,
                    attached = true,
                    enabled = false,
                    sessionId = sessionId,
                    detail = "Limiter attached to EQ audio session with ${processor.channelCount} channels"
                )
            )

            phase = "enabling DynamicsProcessing effect"
            processor.enabled = limiterProtectionRequested
            val effectEnabled = processor.enabled
            if (limiterProtectionRequested && !effectEnabled) {
                throw IllegalStateException("DynamicsProcessing refused the enable request")
            }
            _nightModeActive.value = night && effectEnabled
            logLimiterReadback(processor)
            writeBalance()
            publishLimiterStatus(
                LimiterDiagnosticStatus(
                    state = if (effectEnabled) {
                        LimiterDiagnosticState.ENABLED
                    } else {
                        LimiterDiagnosticState.ATTACHED
                    },
                    available = true,
                    attached = true,
                    enabled = effectEnabled,
                    sessionId = sessionId,
                    detail = if (effectEnabled) {
                        "Limiter enabled: threshold=${LIMITER_THRESHOLD_DB}dB " +
                            "ratio=${LIMITER_RATIO}:1 attack=${LIMITER_ATTACK_MS}ms " +
                            "release=${LIMITER_RELEASE_MS}ms linkGroup=$LIMITER_LINK_GROUP " +
                            "postGain=${LIMITER_POST_GAIN_DB}dB"
                    } else {
                        "Limiter attached; output protection is currently off"
                    }
                )
            )
        } catch (e: Exception) {
            releaseLimiter()
            // The retry never asks for the stage, so this can't loop.
            if (night) dropNightMode(e) else publishLimiterFailure(sessionId, "$phase failed", e)
        }
    }

    /** One full-range band. The noise gate and expander are set so they never act. */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun nightModeStage() = DynamicsProcessing.Mbc(true, true, 1).apply {
        setBand(0, DynamicsProcessing.MbcBand(
            true, 20_000f, NightMode.ATTACK_MS, NightMode.RELEASE_MS, NightMode.RATIO,
            NightMode.THRESHOLD_DB, NightMode.KNEE_DB, -90f, 1f, 0f, NightMode.MAKEUP_DB
        ))
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun logLimiterReadback(processor: DynamicsProcessing) {
        try {
            for (channel in 0 until processor.channelCount) {
                val limiter = processor.getLimiterByChannelIndex(channel)
                Log.d(
                    TAG,
                    "Limiter readback: channel=$channel inUse=${limiter.isInUse} " +
                        "stageEnabled=${limiter.isEnabled} linkGroup=${limiter.linkGroup} " +
                        "threshold=${limiter.threshold}dB ratio=${limiter.ratio}:1 " +
                        "attack=${limiter.attackTime}ms release=${limiter.releaseTime}ms " +
                        "postGain=${limiter.postGain}dB"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Limiter readback failed: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun publishLimiterFailure(sessionId: Int, prefix: String, error: Exception) {
        publishLimiterStatus(
            LimiterDiagnosticStatus(
                state = LimiterDiagnosticState.FAILED,
                available = true,
                attached = false,
                enabled = false,
                sessionId = sessionId,
                detail = "$prefix: ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}; Safe fallback active"
            )
        )
    }

    private fun publishLimiterStatus(status: LimiterDiagnosticStatus) {
        _limiterDiagnosticStatus.value = status
        val message = "Limiter prototype: state=${status.state} " +
            "available=${status.available} attached=${status.attached} " +
            "enabled=${status.enabled} session=${status.sessionId} detail=${status.detail}"
        if (status.state == LimiterDiagnosticState.FAILED ||
            status.state == LimiterDiagnosticState.UNSUPPORTED
        ) {
            Log.w(TAG, message)
            // UNSUPPORTED is expected on some devices; only a real failure is worth a report.
            if (status.state == LimiterDiagnosticState.FAILED)
                CrashReporting.recordHandled(CrashReporting.Category.LIMITER_FAILED,
                    detail = "detail=${status.detail}")
        } else {
            Log.d(TAG, message)
        }
    }

    private fun initialLimiterStatus(): LimiterDiagnosticStatus =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            LimiterDiagnosticStatus(
                state = LimiterDiagnosticState.AVAILABLE,
                available = true,
                attached = false,
                enabled = false,
                detail = "Android 9+ detected; waiting for an EQ audio session"
            )
        } else {
            LimiterDiagnosticStatus(
                state = LimiterDiagnosticState.UNSUPPORTED,
                available = false,
                attached = false,
                enabled = false,
                detail = "DynamicsProcessing requires Android 9 (API 28); Safe fallback active"
            )
        }

    private fun releaseLimiter() {
        resetOrbitGains()
        nightStageInConfig = false
        _nightModeActive.value = false
        val processor = dynamicsProcessor ?: return
        dynamicsProcessor = null
        orbitGainsDirty = false
        try {
            if (processor.hasControl()) processor.enabled = false
        } catch (e: Exception) {
            Log.w(TAG, "Error disabling limiter: ${e.message}")
        } finally {
            try { processor.release() } catch (e: Exception) {
                Log.w(TAG, "Error releasing limiter: ${e.message}")
            }
        }
    }

    /** Debug Orbit shares the already-enabled Balanced processor on this attachment. */
    internal fun orbitAttachmentEpoch(): Long? = attachmentEpoch.takeIf {
        BuildConfig.DEBUG && limiterProtectionRequested && _limiterDiagnosticStatus.value.enabled &&
            dynamicsProcessor != null
    }

    @SuppressLint("NewApi") // dynamicsProcessor is only ever set on Android 9+
    internal fun writeOrbitGains(epoch: Long, gains: OrbitSweep.Gains): Boolean {
        if (epoch != orbitAttachmentEpoch()) return false
        val processor = dynamicsProcessor ?: return false
        return try {
            if (!processor.hasControl()) return false
            // Either channel may already have changed when a later write fails.
            orbitGainsDirty = true
            processor.setInputGainbyChannel(0, gains.leftDb + balanceLeftDb)
            processor.setInputGainbyChannel(1, gains.rightDb + balanceRightDb)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Orbit gain write failed", e)
            false
        }
    }

    @SuppressLint("NewApi") // dynamicsProcessor is only ever set on Android 9+
    internal fun resetOrbitGains() {
        if (!orbitGainsDirty) return
        val processor = dynamicsProcessor ?: return
        if (!runCatching { processor.hasControl() }.getOrDefault(false)) return
        var restored = true
        for (channel in 0 until LIMITER_CHANNEL_COUNT) {
            try {
                processor.setInputGainbyChannel(channel, if (channel == 0) balanceLeftDb else balanceRightDb)
            } catch (e: Exception) {
                restored = false
                Log.w(TAG, "Could not restore Orbit channel $channel", e)
            }
        }
        orbitGainsDirty = !restored
    }

    /** Stereo balance; applied when the Balanced processor is attached (plan S2). */
    fun setBalance(leftDb: Float, rightDb: Float) {
        balanceLeftDb = leftDb.coerceIn(-StereoBalance.MAX_CUT_DB, 0f)
        balanceRightDb = rightDb.coerceIn(-StereoBalance.MAX_CUT_DB, 0f)
        writeBalance()
    }

    /** True when balance can be heard: the processor exists and is enabled. */
    fun isBalanceAvailable(): Boolean = dynamicsProcessor != null && _limiterDiagnosticStatus.value.enabled

    @SuppressLint("NewApi") // dynamicsProcessor is only ever set on Android 9+
    private fun writeBalance() {
        if (orbitGainsDirty) return      // Orbit's next write already includes the balance
        val processor = dynamicsProcessor ?: return
        try {
            if (!processor.hasControl()) return
            processor.setInputGainbyChannel(0, balanceLeftDb)
            processor.setInputGainbyChannel(1, balanceRightDb)
        } catch (e: Exception) {
            Log.w(TAG, "Balance write failed", e)
        }
    }

    // ── Gain application ──────────────────────────────────────────────

    fun applyGains(gains: FloatArray) {
        currentGains = gains.copyOf()
        if (equalizer == null) trySessionZeroFallback()
        applyCurrentGains()
    }

    /** Stores the final target for reattach, but leaves hardware at the last applied step. */
    internal fun prepareGainRamp(gains: FloatArray): PreparedGainRamp? {
        currentGains = gains.copyOf()
        if (equalizer == null) {
            trySessionZeroFallback() // New attachment applies the final target directly.
            return null
        }
        return try {
            val eq = equalizer ?: return null
            val target = mapLevels(eq, gains).map { it.toInt() }.toIntArray()
            val from = appliedLevels?.copyOf()
            if (from == null || from.size != target.size) {
                applyCurrentGains()
                null
            } else {
                PreparedGainRamp(attachmentEpoch, from, target)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare gain ramp: ${e.message}")
            releaseEqualizer()
            null
        }
    }

    /** Rejects steps from a detached or replaced effect. Does not change currentGains. */
    internal fun writeRampStep(epoch: Long, levels: IntArray): Boolean {
        val eq = equalizer ?: return false
        if (epoch != attachmentEpoch || appliedLevels?.size != levels.size) return false
        val previous = appliedLevels ?: return false
        return try {
            val range = eq.bandLevelRange
            val bounded = IntArray(levels.size) { i ->
                levels[i].coerceIn(range[0].toInt(), range[1].toInt())
            }
            for (i in levels.indices) {
                if (bounded[i] != previous[i]) {
                    eq.setBandLevel(i.toShort(), bounded[i].toShort())
                }
            }
            appliedLevels = bounded
            true
        } catch (e: Exception) {
            Log.e(TAG, "Gain ramp write failed: ${e.message}")
            appliedLevels = null // A partial band write is not a valid starting curve.
            releaseEqualizer()
            false
        }
    }

    private fun mapLevels(eq: Equalizer, gains: FloatArray): ShortArray {
        val centers = IntArray(eq.numberOfBands.toInt()) { band -> eq.getCenterFreq(band.toShort()) }
        return EqProfileManager.mapToDeviceBands(centers, gains, eq.bandLevelRange)
    }

    private fun applyCurrentGains() {
        val eq = equalizer ?: run {
            Log.w(TAG, "applyCurrentGains: no equalizer attached")
            return
        }
        try {
            val mappedLevels = mapLevels(eq, currentGains)
            val numBands = mappedLevels.size

            Log.d(TAG, "Applying to $numBands device bands")

            for (i in 0 until numBands) {
                eq.setBandLevel(i.toShort(), mappedLevels[i])
            }
            appliedLevels = mappedLevels.map { it.toInt() }.toIntArray()

            Log.d(TAG, "setBandLevel done")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply gains: ${e.message}")
            CrashReporting.recordHandled(CrashReporting.Category.APPLY_GAINS, e)
            // Session went stale — clear so next call retries
            appliedLevels = null
            releaseEqualizer()
        }
    }

    fun applyFlat() {
        currentGains = FloatArray(8)
        if (equalizer == null) trySessionZeroFallback()
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt()
            for (i in 0 until numBands) {
                eq.setBandLevel(i.toShort(), 0)
            }
            appliedLevels = IntArray(numBands)
            Log.d(TAG, "Flat EQ applied")
        } catch (e: Exception) {
            Log.e(TAG, "Flat EQ failed: ${e.message}")
            appliedLevels = null
            releaseEqualizer()
        }
    }

    fun releaseEqualizer() {
        attachmentEpoch++
        appliedLevels = null
        releaseLimiter()
        try { equalizer?.release() } catch (e: Exception) {
            Log.w(TAG, "Error releasing equalizer: ${e.message}")
        }
        equalizer = null
        _isEqualizerAttached.value = false
    }
}
