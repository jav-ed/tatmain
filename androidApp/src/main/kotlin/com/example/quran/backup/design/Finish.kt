package com.example.quran.backup.design

import android.content.Intent
import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.quran.MainActivity
import com.example.quran.START_ROUTE_EXTRA
import com.example.quran.backup.*
import com.example.quran.core.design.components.controls.*
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons as Icons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.settings.portable.WidgetCopy
import com.example.quran.widget.appearance.requestPlacement
import com.example.quran.widget.title
import kotlinx.coroutines.delay

@Composable
internal fun Finish(s: BackupSession) {
    val result = checkNotNull(s.setup)
    val context = LocalContext.current
    val current = checkNotNull(s.local)
    val place = current.places?.let { places -> places.active?.let { places.saved[it].label } }
    fun visit(route: String) {
        context.startActivity(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra(START_ROUTE_EXTRA, route))
    }
    Horizon("Backup restored", "Welcome back", current.position?.let(s::label) ?: "Your choices are saved.")
    Copy("You can return to this list from Back up & restore.")
    Column {
        Choice(Icons.MapPin, "Prayer place", place ?: "Choose a place to calculate times") { visit("prayer:place") }
        HairlineDivider()
        Choice(Icons.Bell, "Adhan & notifications", "Review voices, alarms and access on this phone") { visit("prayer:call") }
    }
    result.widgets?.let { Widgets(s, it) }
    val center = s.center
    if (center != null) {
        val missingVoices by produceState<List<String>?>(null) {
            val voices = s.app.settingsStore.call.load().voiceIds.values.toSet()
            value = AdhanVoices.load().filter { it.id in voices }.map { it.pack.id }
        }
        missingVoices?.let { LibrarySetup(center, (it + result.library.orEmpty()).distinct()) { visit("downloads") } }
    }
    PrimaryButton("Done", { s.go(Stage.Home) }, Modifier.fillMaxWidth(), icon = Icons.Check)
    TextButton("Remove setup list", {
        s.store.finishSetup()
        s.setup = null
        s.go(Stage.Home)
    })
}

@Composable
private fun Widgets(s: BackupSession, copies: List<WidgetCopy>) {
    val context = LocalContext.current
    var placed by remember { mutableStateOf(s.local?.widgets.orEmpty()) }
    var revision by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) revision++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(revision) {
        placed = s.app.designs()
        delay(1200)
        placed = s.app.designs()
    }
    val missing = copies.missingFrom(placed)
    QuranText("Home screen", QuranTheme.typography.entry)
    if (missing.isEmpty()) Copy("These widgets are already on your home screen.")
    else {
        Copy("Tap a design to add it. Your launcher chooses its position and may change its size.")
        Column {
            for (item in missing) {
                val design = item.placement()
                HairlineDivider()
                Choice(Icons.Columns2, design.kind.title, "${design.look.title} · ${design.preview.label}") {
                    if (!requestPlacement(context, design.kind, design.look)) {
                        s.error = "This launcher needs you to add widgets from the home screen."
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySetup(center: DownloadCenter, ids: List<String>, manage: () -> Unit) {
    if (ids.isEmpty()) return
    val states by center.states.collectAsState()
    val ready by center.catalogueReady.collectAsState()
    val context = LocalContext.current
    val required = remember(ids, states, ready) { center.resolveLibrary(ids) }
    val missing = required.missing
    var review by remember { mutableStateOf(false) }
    var chosen by remember(ids) { mutableStateOf(ids.toSet()) }
    val selection = missing.filter { it in chosen && states[it] !is PackState.Working &&
        states[it] != PackState.Waiting && states[it] != PackState.WaitingForWifi }
    val size = Formatter.formatShortFileSize(context, center.resolveLibrary(selection).bytes)
    QuranText("Offline library", QuranTheme.typography.entry)
    when {
        !ready -> Copy("Checking available downloads…")
        missing.isEmpty() && required.unavailable.isEmpty() -> Copy("Your downloads are ready on this phone.")
        else -> {
            if (required.unavailable.isNotEmpty()) Copy("Unavailable in this catalogue: ${required.unavailable.size}.")
            if (missing.isNotEmpty()) {
                Copy("${packCount(missing.size)} still needed. Review the list before starting a transfer.")
                if (!review) TextButton("Review downloads", { review = true })
                else {
                    center.policy?.let { policy ->
                        val status by policy.state.collectAsState()
                        Choice(Icons.Download, "Download over Wi-Fi only", "Applies to all downloads", status.wifiOnly) {
                            policy.chooseWifiOnly(!status.wifiOnly)
                        }
                    }
                    PrimaryButton("Download selected · $size", {
                        center.getAll(selection)
                        review = false
                    }, Modifier.fillMaxWidth(), selection.isNotEmpty())
                    TextButton(if (chosen.isEmpty()) "Select all" else "Clear selection", {
                        chosen = if (chosen.isEmpty()) missing.toSet() else emptySet()
                    })
                    Column {
                        for (id in missing) {
                            val pack = center.pack(id)
                            HairlineDivider()
                            Choice(Icons.Download, pack.title, Formatter.formatShortFileSize(context, pack.bytes), id in chosen) {
                                chosen = if (id in chosen) chosen - id else chosen + id
                            }
                        }
                    }
                }
            }
            TextButton("Open Downloads", manage)
        }
    }
}
