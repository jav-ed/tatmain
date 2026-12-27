package com.example.quran.widget.studio

import android.appwidget.AppWidgetManager
import android.os.Build
import com.example.quran.call.countdown.CountdownScreen
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.WidgetsStudioText
import com.example.quran.notifications.NoticeAccess
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.QuranApplication
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.selection.NavigationTabs
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.choice.gallery.*
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.player.PlayerCard
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import com.example.quran.adhan.AdhanStatus
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.appearance.*
import com.example.quran.widget.design.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun WidgetStudio(center: DownloadCenter?, sky: SkyNow, close: () -> Unit, access: NoticeAccess, exactSettings: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as QuranApplication
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var timetable by rememberSaveable { mutableStateOf(false) }
    var live by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var collection by rememberSaveable { mutableStateOf(ScenePicture.AqsaSunset) }
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    var initialSize by rememberSaveable { mutableStateOf(WidgetSize.Wide) }
    var target by rememberSaveable { mutableStateOf(WidgetKind.Prayer) }
    var id by rememberSaveable { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val data by produceState<WidgetData?>(null) {
        while (true) {
            value = widgetData(context,true)
            delay(60000 - System.currentTimeMillis() % 60000)
        }
    }
    val card by produceState<PlayerCard?>(null) {
        combine(app.player.state, AdhanStatus.state) { playing, _ -> playing }.collectLatest {
            value = PlayerCard.current(app, it)
        }
    }
    val snapshot = if (card == null) null else data?.copy(player = card)
    val back = {
        when {
            timetable -> timetable = false
            live -> live = false
            draft != null -> { draft = null; error = null }
            searching -> { searching = false; query = "" }
            else -> close()
        }
    }
    BackHandler { back() }
    if (timetable) {
        com.example.quran.call.timetable.TimetableScreen(access, back)
        return
    }
    if (live && Build.VERSION.SDK_INT >= 36) {
        CountdownScreen(access, exactSettings, sky, back)
        return
    }
    if (snapshot == null) {
        PageScaffold(WidgetsStudioText.title,back) { QuranText(WidgetsStudioText.loading, QuranTheme.typography.body) }
        return
    }
    // Demonstration times are confined to the gallery. Pinning always uses the real snapshot below.
    val example = snapshot.prayer is PrayerWidgetState.Ask
    val displayed = remember(snapshot) {
        if (!example) snapshot else {
            val clock = deviceZonedClock()
            snapshot.copy(prayer = prayerWidgetState(PrayerSettings(place = samplePlace),CalendarSettings(),clock,clock.nowUtcSeconds()))
        }
    }
    val look = draft?.let(Appearance::decode)
    val choose: (Placement, WidgetSize) -> Unit = { item, size ->
        initialSize = size
        target = item.kind
        id = item.id
        draft = item.look.encode()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        if (look == null) {
            val selection = rememberBackgroundSelection(center,collection) { collection = it }
            PageScaffold(WidgetsStudioText.title,back,actions = {
                IconSymbolButton(if (searching) LucideIcons.X else LucideIcons.Search,
                    if (searching) WidgetsStudioText.closeSearch else WidgetsStudioText.search, { searching = !searching; query = "" })
            },pinned = {
                NavigationTabs(listOf(WidgetsStudioText.gallery,SharedPagesText.collections,WidgetsStudioText.mine),tab,{ tab = it },Modifier.padding(horizontal=20.dp))
                if (searching) Box(Modifier.padding(horizontal=24.dp,vertical=8.dp)) {
                    SearchField(query,{ query = it },WidgetsStudioText.search)
                }
            },panelKey=tab) {
                if (tab == 1) BackgroundStrip(collection,selection,sky)
                if (example && tab != 2) QuranText(WidgetsStudioText.exampleTimes(samplePlace.name),QuranTheme.typography.caption)
                WidgetGallery(if(tab==2) snapshot else displayed,tab,query,collection,choose,
                    timetable = { timetable = true }, live = { live = true })
            }
            if (tab == 1) BackgroundGallery(selection,sky,height)
        } else {
            val change: (Appearance) -> Unit = { draft = it.encode(); error = null }
            val selection = rememberBackgroundSelection(center, look.scene(snapshot.home)) {
                if (target != WidgetKind.Player) change(look.copy(treatment = Treatment.Picture, picture = it))
            }
            val editing = id != AppWidgetManager.INVALID_APPWIDGET_ID
            WidgetEditor(displayed,target,initialSize,example,look,selection,sky,change,back,editing,error,submitting) { size ->
                if (!submitting) {
                    submitting = true
                    scope.launch {
                        try {
                            if (editing) {
                                saveAppearance(context,Placement(target,id,look))
                                tab = 2
                            } else {
                                val art = app.widgetDrawing.render(target,snapshot,look,size.width,size.height,false,density.density,density.fontScale)
                                if (!requestPlacement(context,target,look,art.pickerViews(context))) {
                                    error = WidgetsStudioText.cannotAdd
                                    return@launch
                                }
                            }
                            draft = null
                            error = null
                        } finally { submitting = false }
                    }
                }
            }
            BackgroundGallery(selection,sky,height)
        }
    }
}
