package com.example.quran.backup

import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quran.QuranApplication
import com.example.quran.backup.file.ProtectedFile
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.language.words.PersonalProtectedText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.settings.parsePlace
import com.example.quran.core.settings.portable.PortableFile
import kotlinx.coroutines.*
import java.io.IOException
import javax.crypto.BadPaddingException

internal enum class Stage(private val titleWords: () -> String) {
    Home({ PersonalProtectedText.title }), Contents({ PersonalProtectedText.contents }), Protect({ PersonalProtectedText.protect }),
    Saved({ PersonalProtectedText.savedTitle }), Open({ PersonalProtectedText.openTitle }), Unlock({ PersonalProtectedText.unlock }),
    Position({ PersonalProtectedText.position }), Review({ PersonalProtectedText.review }), Finish({ PersonalProtectedText.finish }), Older({ PersonalProtectedText.older });

    val title: String get() = titleWords()
}

internal enum class Group(private val titleWords: () -> String) {
    Items({ PersonalProtectedText.items }), Position({ PersonalProtectedText.position }), Settings({ PersonalProtectedText.settings }),
    Widgets({ PersonalProtectedText.widgets }), Library({ PersonalProtectedText.downloadList }), Places({ PersonalProtectedText.places }), History({ PersonalProtectedText.history });

    val title: String get() = titleWords()
}

internal fun PortableFile.groups(): Set<Group> = buildSet {
    if (items != null) add(Group.Items)
    if (position != null) add(Group.Position)
    if (settings != null) add(Group.Settings)
    if (!widgets.isNullOrEmpty()) add(Group.Widgets)
    if (!library.isNullOrEmpty()) add(Group.Library)
    if (places?.saved?.isNotEmpty() == true) add(Group.Places)
    if (history?.let { it.recent.isNotEmpty() || it.searches.isNotEmpty() } == true) add(Group.History)
}

internal fun PortableFile.choose(parts: Set<Group>) = copy(
    items = items.takeIf { Group.Items in parts },
    position = position.takeIf { Group.Position in parts },
    settings = settings.takeIf { Group.Settings in parts },
    notifications = notifications.takeIf { Group.Settings in parts },
    places = places.takeIf { Group.Places in parts },
    history = history.takeIf { Group.History in parts },
    widgets = widgets.takeIf { Group.Widgets in parts },
    library = library.takeIf { Group.Library in parts },
)

