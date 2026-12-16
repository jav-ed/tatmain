package com.example.quran.call

import android.content.Context
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.call.CallNotice
import org.json.JSONArray
import org.json.JSONObject

/**
 * The calls that are set on the phone, kept in a small file of the app. The alarm itself carries only the id of its notice: the words are looked up here when the alarm comes,
 * and after a restart (when the system has dropped every alarm) the same list sets them again. It holds only calls still to come, and the system's backup leaves it out
 * (backup_rules.xml and data_extraction_rules.xml), because alarms set on one phone mean nothing on another.
 */
class CallStore(context: Context) {
    private val file = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // No entry yet is the state of a phone that never set a call, not a missing value.
    fun load(): List<CallNotice> {
        val text = file.getString(KEY, null) ?: return emptyList()
        val array = JSONArray(text)
        return (0 until array.length()).map { index ->
            val notice = array.getJSONObject(index)
            // An alarm can be restored before the first launch after an update.
            val call = readCallNotice(notice)
            if (call.voiceId in AdhanVoices.retired) call.copy(voiceId = null) else call
        }
    }

    // commit() and not apply(): the list is tiny, and an alarm or a restart right after must read what was written.
    fun save(notices: List<CallNotice>) {
        val array = JSONArray()
        notices.forEach { array.put(writeCallNotice(it)) }
        check(file.edit().putString(KEY, array.toString()).commit()) { "The calls to prayer could not be written to the app's file, so a restart would lose them" }
    }

    // Same backup exclusion as regular calls, separate key. Replacing the week never cancels or rearms a test.
    internal fun pendingTest(): Pair<CallNotice, Long>? {
        val json = file.getString(TEST, null)?.let(::JSONObject) ?: return null
        val notice = readCallNotice(json)
        check(notice.isTest) { "Unexpected prayer id in test alarm: ${notice.id}" }
        return notice to json.getLong("dueMillis")
    }

    internal fun saveTest(notice: CallNotice?, dueMillis: Long = 0) {
        val value = notice?.let { writeCallNotice(it).put("dueMillis", dueMillis).toString() }
        check(file.edit().putString(TEST, value).commit()) { "Could not save the pending prayer notification test" }
    }

    private companion object {
        const val TEST = "test"
        const val FILE = "call_notices"
        const val KEY = "notices"
    }
}

internal fun writeCallNotice(notice: CallNotice): JSONObject = JSONObject().put("schema", 2).put("id", notice.id).put("utc", notice.utcSeconds)
    .put("title", notice.title).put("text", notice.text).put("reminder", notice.reminder)
    .put("voice", notice.voiceId ?: JSONObject.NULL).put("volume", notice.volume.name).put("prayer", notice.prayer?.name ?: JSONObject.NULL)

internal fun readCallNotice(saved: JSONObject): CallNotice {
    val legacy = !saved.has("schema")
    check(if (legacy) !saved.has("voice") && !saved.has("volume") else saved.getInt("schema") == 2 && saved.has("voice") && saved.has("volume") && saved.has("prayer")) {
        "Incomplete/unsupported persisted adhan notice schema: ${saved.opt("schema")}, id=${saved.opt("id")}"
    }
    return CallNotice(saved.getString("id"), saved.getLong("utc"), saved.getString("title"), saved.getString("text"), saved.getBoolean("reminder"),
        voiceId = if (legacy || saved.isNull("voice")) null else saved.getString("voice"),
        volume = if (legacy) com.example.quran.core.prayer.adhan.AdhanVolume.Alarm else com.example.quran.core.prayer.adhan.AdhanVolume.valueOf(saved.getString("volume")),
        prayer = if (legacy || saved.isNull("prayer")) null else com.example.quran.core.prayer.model.Prayer.valueOf(saved.getString("prayer")))
}
