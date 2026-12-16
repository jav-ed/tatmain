package com.example.quran.core.prayer.adhan

import com.example.quran.core.download.brotli.BrotliDelivery
import com.example.quran.core.prayer.adhan.timing.TimingFile
import com.example.quran.core.prayer.adhan.timing.TimingIndex
import com.example.quran.core.prayer.adhan.timing.TimingStore
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import okio.Path.Companion.toOkioPath

class TimingStoreTest {
    @Test
    fun upgradeAndInterruptedCorrectionKeepTheLastInstallation() = runBlocking {
        val folder = kotlin.io.path.createTempDirectory("timing-upgrade").toFile()
        try {
            val voices = AdhanVoices.load()
            val decoder = ListeningTimeline.decoder()
            val ids = voices.map { it.id }.toSet()
            val ahmad = AdhanVoices.DEFAULT_ID
            val data = voices.associate { voice ->
                val source = File(System.getProperty("quran.assets.dir"), "Timings/Adhan/${voice.id}-v1.json")
                voice.id to source.readBytes().toByteString()
            }.toMutableMap()
            val corrected = data.getValue(ahmad)
            data[ahmad] = corrected.utf8().replace("85160", "85161").encodeUtf8()
            for ((id, bytes) in data) File(folder, "$id-v1.json").writeBytes(bytes.toByteArray())
            File(folder, "shalqar-2014-v1.json").writeText("withdrawn")
            fun index(release: Long) = TimingIndex(1, release, "draft", "word", "original_file_ms",
                buildJsonObject { put("id", "LicenseRef-ISL-C-1.2") }, voices.map { voice ->
                    val bytes = data.getValue(voice.id)
                    val hash = bytes.sha256().hex()
                    val fajr = voice.supports(Prayer.FAJR)
                    TimingFile(voice.id, 1, "${voice.id}-v1-$hash.json", bytes.size.toLong(), hash,
                        if (fajr) 17 else 15, if (fajr) 58 else 50)
                })
            var published = index(1)
            val requested = mutableListOf<String>()
            var interrupt = false
            val batch = BrotliDelivery.Batch { name, validate ->
                val target = File(folder, name)
                if (name == "index.json") validate(Json.encodeToString(published).encodeUtf8())
                else if (target.exists()) validate(target.readBytes().toByteString())
                else {
                    val id = published.recordings.single { it.file == name }.id
                    requested += id
                    if (interrupt) error("Interrupted")
                    validate(data.getValue(id))
                    target.writeBytes(data.getValue(id).toByteArray())
                }
                target.toOkioPath()
            }
            fun restart() = TimingStore(folder.toOkioPath(), voices, decoder).also { it.restore() }
            val store = restart()
            store.select(emptySet(), ids, emptySet())
            store.refresh(batch, ids) { 10 }
            assertTrue(requested.isEmpty())
            assertTrue(!File(folder, "shalqar-2014-v1.json").exists())
            val before = store.receipt.installed
            data[ahmad] = corrected
            published = index(2)
            interrupt = true
            assertFailsWith<IllegalStateException> { store.refresh(batch, ids) { 20 } }
            val offline = restart()
            assertEquals(2L, offline.receipt.release)
            assertEquals(before, offline.receipt.installed)
            assertEquals(10L, offline.receipt.checkedAt)
            assertEquals(ids, offline.timelines.keys)
            interrupt = false
            requested.clear()
            offline.refresh(batch, ids) { 30 }
            offline.refresh(batch, ids) { 31 }
            assertEquals(listOf(ahmad), requested)
            assertEquals(corrected.sha256().hex(), restart().receipt.installed.getValue(ahmad).sha256)
            published = index(1)
            assertFailsWith<IllegalArgumentException> { offline.refresh(batch, ids) { 40 } }
            published = index(2).copy(recordings = index(2).recordings.reversed())
            assertFailsWith<IllegalArgumentException> { offline.refresh(batch, ids) { 50 } }
            published = index(3).copy(recordings = index(3).recordings.map { it.copy(file = "../${it.file}") })
            assertFailsWith<IllegalArgumentException> { offline.refresh(batch, ids) { 60 } }
            offline.select(emptySet(), emptySet(), ids - ahmad)
            assertEquals(setOf(ahmad), restart().timelines.keys)
            offline.select(setOf(ahmad), emptySet(), emptySet())
            offline.select(emptySet(), emptySet(), emptySet())
            assertTrue(restart().timelines.isEmpty())
        } finally {
            folder.deleteRecursively()
        }
        Unit
    }
}
