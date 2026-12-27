package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.DownloadsTimingsText
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.prayer.adhan.words.TimingStatus
import com.example.quran.core.prayer.adhan.words.TimingUpdates
import androidx.compose.runtime.remember
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.core.time.rememberNowSeconds

@Composable
internal fun TimingNotice(updates: TimingUpdates) {
    val state by updates.status.collectAsState()
    val message = state.notice ?: return
    NoticeCard(LucideIcons.AudioLines, DownloadsKindsText.adhanVoices, message,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        TextButton(PrayerCallPageText.dismiss, updates::dismiss, atStart = true)
    }
}

@Composable
internal fun AdhanTimings(updates: TimingUpdates) {
    val state by updates.status.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val missing = state.voices.keys - state.installed
    val now by rememberNowSeconds(remember { deviceZonedClock() })
    Column {
        KindRow(LucideIcons.AudioLines, DownloadsTimingsText.title, state.summary(now),
            KindEnd.Word(if (expanded) SharedActionsText.hide else SharedActionsText.manage), { expanded = !expanded })
        if (expanded) {
            QuranText(DownloadsTimingsText.about,
                QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            if (!state.busy) {
                TextButton(DownloadsTimingsText.check, { updates.check() }, atStart = true)
                if (missing.isNotEmpty()) TextButton(DownloadsTimingsText.getAll, { updates.check(missing) }, atStart = true)
            }
            for ((id, name) in state.voices) {
                HairlineDivider()
                val action = when {
                    state.busy -> null
                    id in state.separate -> SharedActionsText.remove
                    id in missing -> SharedActionsText.get
                    else -> null
                }
                val detail = when {
                    id in state.pending -> DownloadsTimingsText.pending
                    id in missing -> DownloadsTimingsText.noneHere
                    id in state.separate -> DownloadsTimingsText.only
                    else -> DownloadsTimingsText.withVoice
                }
                KindRow(if (id in missing) LucideIcons.AudioLines else LucideIcons.Check, name, detail,
                    action?.let { KindEnd.Word(it) } ?: KindEnd.None,
                    action?.let { { if (id in state.separate) updates.remove(setOf(id)) else updates.check(setOf(id)) } },
                    onClickLabel = action?.let { DownloadsTimingsText.forVoice(it, name) })
            }
        }
    }
}

private fun TimingStatus.summary(seconds: Long): String {
    val lead = when {
        busy -> DownloadsTimingsText.checking
        problem != null -> problem
        pending.isNotEmpty() -> DownloadsTimingsText.pending
        checkedAt == 0L -> DownloadsTimingsText.notChecked
        else -> DownloadsTimingsText.upToDate
    }
    if (voices.isEmpty()) return lead
    val count = DownloadsPageText.ofOnPhone(installed.size, voices.size)
    if (checkedAt == 0L) return "$count · $lead"
    val minutes = (seconds * 1000 - checkedAt).coerceAtLeast(0) / 60_000
    val age = when {
        minutes == 0L -> DownloadsTimingsText.justNow
        minutes < 60 -> DownloadsTimingsText.minutesAgo(minutes)
        minutes < 1440 -> DownloadsTimingsText.hoursAgo(minutes / 60)
        else -> DownloadsTimingsText.daysAgo(minutes / 1440)
    }
    return DownloadsTimingsText.summary(count, lead, age, release)
}
