package com.liteplane.eqify

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.background
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liteplane.eqify.ui.components.*
import com.liteplane.eqify.ui.theme.*
import kotlinx.coroutines.launch

/*
 * Settings (UI_REDESIGN.md §6 "Settings"). UI only: every value and action
 * goes through SettingsViewModel exactly as before, including the
 * notification-access check and auto-enable when access is granted.
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {},
    vm: SettingsViewModel = viewModel()
) {
    val c = EqifyTheme.colors
    val context       = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // ── Persisted settings (from DataStore via ViewModel) ─────────────
    val isEqEnabled        by vm.isEqEnabled.collectAsState(initial = true)
    val autoGenreDetection by vm.autoGenreDetection.collectAsState(initial = true)
    val smoothEqTransitions by vm.smoothEqTransitions.collectAsState(initial = true)
    val outputProtectionMode by vm.outputProtectionMode.collectAsState(
        initial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            OutputProtectionMode.BALANCED
        } else {
            OutputProtectionMode.SAFE
        }
    )
    val limiterStatus by vm.limiterDiagnosticStatus.collectAsState()
    val forceMono          by vm.forceMono.collectAsState(initial = false)
    val volumeAwareBass    by vm.volumeAwareBass.collectAsState(initial = false)
    val notificationBassButton by vm.notificationBassButton.collectAsState(initial = true)
    val loudnessCompensation by vm.loudnessCompensation.collectAsState(initial = false)
    val volumeCapEnabled by vm.volumeCapEnabled.collectAsState(initial = false)
    val volumeCapLevel by vm.volumeCapLevel.collectAsState(initial = VolumeCap.DEFAULT)
    val quietEnabled by vm.quietHoursEnabled.collectAsState(initial = false)
    val quietStart by vm.quietHoursStart.collectAsState(initial = QuietHours.DEFAULT_START)
    val quietEnd by vm.quietHoursEnd.collectAsState(initial = QuietHours.DEFAULT_END)
    val nightMode by vm.nightMode.collectAsState(initial = NightModeSetting.OFF)
    val nightModeUnsupported by vm.nightModeUnsupported.collectAsState()
    val automationEnabled by vm.automationEnabled.collectAsState(initial = false)
    var showAutomationHelp by remember { mutableStateOf(false) }
    var showAppSound by remember { mutableStateOf(false) }
    var showHealthCheck by remember { mutableStateOf(false) }
    val appPresets by vm.appPresets.collectAsState(initial = emptyMap())
    val customPresetNames by vm.customPresetNames.collectAsState(initial = emptyList())
    val balance by vm.balance.collectAsState(initial = 0f)
    val haptics by vm.haptics.collectAsState(initial = true)
    val miniSpectrum by vm.miniSpectrum.collectAsState(initial = true)
    val deviceVolumeMemory by vm.deviceVolumeMemory.collectAsState(initial = false)
    val safeListeningEnabled by vm.safeListeningEnabled.collectAsState(initial = true)
    val safeListeningMode by vm.safeListeningMode.collectAsState(initial = SafeListening.Mode.ADULT)
    val listeningDose by vm.listeningDose.collectAsState(initial = emptyMap())
    var showSafeListeningInfo by remember { mutableStateOf(false) }
    val indianGenres by vm.indianGenres.collectAsState(initial = false)
    val toneTilt by vm.toneTilt.collectAsState(initial = 0f)
    val gentleStart by vm.gentleStart.collectAsState(initial = false)
    val soundPreset by EqState.activePresetName.collectAsState()
    val soundBass by EqState.bassBoostLevel.collectAsState()
    val soundCorrection by EqState.currentHeadphoneCorrection.collectAsState()
    var showWhatsNew by remember { mutableStateOf(false) }
    if (showWhatsNew) WhatsNewSheet(WhatsNew.since(0), onDismiss = { showWhatsNew = false })
    var showActiveSound by remember { mutableStateOf(false) }
    val soundFacts = ActiveSound.Facts(
        eqOn = isEqEnabled, preset = soundPreset, bassDb = soundBass, toneTilt = toneTilt,
        correctionActive = !SoundLayers.isFlat(soundCorrection.toList()),
        loudnessCompensation = loudnessCompensation, nightMode = nightMode,
        balancedRunning = limiterStatus.enabled, balance = balance, forceMono = forceMono,
        volumeLimit = volumeCapLevel.takeIf { volumeCapEnabled }, quietHours = quietEnabled
    )
    val activeSound = ActiveSound.items(soundFacts)
    val extrasBefore by vm.extrasBefore.collectAsState()
    var showListeningDays by remember { mutableStateOf(false) }
    val mediaListenerEnabled  by vm.mediaListenerEnabled.collectAsState(initial = true)
    val headphoneAutoDetect   by vm.headphoneAutoDetect.collectAsState(initial = true)
    val savedLastFmApiKey     by vm.lastFmApiKey.collectAsState(initial = "")
    val cacheMessage          by vm.cacheMessage.collectAsState()
    val historyMessage        by vm.historyMessage.collectAsState()
    val customProfiles by vm.customEqProfiles.collectAsState()
    val customProfilesMessage by vm.customProfilesMessage.collectAsState()
    val genreOverrides by vm.genreOverrides.collectAsState(initial = emptyMap())
    val genreCurvesMessage by vm.genreCurvesMessage.collectAsState()
    val autoUpdateCheck by vm.autoUpdateCheck.collectAsState(initial = true)
    val updateStatus by vm.updateStatus.collectAsState()
    val latestRelease by vm.latestRelease.collectAsState()
    val crashReportingEnabled by vm.crashReportingEnabled.collectAsState()
    val crashReportMessage by vm.crashReportMessage.collectAsState()
    val themeSettings by vm.themeSettings.collectAsState()
    val restorePreview by vm.restorePreview.collectAsState()
    val backupMessage by vm.backupMessage.collectAsState()
    val backupBusy by vm.backupBusy.collectAsState()
    val undoSnapshot by vm.undoSnapshot.collectAsState()
    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.exportBackup(uri) }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.openBackup(uri) }
    val autoBackup by vm.autoBackup.collectAsState(initial = AutoBackupState())
    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) vm.turnOnAutoBackup(uri) }
    // Phones without a file app can't pick a folder; nothing to do then.
    val pickBackupFolder = { runCatching { autoBackupFolderLauncher.launch(null) }; Unit }

    // ── Runtime / permission state ────────────────────────────────────
    var isPermissionGranted by remember { mutableStateOf(isNotificationServiceEnabled(context)) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearCustomProfilesDialog by remember { mutableStateOf(false) }
    var showResetGenreCurvesDialog by remember { mutableStateOf(false) }
    var showOutputProtectionSheet by remember { mutableStateOf(false) }
    var showLastFmSheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showLicencesSheet by remember { mutableStateOf(false) }

    // Refresh permission state when user returns from the system settings screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = isNotificationServiceEnabled(context)
                if (grantedNow && !isPermissionGranted) {
                    // Permission was just granted — enable the feature automatically
                    vm.setMediaListenerEnabled(true)
                }
                isPermissionGranted = grantedNow
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ── Dialogs and sheets ────────────────────────────────────────────
    if (showPermissionDialog) {
        ConfirmDialog(
            title = "Notification access needed",
            message = NotificationAccessInfo.dialogText(
                "To detect music automatically, EQify needs Notification Access. " +
                    "Find EQify on the next screen and turn it on."
            ),
            confirmLabel = "Open settings",
            onConfirm = {
                showPermissionDialog = false
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            onDismiss = { showPermissionDialog = false }
        )
    }
    if (showClearCacheDialog) {
        ConfirmDialog(
            title = "Clear downloaded corrections?",
            message = "Selected AutoEQ corrections will be downloaded again when needed.",
            confirmLabel = "Clear", destructive = true,
            onConfirm = { showClearCacheDialog = false; vm.clearDownloadedCorrections() },
            onDismiss = { showClearCacheDialog = false }
        )
    }
    if (showClearHistoryDialog) {
        ConfirmDialog(
            title = "Clear genre history?",
            message = "Removes local track observations and every saved genre correction. " +
                "Headphone corrections and EQ presets stay intact.",
            confirmLabel = "Clear", destructive = true,
            onConfirm = { showClearHistoryDialog = false; vm.clearGenreHistory() },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
    if (showClearCustomProfilesDialog) {
        ConfirmDialog(
            title = "Clear imported corrections?",
            message = "Deletes every imported correction. If one is in use, no headphone correction is applied.",
            confirmLabel = "Clear", destructive = true,
            onConfirm = { showClearCustomProfilesDialog = false; vm.clearCustomProfiles() },
            onDismiss = { showClearCustomProfilesDialog = false }
        )
    }
    if (showResetGenreCurvesDialog) {
        ConfirmDialog(
            title = "Reset customised genre curves?",
            message = "Every built-in genre you edited (${genreOverrides.keys.sorted().joinToString(", ")}) " +
                "goes back to its default curve. Your own presets stay intact.",
            confirmLabel = "Reset", destructive = true,
            onConfirm = { showResetGenreCurvesDialog = false; vm.resetGenreCurves() },
            onDismiss = { showResetGenreCurvesDialog = false }
        )
    }
    if (showOutputProtectionSheet) {
        OutputProtectionSheet(
            selectedMode = outputProtectionMode,
            limiterStatus = limiterStatus,
            onSelect = { mode ->
                vm.setOutputProtectionMode(mode)
                showOutputProtectionSheet = false
            },
            onDismiss = { showOutputProtectionSheet = false }
        )
    }
    if (showLastFmSheet) {
        LastFmKeySheet(
            savedKey = savedLastFmApiKey,
            onSave = { vm.setLastFmApiKey(it); showLastFmSheet = false },
            onClear = { vm.setLastFmApiKey(""); showLastFmSheet = false },
            onDismiss = { showLastFmSheet = false }
        )
    }
    restorePreview?.let { preview ->
        RestoreBackupSheet(
            preview = preview,
            busy = backupBusy,
            onReplace = { vm.confirmRestore(merge = false) },
            onMerge = { vm.confirmRestore(merge = true) },
            onDismiss = vm::cancelRestore
        )
    }
    if (showAutomationHelp) AutomationHelpSheet(onDismiss = { showAutomationHelp = false })
    if (showAppSound) AppSoundSheet(appPresets, customPresetNames, onSet = vm::setAppPreset, onDismiss = { showAppSound = false })
    if (showHealthCheck) HealthCheckSheet(
        eqOn = isEqEnabled,
        mode = outputProtectionMode,
        limiter = limiterStatus.state,
        limiterText = outputProtectionStatus(outputProtectionMode, limiterStatus),
        notificationAccess = isPermissionGranted,
        onTurnOn = { vm.setEqEnabled(true) },
        onDismiss = { showHealthCheck = false }
    )
    if (showSafeListeningInfo) SafeListeningInfoSheet(onReset = { vm.resetListeningDose(); showSafeListeningInfo = false },
        onDismiss = { showSafeListeningInfo = false })
    if (showListeningDays) ListeningDaysSheet(SafeListening.daily(listeningDose, java.time.LocalDate.now()),
        onDismiss = { showListeningDays = false })
    if (showPrivacySheet) PrivacySheet(onDismiss = { showPrivacySheet = false })
    if (showLicencesSheet) LicencesSheet(onDismiss = { showLicencesSheet = false })

    if (showActiveSound) ActiveSoundSheet(activeSound, eqOn = isEqEnabled, onOff = { vm.forgetExtrasUndo(); vm.turnOff(it) },
        onAllOff = { vm.turnExtrasOff(soundFacts) }, onUndo = (vm::undoExtrasOff).takeIf { extrasBefore != null },
        onDismiss = { showActiveSound = false; vm.forgetExtrasUndo() })

    // ── Search (FEATURES_BATCH20_PLAN.md A) ───────────────────────────
    var searchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    val searching = searchQuery != null
    val searchIndex = remember { SettingsIndex() }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    BackHandler(enabled = searching) { searchQuery = null }

    // ── UI ────────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    val q = searchQuery
                    if (q == null) Text("Settings", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                    else SettingsSearchField(q, { searchQuery = it })
                },
                navigationIcon = {
                    if (searching) IconAction(EqIcons.Back, "Close search", { searchQuery = null }, tint = c.textPrimary)
                    else IconAction(EqIcons.Back, "Back", onNavigateBack, tint = c.textPrimary)
                },
                actions = {
                    if (!searching) IconAction(EqIcons.Search, "Search settings", { searchQuery = "" }, tint = c.textPrimary)
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = c.background)
            )
        },
        containerColor = c.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        // Results of backup and clear actions. Above the list, so they show wherever it is scrolled to.
        val gutter = Modifier.padding(horizontal = EqSpacing.screen).semantics { liveRegion = LiveRegionMode.Polite }
        cacheMessage?.let { StatusBanner(it, StatusKind.NEUTRAL, gutter, onDismiss = vm::dismissCacheMessage) }
        historyMessage?.let { StatusBanner(it, StatusKind.NEUTRAL, gutter, onDismiss = vm::dismissHistoryMessage) }
        customProfilesMessage?.let { StatusBanner(it, StatusKind.NEUTRAL, gutter, onDismiss = vm::dismissCustomProfilesMessage) }
        genreCurvesMessage?.let { StatusBanner(it, StatusKind.NEUTRAL, gutter, onDismiss = vm::dismissGenreCurvesMessage) }
        backupMessage?.let {
            StatusBanner(it, StatusKind.NEUTRAL, gutter,
                actionLabel = if (undoSnapshot != null) "Undo" else null,
                onAction = if (undoSnapshot != null) vm::undoRestore else null,
                onDismiss = vm::dismissBackupMessage)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
        CompositionLocalProvider(LocalSettingsIndex provides searchIndex) {
        Column(
            Modifier
                .fillMaxSize()
                // Hidden behind the results: a screen reader shouldn't read it.
                .then(if (searching) Modifier.clearAndSetSemantics { } else Modifier)
                .verticalScroll(scroll)
                .onGloballyPositioned { searchIndex.column = it }
                .padding(bottom = EqSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)
        ) {
            // DESIGN_REVIEW.md item 6: no cards. Full-width rows with hairlines,
            // grouped by a sentence-case title; banners sit in the screen gutter.
            Group("Appearance") {
                Box(Modifier.findable("Theme and colours", "Mode, accent colour, pure black")) { AppearanceSettings(
                    settings = themeSettings,
                    onMode = vm::setThemeMode,
                    onAccent = vm::setThemeAccent,
                    onDynamic = vm::setDynamicColor,
                    onPureBlack = vm::setPureBlack
                ) }
                RowDivider()
                SwitchRow(
                    title = "Mini spectrum on Home",
                    subtitle = "A small live spectrum in the top bar. Tap it for the full view",
                    checked = miniSpectrum,
                    onCheckedChange = vm::setMiniSpectrum,
                    icon = EqIcons.GraphicEq
                )
            }

            Group("Sound") {
                SettingRow(
                    title = "What's changing your sound",
                    subtitle = if (isEqEnabled) ActiveSound.summary(activeSound) else "EQify is paused",
                    icon = EqIcons.Info,
                    onClick = { showActiveSound = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SwitchRow(
                    title = "Auto EQ",
                    subtitle = if (isEqEnabled) "Applying genre profiles automatically"
                        else "EQ is paused — audio is unmodified",
                    checked = isEqEnabled,
                    onCheckedChange = { vm.setEqEnabled(it) },
                    icon = EqIcons.Equalizer
                )
                RowDivider()
                SwitchRow(
                    title = "Smooth EQ transitions",
                    subtitle = "Gradually shifts EQ when the genre or headphone correction changes",
                    checked = smoothEqTransitions,
                    onCheckedChange = vm::setSmoothEqTransitions,
                    icon = EqIcons.Tune
                )
                RowDivider()
                ValueRow(
                    title = "Output protection",
                    value = outputProtectionMode.label(),
                    subtitle = outputProtectionStatus(outputProtectionMode, limiterStatus),
                    onClick = { showOutputProtectionSheet = true },
                    icon = EqIcons.Warning
                )
                RowDivider()
                SwitchRow(
                    title = "Ease bass at high volume",
                    subtitle = "Above 60% volume, bass boost fades to half at full volume to avoid distortion. Your bass setting stays the same",
                    checked = volumeAwareBass,
                    onCheckedChange = vm::setVolumeAwareBass,
                    icon = EqIcons.Tune
                )
                RowDivider()
                SwitchRow(
                    title = "Loudness compensation",
                    subtitle = "Below half volume, adds a little bass and treble so quiet music still sounds full",
                    checked = loudnessCompensation,
                    onCheckedChange = vm::setLoudnessCompensation,
                    icon = EqIcons.GraphicEq
                )
                RowDivider()
                SwitchRow(
                    title = "Volume limit",
                    subtitle = if (volumeCapEnabled) "Media volume can't go above ${Math.round(volumeCapLevel * 100)}%"
                        else "Set a maximum media volume, for children or to protect hearing",
                    checked = volumeCapEnabled,
                    onCheckedChange = vm::setVolumeCapEnabled,
                    icon = EqIcons.Warning
                )
                if (volumeCapEnabled) {
                    SegmentedToggle(
                        options = listOf(0.5f, 0.6f, 0.7f, 0.8f, 0.9f),
                        selected = volumeCapLevel,
                        onSelect = vm::setVolumeCapLevel,
                        label = { "${Math.round(it * 100)}%" },
                        modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, bottom = EqSpacing.s)
                    )
                }
                RowDivider()
                SwitchRow(
                    title = "Quiet hours",
                    subtitle = if (quietEnabled) "From ${QuietHours.label(quietStart)} to ${QuietHours.label(quietEnd)}, media volume can't go above 50%"
                        else "Limit volume at night, on a schedule",
                    checked = quietEnabled,
                    onCheckedChange = vm::setQuietHoursEnabled,
                    icon = EqIcons.Bedtime
                )
                if (quietEnabled) {
                    Text("Starts", style = MaterialTheme.typography.labelMedium, color = EqifyTheme.colors.textMuted,
                        modifier = Modifier.padding(start = 56.dp))
                    SegmentedToggle(
                        options = QuietHours.START_CHOICES,
                        selected = quietStart,
                        onSelect = vm::setQuietHoursStart,
                        label = { QuietHours.label(it) },
                        modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, bottom = EqSpacing.s)
                    )
                    Text("Ends", style = MaterialTheme.typography.labelMedium, color = EqifyTheme.colors.textMuted,
                        modifier = Modifier.padding(start = 56.dp))
                    SegmentedToggle(
                        options = QuietHours.END_CHOICES,
                        selected = quietEnd,
                        onSelect = vm::setQuietHoursEnd,
                        label = { QuietHours.label(it) },
                        modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, bottom = EqSpacing.s)
                    )
                }
                RowDivider()
                SettingRow(
                    title = "Night mode",
                    subtitle = when {
                        nightModeUnsupported -> "Not supported on this phone."
                        outputProtectionMode != OutputProtectionMode.BALANCED ||
                            limiterStatus.state == LimiterDiagnosticState.FAILED ||
                            limiterStatus.state == LimiterDiagnosticState.UNSUPPORTED ->
                            "Needs Balanced output protection."
                        nightMode == NightModeSetting.QUIET_HOURS && !quietEnabled -> "Turn on Quiet hours to use this."
                        else -> "Softens loud parts and lifts quiet ones, for listening at low volume"
                    },
                    icon = EqIcons.Bedtime
                )
                SegmentedToggle(
                    options = NightModeSetting.entries,
                    selected = nightMode,
                    onSelect = vm::setNightMode,
                    label = {
                        when (it) {
                            NightModeSetting.OFF -> "Off"
                            NightModeSetting.QUIET_HOURS -> "Quiet hours"
                            NightModeSetting.ON -> "On"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, bottom = EqSpacing.s)
                )
                RowDivider()
                ToneTiltRow(toneTilt, vm::setToneTilt)
                RowDivider()
                // Stereo balance (FEATURES_BATCH4_PLAN.md S2): needs the Balanced processor.
                BalanceRow(balance = balance, available = limiterStatus.enabled,
                    onChange = vm::setBalance, onOpenSystem = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    })
                RowDivider()
                SettingRow(
                    title = "Sound per app",
                    subtitle = if (appPresets.isEmpty()) "Same as default for every app"
                        else "${appPresets.size} app${if (appPresets.size == 1) "" else "s"} with ${if (appPresets.size == 1) "its" else "their"} own preset",
                    icon = EqIcons.Equalizer,
                    onClick = { showAppSound = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SwitchRow(
                    title = "Remember volume per device",
                    subtitle = "Each pair of headphones, the car and the speaker get back their last volume when they connect",
                    checked = deviceVolumeMemory,
                    onCheckedChange = vm::setDeviceVolumeMemory,
                    icon = EqIcons.Bluetooth
                )
                RowDivider()
                SwitchRow(
                    title = "Gentle start",
                    subtitle = "When headphones connect, volume above 50% is lowered to 50%",
                    checked = gentleStart,
                    onCheckedChange = vm::setGentleStart,
                    icon = EqIcons.Headphones
                )
                RowDivider()
                SwitchRow(
                    title = "Slider ticks",
                    subtitle = "A light tick per dB while dragging EQ sliders, stronger at 0 dB",
                    checked = haptics,
                    onCheckedChange = vm::setHaptics,
                    icon = EqIcons.Tune
                )
                RowDivider()
                SwitchRow(
                    title = "Bass button in notification",
                    subtitle = "Cycle bass boost (Off, +3, +6, +9 dB) from the EQify notification",
                    checked = notificationBassButton,
                    onCheckedChange = vm::setNotificationBassButton,
                    icon = EqIcons.Equalizer
                )
                RowDivider()
                SwitchRow(
                    title = "Force mono",
                    subtitle = "Combine left and right channels. Not supported on every phone",
                    checked = forceMono,
                    onCheckedChange = { vm.setForceMono(it) },
                    icon = EqIcons.Headphones
                )
            }

            Group("Detection") {
                SwitchRow(
                    title = "Song detection",
                    subtitle = if (isPermissionGranted) "Reads the song title and artist from supported music apps"
                        else "Notification access required to detect music",
                    checked = mediaListenerEnabled && isPermissionGranted,
                    onCheckedChange = { newValue ->
                        if (newValue) {
                            if (isPermissionGranted) vm.setMediaListenerEnabled(true) else showPermissionDialog = true
                        } else {
                            vm.setMediaListenerEnabled(false)
                        }
                    },
                    icon = EqIcons.Music
                )
                RowDivider()
                SwitchRow(
                    title = "Auto-genre detection",
                    subtitle = if (autoGenreDetection) "EQ profile updates with each track"
                        else "EQ profile stays fixed — switch manually in the EQ tab",
                    checked = autoGenreDetection,
                    onCheckedChange = { vm.setAutoGenreDetection(it) },
                    icon = EqIcons.GraphicEq
                )
                RowDivider()
                SwitchRow(
                    title = "Headphone auto-detection",
                    subtitle = if (headphoneAutoDetect)
                        "Picks the correction for Bluetooth, USB-C and wired headphones, remembers your choices, and turns it off on the phone speaker"
                        else "Headphone selection stays fixed, on every output",
                    checked = headphoneAutoDetect,
                    onCheckedChange = { vm.setHeadphoneAutoDetect(it) },
                    icon = EqIcons.Bluetooth
                )
                RowDivider()
                SwitchRow(
                    title = "Indian music genres",
                    subtitle = "Automatic EQ also uses Bollywood, Punjabi, South Indian and Indian Classical",
                    checked = indianGenres,
                    onCheckedChange = vm::setIndianGenres,
                    icon = EqIcons.Music
                )
                RowDivider()
                ValueRow(
                    title = "Last.fm API key",
                    value = if (savedLastFmApiKey.isBlank()) "Not set" else "Set",
                    subtitle = "Optional. Improves genre detection",
                    onClick = { showLastFmSheet = true },
                    icon = EqIcons.Edit
                )
            }

            Group("Safe listening") {
                val weekly = SafeListening.weekly(listeningDose, java.time.LocalDate.now())
                SwitchRow(
                    title = "Listening allowance",
                    subtitle = if (safeListeningEnabled) "This week: about ${SafeListening.percent(weekly)}% (estimated). Reminders at 100%"
                        else "Track your weekly listening against WHO safe-listening guidance",
                    checked = safeListeningEnabled,
                    onCheckedChange = vm::setSafeListeningEnabled,
                    icon = EqIcons.Headphones
                )
                if (safeListeningEnabled) {
                    SegmentedToggle(
                        options = SafeListening.Mode.entries.toList(),
                        selected = safeListeningMode,
                        onSelect = vm::setSafeListeningMode,
                        label = { if (it == SafeListening.Mode.ADULT) "Adults" else "Sensitive" },
                        modifier = Modifier.fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, bottom = EqSpacing.s)
                    )
                }
                RowDivider()
                if (safeListeningEnabled) {
                    SettingRow(
                        title = "Listening by day",
                        subtitle = "How the last 7 days add up",
                        icon = EqIcons.GraphicEq,
                        onClick = { showListeningDays = true },
                        trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                    )
                    RowDivider()
                }
                SettingRow(
                    title = "How this works",
                    subtitle = "What's estimated, and the WHO guidance it follows",
                    icon = EqIcons.Info,
                    onClick = { showSafeListeningInfo = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
            }

            Group("Automation") {
                SwitchRow(
                    title = "Allow other apps to control EQify",
                    subtitle = "Lets Tasker and similar apps turn EQ on or off, set bass or a preset, or start the sleep timer",
                    checked = automationEnabled,
                    onCheckedChange = vm::setAutomationEnabled,
                    icon = EqIcons.Tune
                )
                RowDivider()
                SettingRow(
                    title = "How to use automation",
                    subtitle = "Commands for Tasker, and the shortcuts on EQify's app icon",
                    icon = EqIcons.Info,
                    onClick = { showAutomationHelp = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
            }

            Group("Backup & restore") {
                SettingRow(
                    title = "Back up settings",
                    subtitle = "Save presets, genre curves, devices and settings to a file",
                    icon = EqIcons.Save,
                    enabled = !backupBusy,
                    onClick = { saveBackupLauncher.launch(vm.backupFileName()) }
                )
                RowDivider()
                SettingRow(
                    title = "Restore from backup",
                    subtitle = "Open an EQify backup file. You review it before anything changes",
                    icon = EqIcons.FileOpen,
                    enabled = !backupBusy,
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                )
                RowDivider()
                SwitchRow(
                    title = "Automatic backup",
                    subtitle = when {
                        autoBackup.folder == null -> "Save a backup every week to a folder you choose"
                        autoBackup.failed -> "The last backup didn't work. Choose the folder again"
                        autoBackup.lastAt > 0L -> "Last saved " + java.text.DateFormat
                            .getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(autoBackup.lastAt)) +
                            ". Runs weekly when you open EQify, and keeps the newest ${AutoBackupRules.KEEP}"
                        else -> "Saving the first backup"
                    },
                    checked = autoBackup.folder != null,
                    onCheckedChange = { if (it) pickBackupFolder() else vm.turnOffAutoBackup() },
                    icon = EqIcons.Save
                )
                if (autoBackup.folder != null) TextAction("Change folder", pickBackupFolder,
                    modifier = Modifier.padding(start = 48.dp))
            }

            Group("Data & privacy") {
                SettingRow(
                    title = "About your data",
                    subtitle = "What is sent, what stays on this device",
                    icon = EqIcons.Info,
                    onClick = { showPrivacySheet = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SettingRow(
                    title = "Imported corrections",
                    subtitle = "GraphicEQ imports stored on this device",
                    icon = EqIcons.GraphicEq,
                    trailing = { ValueReadout(customProfiles.size.toFloat(), "", decimals = 0, color = c.textMuted) }
                )
                RowDivider()
                SettingRow(
                    title = "Clear genre history",
                    subtitle = "Remove local track observations and genre corrections",
                    icon = EqIcons.Delete, destructive = true,
                    onClick = { showClearHistoryDialog = true }
                )
                RowDivider()
                if (genreOverrides.isNotEmpty()) {
                    SettingRow(
                        title = "Reset customised genre curves (${genreOverrides.size})",
                        subtitle = "Return edited built-in genres to their default curves",
                        icon = EqIcons.Reset, destructive = true,
                        onClick = { showResetGenreCurvesDialog = true }
                    )
                    RowDivider()
                }
                SettingRow(
                    title = "Clear downloaded corrections",
                    subtitle = "Remove locally cached AutoEQ curves",
                    icon = EqIcons.Delete, destructive = true,
                    onClick = { showClearCacheDialog = true }
                )
                RowDivider()
                SettingRow(
                    title = "Clear imported corrections",
                    subtitle = "Delete local imports without clearing downloaded corrections",
                    icon = EqIcons.Delete, destructive = true,
                    onClick = { showClearCustomProfilesDialog = true }
                )
            }

            Group("Feedback") {
                SettingRow(
                    title = "Check EQify",
                    subtitle = "See what's working and what to fix",
                    icon = EqIcons.CheckCircle,
                    onClick = { showHealthCheck = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SettingRow(
                    title = "Send feedback",
                    subtitle = "Opens your email app — bug reports and ideas welcome",
                    icon = EqIcons.Share,
                    onClick = {
                        val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                            if (BuildConfig.FEEDBACK_EMAIL.isNotBlank())
                                putExtra(Intent.EXTRA_EMAIL, arrayOf(BuildConfig.FEEDBACK_EMAIL))
                            putExtra(Intent.EXTRA_SUBJECT, "EQify ${BuildConfig.VERSION_NAME} feedback")
                            putExtra(Intent.EXTRA_TEXT, feedbackTemplate(healthFacts(context, isEqEnabled,
                                outputProtectionMode, limiterStatus.state,
                                outputProtectionStatus(outputProtectionMode, limiterStatus), isPermissionGranted)))
                        }
                        runCatching { context.startActivity(Intent.createChooser(mail, "Send feedback")) }
                    }
                )
                RowDivider()
                if (vm.crashReportingConfigured) {
                    SwitchRow(
                        title = "Send crash reports",
                        subtitle = "Crash and error details (device model, Android and app version, stack trace) help fix bugs. " +
                            "Song titles, artists, headphone names and keys are removed first.",
                        checked = crashReportingEnabled,
                        onCheckedChange = { vm.setCrashReportingEnabled(it) },
                        icon = EqIcons.Error
                    )
                } else {
                    SettingRow(title = "Crash reports", subtitle = "Not configured in this build",
                        icon = EqIcons.Error, enabled = false)
                }
            }

            Group("About") {
                SettingRow(title = "Version", icon = EqIcons.Info,
                    trailing = { Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelLarge, color = c.textMuted) })
                RowDivider()
                SettingRow(
                    title = "What's new",
                    subtitle = "The latest additions, and where to find them",
                    icon = EqIcons.Info,
                    onClick = { showWhatsNew = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                val available = (updateStatus as? UpdateChecker.Status.Available)?.release ?: latestRelease
                SettingRow(
                    title = if (available != null) "Update available: ${available.version}" else "Check for updates",
                    subtitle = when {
                        updateStatus is UpdateChecker.Status.Checking -> "Checking…"
                        available != null -> "Tap to open the download page and release notes"
                        updateStatus is UpdateChecker.Status.UpToDate -> "You're up to date"
                        updateStatus is UpdateChecker.Status.Failed -> "Couldn't check right now. Try again later"
                        else -> "Looks for a newer version on GitHub"
                    },
                    icon = EqIcons.Download,
                    onClick = {
                        if (available != null) openUrl(context, available.url) else vm.checkForUpdatesNow()
                    },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SwitchRow(
                    title = "Automatic update checks",
                    subtitle = "Once a day, asks GitHub for the latest version",
                    checked = autoUpdateCheck,
                    onCheckedChange = { vm.setAutoUpdateCheck(it) },
                    icon = EqIcons.Info
                )
                RowDivider()
                SettingRow(
                    title = "Show the tour again",
                    subtitle = "A quick look at what EQify does, and its permissions",
                    icon = EqIcons.Info,
                    onClick = { Onboarding.show() },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
                RowDivider()
                SettingRow(title = "AutoEQ database", subtitle = "Served from GitHub Pages + on-device cache",
                    icon = EqIcons.Download)
                RowDivider()
                SettingRow(
                    title = "Open-source licences",
                    subtitle = "Libraries, font and data EQify is built with",
                    icon = EqIcons.Info,
                    onClick = { showLicencesSheet = true },
                    trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) }
                )
            }

            if (vm.isDebugBuild) {
                Group("Debug") {
                    val orbitRequested by OrbitPrototype.requested.collectAsState()
                    val orbitStatus by OrbitPrototype.status.collectAsState()
                    SwitchRow(
                        title = "Orbit prototype",
                        checked = orbitRequested,
                        onCheckedChange = OrbitPrototype::request,
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            orbitStatus.message
                        } else {
                            "Orbit requires Android 9 or later."
                        },
                        icon = EqIcons.GraphicEq,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    )
                    RowDivider()
                    SettingRow(
                        title = "Send test error",
                        subtitle = crashReportMessage ?: "Sends a handled test event to Sentry",
                        icon = EqIcons.Play,
                        onClick = { vm.sendTestCrashReport() }
                    )
                    RowDivider()
                    SettingRow(
                        title = "Crash app",
                        subtitle = "Crashes EQify on purpose; reopen it so the report uploads",
                        icon = EqIcons.Warning, destructive = true,
                        onClick = { vm.crashAppForTest() }
                    )
                }
            }
        }
        }
        searchQuery?.let { q ->
            SettingsSearchResults(q, searchIndex, onPick = { entry ->
                searchQuery = null
                // A little above the row, so its group title or neighbour gives context.
                searchIndex.top(entry.title)?.let { y ->
                    scope.launch { scroll.animateScrollTo((y.toInt() - scroll.viewportSize / 4).coerceAtLeast(0)) }
                }
            })
        }
        }
        }
    }
}

// ── Batch 4 rows (FEATURES_BATCH4_PLAN.md) ────────────────────────────

@Composable
private fun BalanceRow(balance: Float, available: Boolean, onChange: (Float) -> Unit, onOpenSystem: () -> Unit) {
    val c = EqifyTheme.colors
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: balance
    Column(Modifier.findable("Stereo balance", null).fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, top = EqSpacing.s, bottom = EqSpacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Stereo balance", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(StereoBalance.label(shown), style = MaterialTheme.typography.labelMedium, color = c.textMuted)
        }
        Slider(
            value = shown, valueRange = -100f..100f, steps = 39, enabled = available,
            onValueChange = { dragging = StereoBalance.normalise(it) },
            onValueChangeFinished = { dragging?.let(onChange); dragging = null }
        )
        if (!available) {
            Text("Needs Balanced output protection on Android 9 or later. You can also use Android's own balance in Accessibility settings.",
                style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            TextAction("Open Accessibility settings", onOpenSystem)
        } else if (balance != 0f) {
            TextAction("Centre", { onChange(0f) })
        }
    }
}

@Composable
private fun SafeListeningInfoSheet(onReset: () -> Unit, onDismiss: () -> Unit) {
    val c = EqifyTheme.colors
    EqSheet(title = "Safe listening", subtitle = "Based on the WHO–ITU safe listening standard.", onDismiss = onDismiss) {
        Text("The WHO suggests a weekly sound allowance: 80 dB for 40 hours for adults, or 75 dB for 40 hours in sensitive mode " +
            "(children, or if you want to be careful). Every 3 dB louder halves the time.",
            style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Text("EQify can't measure the sound at your ears, so it estimates: your media volume, Android's volume curve, " +
            "a 100 dB maximum for headphones at full volume, and your EQ boost. It counts only while music plays on " +
            "headphones, over the last 7 days.",
            style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
        Text("You'll get a reminder at 100%, 200% and so on, with options to lower the volume or turn on the volume limit. " +
            "Some phones (Android 14 and later) also warn you themselves.",
            style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
        Text("Your listening allowance stays on this phone and isn't included in backups.",
            style = MaterialTheme.typography.bodySmall, color = c.textFaint)
        TextAction("Reset this week's count", onReset, destructive = true)
    }
}

/** Everything on top of the preset, each with its own off switch (FEATURES_BATCH20_PLAN.md B). */
@Composable
private fun ActiveSoundSheet(items: List<ActiveSound.Item>, eqOn: Boolean, onOff: (ActiveSound.Off) -> Unit,
                             onAllOff: () -> Unit, onUndo: (() -> Unit)?, onDismiss: () -> Unit) {
    EqSheet(
        title = "What's changing your sound",
        subtitle = if (eqOn) "Everything that is on right now." else "EQify is paused, so your music plays without EQ.",
        onDismiss = onDismiss,
        actions = {
            if (onUndo != null) TextAction("Undo", onUndo)
            // Volume limits stay on: they protect hearing.
            else if (ActiveSound.extras(items).size > 1) TextAction("Turn sound extras off", onAllOff)
            PrimaryButton("Done", onDismiss)
        }
    ) {
        items.forEach { item ->
            SettingRow(title = item.title, subtitle = item.detail, trailing = item.off?.let { off ->
                { TextAction("Turn off", { onOff(off) },
                    modifier = Modifier.semantics { contentDescription = "Turn off ${item.title}" }) }
            })
        }
        if (items.isEmpty()) Text("Nothing else is on.", style = MaterialTheme.typography.bodyMedium, color = EqifyTheme.colors.textMuted)
    }
}

