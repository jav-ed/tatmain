package com.example.quran.core.calendar.notices

import com.example.quran.core.notifications.NoticeAnswer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The platform follows persisted calendar/notice choices even without a composition or activity. */
interface CalendarNoticeScheduler {
    val allowed: StateFlow<Boolean>
    fun refresh()
    suspend fun askNotices(): NoticeAnswer
    fun openNoticeSettings()
    fun showSample(notice: CalendarNotice)
}

/** Captures permission/preview actions for the headless UI; no notification leaves that process. */
class FixedCalendarNoticeScheduler(initiallyAllowed: Boolean, private val answer: NoticeAnswer = NoticeAnswer.Allowed) : CalendarNoticeScheduler {
    private val current = MutableStateFlow(initiallyAllowed)
    override val allowed = current.asStateFlow()
    var shown: CalendarNotice? = null
        private set
    var settingsOpened = false
        private set
    override fun refresh() = Unit
    override suspend fun askNotices(): NoticeAnswer {
        if (answer == NoticeAnswer.Allowed) current.value = true
        return answer
    }
    override fun openNoticeSettings() { settingsOpened = true }
    override fun showSample(notice: CalendarNotice) {
        check(current.value) { "Calendar notice previews need notification permission" }
        shown = notice
    }
}
