package com.example.quran.call.countdown

import android.content.Context
import com.example.quran.core.prayer.model.Prayer
import org.json.JSONObject

internal class CountdownStore(context: Context) {
    private val file = context.getSharedPreferences("prayer_countdown", Context.MODE_PRIVATE)

    fun load(): CountdownChoices {
        val saved = file.getString("choices", null) ?: return CountdownChoices()
        return decode(saved)
    }

    fun decode(saved: String): CountdownChoices {
        val data = JSONObject(saved)
        val prayers = data.getJSONArray("prayers")
        return CountdownChoices(data.getBoolean("enabled"), CountdownStyle.valueOf(data.getString("style")),
            data.getInt("minutes"), (0 until prayers.length()).mapTo(mutableSetOf()) { Prayer.valueOf(prayers.getString(it)) })
    }

    fun encode(choices: CountdownChoices): String {
        val data = JSONObject().put("enabled", choices.enabled).put("style", choices.style.name)
            .put("minutes", choices.minutes).put("prayers", org.json.JSONArray(choices.prayers.map { it.name }))
        return data.toString()
    }

    fun save(choices: CountdownChoices) {
        check(file.edit().putString("choices", encode(choices)).commit()) { "Could not save live prayer countdown choices" }
    }

    var dismissed: String?
        get() = file.getString("dismissed", null)
        set(value) {
            check(file.edit().putString("dismissed", value).commit()) { "Could not remember the unpinned countdown $value" }
        }
}
