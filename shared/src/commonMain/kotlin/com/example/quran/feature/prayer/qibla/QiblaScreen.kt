package com.example.quran.feature.prayer.qibla

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.TextButton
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
    PageScaffold("Qibla", onBack, panelScroll = scroll,
        panelModifier = Modifier.onSizeChanged { viewport = with(density) { it.height.toDp() } }, actions = {
        if (ready && compass != null) {
            TextButton(if (manual) "Live compass" else "North up", { manual = !manual },
                modifier = Modifier.heightIn(min = Spacing.touchTarget))
        }
    }) {
        if (ready) {
            val name = when {
                reading != null -> "Current location"
                savedLabel == DevicePlace.NAME -> "Saved prayer place"
                else -> "Saved · ${checkNotNull(savedLabel)}"
            }
            key(point, compass) {
                Finder(name, checkNotNull(point), checkNotNull(bearing), compass, reading?.fix?.radiusMetres, manual, viewport)
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.m), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                KaabaSeal()
                QuranText(action.title, type.title, textAlign = TextAlign.Center)
                QuranText(action.detail, type.body, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
        }
        if (!checking) {
            HairlineDivider()
            val returnLabel = if (!ready && savedLabel == saved?.title) saved?.name else savedLabel
            LocationControls(returnLabel, source, switches, locator, blocked, onOpenPlace, ::useSaved) {
                if (locator != null && !checking) {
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
            }
        }
    }
}
