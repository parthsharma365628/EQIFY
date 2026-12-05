package com.liteplane.eqify

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.liteplane.eqify.ui.components.*
import com.liteplane.eqify.ui.theme.*

private fun hasRecordPermission(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/**
 * Live spectrum (FEATURES_BATCH4_PLAN.md A, FEATURES_BATCH6_PLAN.md A). The bars are the sound
 * after EQify; the line is the EQ curve in use. The Visualizer comes from [SpectrumSource], which
 * Android gates behind RECORD_AUDIO; it is asked for only here, on the user's tap.
 */
@Composable
internal fun SpectrumSheet(onDismiss: () -> Unit) {
    val c = EqifyTheme.colors
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasRecordPermission(context)) }
    var denied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok; denied = !ok
    }
    var bars by remember { mutableStateOf(FloatArray(SpectrumBars.BARS)) }
    var error by remember { mutableStateOf<String?>(null) }
    val gains by EqState.activeBandGains.collectAsState()
    val eqEnabled by EqState.isEqEnabled.collectAsState()
    val bypassed by EqState.isBypassed.collectAsState()
    val eqOff = !eqEnabled || bypassed

    if (granted) {
        LaunchedEffect(Unit) {
            SpectrumSource.run(33, SpectrumBars.BARS, onBars = { bars = it }, onStatus = { ok ->
                error = if (ok) null else "This phone doesn't allow a live spectrum of its output."
            })
        }
    }

    EqSheet(title = "Live spectrum", subtitle = "What's playing right now, low notes on the left, high on the right.",
        onDismiss = onDismiss) {
        if (!granted) {
            Text("To draw the spectrum, Android needs EQify to have the \"Record audio\" permission. " +
                "EQify only reads its own audio output while the Home screen or this view is open. It never uses " +
                "the microphone and never saves or sends any audio.",
                style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
            if (denied) Text("Permission was declined. You can allow it later in Android Settings → Apps → EQify.",
                style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            PrimaryButton("Allow and show spectrum", { launcher.launch(Manifest.permission.RECORD_AUDIO) })
        } else {
            error?.let { StatusBanner(it, StatusKind.WARNING) }
            val barColor = c.accent
            val trackColor = c.surfaceHighest
            val lineColor = c.textPrimary
            val curve = if (eqOff) FloatArray(SpectrumBars.BARS) else SpectrumBars.curvePoints(gains, SpectrumBars.BARS)
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val n = bars.size
                val gap = 3.dp.toPx()
                val w = (size.width - gap * (n - 1)) / n
                bars.forEachIndexed { i, v ->
                    val x = i * (w + gap)
                    drawRoundRect(trackColor, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 3))
                    val h = size.height * v
                    drawRoundRect(barColor, Offset(x, size.height - h), Size(w, h), CornerRadius(w / 3))
                }
                // The EQ line: 0 dB at mid-height, ±12 dB at the top and bottom.
                fun y(db: Float) = size.height / 2 - db / 12f * (size.height / 2)
                for (i in 0 until curve.size - 1) {
                    drawLine(lineColor, Offset(i * (w + gap) + w / 2, y(curve[i])),
                        Offset((i + 1) * (w + gap) + w / 2, y(curve[i + 1])),
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Text("30 Hz", style = MaterialTheme.typography.labelSmall, color = c.textMuted, modifier = Modifier.weight(1f))
                Text("1 kHz", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                Spacer(Modifier.weight(1f))
                Text("16 kHz", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
            if (eqOff) Text("EQ off", style = MaterialTheme.typography.labelMedium, color = c.textMuted)
            Text("Bars: the sound after EQify. Line: your EQ.",
                style = MaterialTheme.typography.bodySmall, color = c.textFaint)
        }
    }
}

/**
 * A small live spectrum for the Home top bar (FEATURES_BATCH6_PLAN.md B). Reads audio only while
 * Home is resumed and [paused] is false (the full sheet is closed), so it never holds a Visualizer
 * in the background. Before the permission is given it shows short, still bars; a tap opens the sheet.
 */
@Composable
internal fun MiniSpectrum(paused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = EqifyTheme.colors
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumed = true
            else if (event == Lifecycle.Event.ON_PAUSE) resumed = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    var granted by remember { mutableStateOf(hasRecordPermission(context)) }
    LaunchedEffect(resumed, paused) { granted = hasRecordPermission(context) }
    val active = granted && resumed && !paused
    var bars by remember { mutableStateOf(FloatArray(SpectrumBars.MINI_BARS)) }
    var working by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        bars = FloatArray(SpectrumBars.MINI_BARS); working = false
        if (active) SpectrumSource.run(66, SpectrumBars.MINI_BARS, onBars = { bars = it }, onStatus = { working = it })
    }
    val barColor = c.accent
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = "Live spectrum. Opens a larger view." }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(width = 56.dp, height = 20.dp).clip(PillShape)) {
            drawRect(c.surfaceHighest)
            val n = SpectrumBars.MINI_BARS
            val pad = 6.dp.toPx()
            val gap = 2.dp.toPx()
            val w = (size.width - pad * 2 - gap * (n - 1)) / n
            val maxH = size.height - 8.dp.toPx()
            for (i in 0 until n) {
                // Always a little height, so still bars read as a pill of bars, not an empty box.
                val v = if (working) bars[i] else 0f
                val h = maxH * (0.18f + 0.82f * v)
                drawRoundRect(barColor, Offset(pad + i * (w + gap), (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
            }
        }
    }
}
