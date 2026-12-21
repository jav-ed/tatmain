package com.example.quran.backup

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quran.MainActivity
import com.example.quran.QuranApplication
import com.example.quran.START_ROUTE_EXTRA
import com.example.quran.backup.design.*
import com.example.quran.core.design.components.controls.*
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons as Icons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.personal.backup.PortableBackup

internal object PortablePage : PortableBackup {
    @Composable
    override fun Page(metadata: QuranMetadata, downloads: DownloadCenter?, back: () -> Unit,
                      legacy: @Composable (() -> Unit) -> Unit) {
        val app = LocalContext.current.applicationContext as QuranApplication
        val session = viewModel<BackupSession> { BackupSession(app, metadata, downloads) }
        val context = LocalContext.current
        val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream"), session::save)
        val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), session::open)
        val stage = session.stage
        val leave = {
            if (session.busy == null) {
                when (session.stage) {
                    Stage.Home -> back()
                    Stage.Contents -> session.cancelEdit()
                    Stage.Older, Stage.Unlock -> session.go(Stage.Open)
                    else -> session.go(Stage.Home)
                }
            }
        }
        LaunchedEffect(session) {
            val intent = (context as? MainActivity)?.intent
            val showSetup = intent?.getBooleanExtra(SHOW_SETUP, false) == true
            intent?.removeExtra(SHOW_SETUP)
            if (session.local == null || session.stage == Stage.Home) session.load(showSetup)
        }
        LaunchedEffect(session.restart) {
            if (session.restart) {
                // AppViewModel owns the in-memory reading, call and calendar state. Read the committed values together.
                context.startActivity(Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(START_ROUTE_EXTRA, "backup").putExtra(SHOW_SETUP, true))
            }
        }
        if (stage == Stage.Older) {
            BackHandler { leave() }
            legacy { leave() }
            return
        }
        BackHandler(enabled = stage != Stage.Home || session.busy != null) { leave() }
        PageScaffold(stage.title, { leave() }, panelKey = stage, modifier = Modifier.imePadding()) {
            val busy = session.busy
            val file = session.local
            if (busy != null || (file == null && session.error == null)) {
                Folio()
                QuranText((busy ?: "Checking saved items") + "…", QuranTheme.typography.entry, Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally).semantics { liveRegion = LiveRegionMode.Polite })
                return@PageScaffold
            }
            session.error?.let { problem ->
                QuranText(problem, QuranTheme.typography.body, Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
            }
            if (session.store.pendingRestore()) {
                Copy("A confirmed restore didn’t finish. Resume it before making another backup.")
                PrimaryButton("Resume restore", { session.work("Finishing restore") {
                    session.store.resume()
                    session.restart = true
                } })
                return@PageScaffold
            }
            if (file == null) {
                PrimaryButton("Try again", { session.load() })
                return@PageScaffold
            }
            when (stage) {
                Stage.Home -> Overview(session)
                Stage.Contents -> {
                    Folio()
                    Title("In your backup")
                    Copy("Only the groups you select will be saved.", center = true)
                    Selection(session, file, false)
                    if (file.library == null) Copy(session.libraryStatus())
                    PrimaryButton("Save choices", { session.go(Stage.Home) }, Modifier.fillMaxWidth(), session.selected.isNotEmpty(), Icons.Check)
                }
                Stage.Protect, Stage.Unlock -> Password(session) { name -> save.launch(name) }
                Stage.Saved -> {
                    Folio()
                    Title("Backup saved")
                    Copy("The saved file was checked. Keep a copy somewhere you can reach if you lose this phone.", true)
                    PrimaryButton("Done", { session.go(Stage.Home) }, Modifier.fillMaxWidth(), icon = Icons.Check)
                }
                Stage.Open -> {
                    Folio()
                    Title("Choose a backup")
                    Copy("Open your protected .tatmain file. You’ll review the contents before anything changes.", true)
                    PrimaryButton("Open backup file", { open.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth(), icon = Icons.Folder)
                    HairlineDivider()
                    Choice(Icons.FileCheck, "Older backups", "Open, paste or export a plain personal backup") { session.go(Stage.Older) }
                }
                Stage.Position -> Positions(session)
                Stage.Review -> Review(session)
                Stage.Finish -> Finish(session)
                Stage.Older -> Unit
            }
        }
    }

    private const val SHOW_SETUP = "show_backup_setup"
}

@Composable
private fun ColumnScope.Overview(s: BackupSession) {
    val f = checkNotNull(s.local)
    val c = QuranTheme.colors
    val t = QuranTheme.typography
    val last = s.store.lastTime
    if (last == 0L) Horizon("Your first backup", "Keep your place", "Save a protected copy you can take to another phone.")
    else Horizon("Last backup", stamp(last), "${clock(last)}  ·  ${Formatter.formatShortFileSize(s.app, s.store.lastBytes)}")
    if (s.setup != null) {
        Choice(Icons.ListChecks, "Finish setup", "Review permissions, widgets and downloads") { s.go(Stage.Finish) }
    }
    Column {
        val edit = { s.go(Stage.Contents) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            QuranText("In your backup", t.entry)
            TextButton("Edit", edit)
        }
        val saved = f.choose(s.selected)
        Choice(Icons.BookOpenText, "Reading & saved items", listOfNotNull(
            saved.position?.let(s::label), saved.items?.let { if (it.countSaved() == 0) "No saved items yet" else "${it.countSaved()} saved" }
        ).joinToString(" · ").ifEmpty { "Excluded" }, onClick = edit)
        HairlineDivider()
        Choice(Icons.SlidersHorizontal, "Settings & widgets", listOfNotNull(
            saved.settings?.let { "Preferences" }, saved.widgets?.let { widgetCount(it.size) }
        ).joinToString(" · ").ifEmpty { "Excluded" }, onClick = edit)
        HairlineDivider()
        Choice(Icons.AudioLines, "Offline library", when {
            f.library == null -> s.libraryStatus()
            f.library.isNullOrEmpty() -> "No downloaded packs"
            else -> saved.library?.let { "${packCount(it.size)} · List only" } ?: "Excluded"
        }, onClick = edit)
        if (saved.history != null || saved.places != null) {
            HairlineDivider()
            Choice(Icons.ShieldCheck, "Private details", listOfNotNull(saved.history?.let { "History" },
                saved.places?.let { "Prayer places" }).joinToString(" · "), onClick = edit)
        }
    }
    Copy(if (f.library == null) "The download list will be left out until it’s ready." else "Protected with your password", true)
    PrimaryButton("Back up now", { s.go(Stage.Protect) }, Modifier.fillMaxWidth(), s.selected.isNotEmpty(),
        Icons.Download, containerColor = c.accent, contentColor = c.onAccent)
    TextButton("Restore from file", { s.go(Stage.Open) }, Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
}

private fun BackupSession.libraryStatus() =
    if (center == null || error != null) "Download list unavailable" else "Checking installed downloads…"
