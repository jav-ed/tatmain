package com.example.quran.core.prayer.adhan.timing

import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.adhan.words.PUBLISHED
import com.example.quran.core.prayer.adhan.words.TimingDecoder
import com.example.quran.core.prayer.model.Prayer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import okio.ByteString

@Serializable
internal data class TimingIndex(
    val schema: Int, val release: Long, val status: String, val granularity: String,
    @SerialName("time_base") val timeBase: String, val license: JsonObject, val recordings: List<TimingFile>,
) {
    companion object {
        fun read(data: ByteString, voices: List<AdhanVoice>, previous: TimingReceipt): TimingIndex {
            val index = Json.decodeFromString<TimingIndex>(data.toByteArray().decodeToString(throwOnInvalidSequence = true))
            require(index.schema == 1 && index.status in PUBLISHED && index.timeBase == "original_file_ms" &&
                index.granularity == "word" && index.license["id"]?.jsonPrimitive?.content == "LicenseRef-ISL-C-1.2") {
                "Unexpected timing format, approval status or licence for release ${index.release}"
            }
            // The schema and the recording version can stay at 1 across many real corrections.
            require(index.release > 0 && (index.release > previous.release ||
                index.release == previous.release && data.sha256().hex() == previous.digest)) {
                "Timing release ${index.release} predates or conflicts with verified release ${previous.release}"
            }
            val byId = index.recordings.associateBy { it.id }
            require(byId.size == index.recordings.size && byId.keys == voices.map { it.id }.toSet()) {
                "The signed timing catalogue does not match this app's voice catalogue"
            }
            voices.forEach { byId.getValue(it.id).validate(it) }
            return index
        }
    }
}

@Serializable
internal data class TimingFile(
    val id: String, val version: Int, val file: String, val bytes: Long, val sha256: String,
    @SerialName("phrase_count") val phrases: Int, @SerialName("word_start_count") val words: Int,
) {
    fun validate(voice: AdhanVoice) {
        val fajr = voice.supports(Prayer.FAJR)
        require(id == voice.id && version == 1 && bytes in 1..65536L && sha256.matches(Regex("[a-f0-9]{64}")) &&
            file == "$id-v$version-$sha256.json" && phrases == (if (fajr) 17 else 15) && words == (if (fajr) 58 else 50)) {
            "Unexpected timing fingerprint, version, size or counts for ${voice.id}"
        }
    }

    fun decode(data: ByteString, voice: AdhanVoice, decoder: TimingDecoder): ListeningTimeline {
        validate(voice)
        require(data.size.toLong() == bytes && data.sha256().hex() == sha256) { "Timing index mismatch for $id" }
        val timeline = decoder.decode(voice, data.toByteArray().decodeToString(throwOnInvalidSequence = true))
        require(timeline.cues.size == phrases && timeline.cues.sumOf { it.latinRanges.size } == words) {
            "Timing counts differ from the signed index for $id"
        }
        return timeline
    }
}
