package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.adhan.AdhanVolume

/**
 * A prayer stays off, shows a quiet notice or plays its explicitly selected downloaded recording. Reminders never play a voice.
 */
enum class CallKind(val label: String) {
    Off("Off"),
    Notice("Notice"),
    Adhan("Adhan"),
}

/**
 * The reader's choices for the call to prayer: a kind for each of the five prayers (sunrise is a time, not a prayer, and has no call) and how many minutes before the prayer
 * a reminder comes (0 is none). Nothing is on until the reader turns it on, because a notice needs the phone's permission and the reader is asked for it in words first.
 */
data class CallSettings(
    val kinds: Map<Prayer, CallKind> = CALLED.associateWith { CallKind.Off },
    val reminderMinutes: Int = 0,
    val voiceIds: Map<Prayer, String> = emptyMap(),
    val volume: AdhanVolume = AdhanVolume.Alarm,
) {
    init {
        require(kinds.keys == CALLED.toSet()) { "A call is chosen for each of $CALLED and for nothing else, $kinds was given" }
        require(reminderMinutes in REMINDER_CHOICES) { "A reminder is one of $REMINDER_CHOICES minutes before the prayer, $reminderMinutes was given" }
        require(voiceIds.keys.all { it in CALLED } && voiceIds.values.all { it.matches(Regex("[a-z0-9-]+")) }) {
            "Adhan choices need nonblank catalogue IDs for called prayers; recording-specific eligibility is checked before scheduling and playback: $voiceIds"
        }
        require(CALLED.none { kinds[it] == CallKind.Adhan && it !in voiceIds }) { "An adhan prayer needs an explicit voice, kinds=$kinds, voices=$voiceIds" }
    }

    fun kindOf(prayer: Prayer): CallKind = kinds[prayer] ?: error("$prayer has no call: the prayers with one are $CALLED")

    fun with(prayer: Prayer, kind: CallKind): CallSettings {
        require(prayer in CALLED) { "$prayer has no call: the prayers with one are $CALLED" }
        return copy(kinds = kinds + (prayer to kind), voiceIds = if (kind == CallKind.Notice) voiceIds - prayer else voiceIds)
    }

    fun withVoice(prayer: Prayer, id: String): CallSettings = copy(kinds = kinds + (prayer to CallKind.Adhan), voiceIds = voiceIds + (prayer to id))

    /** Turning a prayer back on restores its explicit sound choice; a missing recording is reported, never replaced. */
    fun withEnabled(prayer: Prayer, on: Boolean): CallSettings = with(prayer, if (!on) CallKind.Off else if (prayer in voiceIds) CallKind.Adhan else CallKind.Notice)

    /** Whether the reader asked for any call at all. */
    val anyOn: Boolean get() = kinds.values.any { it != CallKind.Off }

    companion object {
        /** The prayers that have a call, in the order of the day. */
        val CALLED = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

        /**
         * The minutes before a prayer that a reminder can come; 0 is none. Nothing under 10 is offered (the owner's decision, 2026-10-21): while the phone sleeps deeply or saves
         * battery Android lets an app fire one exact alarm per nine minutes, so a reminder 5 minutes before could make the call at the prayer itself come late.
         */
        val REMINDER_CHOICES = listOf(0, 10, 15, 20, 30)
    }
}
