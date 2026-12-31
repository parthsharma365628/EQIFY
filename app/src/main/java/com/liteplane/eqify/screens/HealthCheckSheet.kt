package com.liteplane.eqify

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.liteplane.eqify.ui.components.*

private const val OLD_APP_ID = "com.example.eqify"

/** What "Check EQify" looks at, read now. */
internal fun healthFacts(
    context: Context,
    eqOn: Boolean,
    mode: OutputProtectionMode,
    limiter: LimiterDiagnosticState,
    limiterText: String,
    notificationAccess: Boolean,
    comparing: Boolean = EqState.isBypassed.value,
    equalizerAttached: Boolean = EqEngine.isEqualizerAttached.value,
    heard: NowPlayingState.TrackObservation? = NowPlayingState.observation.value
) = HealthCheck.Facts(
    eqOn = eqOn,
    comparing = comparing,
    equalizerAttached = equalizerAttached,
    notificationAccess = notificationAccess,
    heardApp = AppSound.APPS.firstOrNull { it.first == heard?.facts?.packageName }?.second,
    balancedMode = mode == OutputProtectionMode.BALANCED,
    limiter = limiter,
    limiterText = limiterText,
    batteryUnrestricted = context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName),
    oldBuildInstalled = runCatching { context.packageManager.getPackageInfo(OLD_APP_ID, 0) }.isSuccess
)

/** Which build and phone a report came from. */
internal fun versionLines(): List<String> = listOf(
    "EQify ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    "Phone: ${Build.MANUFACTURER} ${Build.MODEL}"
)

@Composable
internal fun HealthCheckSheet(
    eqOn: Boolean,
    mode: OutputProtectionMode,
    limiter: LimiterDiagnosticState,
    limiterText: String,
    notificationAccess: Boolean,
    onTurnOn: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val comparing by EqState.isBypassed.collectAsState()
    val attached by EqEngine.isEqualizerAttached.collectAsState()
    val heard by NowPlayingState.observation.collectAsState()

    // Gather again on resume, so a fix shows as soon as the user comes back.
    var resumes by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) resumes++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val facts = remember(resumes, eqOn, mode, limiter, limiterText, notificationAccess, comparing, attached, heard) {
        healthFacts(context, eqOn, mode, limiter, limiterText, notificationAccess, comparing, attached, heard)
    }

    fun open(action: String, data: Uri? = null) {
        runCatching { context.startActivity(Intent(action, data)) }
    }

    EqSheet(title = "Check EQify", onDismiss = onDismiss, actions = {
        TextAction("Copy report", icon = EqIcons.Copy, onClick = {
            clipboard.setText(AnnotatedString(HealthCheck.report(facts, versionLines())))
        })
    }) {
        HealthCheck.items(facts).forEach { item ->
            SettingRow(
                title = item.title,
                subtitle = item.detail,
                icon = if (item.ok) EqIcons.CheckCircle else EqIcons.Warning,
                trailing = item.fix?.let { fix ->
                    {
                        TextAction(fix.label, onClick = {
                            when (fix) {
                                HealthCheck.Fix.TURN_ON -> onTurnOn()
                                HealthCheck.Fix.END_COMPARE -> EqState.setBypassed(false)
                                HealthCheck.Fix.NOTIFICATION_ACCESS ->
                                    open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                HealthCheck.Fix.BATTERY ->
                                    open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                HealthCheck.Fix.OLD_BUILD ->
                                    open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$OLD_APP_ID"))
                            }
                        })
                    }
                }
            )
        }
    }
}
