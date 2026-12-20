package com.example.quran.call.timetable

import android.content.Context
import org.json.JSONObject

/** Device-local settings. A swipe hides the current interval, even across a process restart. */
internal class TimetableStore(context: Context) {
    private val file = context.getSharedPreferences("prayer_timetable", Context.MODE_PRIVATE)

    fun load(): TimetableChoices {
        val saved = file.getString("choices", null) ?: return TimetableChoices()
        return decode(saved)
    }

    fun decode(saved: String): TimetableChoices {
        val row = JSONObject(saved)
        return TimetableChoices(row.getBoolean("enabled"), TimetableDesign.valueOf(row.getString("design")),
            Visibility.valueOf(row.getString("visibility")), Highlight.valueOf(row.getString("highlight")))
    }

    fun encode(choices: TimetableChoices): String {
        val row = JSONObject().put("enabled", choices.enabled).put("design", choices.design.name)
            .put("visibility", choices.visibility.name).put("highlight", choices.highlight.name)
        return row.toString()
    }

    fun save(choices: TimetableChoices) {
        check(file.edit().putString("choices", encode(choices)).remove("dismissed").commit()) {
            "Could not save prayer timetable notification choices"
        }
    }

    var dismissed: Long
        get() = file.getLong("dismissed", -1)
        set(value) {
            check(file.edit().putLong("dismissed", value).commit()) { "Could not save timetable dismissal for $value" }
        }
}
