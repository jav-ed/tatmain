package com.example.quran.call.timetable

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.QuranApplication
import com.example.quran.R
import com.example.quran.call.CallNotifications
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerCallCountdownText
import com.example.quran.core.language.words.PrayerCallTimetableText
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.notifications.NoticeAccess
import kotlinx.coroutines.launch

@Composable
internal fun TimetableScreen(access: NoticeAccess, back: () -> Unit) {
    val context = LocalContext.current
    val owner = (context.applicationContext as QuranApplication).timetable
    val state by owner.state.collectAsState()
    LaunchedEffect(owner) { owner.refresh(inspect = true) }
    val type = QuranTheme.typography
    PageScaffold(PrayerCallTimetableText.title, back) {
        val model = state ?: return@PageScaffold
        val saved = model.choices
        val day = model.day
        if (day is PrayerWidgetState.Ready) Preview(TimetablePlan(day, saved), owner.drawing, model.panorama)
        SwitchRow(PrayerCallTimetableText.show, saved.enabled, { enabled -> owner.change { it.copy(enabled = enabled) } },
            description = PrayerCallTimetableText.showLine)
        when {
            day is PrayerWidgetState.Ask -> PrimaryButton(PrayerCallCountdownText.choosePlace, { CallNotifications(context).opensPrayerTimes().send() })
            day is PrayerWidgetState.Quiet -> QuranText(day.words, type.body)
            model.issue != null -> Setup(model.issue, access, owner)
            model.dismissed -> PrimaryButton(PrayerCallTimetableText.showAgain, { owner.change { it } })
            model.waiting -> QuranText(PrayerCallTimetableText.returns, type.caption)
        }
        HairlineDivider()
        QuranText(PrayerCallTimetableText.design, type.entry)
        SegmentedTabs(TimetableDesign.entries.map { it.title }, saved.design.ordinal, { index ->
            owner.change { it.copy(design = TimetableDesign.entries[index]) }
        })
        QuranText(PrayerCallTimetableText.highlight, type.entry)
        SegmentedTabs(Highlight.entries.map { it.title }, saved.highlight.ordinal, { index ->
            owner.change { it.copy(highlight = Highlight.entries[index]) }
        })
        QuranText(PrayerCallTimetableText.visibility, type.entry)
        SegmentedTabs(Visibility.entries.map { it.title }, saved.visibility.ordinal, { index ->
            owner.change { it.copy(visibility = Visibility.entries[index]) }
        })
        val description = when (saved.visibility) {
            Visibility.Always -> PrayerCallTimetableText.alwaysLine
            Visibility.Alternate -> PrayerCallTimetableText.alternateLine
        }
        QuranText(description, type.body, color = QuranTheme.colors.textSecondary)
        QuranText(PrayerCallTimetableText.swipe, type.caption,
            color = QuranTheme.colors.textSecondary)
    }
}

@Composable
private fun Preview(plan: TimetablePlan, drawing: TimetableDrawing, panorama: android.graphics.Bitmap?) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val width = LocalConfiguration.current.screenWidthDp
    val scale = LocalDensity.current.fontScale
    val image = remember(plan, expanded, width, scale, panorama) {
        drawing.draw(plan, expanded, true, width, scale, panorama).asImageBitmap()
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xff162628))
        .clickable(role = Role.Button, onClickLabel = if (expanded) PrayerCallTimetableText.collapse else PrayerCallTimetableText.expand) { expanded = !expanded }
        .padding(14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(38.dp).background(Color(0xff0a1315),RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(38.dp))
        }
        Image(image, plan.spoken, Modifier.weight(1f).aspectRatio(image.width.toFloat()/image.height))
        LucideIcon(if (expanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
            Color(0xffd5e0dc), modifier = Modifier.padding(top = 11.dp), size = 17.dp)
    }
}

@Composable
private fun Setup(issue: TimetableIssue, access: NoticeAccess, owner: TimetableDelivery) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val channel = issue == TimetableIssue.Channel
    PrimaryButton(if (channel) PrayerCallTimetableText.allow else PrayerCallCountdownText.allow, {
        if (channel && Build.VERSION.SDK_INT >= 26) {
            context.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, TimetableNotification.CHANNEL))
        } else scope.launch {
            val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
            if (access.ask { manager.areNotificationsEnabled() } == NoticeAnswer.Blocked) access.openSettings()
            owner.refresh(inspect = true)
        }
    })
}
