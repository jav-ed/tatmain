package com.example.quran.widget.studio

import android.appwidget.AppWidgetManager
import android.os.Build
import com.example.quran.call.countdown.COUNTDOWN_TITLE
import com.example.quran.call.timetable.TIMETABLE_TITLE
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.WidgetsLooksText
import com.example.quran.core.language.words.WidgetsStudioText
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.sizes
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.title
import com.example.quran.widget.appearance.*
import com.example.quran.widget.design.WidgetData

@Composable
internal fun WidgetGallery(data: WidgetData, tab: Int, query: String, collection: ScenePicture, choose: (Placement, WidgetSize) -> Unit,
                           timetable: () -> Unit, live: () -> Unit) {
    val context = LocalContext.current
    val owned by produceState<List<Placement>?>(null,tab) { value = if(tab==2) placements(context) else emptyList() }
    fun matches(words: String) = query.trim().split(" ").all { words.contains(it,true) }
    if (tab==2) {
        val list = owned ?: return
        val filtered = list.filter { matches(it.kind.title+" "+it.look.title+" "+it.kind.name+" "+it.look.treatment.title) }
        if (filtered.isEmpty()) QuranText(if(list.isEmpty()) WidgetsStudioText.none else WidgetsStudioText.noMatch,QuranTheme.typography.body)
        filtered.forEach { item ->
            key(item.id) {
                Row(Modifier.fillMaxWidth().clickable { choose(item, item.preview) },verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.width(116.dp),contentAlignment=Alignment.Center) {
                        val size = item.preview
                        Preview(data,item.kind,item.look,size,Modifier.width(if(size==WidgetSize.Square) 78.dp else 116.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        QuranText(item.kind.title,QuranTheme.typography.body)
                        QuranText("${item.look.title} · ${item.preview.label}",QuranTheme.typography.caption,color=QuranTheme.colors.textSecondary)
                    }
                    LucideIcon(LucideIcons.ChevronRight,QuranTheme.colors.textSecondary)
                }
            }
        }
        return
    }

    val shared = Appearance(Treatment.Picture,collection)
    val paper = Appearance()
    val searchPaper = tab == 0 && query.isNotBlank() && query.trim().split(" ").any { part ->
        part.length >= 3 && (WidgetsLooksText.paper.startsWith(part, true) || PaperStyle.entries.any { it.title.startsWith(part, true) })
    }
    if (searchPaper) {
        var found = false
        for (style in PaperStyle.entries) {
            val matching = WidgetKind.entries.filter { it != WidgetKind.Player && matches(WidgetsLooksText.paper + " " + style.title + " " + it.title) }
            if (matching.isEmpty()) continue
            found = true
            QuranText(style.title, QuranTheme.typography.entry)
            for (kind in matching) Tile(data, kind, paper.copy(paper = style), kind.sizes.first(), choose)
        }
        if (!found) QuranText(WidgetsStudioText.noMatch, QuranTheme.typography.body)
        return
    }
    val arch = Appearance(Treatment.Arch)
    val landscape = Appearance(Treatment.Picture)
    val tree = Appearance(Treatment.Picture,ScenePicture.OliveTree)
    var allPrayer by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val prayer = matches(WidgetsStudioText.findPrayer)
    val reading = matches(WidgetsStudioText.findReading)
    val date = matches(WidgetsStudioText.findDate)
    val players = listOf(Treatment.Halo, Treatment.Madinah, Treatment.Folio).filter {
        tab == 0 && matches(WidgetsStudioText.findPlayer + " " + it.title)
    }
    val daily = tab == 0 && matches(TIMETABLE_TITLE + " " + WidgetsStudioText.findTimetable)
    val countdown = Build.VERSION.SDK_INT >= 36 && tab == 0 &&
        matches(COUNTDOWN_TITLE + " " + WidgetsStudioText.findCountdown)
    if (!daily && !countdown && !prayer && !reading && !date && players.isEmpty()) QuranText(WidgetsStudioText.noMatch,QuranTheme.typography.body)
    if (prayer) {
        if (tab==0) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            QuranText(WidgetsStudioText.prayer,QuranTheme.typography.entry,Modifier.weight(1f))
            TextButton(if (allPrayer) WidgetsStudioText.showLess else LookScenesText.viewAll,{ allPrayer = !allPrayer })
        }
        Tile(data,WidgetKind.Prayer,if(tab==1) shared else landscape,WidgetSize.Wide,choose)
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Tile(data,WidgetKind.Next,if(tab==1) shared else arch,WidgetSize.Square,choose,Modifier.weight(1f))
            if(tab==0) Tile(data,WidgetKind.Next,tree,WidgetSize.Square,choose,Modifier.weight(1f))
            else Tile(data,WidgetKind.Date,shared,WidgetSize.Square,choose,Modifier.weight(1f))
        }
        if(tab == 0 && (allPrayer || query.isNotBlank())) {
            Tile(data,WidgetKind.Next,landscape,WidgetSize.Strip,choose)
            Tile(data,WidgetKind.Next,paper,WidgetSize.Short,choose)
            Tile(data,WidgetKind.Prayer,landscape,WidgetSize.Full,choose)
            for (style in PaperStyle.entries.filter { it != PaperStyle.Plain }) {
                Tile(data, WidgetKind.Prayer, paper.copy(paper = style), WidgetSize.Wide, choose)
            }
            Tile(data,WidgetKind.Prayer,arch,WidgetSize.Tall,choose)
        }
    }
    if (daily) NotificationRow(TIMETABLE_TITLE, WidgetsStudioText.timetableWhere, LucideIcons.Bell, timetable)
    if (countdown) NotificationRow(COUNTDOWN_TITLE, WidgetsStudioText.countdownWhere, LucideIcons.Timer, live)
    if (players.isNotEmpty()) {
        var expanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QuranText(SharedActionsText.listen, QuranTheme.typography.entry, Modifier.weight(1f))
            if (players.size > 1 && query.isBlank()) {
                TextButton(if (expanded) WidgetsStudioText.showLess else LookScenesText.viewAll, { expanded = !expanded })
            }
        }
        val visible = if (expanded || query.isNotBlank()) players else players.take(1)
        for (design in visible) {
            Tile(data, WidgetKind.Player, Appearance(design),
                if (design == Treatment.Halo) WidgetSize.Strip else WidgetSize.Wide, choose)
        }
    }
    if (reading) {
        if (tab==0) QuranText(WidgetsStudioText.reading,QuranTheme.typography.entry)
        Tile(data,WidgetKind.Reading,if(tab==1) shared else paper,WidgetSize.Strip,choose)
    }
    if (date && (tab==0 || !prayer)) {
        QuranText(SharedPagesText.calendar,QuranTheme.typography.entry)
        Tile(data,WidgetKind.Date,if(tab==1) shared else paper,WidgetSize.Wide,choose)
    }
}

