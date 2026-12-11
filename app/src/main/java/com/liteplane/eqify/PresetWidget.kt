package com.liteplane.eqify

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Home-screen widget with the first 3 favourite presets (FEATURES_BATCH11_PLAN.md C). */
class PresetWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try { render(context.applicationContext, manager, ids) }
            catch (e: Exception) { Log.w(TAG, "Widget update failed", e) }
            finally { pending.finish() }
        }
    }

    companion object {
        private const val TAG = "PresetWidget"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private val BUTTON_IDS = listOf(R.id.widget_preset_0, R.id.widget_preset_1, R.id.widget_preset_2)

        /** Called from ExternalStatus.refresh and when favourites change. */
        fun refresh(context: Context) {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app) ?: return
            val ids = runCatching { manager.getAppWidgetIds(ComponentName(app, PresetWidget::class.java)) }
                .getOrNull() ?: return
            if (ids.isEmpty()) return
            scope.launch {
                try { render(app, manager, ids) } catch (e: Exception) { Log.w(TAG, "Widget refresh failed", e) }
            }
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val repository = (context.applicationContext as EqifyApplication).repository
            val favourites = repository.favoritePresets.first()
            val available = EqProfileManager.defaultProfiles.keys + repository.customPresetNames.first()
            val active = repository.processingSnapshot.first().activeProfile
            val buttons = PresetWidgetLogic.buttons(favourites, available, active)

            val views = RemoteViews(context.packageName, R.layout.widget_presets)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            if (buttons.isEmpty()) {
                views.setViewVisibility(R.id.widget_preset_empty, View.VISIBLE)
                BUTTON_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                views.setOnClickPendingIntent(R.id.widget_presets_root, PendingIntent.getActivity(
                    context, 110, Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), flags))
            } else {
                views.setViewVisibility(R.id.widget_preset_empty, View.GONE)
                BUTTON_IDS.forEachIndexed { i, id ->
                    val b = buttons.getOrNull(i)
                    if (b == null) { views.setViewVisibility(id, View.GONE); return@forEachIndexed }
                    views.setViewVisibility(id, View.VISIBLE)
                    views.setTextViewText(id, b.name)
                    views.setInt(id, "setBackgroundResource",
                        if (b.active) R.drawable.widget_button_active else R.drawable.widget_button)
                    views.setTextColor(id, ContextCompat.getColor(context,
                        if (b.active) R.color.widget_text_on_active else R.color.widget_text))
                    views.setContentDescription(id, if (b.active) "${b.name}, in use" else "Use ${b.name}")
                    // Request codes differ per button, or Android merges the intents.
                    views.setOnClickPendingIntent(id, PendingIntent.getForegroundService(
                        context, 100 + i, Intent(context, EqProcessingService::class.java)
                            .setAction(EqProcessingService.ACTION_SET_PRESET)
                            .putExtra(EqProcessingService.EXTRA_NAME, b.name), flags))
                }
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
