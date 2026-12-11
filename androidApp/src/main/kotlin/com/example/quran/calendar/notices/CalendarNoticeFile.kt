package com.example.quran.calendar.notices

import android.content.Context
import com.example.quran.core.calendar.notices.CalendarNotice
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Disposable scheduled metadata; excluded from backup, unlike the reader's choices in DataStore. */
internal class CalendarNoticeFile(context: Context) {
    private val file = context.applicationContext.getSharedPreferences("calendar_notices", Context.MODE_PRIVATE)
    // Keep serializer references explicit for the shrinking Android build; no reflective type lookup is needed.
    private val serializer = ListSerializer(CalendarNotice.serializer())

    fun load(): List<CalendarNotice> {
        val encoded = file.getString("notices_v1", null) ?: return emptyList()
        val notices = Json.decodeFromString(serializer, encoded)
        check(notices.map { it.id }.distinct().size == notices.size) { "The calendar notice file contains duplicate identifiers" }
        return notices
    }

    fun save(notices: List<CalendarNotice>) {
        check(file.edit().putString("notices_v1", Json.encodeToString(serializer, notices)).commit()) {
            "Calendar notices could not be written to the app's file; alarms cannot be restored safely"
        }
    }
}
