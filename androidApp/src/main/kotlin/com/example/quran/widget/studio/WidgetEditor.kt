package com.example.quran.widget.studio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.controls.selection.NavigationTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.gallery.BackgroundSelection
import com.example.quran.core.design.scene.choice.gallery.BackgroundStrip
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.design.drawing.prayer.prayerLayout
import com.example.quran.widget.design.sizes
import com.example.quran.widget.appearance.*
import com.example.quran.widget.design.WidgetData
import com.example.quran.widget.title

@Composable
internal fun WidgetEditor(
    data: WidgetData, kind: WidgetKind, initialSize: WidgetSize, example: Boolean, look: Appearance, selection: BackgroundSelection, sky: SkyNow,
    change: (Appearance) -> Unit, back: () -> Unit, editing: Boolean, problem: String?, busy: Boolean,
    submit: (WidgetSize) -> Unit,
) {
    var size by rememberSaveable { mutableStateOf(initialSize) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val color = QuranTheme.colors
    val style = QuranTheme.typography
    val picture = look.scene(data.home)
    val player = kind == WidgetKind.Player
    val missing = picture != null && !selection.ready.has(picture)
    BackHandler(enabled=expanded) { expanded = false }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = maxHeight < 596.dp || LocalDensity.current.fontScale > 1.5f
        val preview = @Composable {
            val height = if (short) 138.dp else (maxHeight*.264f).coerceAtMost(338.dp)
            Box(Modifier.fillMaxWidth().padding(top=10.dp).height(height),contentAlignment=Alignment.Center) {
                Preview(data,kind,look,size,Modifier.widthIn(max=height*size.ratio).padding(horizontal=4.dp).fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                QuranText("Preview size",style.caption,Modifier.weight(1f),color.textSecondary)
                for (choice in kind.sizes.sortedBy { it.height }) {
                    val selected = size == choice
                    Box(Modifier.sizeIn(minWidth=54.dp,minHeight=48.dp).clip(CircleShape)
                        .selectable(selected,role=Role.RadioButton) { size = choice }, contentAlignment=Alignment.Center) {
                        val edge = if(selected) Modifier.border(1.dp,color.ornamentText,CircleShape) else Modifier
                        QuranText(choice.label,style.label,edge.padding(horizontal=9.dp,vertical=7.dp),if(selected) color.ornamentText else color.textSecondary)
                    }
                }
                IconSymbolButton(LucideIcons.Maximize2,"Expand preview",{ expanded=true },Modifier.size(48.dp))
            }
        }
        val controls = @Composable {
            if (player) NavigationTabs(listOf("Layout", "Details"), if (tab == 2) 1 else 0,
                { tab = if (it == 1) 2 else 0 }, Modifier.fillMaxWidth())
            else NavigationTabs(listOf("Layout","Background","Details"),tab,{ tab=it },Modifier.fillMaxWidth())
        }
        PageScaffold(kind.title,back,actions={
            if (!busy && !missing) TextButton(if(editing) "Save" else "Add",{submit(size)})
        },pinned={
            if (!short) {
                Column(Modifier.fillMaxWidth().padding(horizontal=20.dp)) { preview() }
                Box(Modifier.fillMaxWidth().padding(top=8.dp).background(color.surface,RoundedCornerShape(topStart=24.dp,topEnd=24.dp))
                    .padding(horizontal=24.dp, vertical=2.dp)) { controls() }
            }
        },panelKey=tab,panelModifier=Modifier.background(if(short) color.background else color.surface)) {
            if (short) { preview(); controls() }
            if (example && (kind==WidgetKind.Next || kind==WidgetKind.Prayer)) {
                QuranText("Example times for ${com.example.quran.widget.design.samplePlace.name}. Choose your place in Prayer times.",style.caption)
            }
            if (problem!=null) QuranText(problem,style.body)
            if (missing) {
                val wanted = checkNotNull(picture)
                val status = selection.status(wanted)
                TextButton(listOfNotNull("Download ${wanted.label}",status).joinToString(" · "),{ selection.tap(wanted) })
            }
            when (tab) {
                0 -> LayoutPanel(data,kind,look,change)
                1 -> {
                    SwitchRow("Follow Home",look.treatment==Treatment.Home,{ follow ->
                        change(look.copy(treatment=if(follow) Treatment.Home else Treatment.Picture))
                    })
                    BackgroundStrip(picture ?: look.picture,selection,sky)
                }
                2 -> DetailPanel(kind,look,data,size,change)
            }
        }
        if(expanded) {
            Column(Modifier.fillMaxSize().background(color.background).safeDrawingPadding().padding(16.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                IconSymbolButton(LucideIcons.X,"Close preview",{ expanded=false },Modifier.align(Alignment.End).size(48.dp))
                Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    Preview(data,kind,look,size,Modifier.fillMaxWidth())
                }
                QuranText(size.label,style.body,Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun LayoutPanel(data: WidgetData, kind: WidgetKind, look: Appearance, change: (Appearance) -> Unit) {
    val type = QuranTheme.typography
    val looks = if (kind == WidgetKind.Player) listOf(Treatment.Halo, Treatment.Madinah, Treatment.Folio)
        else listOf(Treatment.Paper,Treatment.Arch,Treatment.Picture)
    QuranText("Design",type.entry)
    SegmentedTabs(looks.map { it.title },if(look.treatment==Treatment.Home) 2 else looks.indexOf(look.treatment),{
        change(look.copy(treatment=looks[it]))
    })
    if (look.treatment == Treatment.Paper) {
        PaperChoices(look.paper) { change(look.copy(paper = it)) }
    }
    if(kind==WidgetKind.Prayer) {
        QuranText("Timetable",type.entry)
        TimetableChoices(data.prayer,look.layout) { change(look.copy(layout=it)) }
    }
    QuranText("Lettering",type.entry)
    SegmentedTabs(listOf("Newsreader","Figtree"),if(look.serif) 0 else 1,{change(look.copy(serif=it==0))})
}

@Composable
private fun DetailPanel(kind: WidgetKind, look: Appearance, data: WidgetData, size: WidgetSize, change: (Appearance) -> Unit) {
    val ready = data.prayer as? PrayerWidgetState.Ready
    // A face with only the times has no room for the date, the place or the Arabic name, so a switch for them would do nothing at this size.
    val layout = ready?.let { prayerLayout(size.width, size.height, LocalDensity.current.fontScale, look, it.next.clock, alone = kind == WidgetKind.Next) }
    val onlyTimes = layout?.onlyTimes == true
    Column {
        when (kind) {
            WidgetKind.Next,WidgetKind.Prayer -> {
                SwitchRow("Time left",look.countdown,{change(look.copy(countdown=it))})
                if (look.countdown && !data.exactRedraw) {
                    QuranText("To show time left, allow Alarms & reminders for Tatmain in Android settings.",
                        QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                }
                if (!onlyTimes) {
                    SwitchRow("Date",look.date,{change(look.copy(date=it))})
                    // A place the phone found by itself has no name to show, so there is nothing to switch.
                    if (ready?.place != null) SwitchRow("Place",look.place,{change(look.copy(place=it))})
                    SwitchRow("Arabic prayer names",look.arabic,{change(look.copy(arabic=it))})
                }
            }
            WidgetKind.Player -> SwitchRow("Show progress", look.progress, { change(look.copy(progress = it)) })
            WidgetKind.Date -> SwitchRow("Upcoming occasion",look.date,{change(look.copy(date=it))})
            WidgetKind.Reading -> {
                SwitchRow("Arabic name",look.arabic,{change(look.copy(arabic=it))})
                SwitchRow("Reading progress",look.progress,{change(look.copy(progress=it))})
            }
        }
    }
}
