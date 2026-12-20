package com.example.quran.backup

import android.util.AtomicFile
import com.example.quran.QuranApplication
import com.example.quran.call.countdown.CountdownStore
import com.example.quran.call.timetable.TimetableStore
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.personal.PersonalSnapshot
import com.example.quran.core.settings.parsePlace
import com.example.quran.core.settings.portable.*
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.appearance.*
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.design.sizes
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import java.io.File
import java.util.TimeZone

internal fun PersonalSnapshot.countSaved() = savedPassages.count { !it.deleted } +
    highlights.count { !it.deleted } + notes.count { !it.deleted } + collections.count { !it.deleted } +
    savedDuas.count { !it.deleted } + readingGoals.count { !it.deleted }

internal fun WidgetCopy.placement(): Placement {
    val type = WidgetKind.valueOf(kind)
    val appearance = Appearance.decode(look)
    val style = appearance.treatment
    require(WidgetSize.valueOf(size) in type.sizes)
    require(if (type == WidgetKind.Player) style in setOf(Treatment.Halo, Treatment.Madinah, Treatment.Folio)
        else style !in setOf(Treatment.Halo, Treatment.Madinah, Treatment.Folio))
    return Placement(type, -1, appearance, WidgetSize.valueOf(size))
}

internal suspend fun QuranApplication.designs() = placements(this).map {
    WidgetCopy(it.kind.name, it.look.encode(), it.preview.name)
}

internal fun List<WidgetCopy>.missingFrom(placed: List<WidgetCopy>): List<WidgetCopy> {
    val available = placed.toMutableList()
    return filter { copy ->
        val existing = available.indexOfFirst { it.kind == copy.kind && it.look == copy.look }
        if (existing < 0) true else { available.removeAt(existing); false }
    }
}

internal data class Library(val missing: List<String>, val unavailable: List<String>, val bytes: Long)

internal fun DownloadCenter.resolveLibrary(ids: List<String>): Library {
    val known = packs.associateBy { it.id }
    val missing = ids.filter { it in known && stateOf(it) != PackState.Ready }
    val bytes = missing.flatMap { known.getValue(it).files }.distinctBy { it.path }.sumOf { it.bytes }
    return Library(missing, ids.filterNot(known::containsKey), bytes)
}

/** The pending file exists only between confirmation and completion. Every operation can be replayed after process death. */
internal class RestoreStore(private val app: QuranApplication) {
    private val pending = AtomicFile(File(app.noBackupFilesDir, "restore.pending"))
    private val report = AtomicFile(File(app.noBackupFilesDir, "restore.setup"))
    private val notices = TimetableStore(app)
    private val live = CountdownStore(app)
    private val settings = app.settingsStore
    private val personal = app.personalData
    private val lock = Mutex()
    private val summary = app.getSharedPreferences("portable_backup", 0)

    val lastTime get() = summary.getLong("created", 0L)
    val lastBytes get() = summary.getLong("bytes", 0L)
    fun rememberBackup(whenSaved: Long, size: Int) {
        check(summary.edit().putLong("created", whenSaved).putLong("bytes", size.toLong()).commit())
    }

    suspend fun export(ids: List<String>? = null): PortableFile = withContext(Dispatchers.IO) {
        val current = settings.load()
        PortableFile(
            1, System.currentTimeMillis(), personal.snapshot(), current.lastPosition?.toString(),
            settings.portableSettings(personal.prayerPlaces),
            DeviceChoices(live.encode(live.load()), notices.encode(notices.load())),
            settings.portablePlaces(personal.prayerPlaces),
            History(current.recentSearches, current.recentPlaces.map { it.toString() }),
            app.designs(), ids,
        )
    }

    suspend fun validate(file: PortableFile, metadata: QuranMetadata) = withContext(Dispatchers.Default) {
        file.validate(metadata)
        file.notifications?.let {
            live.decode(it.countdown)
            notices.decode(it.timetable)
        }
        file.places?.let { group ->
            val zones = TimeZone.getAvailableIDs().toSet()
            group.saved.forEach { require(it.zone in zones) { "Unknown prayer time zone" } }
        }
        file.widgets?.forEach { it.placement() }
    }

    fun pendingRestore() = pending.baseFile.exists()
    fun setup(): PortableFile? = if (report.baseFile.exists()) PortableFile.decode(report.readFully().decodeToString()) else null
    fun finishSetup() = report.delete()

    private fun write(dest: AtomicFile, file: PortableFile) {
        val data = file.encode().toByteArray()
        val stream = dest.startWrite()
        try {
            stream.write(data)
            dest.finishWrite(stream)
        } catch (e: Exception) {
            dest.failWrite(stream)
            throw e
        }
        check(dest.readFully().contentEquals(data)) { "Could not verify the local restore record" }
    }

    suspend fun restore(file: PortableFile, metadata: QuranMetadata) {
        validate(file, metadata)
        withContext(NonCancellable + Dispatchers.IO) {
            lock.withLock {
                check(!pendingRestore()) { "Finish the pending restore first" }
                write(pending, file)
                apply(file)
            }
        }
    }

    suspend fun resume() = withContext(Dispatchers.IO) {
        lock.withLock {
            if (pendingRestore()) apply(PortableFile.decode(pending.readFully().decodeToString()))
        }
    }

    private suspend fun apply(file: PortableFile) {
        file.items?.let { personal.merge(it) }
        val places = personal.prayerPlaces
        val active = file.places?.includeIn(places)
        file.notifications?.let {
            live.save(live.decode(it.countdown))
            notices.save(notices.decode(it.timetable))
        }
        settings.applyPortable(file.settings, file.position?.let(::parsePlace), file.history, active, places)
        // Keep only setup references after the write. Never retain the imported notes, history, places or password.
        write(report, PortableFile(1, file.created, widgets = file.widgets, library = file.library))
        pending.delete()
    }
}
