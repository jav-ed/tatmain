package com.example.quran.core.prayer.call

import com.example.quran.core.language.words.PrayerCallPermissionsText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.quran.core.notifications.NoticeAnswer

/**
 * What a phone shows when a call is made, already in words: the platform only puts it on the screen at the moment. [id] is that of the [PlannedCall] it came from, and [reminder] says
 * whether it is the reminder before a prayer (a quieter notice, so the phone's own settings can tune it apart from the call at the prayer).
 */
data class CallNotice(val id: String, val utcSeconds: Long, val title: String, val text: String, val reminder: Boolean,
    val voiceId: String? = null, val volume: com.example.quran.core.prayer.adhan.AdhanVolume = com.example.quran.core.prayer.adhan.AdhanVolume.Alarm,
    val prayer: com.example.quran.core.prayer.model.Prayer? = null) {
    val isTest: Boolean get() = id.startsWith(PrayerTest.PREFIX) && prayer == null && !reminder

    init {
        require(!reminder || voiceId == null) { "Reminder '$id' must never play an adhan voice" }
        require(voiceId == null || id == "preview" || isTest || prayer in CallSettings.CALLED) {
            "Scheduled adhan '$id' must name a called prayer (prayer=$prayer); recording-specific eligibility is checked before delivery"
        }
    }
}

/** Notices and exact alarms gate every call; adhan also needs its independent visible-playback channel for Stop. */
data class CallPermissions(
    val noticesAllowed: Boolean,
    val exactAlarmsAllowed: Boolean,
    val adhanAllowed: Boolean = true,
    /** The actual name shown by Android, only when the app has notifications but a required category is off. */
    val blockedCategory: String? = null,
) {
    val all: Boolean get() = noticesAllowed && exactAlarmsAllowed
    fun permitsTest(voiceId: String?, scheduled: Boolean = true) =
        noticesAllowed && (!scheduled || exactAlarmsAllowed) && (voiceId == null || adhanAllowed)
}

/**
 * The calls to prayer on the phone: notices that come at the minute, even when the app is closed (Project_Manag/Docs/Azan/Adhan/notifications_And_Alarms.md). The platforms implement it
 * (Android: alarms and notifications of the system, no library); a device that cannot, like the desktop, has none, and the app then offers no call.
 * It never sets an inexact alarm instead of an exact one, and never shows less than it was asked to: what the phone does not allow is said on the page, in words.
 */
interface CallScheduler {
    val displayAccess: com.example.quran.core.prayer.adhan.look.AdhanDisplayAccess? get() = null
    val test: PrayerTestControl

    /** What the phone allows now. It changes when the reader comes back from the phone's settings, which is why the page follows the flow and does not ask once. */
    val permissions: StateFlow<CallPermissions>

    /** Asks the phone again what it allows (the app was opened, or the reader came back from the settings). */
    fun refresh()

    /** The phone's question whether the app may show notices. A phone that does not ask (older than Android 13) answers at once. */
    suspend fun askNotices(): NoticeAnswer

    /** The phone's own page for the notices of this app, for a reader who refused for good. */
    fun openNoticeSettings()

    /** The phone's own page that lets the app set exact alarms, for a reader who has not allowed them. */
    fun openExactAlarmSettings()

    /** Replaces every call that is set with [notices]. Taking every call away (an empty list) is always allowed; setting any stops with a message when the phone does not allow all of [permissions], so the caller checks first. */
    fun replace(notices: List<CallNotice>)
}

/** A scheduler that only remembers what it was told: for the offscreen driver and for tests. The phones have their own. */
class FixedCallScheduler(permissions: CallPermissions, private val askAnswer: NoticeAnswer = NoticeAnswer.Allowed) : CallScheduler {
    override val test: PrayerTestControl = object : PrayerTestControl {
        private var nextId = 0
        override val state = MutableStateFlow<PrayerTest>(PrayerTest.Idle)
        override fun start(voiceId: String?, volume: com.example.quran.core.prayer.adhan.AdhanVolume, scheduled: Boolean) {
            check(this@FixedCallScheduler.permissions.value.permitsTest(voiceId, scheduled))
            check(state.value !is PrayerTest.Pending)
            val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
            if (scheduled) {
                state.value = PrayerTest.Pending("fixture-${++nextId}", now + PrayerTest.DELAY_SECONDS * 1000L, voiceId, volume)
            } else {
                shown = shown + PrayerTest.notification(if (voiceId == null) PrayerTest.SAMPLE_ID else PrayerTest.PREFIX + "fixture", now, voiceId, volume, scheduled)
                state.value = PrayerTest.Sent(voiceId != null, scheduled = false)
            }
        }
        override fun cancel(id: String) {
            if ((state.value as? PrayerTest.Pending)?.id == id) state.value = PrayerTest.Idle
        }
        override fun refresh() = Unit
    }
    private val state = MutableStateFlow(permissions)
    override val permissions: StateFlow<CallPermissions> = state.asStateFlow()

    /** What was last set with [replace], and what was shown by the immediate test, for a test to read. */
    var set: List<CallNotice> = emptyList()
        private set
    var shown: List<CallNotice> = emptyList()
        private set
    var settingsOpened: List<String> = emptyList()
        private set

    override fun refresh() = Unit

    override suspend fun askNotices(): NoticeAnswer {
        if (askAnswer == NoticeAnswer.Allowed) state.value = state.value.copy(noticesAllowed = true)
        return askAnswer
    }

    override fun openNoticeSettings() {
        settingsOpened = settingsOpened + "notices"
    }

    override fun openExactAlarmSettings() {
        settingsOpened = settingsOpened + PrayerCallPermissionsText.exactAlarms
    }

    override fun replace(notices: List<CallNotice>) {
        check(notices.isEmpty() || state.value.all) { "The phone does not allow ${state.value}, so no call can be set" }
        set = notices
    }

    /** What the reader does in the phone's settings, for a test. */
    fun allow(exactAlarms: Boolean, notices: Boolean) {
        state.value = CallPermissions(noticesAllowed = notices, exactAlarmsAllowed = exactAlarms)
    }
}
