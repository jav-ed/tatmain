package com.example.quran.calendar.notices

import com.example.quran.core.calendar.notices.CalendarNotice
import com.example.quran.core.calendar.notices.CalendarNoticeScheduler
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.notifications.NoticeAccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AndroidCalendarNotices(private val access: NoticeAccess, private val delivery: CalendarNoticeDelivery) : CalendarNoticeScheduler {
    private val permission = MutableStateFlow(delivery.allowed())
    override val allowed = permission.asStateFlow()
    init { access.onResult(::refresh) }
    override fun refresh() { permission.value = delivery.allowed(); delivery.refresh() }
    override suspend fun askNotices(): NoticeAnswer = access.ask(delivery::allowed).also { refresh() }
    override fun openNoticeSettings() = access.openSettings()
    override fun showSample(notice: CalendarNotice) = delivery.preview(notice)
}