/** Overall tone (FEATURES_BATCH19_PLAN.md A). */
@Composable
private fun ToneTiltRow(value: Float, onChange: (Float) -> Unit) {
    val c = EqifyTheme.colors
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: value
    Column(Modifier.findable("Overall tone", "Warmer or brighter for every preset and genre").fillMaxWidth().padding(start = 56.dp, end = EqSpacing.m, top = EqSpacing.s, bottom = EqSpacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Overall tone", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(ToneTilt.label(shown), style = MaterialTheme.typography.labelMedium, color = c.textMuted)
        }
        Text("Warmer or brighter for every preset and genre", style = MaterialTheme.typography.bodySmall, color = c.textMuted)
        Slider(
            value = shown, valueRange = -ToneTilt.MAX..ToneTilt.MAX, steps = (2 * ToneTilt.MAX).toInt() - 1,
            onValueChange = { dragging = ToneTilt.normalise(it) },
            onValueChangeFinished = { dragging?.let(onChange); dragging = null },
            modifier = Modifier.semantics { contentDescription = "Overall tone"; stateDescription = ToneTilt.label(shown) }
        )
        if (value != 0f) TextAction("Back to neutral", { onChange(0f) })
    }
}

/** The rolling allowance split into days (FEATURES_BATCH17_PLAN.md B). */
@Composable
private fun ListeningDaysSheet(days: List<Pair<java.time.LocalDate, Double>>, onDismiss: () -> Unit) {
    val c = EqifyTheme.colors
    val locale = java.util.Locale.getDefault()
    val evenShare = 1.0 / SafeListening.WINDOW_DAYS
    val top = maxOf(days.maxOf { it.second }, evenShare)
    EqSheet(
        title = "Listening by day",
        subtitle = "About ${SafeListening.percent(days.sumOf { it.second })}% of the weekly allowance used (estimated).",
        onDismiss = onDismiss
    ) {
        days.asReversed().forEachIndexed { i, (date, dose) ->
            val name = if (i == 0) "Today" else date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, locale)
            Row(
                Modifier.fillMaxWidth().clearAndSetSemantics {
                    contentDescription = "$name: about ${SafeListening.percent(dose)}%"
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary, modifier = Modifier.weight(0.22f))
                Box(Modifier.weight(0.6f).height(16.dp).clip(EqifyShapes.small).background(c.surfaceHighest)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((dose / top).toFloat().coerceIn(0f, 1f))
                        .background(if (dose > evenShare) c.warning else c.accent))
                }
                Text("${SafeListening.percent(dose)}%", style = MaterialTheme.typography.labelMedium.tabular(),
                    color = c.textMuted, textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(0.18f))
            }
        }
        Text("An even week is about ${SafeListening.percent(evenShare)}% a day. Days above that have a different colour. " +
            "One loud day is fine if the week stays under 100%.",
            style = MaterialTheme.typography.bodySmall, color = c.textMuted)
    }
}

