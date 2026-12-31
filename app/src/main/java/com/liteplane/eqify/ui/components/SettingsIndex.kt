package com.liteplane.eqify.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.input.ImeAction
import com.liteplane.eqify.SettingsSearch
import com.liteplane.eqify.ui.theme.EqSpacing
import com.liteplane.eqify.ui.theme.EqifyTheme

/**
 * Settings rows add themselves here while they are on screen, so search never lists a row that
 * isn't there (FEATURES_BATCH20_PLAN.md A).
 */
class SettingsIndex {
    private class Place(val entry: SettingsSearch.Entry) { var at: LayoutCoordinates? = null }
    private val places = mutableStateMapOf<String, Place>()
    var column: LayoutCoordinates? = null

    val entries: List<SettingsSearch.Entry>
        // By position, so equal matches keep the order they have on the screen.
        get() = places.values.sortedBy { top(it) ?: Float.MAX_VALUE }.map { it.entry }

    /** How far down the scrolling column the row starts, in pixels. */
    fun top(title: String): Float? = places[title]?.let { top(it) }
    private fun top(p: Place): Float? {
        val col = column?.takeIf { it.isAttached } ?: return null
        val row = p.at?.takeIf { it.isAttached } ?: return null
        return col.localPositionOf(row, Offset.Zero).y
    }

    internal fun put(entry: SettingsSearch.Entry): (LayoutCoordinates) -> Unit {
        val place = Place(entry).also { it.at = places[entry.title]?.at }
        places[entry.title] = place
        return { place.at = it }
    }
    internal fun remove(entry: SettingsSearch.Entry) { if (places[entry.title]?.entry == entry) places.remove(entry.title) }
}

val LocalSettingsIndex = staticCompositionLocalOf<SettingsIndex?> { null }
val LocalSettingsGroup = staticCompositionLocalOf { "" }

/** Makes a row findable from Settings search. Does nothing on other screens. */
@Composable
fun Modifier.findable(title: String, subtitle: String? = null): Modifier {
    val index = LocalSettingsIndex.current ?: return this
    val entry = SettingsSearch.Entry(title, subtitle, LocalSettingsGroup.current)
    var place by remember { mutableStateOf<((LayoutCoordinates) -> Unit)?>(null) }
    var last by remember { mutableStateOf<LayoutCoordinates?>(null) }
    DisposableEffect(entry) {
        place = index.put(entry).also { put -> last?.let(put) }
        onDispose { index.remove(entry) }
    }
    return this.onGloballyPositioned { last = it; place?.invoke(it) }
}

/** The text field that replaces the title while searching. */
@Composable
fun SettingsSearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    TextField(
        value = query, onValueChange = { onQuery(it.take(40)) },
        placeholder = { Text("Search settings", color = EqifyTheme.colors.textMuted) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = EqifyTheme.colors.background, unfocusedContainerColor = EqifyTheme.colors.background,
            focusedIndicatorColor = EqifyTheme.colors.accent, unfocusedIndicatorColor = EqifyTheme.colors.outline
        ),
        modifier = Modifier.fillMaxWidth().focusRequester(focus)
    )
}

/** Covers the settings list while searching. The list stays underneath, so rows keep their places. */
@Composable
fun SettingsSearchResults(query: String, index: SettingsIndex, onPick: (SettingsSearch.Entry) -> Unit) {
    val results = SettingsSearch.find(query, index.entries)
    Surface(Modifier.fillMaxSize(), color = EqifyTheme.colors.background) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
            when {
                query.isBlank() -> Hint("Type what you're looking for, such as \"treble\" or \"dark\".")
                results.isEmpty() -> Hint("No setting found for \"${query.trim()}\".")
                else -> CompositionLocalProvider(LocalSettingsIndex provides null) {
                    results.forEach { e ->
                        SettingRow(title = e.title, subtitle = e.group, onClick = { onPick(e) },
                            trailing = { EqIcon(EqIcons.Expand, null) })
                        HorizontalDivider(color = EqifyTheme.colors.outline)
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium,
    color = EqifyTheme.colors.textMuted, modifier = Modifier.padding(EqSpacing.l))