internal class BackupSession(
    val app: QuranApplication,
    val metadata: QuranMetadata,
    val center: DownloadCenter?,
) : ViewModel() {
    val store = app.restoreStore
    var stage by mutableStateOf(Stage.Home)
    var selected by mutableStateOf(emptySet<Group>())
    var busy by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    var local by mutableStateOf<PortableFile?>(null)
    var incoming by mutableStateOf<PortableFile?>(null)
    var setup by mutableStateOf<PortableFile?>(null)
    var resumeBackup by mutableStateOf(false)
    var restart by mutableStateOf(false)
    var savedBytes by mutableIntStateOf(0)
    private var encrypted: ByteArray? = null
    private var created = 0L
    private val privateGroups = setOf(Group.Places, Group.History)

    fun label(position: String): String {
        val place = parsePlace(position)
        return PersonalProtectedText.placeAt(metadata.surah(place.surah).transliteratedName, place.ayah)
    }

    private var inventory: Job? = null
    private var beforeEdit = emptySet<Group>()

    fun cancelEdit() {
        selected = beforeEdit
        go(Stage.Home)
    }


    fun load(showSetup: Boolean = false) = work(PersonalProtectedText.checkingItems) {
        setup = withContext(Dispatchers.IO) { store.setup() }
        inventory?.cancel()
        local = store.export()
        // Scanning a large library must never block opening a file or reviewing personal data.
        if (center != null) inventory = viewModelScope.launch {
            val ids = try {
                center.downloadedIds()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = PersonalProtectedText.listFailed(failure.javaClass.simpleName)
                return@launch
            }
            local = checkNotNull(local).copy(library = ids)
            if (ids.isNotEmpty() && stage in setOf(Stage.Home, Stage.Contents, Stage.Finish) && incoming == null) {
                selected += Group.Library
                if (stage == Stage.Contents) beforeEdit += Group.Library
            }
        }
        if (showSetup && setup != null) stage = Stage.Finish
        selected = checkNotNull(local).groups() - privateGroups
    }

    fun go(page: Stage) {
        if (busy != null) return
        error = null
        if (page == Stage.Contents) beforeEdit = selected
        if (page == Stage.Home || page == Stage.Open) {
            if (incoming != null || stage == Stage.Open || stage == Stage.Saved)
                selected = local?.groups().orEmpty() - privateGroups
            incoming = null
            clearBytes()
        }
        stage = page
    }

    fun work(message: String, action: suspend () -> Unit) {
        if (busy != null) return
        error = null
        busy = message
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = when {
                    store.pendingRestore() -> PersonalProtectedText.interrupted
                    failure is BadPaddingException -> PersonalProtectedText.wrongPassword
                    failure is IOException || failure is SecurityException -> PersonalProtectedText.notRead
                    stage == Stage.Unlock -> PersonalProtectedText.damaged
                    failure is IllegalArgumentException -> failure.message ?: PersonalProtectedText.checkSelected
                    else -> PersonalProtectedText.stepFailed(failure.javaClass.simpleName)
                }
            } finally { busy = null }
        }
    }

    fun create(password: String, launch: (String) -> Unit) = work(PersonalProtectedText.protecting) {
        val file = store.export(local?.library).choose(selected)
        require(file.groups().containsAll(selected)) { "Your selections changed. Review the backup contents again." }
        store.validate(file, metadata)
        created = file.created
        encrypted = withContext(Dispatchers.Default) { ProtectedFile.seal(file.encode(), password) }
        val date = java.text.SimpleDateFormat("yyyy-MM-dd_HHmmss", java.util.Locale.ROOT)
        launch("Tatmain-${date.format(java.util.Date(created))}.tatmain")
    }

    fun save(uri: Uri?) = work(PersonalProtectedText.saving) {
        try {
            if (uri == null) return@work
            val data = checkNotNull(encrypted) { "Start the backup again" }
            withContext(Dispatchers.IO) {
                val resolver = app.contentResolver
                val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
                out.use { it.write(data) }
                if (!read(uri).contentEquals(data)) throw IOException("The saved file differs from the original")
                store.rememberBackup(created, data.size)
            }
            savedBytes = data.size
            stage = Stage.Saved
        } finally { clearBytes() }
    }

    private fun read(uri: Uri): ByteArray =
        ProtectedFile.read(app.contentResolver.openInputStream(uri) ?: throw IOException("No input stream"))

    fun open(uri: Uri?) = work(PersonalProtectedText.opening) {
        if (uri != null) {
            encrypted = withContext(Dispatchers.IO) { read(uri) }
            stage = Stage.Unlock
        }
    }

    fun unlock(password: String) = work(PersonalProtectedText.checking) {
        val file = withContext(Dispatchers.Default) {
            PortableFile.decode(ProtectedFile.open(checkNotNull(encrypted), password))
        }
        store.validate(file, metadata)
        require(file.groups().isNotEmpty()) { "This file contains no items to restore." }
        clearBytes()
        incoming = file
        val current = local?.position
        resumeBackup = file.position != null && current == null
        selected = file.groups() - privateGroups - Group.Settings - Group.Position
        if (resumeBackup) selected += Group.Position
        stage = if (current != null && file.position != null && current != file.position) Stage.Position else Stage.Review
    }

    fun confirm() = work(PersonalProtectedText.restoring) {
        val plan = checkNotNull(incoming).choose(selected)
        require(plan.groups().isNotEmpty()) { "Choose something to restore first." }
        store.restore(plan, metadata)
        restart = true
    }

    private fun clearBytes() {
        encrypted?.fill(0)
        encrypted = null
    }

    override fun onCleared() = clearBytes()
}
