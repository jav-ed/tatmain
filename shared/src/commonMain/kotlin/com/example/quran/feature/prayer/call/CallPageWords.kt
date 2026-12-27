package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.feature.prayer.call.setup.deliveryIssue
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.model.Prayer

/** The words of the page of the call to prayer, in one place. Plain sentences about what the phone does; none of them carries text of the Quran. */
object CallPageWords {
    /** The one name of the call along the whole path: the line that opens it and the page's title (the phone's own channel is written with the same words). */
    val TITLE: String get() = SharedPagesText.callToPrayer

    val INTRO: String get() = PrayerCallPageText.introduction

    val REMINDER_NOTE: String get() = PrayerCallPageText.reminderAbout

    val SET_NOTE: String get() = PrayerCallPageText.setAgain

    /** Settings has room for one line. Show a blocking permission before the saved choices. */
    fun rowLine(settings: CallSettings, permissions: CallPermissions): String =
        settings.deliveryIssue(permissions)?.summary ?: choices(settings)

    fun choices(settings: CallSettings): String {
        if (!settings.anyOn) return SharedStatesText.off
        val names = CallSettings.CALLED.filter { settings.kindOf(it) != CallKind.Off }.joinToString(", ") { PrayerNames.title(it) }
        return if (settings.reminderMinutes == 0) names else PrayerCallPageText.withReminder(names, reminderText(settings.reminderMinutes))
    }

    fun reminderChoice(minutes: Int): String = if (minutes == 0) SharedStatesText.none else reminderText(minutes)

    private fun reminderText(minutes: Int) = SharedTimeText.minutes(minutes)

    /** The one name of the sound of one prayer: the title of the door under the next prayer on the prayer times page. The door opens the adhan voices with that prayer in front of the reader. */
    fun soundTitle(prayer: Prayer): String = PrayerCallPageText.soundFor(PrayerNames.title(prayer))

    val DEFAULT_VOICE: String get() = PrayerCallPageText.defaultAdhan
    val FAJR_NOTE: String get() = PrayerCallPageText.noFajrPhrase
    /** The one name of the place where the adhan voices are heard and chosen: the title of its sheet and of the rows that open it. */
    val VOICES_TITLE: String get() = PrayerCallPageText.voices

    /** The row that opens the adhan's own settings page, where the screen of the call is seen as it is chosen. */
    val LOOK_TITLE: String get() = com.example.quran.feature.prayer.adhan.settings.AdhanLookWords.TITLE
    val LOOK_LINE: String get() = PrayerCallPageText.lookLine

    /** What the catalogue of recordings has not yet said, where their number or their list would stand. */
    val LOADING_RECORDINGS: String get() = PrayerCallPageText.loadingRecordings

    /** How many of the voices are on this phone, under the row that opens them: the others are what the sheet offers to get. */
    fun voicesOnPhone(here: Int, all: Int): String {
        require(all > 0 && here in 0..all) { "$here of $all voices is not a count of voices on the phone" }
        return when (here) {
            all -> PrayerCallPageText.allHere(all)
            0 -> PrayerCallPageText.noneHere
            else -> PrayerCallPageText.someHere(here, all)
        }
    }

    /** What the catalogue of voices has not yet said, in the place of a voice's name. */
    val LOADING_VOICE: String get() = PrayerCallPageText.loadingVoice

    /** The door to the sound of one prayer: its title, what is chosen for the prayer now, and the one word on its end. */
    data class SoundDoorWords(val title: String, val state: String, val action: String)

    /**
     * Show the saved sound, including a missing recording. Permission recovery has its own Review action
     * so Change always leads to the choice it describes.
     */
    fun soundDoor(prayer: Prayer, kind: CallKind, voiceName: String?, voiceReady: Boolean): SoundDoorWords {
        val state = when {
            kind == CallKind.Off -> SharedStatesText.off
            kind == CallKind.Notice -> PrayerCallPageText.quietNotice
            voiceName == null -> LOADING_VOICE
            !voiceReady -> PrayerCallPageText.notHere(voiceName)
            else -> voiceName
        }
        return SoundDoorWords(soundTitle(prayer), state, if (kind == CallKind.Off) PrayerCallPageText.hearAndChoose else PrayerTimesText.change)
    }

    fun daysWithoutTimes(count: Int): String =
        PrayerCallPageText.daysWithout(count)
}
