package com.lookie.oenhance.contract

object StatusBarVisibleIconsWire {
    const val ACTION_REQUEST =
        "$MODULE_PACKAGE.STATUS_BAR_VISIBLE_ICONS_REQUEST"
    const val RESPONSE_KEY = "oenhance_status_bar_visible_icons"

    fun encode(slots: Collection<String>): String =
        slots
            .asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .joinToString("|")

    fun decode(raw: String?): Set<String> =
        raw
            .orEmpty()
            .split('|')
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toSet()
}
