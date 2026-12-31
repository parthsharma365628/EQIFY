package com.liteplane.eqify

/** Which notifications from a music app are the player itself (FEATURES_BATCH16_PLAN.md). Pure; unit-tested. */
object MediaNotificationRules {
    /**
     * Player notifications carry a media session, the transport category or a media style.
     * Alerts from the same app ("New video", offers, downloads) have none of them.
     */
    fun isPlayer(hasMediaSession: Boolean, category: String?, template: String?): Boolean =
        hasMediaSession || category == "transport" || template?.contains("Media") == true

    /** The one to follow when several players are open: a playing one, else the newest. */
    fun <T> pick(players: List<T>, isPlaying: (T) -> Boolean, postedAt: (T) -> Long): T? =
        players.filter(isPlaying).maxByOrNull(postedAt) ?: players.maxByOrNull(postedAt)
}
