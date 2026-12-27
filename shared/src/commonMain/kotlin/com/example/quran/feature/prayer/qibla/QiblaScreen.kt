package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.example.quran.core.language.words.PrayerQiblaText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.prayer.qibla.CompassReading
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.place.DevicePlace
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.core.prayer.qibla.bearingFrom
import com.example.quran.core.prayer.qibla.qiblaBearing
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.qibla.QiblaSession.Source
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Panel { Location, Status }

@Composable
fun QiblaScreen(control: PrayerControl, compass: QiblaCompass?, onOpenPlace: () -> Unit, onBack: () -> Unit) {
    val session = viewModel { QiblaSession() }
    val saved = control.settings.place
    val id = control.settings.savedPlaceId
    val locator = control.locator
    val switches = locator?.switches?.collectAsState(null)?.value
    val scope = rememberCoroutineScope()
    var manual by rememberSaveable { mutableStateOf(compass == null) }
    var checking by remember { mutableStateOf(false) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(switches?.permissionGranted) {
        if (switches?.permissionGranted == true) blocked = false
    }
    // Only the intent to use another place is saveable. After process loss request a new fix.
    var temporary by rememberSaveable { mutableStateOf(false) }
    var previousId by rememberSaveable { mutableStateOf(id) }
    fun useSaved() {
        session.useSaved()
        temporary = false
        previousId = id
    }
    val changed = previousId != id
    LaunchedEffect(id) { if (changed) useSaved() }
    val source = when {
        changed -> Source.Saved
        temporary && session.source == Source.Saved -> Source.Interrupted
        else -> session.source
    }
    val reading = source as? Source.Reading
    val seconds = reading?.remaining(control.clock.nowUtcSeconds())
    // Sleep may suspend the delay. Recheck the original deadline before showing a travelling fix again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        session.checkExpiry(control.clock.nowUtcSeconds())
    }
    LaunchedEffect(reading, switches) {
        if (reading != null) {
            delay(reading.remaining(control.clock.nowUtcSeconds()) * 1000)
            session.expire(reading)
        }
    }
    val savedLabel = control.savedPlaces.items.firstOrNull { it.id == id }?.label ?: saved?.title
    val point = if (source == Source.Saved) saved?.coordinates else reading?.fix?.coordinates
    val bearing = remember(source, saved) {
        when (source) {
            Source.Saved -> saved?.qiblaBearing()
            is Source.Reading -> bearingFrom(source.fix.coordinates, source.fix.radiusMetres ?: 1000.0)
            else -> null
        }
    }
    val action = locationAction(source, switches, locator, checking, seconds == 0L, point != null && bearing == null)
    val ready = bearing != null && seconds != 0L && !checking
    // A user action returns the instrument to view. Heading updates never reset scroll position.
    val scroll = remember(source, manual, checking, saved, ready) { ScrollState(0) }
    val type = QuranTheme.typography
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    var viewport by remember { mutableStateOf(520.dp) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    fun close() { panel = null }
    LaunchedEffect(ready) { if (!ready && panel == Panel.Status) close() }
    var retry by remember { mutableIntStateOf(0) }
    val heading = if (ready && !manual) key(point, compass, retry) {
        val flow = remember { checkNotNull(compass).readings(checkNotNull(point)) }
        flow.collectAsState(CompassReading.Issue.Starting)
    } else null
    val savedName = if (savedLabel == DevicePlace.NAME && saved?.name == DevicePlace.NAME)
        devicePlaceLabel(saved.coordinates) else savedLabel
    val place = if (reading != null) PrayerQiblaText.current else savedName
    val locationLabel = if (reading == null) savedName?.let { PrayerQiblaText.savedAs(it) } else PrayerQiblaText.currentOnce
    val placeDetail = when {
        reading == null -> PrayerQiblaText.savedPlace
        reading.fix.radiusMetres == null -> PrayerQiblaText.onceQiblaOnly
        else -> {
            val radius = checkNotNull(reading.fix.radiusMetres)
            val distance = if (radius >= 1000) PrayerQiblaText.kilometres((radius / 1000).roundToInt()) else PrayerQiblaText.metres(radius.roundToInt())
            PrayerQiblaText.onceRadius(distance)
        }
    }
    fun checkLocation() {
        close()
        if (locator == null || checking) return
        checking = true
        temporary = true
        session.startCheck()
        scope.launch {
            try {
                val result = locator.locate()
                blocked = (result as? LocateResult.Failed)?.problem == LocateProblem.PermissionBlocked
                session.finishCheck(result, control.clock.nowUtcSeconds())
            } finally {
                checking = false
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(if (panel == null) Modifier else Modifier.clearAndSetSemantics { }) {
            PageScaffold(SharedPagesText.qibla, onBack, panelScroll = scroll,
                panelModifier = Modifier.onSizeChanged { viewport = with(density) { it.height.toDp() } }, actions = {
                    if (ready) TextButton(PrayerQiblaText.details, { panel = Panel.Status }, Modifier.heightIn(min = Spacing.touchTarget))
                }) {
                if (ready) {
                    key(point, compass) {
                        Finder(checkNotNull(bearing), heading?.value, viewport, checkNotNull(locationLabel),
                            canSwitch = compass != null,
                            onLocation = { panel = Panel.Location },
                            onSwitch = { manual = !manual },
                            onRetry = { retry++ })
                    }
                } else {
                    val first = source == Source.Saved && saved == null && !checking
                    Column(Modifier.fillMaxWidth().heightIn(min = viewport * .88f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically)) {
                        if (first && switches?.locationEnabled != false) LocationSeal() else KaabaSeal()
                        QuranText(action.title, type.title, textAlign = TextAlign.Center)
                        if (!first || switches?.locationEnabled == false || locator == null) {
                            QuranText(action.detail, type.body, color = colors.textSecondary, textAlign = TextAlign.Center)
                        }
                        if (!checking) {
                            LocationControls(savedName, source, switches, locator, blocked, inline = true,
                                onOpenPlace, ::useSaved, ::checkLocation)
                        }
                    }
                }
            }
        }
        FinderSheet(panel == Panel.Location, CHOOSE, ::close) {
            if (ready) {
                QuranText(checkNotNull(place), type.body)
                QuranText(placeDetail, type.caption, color = colors.textSecondary)
            }
            LocationControls(savedName, source, switches, locator, blocked, inline = false,
                onOpenPlace = { close(); onOpenPlace() }, onUseSaved = { close(); useSaved() }, onCheck = ::checkLocation)
        }
        FinderSheet(panel == Panel.Status && ready, STATUS, ::close) {
            CompassStatus(heading?.value, switches, reading != null)
        }
    }
}