// ── Automation (FEATURES_BATCH3_PLAN.md §E) ───────────────────────────

@Composable
private fun AutomationHelpSheet(onDismiss: () -> Unit) {
    val c = EqifyTheme.colors
    EqSheet(
        title = "Automation",
        subtitle = "Long-press EQify's icon for Pause or resume, Change bass, Sleep in 30 min and your first two favourites.",
        onDismiss = onDismiss
    ) {
        Text("In Tasker, use Send Intent with Target: Broadcast Receiver and one of these actions:",
            style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        listOf(
            "com.liteplane.eqify.action.SET_EQ" to "extra enabled: true or false",
            "com.liteplane.eqify.action.SET_BASS" to "extra level: 0, 3, 6 or 9",
            "com.liteplane.eqify.action.SET_PRESET" to "extra name: a preset name",
            "com.liteplane.eqify.action.SET_AUTO_GENRE" to "extra enabled: true or false",
            "com.liteplane.eqify.action.SLEEP_TIMER" to "extra minutes: 1–240, or 0 to cancel",
            "com.liteplane.eqify.action.NEXT_PRESET" to "no extra: your next favourite preset"
        ).forEach { (action, extra) ->
            Column {
                Text(action, style = MaterialTheme.typography.bodySmall.tabular(), color = c.textPrimary)
                Text(extra, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
            }
        }
        Text("Commands only work while \"Allow other apps\" is on. If EQify isn't running, the setting is saved " +
            "and used when it next starts; the sleep timer needs EQify running.",
            style = MaterialTheme.typography.bodySmall, color = c.textFaint)
    }
}

// ── Backup and restore (FEATURES_BATCH2_PLAN.md §3) ───────────────────

@Composable
private fun RestoreBackupSheet(
    preview: SettingsViewModel.RestorePreview,
    busy: Boolean,
    onReplace: () -> Unit,
    onMerge: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = EqifyTheme.colors
    val made = buildList {
        preview.appVersion?.let { add("EQify $it") }
        preview.createdAt?.takeIf { it > 0 }?.let {
            add(java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString())
        }
    }.joinToString(", ")
    EqSheet(
        title = "Restore backup?",
        subtitle = if (made.isNotEmpty()) "Made with $made." else null,
        onDismiss = onDismiss
    ) {
        Text("This backup has ${preview.data.summary()}.", style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
        Text("Replace: your presets, genre curves, devices and settings become the backup's.",
            style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
        Text("Merge: keeps everything you have and adds what's missing. Your settings stay.",
            style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
        Text("You can undo this until EQify closes. Backups include headphone and device names; " +
            "the file stays on this phone unless you share it.",
            style = MaterialTheme.typography.bodySmall, color = c.textFaint)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            TonalButton("Merge", onMerge, Modifier.weight(1f), enabled = !busy)
            PrimaryButton("Replace", onReplace, Modifier.weight(1f), enabled = !busy)
        }
    }
}

// ── Layout helpers ────────────────────────────────────────────────────

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    // SectionHeader adds 4 dp of its own; 12 more lines the title up with row text at 16 dp.
    SectionHeader(title, modifier = Modifier.padding(start = EqSpacing.m, top = EqSpacing.l))
    CompositionLocalProvider(LocalSettingsGroup provides title) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
    HorizontalDivider(color = EqifyTheme.colors.outline)
}

@Composable
private fun RowDivider() = HorizontalDivider(color = EqifyTheme.colors.outline, modifier = Modifier.padding(start = 56.dp))

// ── Output protection ─────────────────────────────────────────────────

private fun OutputProtectionMode.label() = when (this) {
    OutputProtectionMode.BALANCED -> "Balanced"
    OutputProtectionMode.SAFE -> "Safe"
    OutputProtectionMode.OFF -> "Off"
}

/** Same status wording as before, describing what is actually active. */
private fun outputProtectionStatus(mode: OutputProtectionMode, limiter: LimiterDiagnosticStatus): String = when (mode) {
    OutputProtectionMode.BALANCED -> when (limiter.state) {
        LimiterDiagnosticState.ENABLED -> "Limiter active"
        LimiterDiagnosticState.ATTACHED -> "Ready when EQ is active"
        LimiterDiagnosticState.AVAILABLE -> "Preparing limiter"
        LimiterDiagnosticState.FAILED,
        LimiterDiagnosticState.UNSUPPORTED -> "Using Safe because the limiter isn't available"
    }
    OutputProtectionMode.SAFE -> when (limiter.state) {
        LimiterDiagnosticState.FAILED,
        LimiterDiagnosticState.UNSUPPORTED -> "Balanced unavailable on this device"
        else -> "Maximum compatible protection"
    }
    OutputProtectionMode.OFF -> "No output protection"
}

@Composable
private fun OutputProtectionSheet(
    selectedMode: OutputProtectionMode,
    limiterStatus: LimiterDiagnosticStatus,
    onSelect: (OutputProtectionMode) -> Unit,
    onDismiss: () -> Unit
) {
    val c = EqifyTheme.colors
    val balancedAvailable = limiterStatus.state != LimiterDiagnosticState.FAILED &&
        limiterStatus.state != LimiterDiagnosticState.UNSUPPORTED
    EqSheet(
        title = "Output protection",
        subtitle = "How EQify handles peaks created by boosted EQ bands.",
        onDismiss = onDismiss
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            ProtectionOption(
                mode = OutputProtectionMode.BALANCED, selectedMode = selectedMode, title = "Balanced",
                description = "Uses Android's real-time limiter to catch peaks while keeping the requested EQ curve.",
                caution = "Android 9+ only. Very loud peaks may be reduced slightly.",
                enabled = balancedAvailable, onSelect = onSelect
            )
            if (!balancedAvailable) {
                StatusBanner(
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P)
                        "Balanced requires Android 9 or newer. Safe is selected automatically."
                    else "The limiter could not start on this device. Safe is selected automatically.",
                    StatusKind.WARNING
                )
            }
            ProtectionOption(
                mode = OutputProtectionMode.SAFE, selectedMode = selectedMode, title = "Safe",
                description = "Reduces EQ band gains proportionally when the strongest boost exceeds +6 dB.",
                caution = "Large boosts sound less pronounced because the curve is reduced.",
                onSelect = onSelect
            )
            ProtectionOption(
                mode = OutputProtectionMode.OFF, selectedMode = selectedMode, title = "Off",
                description = "Applies the EQ curve without output protection.",
                caution = "High boosts can clip or distort. Lower the gains or listening volume if needed.",
                onSelect = onSelect
            )
        }
        Text(
            "Limiter state: ${limiterStatus.state.name.lowercase()}." +
                (limiterStatus.sessionId?.let { " Audio session $it." } ?: ""),
            style = MaterialTheme.typography.bodySmall.tabular(), color = c.textFaint
        )
    }
}

@Composable
private fun ProtectionOption(
    mode: OutputProtectionMode,
    selectedMode: OutputProtectionMode,
    title: String,
    description: String,
    caution: String,
    enabled: Boolean = true,
    onSelect: (OutputProtectionMode) -> Unit
) {
    val c = EqifyTheme.colors
    val selected = selectedMode == mode
    Surface(
        shape = EqifyShapes.medium,
        color = if (selected) c.accentContainer else c.surfaceHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { onSelect(mode) }
                .padding(EqSpacing.m),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Spacer(Modifier.width(EqSpacing.m))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall,
                    color = when { !enabled -> c.textFaint; selected -> c.onAccentContainer; else -> c.textPrimary })
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = if (selected) c.onAccentContainer else c.textMuted)
                Text("Caution: $caution", style = MaterialTheme.typography.bodySmall,
                    color = if (selected) c.onAccentContainer else c.textMuted)
            }
        }
    }
}

