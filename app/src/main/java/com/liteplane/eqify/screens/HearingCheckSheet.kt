package com.liteplane.eqify

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.liteplane.eqify.ui.components.*
import com.liteplane.eqify.ui.theme.EqifyTheme

private enum class Phase { INTRO, TONES, WRONG_VOLUME, VOLUME_CHANGED, RESULT }

/** Batch 14 B: intro, eight tones, result. The levels stay in memory; only the curve can be saved. */
@Composable
fun HearingCheckSheet(onSave: (FloatArray) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val output by HeadphoneDetector.output.collectAsState()
    val suppressed by HeadphoneDetector.correctionSuppressed.collectAsState()
    val onHeadphones = output != null && output?.kind != AudioOutputKind.SPEAKER && !suppressed
    val close by rememberUpdatedState(onDismiss)

    var phase by remember { mutableStateOf(Phase.INTRO) }
    var step by remember { mutableIntStateOf(0) }
    var level by remember { mutableFloatStateOf(HearingCheck.START_LEVEL_DB) }
    val levels = remember { MutableList(HearingCheck.ORDER.size) { 0f } }
    var startVolume by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    val player = remember { HearingTonePlayer() }
    val focus = remember {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener({ change ->
                if (change < 0) { player.stop(); close() }
            }, Handler(Looper.getMainLooper()))
            .build()
    }

    // Music pauses and the tones play flat until the sheet closes, for any reason.
    if (checking) DisposableEffect(Unit) {
        val wasBypassed = EqState.isBypassed.value
        EqState.setBypassed(true)
        onDispose {
            player.stop()
            EqState.setBypassed(wasBypassed)
            audio.abandonAudioFocusRequest(focus)
        }
    }

    // Leaving the app ends the check, so the tone never plays on in the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP && checking) close() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Unplugging mid-check must not move the tone to the speaker.
    LaunchedEffect(onHeadphones) { if (!onHeadphones && phase == Phase.TONES) phase = Phase.INTRO }

    val band = HearingCheck.ORDER[step]
    if (phase == Phase.TONES) DisposableEffect(step) {
        player.start(EqProfileManager.BAND_CENTERS_HZ[band], level)
        onDispose { player.stop() }
    }

    fun start() {
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        checking = true
        startVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        step = 0
        level = HearingCheck.START_LEVEL_DB
        phase = Phase.TONES
    }

    fun answer(heardAt: Float) {
        levels[band] = heardAt
        level = HearingCheck.START_LEVEL_DB
        when {
            step == 0 && HearingCheck.volumeHint(heardAt) != HearingCheck.VolumeHint.OK -> phase = Phase.WRONG_VOLUME
            step < HearingCheck.ORDER.lastIndex -> step++
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) != startVolume -> phase = Phase.VOLUME_CHANGED
            else -> phase = Phase.RESULT
        }
    }

    val gains = if (phase == Phase.RESULT) HearingCheck.gains(levels) else emptyList()

    EqSheet(
        title = "Hearing check",
        subtitle = if (phase == Phase.TONES) "Tone ${step + 1} of ${HearingCheck.ORDER.size}" else null,
        onDismiss = onDismiss,
        actions = {
            when (phase) {
                Phase.INTRO -> PrimaryButton("Start", ::start, enabled = onHeadphones)
                Phase.TONES -> {
                    if (step > 0) TextAction("Back", { step--; level = HearingCheck.START_LEVEL_DB })
                    TextAction("I can't hear it", { answer(HearingCheck.maxLevelDb(band)) })
                    PrimaryButton("Next", { answer(level) })
                }
                Phase.WRONG_VOLUME, Phase.VOLUME_CHANGED -> PrimaryButton("Start again", ::start, enabled = onHeadphones)
                Phase.RESULT -> {
                    TextAction("Discard", onDismiss)
                    if (gains.any { it != 0f }) PrimaryButton("Save and use", { onSave(gains.toFloatArray()) })
                }
            }
        }
    ) {
        @Composable
        fun line(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = EqifyTheme.colors.textPrimary)
        when (phase) {
            Phase.INTRO -> {
                if (!onHeadphones) StatusBanner("Connect headphones first", StatusKind.WARNING)
                line("Find the sounds you hear less well, and EQify will lift them gently. Takes about 2 minutes. " +
                    "Wear your headphones, sit somewhere quiet, and set the volume to about half.")
                line("This isn't a medical test. If you're worried about your hearing, see a doctor.")
            }
            Phase.TONES -> {
                line("Move the slider until you can only just hear the tone.")
                Slider(
                    value = level,
                    onValueChange = { level = it; player.setLevel(it) },
                    valueRange = HearingCheck.MIN_LEVEL_DB..HearingCheck.maxLevelDb(band)
                )
            }
            Phase.WRONG_VOLUME -> line(
                if (HearingCheck.volumeHint(levels[band]) == HearingCheck.VolumeHint.TURN_UP)
                    "It's too quiet for the check. Turn the volume up a little, then start again."
                else "It's too loud for the check. Turn the volume down a little, then start again.")
            Phase.VOLUME_CHANGED -> line("The volume changed, so the result wouldn't be right.")
            Phase.RESULT -> {
                ToneCurve(gains, contentDescription = "Hearing check curve")
                line(HearingCheck.summary(gains))
                if (gains.any { it != 0f }) line("Saving replaces your current headphone correction, " +
                    "because the tones were played through these headphones without one.")
            }
        }
    }
}
