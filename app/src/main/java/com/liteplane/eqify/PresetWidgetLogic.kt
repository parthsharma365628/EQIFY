package com.liteplane.eqify

/** Batch 11 C: which preset buttons the widget shows. Pure; unit-tested. */
object PresetWidgetLogic {
    const val MAX_BUTTONS = 3
    data class Button(val name: String, val active: Boolean)

    fun buttons(favourites: List<String>, available: Collection<String>, active: String): List<Button> =
        PresetFavorites.present(favourites, available).take(MAX_BUTTONS)
            .map { Button(it, it.equals(active, ignoreCase = true)) }

    /** The Presets tile: the favourite after the one in use, else the first. Null without favourites. */
    fun next(favourites: List<String>, available: Collection<String>, active: String): String? {
        val list = PresetFavorites.present(favourites, available)
        return list.getOrNull((list.indexOfFirst { it.equals(active, ignoreCase = true) } + 1).let { if (it >= list.size) 0 else it })
    }
}
