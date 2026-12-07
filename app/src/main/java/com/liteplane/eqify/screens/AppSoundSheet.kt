package com.liteplane.eqify

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liteplane.eqify.ui.components.*
import com.liteplane.eqify.ui.theme.*

/**
 * Sound per app (FEATURES_BATCH9_PLAN.md): the apps EQify listens to, each "Same as default" or a
 * preset it always uses. A preset set for a device wins over this.
 */
@Composable
internal fun AppSoundSheet(
    appPresets: Map<String, String>,
    customPresets: List<String>,
    onSet: (packageName: String, preset: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var open by remember { mutableStateOf<String?>(null) }
    EqSheet(title = "Sound per app", subtitle = "Pick a preset an app always uses instead of the genre.",
        onDismiss = onDismiss) {
        AppSound.APPS.forEach { (pkg, label) ->
            val preset = appPresets[pkg]
            SettingRow(title = label, subtitle = preset ?: "Same as default",
                onClick = { open = if (open == pkg) null else pkg },
                trailing = { EqIcon(EqIcons.Expand, null, size = 20.dp) })
            if (open == pkg) {
                SettingRow(title = "Same as default", icon = if (preset == null) EqIcons.CheckCircle else null,
                    onClick = { onSet(pkg, null) }, modifier = Modifier.semantics { this.selected = preset == null })
                PresetChips(customPresets, selected = preset, onPick = { onSet(pkg, it) },
                    modifier = Modifier.padding(start = EqSpacing.xl))
            }
        }
        Text("A preset set for a device (My devices) wins over this.",
            style = MaterialTheme.typography.bodySmall, color = EqifyTheme.colors.textMuted)
    }
}