// ── Last.fm key ───────────────────────────────────────────────────────

@Composable
private fun LastFmKeySheet(savedKey: String, onSave: (String) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    var draft by remember(savedKey) { mutableStateOf(savedKey) }
    EqSheet(
        title = "Last.fm API key",
        subtitle = "Optional. Sent only to Last.fm over HTTPS.",
        onDismiss = onDismiss,
        actions = {
            if (savedKey.isNotEmpty()) TextAction("Clear", onClear, destructive = true)
            PrimaryButton("Save", { onSave(draft) }, enabled = draft.trim() != savedKey)
        }
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("API key") },
            placeholder = { Text("Paste your Last.fm API key") },
            visualTransformation = PasswordVisualTransformation()
        )
    }
}

// ── Privacy ───────────────────────────────────────────────────────────

@Composable
private fun PrivacySheet(onDismiss: () -> Unit) {
    EqSheet(title = "About your data", onDismiss = onDismiss) {
        PrivacyPoint(EqIcons.Music, "Song detection",
            "The song title and artist may be sent to iTunes, to Last.fm (only if you add a key) and to the configured EQify genre service.")
        PrivacyPoint(EqIcons.GraphicEq, "Stored on this device",
            "Title, artist, time and the detected or chosen genre are kept locally for recent tracks and the genre mix. Clear them any time in Data & privacy.")
        PrivacyPoint(EqIcons.Headphones, "Headphone corrections",
            "A correction is downloaded only after you select a headphone.")
        PrivacyPoint(EqIcons.FileOpen, "Imported files",
            "GraphicEQ files are converted and stored on this device. They are not uploaded.")
        PrivacyPoint(EqIcons.Download, "Update checks",
            "Once a day (if on), EQify asks GitHub for the latest version. GitHub sees your IP address, nothing else.")
        PrivacyPoint(EqIcons.Error, "Crash reports",
            "If crash reports are on, crash and error details are sent to Sentry without song titles, artists, headphone names or keys.")
        val context = LocalContext.current
        TextAction("Read the full privacy policy", onClick = { openUrl(context, ReleaseLinks.PRIVACY_POLICY) })
    }
}

