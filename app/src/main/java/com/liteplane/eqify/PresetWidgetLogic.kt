package com.liteplane.eqify

/** Batch 11 C: which preset buttons the widget shows. Pure; unit-tested. */
object PresetWidgetLogic {
    const val MAX_BUTTONS = 3
    data class Button(val name: String, val active: Boolean)

    fun buttons(favourites: List<String>, available: Collection<String>, active: String): List<Button> =
        PresetFavorites.present(favourites, available).take(MAX_BUTTONS)
            .map { Button(it, it.equals(active, ignoreCase = true)) }
}
