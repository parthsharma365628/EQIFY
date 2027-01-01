package com.liteplane.eqify

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Keeps the favourite presets on the app icon's long-press menu (FEATURES_BATCH24_PLAN.md B). */
object PresetShortcutPublisher {
    suspend fun run(context: Context, repository: UserPreferencesRepository) {
        combine(repository.favoritePresets, repository.customPresetNames) { favourites, custom ->
            PresetShortcuts.choose(favourites, EqProfileManager.defaultProfiles.keys + custom)
        }.distinctUntilChanged().collect { publish(context, it) }
    }

    private fun publish(context: Context, names: List<String>) {
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(context, names.mapIndexed { i, name ->
                ShortcutInfoCompat.Builder(context, "preset:$name")
                    .setShortLabel(name)
                    .setRank(i)
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_sym_star))
                    .setIntent(Intent(context, ShortcutActivity::class.java)
                        .setAction(ShortcutActivity.ACTION_PRESET)
                        .putExtra(EqProcessingService.EXTRA_NAME, name))
                    .build()
            })
        }.onFailure { Log.w("PresetShortcuts", "Could not update the app-icon shortcuts", it) }
    }
}