/** Public pages for this build (the code repository itself is private). */
private object ReleaseLinks {
    const val PRIVACY_POLICY = "https://github.com/parthsharma365628/eqify-releases/blob/main/PRIVACY.md"
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

@Composable
private fun PrivacyPoint(@DrawableRes icon: Int, title: String, body: String) {
    val c = EqifyTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        EqIcon(icon, null, tint = c.textMuted, size = 20.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = c.textMuted)
        }
    }
}

// ── Open-source licences ──────────────────────────────────────────────

private data class Credit(val name: String, val licence: String, val url: String)

private val credits = listOf(
    Credit("AutoEq headphone measurements (Jaakko Pasanen)", "MIT License", "https://github.com/jaakkopasanen/AutoEq"),
    Credit("Archivo font (Omnibus-Type)", "SIL Open Font License 1.1", "https://github.com/Omnibus-Type/Archivo"),
    Credit("AndroidX and Jetpack Compose", "Apache License 2.0", "https://developer.android.com/jetpack/androidx"),
    Credit("Kotlin and kotlinx.coroutines", "Apache License 2.0", "https://github.com/Kotlin/kotlinx.coroutines"),
    Credit("Retrofit and OkHttp (Square)", "Apache License 2.0", "https://github.com/square/retrofit"),
    Credit("Gson (Google)", "Apache License 2.0", "https://github.com/google/gson"),
    Credit("ZXing core", "Apache License 2.0", "https://github.com/zxing/zxing"),
    Credit("Sentry Android SDK", "MIT License", "https://github.com/getsentry/sentry-java"),
    Credit("Google code scanner (Play services)", "Android Software Development Kit License", "https://developers.google.com/ml-kit/terms")
)

