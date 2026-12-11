package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/** The words of the page of the call to prayer, in one place. Plain sentences about what the phone does; none of them carries text of the Quran. */
object CallPageWords {
    /** The one name of the call along the whole path: the line that opens it and the page's title (the phone's own channel is written with the same words). */
    const val TITLE = "Call to prayer"

    const val INTRO = "A quiet notice or your chosen adhan at the time of each prayer you turn on, even when the app is closed. The times are worked out on your phone, and nothing is sent anywhere."

    const val REMINDER_NOTE = "A second notice some minutes before the prayer, for the prayers that are on."

    const val SET_NOTE = "The app sets the next 7 days again whenever you open it or change a choice, so open it at least once a week and the calls keep coming."

    const val NOTICES_TITLE = "Notices are not allowed yet"

    const val EXACT_TITLE = "The call cannot come at the minute yet"

    const val EXACT_BODY = "Your phone does not let the app set an alarm at an exact time. Allow Alarms & reminders for the app in the phone's settings. Until then no call is set, because a call that comes late is not a call."

    /** What is under a prayer's switch: the time today where the place and the method give one. */
    fun prayerLine(time: String?): String? = time?.let { "Today $it" }

    /** The line of the row on the prayer times page: what is on, or that it is off, or what the phone must allow first. */
    fun rowLine(settings: CallSettings, permissions: CallPermissions): String {
        if (!settings.anyOn) return "Off"
        if (!permissions.all || (!permissions.adhanAllowed && settings.kinds.values.any { it == CallKind.Adhan })) return "Needs your phone's permission"
        val names = CallSettings.CALLED.filter { settings.kindOf(it) != CallKind.Off }.joinToString(", ") { PrayerNames.title(it) }
        return if (settings.reminderMinutes == 0) names else "$names, a reminder ${reminderText(settings.reminderMinutes)} before"
    }

    fun reminderChoice(minutes: Int): String = if (minutes == 0) "None" else reminderText(minutes)

    private fun reminderText(minutes: Int) = "$minutes min"

    fun noticesBody(answer: NoticeAnswer?): String = when (answer) {
        NoticeAnswer.Denied -> "You said no, so the phone shows no call. Tap Allow notices and it asks again."
        NoticeAnswer.Blocked -> "The phone no longer asks. Open its settings for this app and allow notices there."
        else -> "The phone must allow this app to show notices, or a call has nothing to show. It asks you once, and you can change it later in the phone's settings."
    }

    /** The one button that goes to the phone's own page, wherever the phone no longer asks. */
    const val SETTINGS_BUTTON = "Open the phone's settings"

    /** The button under the notices words: the question again, or the phone's settings where the question is no longer shown. */
    fun noticesButton(answer: NoticeAnswer?): String = if (answer == NoticeAnswer.Blocked) SETTINGS_BUTTON else "Allow notices"

    /** The one name of the sound of one prayer: the title of the door under the next prayer on the prayer times page. The door opens the adhan voices with that prayer in front of the reader. */
    fun soundTitle(prayer: Prayer): String = "Sound for ${PrayerNames.title(prayer)}"

    /** The one name of the place where the adhan voices are heard and chosen: the title of its sheet and of the rows that open it. */
    const val VOICES_TITLE = "Adhan voices"

    /** The row that opens the adhan's own settings page, where the screen of the call is seen as it is chosen. */
    const val LOOK_TITLE = com.example.quran.feature.prayer.adhan.settings.AdhanLookWords.TITLE
    const val LOOK_LINE = "Its picture, light, effects and words, seen as you choose"

    /** What the catalogue of recordings has not yet said, where their number or their list would stand. */
    const val LOADING_RECORDINGS = "Loading recordings…"

    /** How many of the voices are on this phone, under the row that opens them: the others are what the sheet offers to get. */
    fun voicesOnPhone(here: Int, all: Int): String {
        require(all > 0 && here in 0..all) { "$here of $all voices is not a count of voices on the phone" }
        return when (here) {
            all -> "All $all on this phone"
            0 -> "None on this phone yet"
            else -> "$here of $all on this phone"
        }
    }

    /** What the catalogue of voices has not yet said, in the place of a voice's name. */
    const val LOADING_VOICE = "Loading voice…"

    /** The door to the sound of one prayer: its title, what is chosen for the prayer now, and the one word on its end. */
    data class SoundDoorWords(val title: String, val state: String, val action: String)

    /**
     * What the door says about [prayer]: Off, or what the phone must allow first, or the quiet notice, or the voice (its name once the catalogue has said it, and that it is not on
     * this phone where its recording is gone). The word on its end says what a tap does: Hear and choose where nothing is chosen yet (the voices open for listening first), Change where something is.
     */
    fun soundDoor(prayer: Prayer, kind: CallKind, voiceName: String?, voiceReady: Boolean, permissions: CallPermissions): SoundDoorWords {
        val state = when {
            kind == CallKind.Off -> "Off"
            !permissions.all || (kind == CallKind.Adhan && !permissions.adhanAllowed) -> "Needs your phone's permission"
            kind == CallKind.Notice -> "Quiet notice"
            voiceName == null -> LOADING_VOICE
            !voiceReady -> "$voiceName is not on this phone"
            else -> voiceName
        }
        return SoundDoorWords(soundTitle(prayer), state, if (kind == CallKind.Off) "Hear and choose" else "Change")
    }

    fun daysWithoutTimes(count: Int): String =
        if (count == 1) "One of the next 7 days has no prayer times at your place, so no call is set for it." else "$count of the next 7 days have no prayer times at your place, so no call is set for them."
}