@Composable
private fun Tile(data: WidgetData,kind: WidgetKind,look: Appearance,size: WidgetSize,choose: (Placement, WidgetSize) -> Unit,modifier: Modifier=Modifier) {
    Column(modifier.fillMaxWidth().clickable { choose(Placement(kind,AppWidgetManager.INVALID_APPWIDGET_ID,look),size) },
        verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Preview(data,kind,look,size,Modifier.fillMaxWidth())
        Row(verticalAlignment=Alignment.CenterVertically) {
            QuranText(kind.title,QuranTheme.typography.body,Modifier.weight(1f))
            QuranText(size.label,QuranTheme.typography.caption,color=QuranTheme.colors.textSecondary)
        }
        val picture = look.scene(data.home)
        if (picture != null && !readyPlaces().has(picture)) {
            QuranText(WidgetsStudioText.previewOf(picture.label),QuranTheme.typography.caption,color=QuranTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun NotificationRow(title: String, subtitle: String, icon: ImageVector, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = open).heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LucideIcon(icon, QuranTheme.colors.ornamentText)
        Column(Modifier.weight(1f)) {
            QuranText(title, QuranTheme.typography.body)
            QuranText(subtitle, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        LucideIcon(LucideIcons.ChevronRight, QuranTheme.colors.textSecondary)
    }
}
