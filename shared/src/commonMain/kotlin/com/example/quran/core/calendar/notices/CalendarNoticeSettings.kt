package com.example.quran.core.calendar.notices

import com.example.quran.core.calendar.SpecialDays

/** No day is selected for a reader: the existing catalogue includes disputed and community-specific dates. */
data class CalendarNoticeSettings(val enabledIds: Set<String> = emptySet()) {
    init {
        val unknown = enabledIds - SpecialDays.byId.keys
        require(unknown.isEmpty()) { "Calendar notices contain unknown special-day identifiers: ${unknown.sorted().joinToString()}" }
    }

    fun with(id: String, enabled: Boolean): CalendarNoticeSettings {
        require(id in SpecialDays.byId) { "Cannot choose a calendar notice for unknown special day $id" }
        return copy(enabledIds = if (enabled) enabledIds + id else enabledIds - id)
    }
}
