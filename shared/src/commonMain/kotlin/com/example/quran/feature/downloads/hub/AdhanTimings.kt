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
import com.example.quran.core.prayer.adhan.words.TimingStatus
import com.example.quran.core.prayer.adhan.words.TimingUpdates
import androidx.compose.runtime.remember
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.core.time.rememberNowSeconds

@Composable
internal fun TimingNotice(updates: TimingUpdates) {
    val state by updates.status.collectAsState()
    val message = state.notice ?: return
    NoticeCard(LucideIcons.AudioLines, "Adhan voices", message,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        TextButton("Dismiss", updates::dismiss, atStart = true)
    }
}

@Composable
internal fun AdhanTimings(updates: TimingUpdates) {
    val state by updates.status.collectAsState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    val missing = state.voices.keys - state.installed
    val now by rememberNowSeconds(remember { deviceZonedClock() })
    Column {
        KindRow(LucideIcons.AudioLines, "Adhan word timings", state.summary(now),
            KindEnd.Word(if (expanded) "Hide" else "Manage"), { expanded = !expanded })
        if (expanded) {
            QuranText("The times of the words come with your downloaded voices. You can also get them without the audio.",
                QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            if (!state.busy) {
                TextButton("Check for updates", { updates.check() }, atStart = true)
                if (missing.isNotEmpty()) TextButton("Get all timings", { updates.check(missing) }, atStart = true)
            }
            for ((id, name) in state.voices) {
                HairlineDivider()
                val action = when {
                    state.busy -> null
                    id in state.separate -> "Remove"
                    id in missing -> "Get"
                    else -> null
                }
                val detail = when {
                    id in state.pending -> "Update pending"
                    id in missing -> "No timings on this phone"
                    id in state.separate -> "Timings only"
                    else -> "Included with the voice"
                }
                KindRow(if (id in missing) LucideIcons.AudioLines else LucideIcons.Check, name, detail,
                    action?.let { KindEnd.Word(it) } ?: KindEnd.None,
                    action?.let { { if (id in state.separate) updates.remove(setOf(id)) else updates.check(setOf(id)) } },
                    onClickLabel = action?.let { "$it timings for $name" })
            }
        }
    }
}

private fun TimingStatus.summary(seconds: Long): String {
    val lead = when {
        busy -> "Checking…"
        problem != null -> problem
        pending.isNotEmpty() -> "Update pending"
        checkedAt == 0L -> "Not checked yet"
        else -> "Up to date"
    }
    if (voices.isEmpty()) return lead
    val count = "${installed.size} of ${voices.size} on this phone"
    if (checkedAt == 0L) return "$count · $lead"
    val minutes = (seconds * 1000 - checkedAt).coerceAtLeast(0) / 60_000
    val age = when {
        minutes == 0L -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 1440 -> "${minutes / 60} h ago"
        else -> "${minutes / 1440} d ago"
    }
    return "$count · $lead\nChecked $age · Release $release"
}
