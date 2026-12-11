package com.example.quran.offscreen

import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.call.FixedCallScheduler
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.model.Prayer

/**
 * The call to prayer of a run (the setup lines `call`, `callAsk`, `callOn` and `callReminder`). Without a `call` line the desktop has no way to make a call, as it is, and the prayer
 * pages offer none. `call: all` allows notices and exact alarms, `notices` only the notices, `alarms` only the exact alarms and `neither` nothing, as the phone's settings would say.
 * `callAsk: allowed | denied | blocked` is what the phone answers when the reader asks to allow notices (allowed when the line is missing).
 */
fun parseCallScheduler(permissions: String?, ask: String?): CallScheduler? {
    if (permissions == null) {
        require(ask == null) { "callAsk needs a call line: call is all, notices, alarms or neither" }
        return null
    }
    val allowed = when (permissions) {
        "all" -> CallPermissions(noticesAllowed = true, exactAlarmsAllowed = true)
        "quiet" -> CallPermissions(noticesAllowed = true, exactAlarmsAllowed = true, adhanAllowed = false)
        "notices" -> CallPermissions(noticesAllowed = true, exactAlarmsAllowed = false)
        "alarms" -> CallPermissions(noticesAllowed = false, exactAlarmsAllowed = true)
        "neither" -> CallPermissions(noticesAllowed = false, exactAlarmsAllowed = false)
        else -> error("call is all, notices, alarms or neither, not '$permissions'")
    }
    val answer = when (ask ?: "allowed") {
        "allowed" -> NoticeAnswer.Allowed
        "denied" -> NoticeAnswer.Denied
        "blocked" -> NoticeAnswer.Blocked
        else -> error("callAsk is allowed, denied or blocked, not '$ask'")
    }
    return FixedCallScheduler(allowed, answer)
}

/** The calls the reader chose before the start: `callOn: FAJR,ISHA` (names of the five prayers) and `callReminder: 10` (minutes, one of the choices of the page). Nothing is on when the lines are missing. */
fun parseCallSettings(on: String?, reminder: String?): CallSettings {
    var settings = CallSettings()
    on?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.forEach { name ->
        settings = settings.with(Prayer.valueOf(name), CallKind.Notice)
    }
    reminder?.let { settings = settings.copy(reminderMinutes = it.trim().toInt()) }
    return settings
}

/** Checks the shared scheduled payloads only, not Android alarms or audible playback. */
fun assertCallVoices(scheduler: CallScheduler?, value: String) {
    val captured = checkNotNull(scheduler as? FixedCallScheduler) { "callvoices needs the captured call scheduler" }
    check(captured.set.filter { it.reminder }.none { it.voiceId != null }) { "An adhan leaked into a reminder" }
    if (value == "none") {
        check(captured.set.none { it.voiceId != null }) { "An adhan remains in the captured schedule" }
        return
    }
    value.split(',').forEach { entry ->
        val parts = entry.split('=')
        require(parts.size == 2) { "callvoices takes PRAYER=voice-id pairs, not '$entry'" }
        val prayer = Prayer.valueOf(parts[0])
        val calls = captured.set.filter { it.id.contains("-${prayer.name}-AtPrayer") }
        check(calls.isNotEmpty() && calls.all { it.voiceId == parts[1] }) { "Captured scheduled voice differs for $prayer" }
    }
    println("Captured scheduled voice identities matched; no Android delivery was simulated")
}
