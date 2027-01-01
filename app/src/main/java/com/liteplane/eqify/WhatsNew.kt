package com.liteplane.eqify

/**
 * "What's new" after an update (FEATURES_BATCH21_PLAN.md A). Pure; unit-tested.
 * Add one [Item] per change users can see, newest first, with the versionCode that brought it.
 */
object WhatsNew {
    data class Item(val versionCode: Int, val title: String, val detail: String)

    val ITEMS = listOf(
        Item(30, "Favourites on the app icon", "Long-press EQify's icon"),
        Item(30, "Search your presets", "EQ screen, preset list"),
        Item(30, "Any sleep timer length", "Sleep timer, Another length"),
        Item(29, "Presets tile", "Quick Settings: tap for your next favourite preset"),
        Item(29, "Duplicate a preset", "EQ screen, preset list, the three dots"),
        Item(27, "Turn sound extras off", "Settings, Sound, What's changing your sound: one tap, with Undo"),
        Item(26, "Hear your headphone correction", "Headphones: compare the sound with and without it"),
        Item(26, "What each preset does", "A few plain words under every preset"),
        Item(24, "Search in Settings", "Tap the search button at the top"),
        Item(24, "What's changing your sound", "Settings, Sound: everything that is on, in one list"),
        Item(23, "Overall tone", "Settings, Sound: a little warmer or brighter everywhere"),
        Item(23, "Favourites on Home", "Star presets on the EQ screen to see them on Home"),
        Item(23, "Mix two presets", "EQ screen menu, Compare presets"),
        Item(22, "Indian music genres", "Settings, Detection"),
        Item(22, "Gentle start", "Settings, Sound: lowers a loud volume when headphones connect"),
        Item(21, "Listening by day", "Settings, Safe listening"),
        Item(21, "Automatic backup", "Settings, Backup & restore"),
        Item(18, "Quick fixes", "EQ screen menu: fix a sound that is too boomy, sharp or dull"),
        Item(16, "Night mode", "Settings, Sound: softens loud parts and lifts quiet ones"),
        Item(16, "Hearing check", "Headphones, Add correction"),
        Item(14, "Quiet hours", "Settings, Sound: a volume limit at night"),
        Item(14, "Tune by ear", "EQ screen menu: pick the sound you like better")
    )

    /** How many the sheet shows at most, so a long gap between updates isn't a wall of text. */
    const val MAX_SHOWN = 10

    /**
     * The versionCode the user has already seen. Null [stored] means EQify never saved one: a new
     * install has nothing "new" to read, and an update from before this feature shows everything.
     */
    fun seen(stored: Int?, current: Int, wasUpdated: Boolean): Int = stored ?: if (wasUpdated) 0 else current

    fun since(seen: Int, items: List<Item> = ITEMS): List<Item> = items.filter { it.versionCode > seen }.take(MAX_SHOWN)
}
