package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.feature.prayer.call.setup.deliveryIssue
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames

/** The words of the page of the call to prayer, in one place. Plain sentences about what the phone does; none of them carries text of the Quran. */
object CallPageWords {
    /** The one name of the call along the whole path: the line that opens it and the page's title (the phone's own channel is written with the same words). */
    const val TITLE = "Call to prayer"

    const val INTRO = "Choose a voice or a quiet notice for each prayer. Fajr has its own sound choice."

    const val REMINDER_NOTE = "A second notice some minutes before the prayer, for the prayers that are on."

    const val SET_NOTE = "The app sets the next 7 days again whenever you open it or change a choice, so open it at least once a week and the calls keep coming."

    /** Settings has room for one line. Show a blocking permission before the saved choices. */
    fun rowLine(settings: CallSettings, permissions: CallPermissions): String =
        settings.deliveryIssue(permissions)?.summary ?: choices(settings)

    fun choices(settings: CallSettings): String {
        if (!settings.anyOn) return "Off"
        val names = CallSettings.CALLED.filter { settings.kindOf(it) != CallKind.Off }.joinToString(", ") { PrayerNames.title(it) }
        return if (settings.reminderMinutes == 0) names else "$names, a reminder ${reminderText(settings.reminderMinutes)} before"
    }

    fun reminderChoice(minutes: Int): String = if (minutes == 0) "None" else reminderText(minutes)

    private fun reminderText(minutes: Int) = "$minutes min"

    /** The one name of the sound of one prayer: the title of the door under the next prayer on the prayer times page. The door opens the adhan voices with that prayer in front of the reader. */
    fun soundTitle(prayer: Prayer): String = "Sound for ${PrayerNames.title(prayer)}"

    const val DEFAULT_VOICE = "Default adhan"
    const val FAJR_NOTE = "No extra Fajr phrase"
    /** The one name of the place where the adhan voices are heard and chosen: the title of its sheet and of the rows that open it. */
    const val VOICES_TITLE = "Adhan voices"

    /** The row that opens the adhan's own settings page, where the screen of the call is seen as it is chosen. */
    const val LOOK_TITLE = com.example.quran.feature.prayer.adhan.settings.AdhanLookWords.TITLE
    const val LOOK_LINE = "Preview the scene, light and effects"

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
     * Show the saved sound, including a missing recording. Permission recovery has its own Review action
     * so Change always leads to the choice it describes.
     */
    fun soundDoor(prayer: Prayer, kind: CallKind, voiceName: String?, voiceReady: Boolean): SoundDoorWords {
        val state = when {
            kind == CallKind.Off -> "Off"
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