@Composable
private fun LicencesSheet(onDismiss: () -> Unit) {
    val c = EqifyTheme.colors
    val context = LocalContext.current
    var showFontLicence by remember { mutableStateOf(false) }
    val fontLicence = remember {
        runCatching { context.resources.openRawResource(R.raw.archivo_ofl).bufferedReader().use { it.readText() } }
            .getOrDefault("")
    }
    EqSheet(title = "Open-source licences", subtitle = "Tap an entry to open its source.", onDismiss = onDismiss) {
        credits.forEach { credit ->
            SettingRow(
                title = credit.name,
                subtitle = credit.licence,
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(credit.url))) }
                }
            )
        }
        if (fontLicence.isNotBlank()) {
            TextAction(if (showFontLicence) "Hide font licence" else "Show full font licence",
                onClick = { showFontLicence = !showFontLicence })
            if (showFontLicence) Text(fontLicence, style = MaterialTheme.typography.bodySmall, color = c.textMuted)
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────

/** Pre-filled so bug reports say which build and phone they came from. */
private fun feedbackTemplate(facts: HealthCheck.Facts): String = buildString {
    appendLine("What happened, or what would you like?")
    appendLine()
    appendLine()
    appendLine("Music app and headphones used:")
    appendLine()
    appendLine("---")
    append(HealthCheck.report(facts, versionLines()))
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val packageNames = Settings.Secure.getString(
        context.contentResolver, "enabled_notification_listeners"
    ) ?: return false
    return packageNames.split(":").any { flat ->
        val cn = ComponentName.unflattenFromString(flat)
        cn != null && TextUtils.equals(context.packageName, cn.packageName)
    }
}
