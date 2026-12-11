package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import java.io.File
import java.net.URI
import java.security.MessageDigest

/** Audio identity, source, prayer eligibility and playback cue are pinned; only the HTTPS delivery origin is replaced. */
object AdhanCatalogCheck {
    fun verified(catalog: File, manifest: File, selection: File, baseUrl: String): ByteArray {
        val expected = (JsonSlurper().parse(manifest) as Map<*, *>)["files"] as Map<*, *>
        val selectedRows = (JsonSlurper().parse(selection) as Map<*, *>)["voices"] as List<*>
        val selected = selectedRows.map { it as Map<*, *> }.associateBy { it["id"] }
        check(selected.size == selectedRows.size) { "$selection: duplicate reviewed voice IDs" }
        val base = URI(baseUrl)
        check(base.scheme == "https" && !base.host.isNullOrBlank() && base.userInfo == null && base.query == null && base.fragment == null && base.normalize() == base) {
            "Adhan delivery needs our plain HTTPS publication base, got $baseUrl"
        }
        check(base.host !in setOf("upload.wikimedia.org", "commons.wikimedia.org", "github.com", "raw.githubusercontent.com")) { "Adhan must be delivered from our own asset service, got ${base.host}" }
        val seen = mutableSetOf<String>()
        val rows = catalog.readLines().filter { it.isNotEmpty() }.map { line ->
            val fields = line.split('|').toMutableList()
            check(fields.size == 15 && seen.add(fields[0])) { "$catalog: expected fifteen adhan fields and distinct voice IDs" }
            val source = fields[3]
            val voice = selected[fields[0]] ?: throw GradleException("$catalog: voice ${fields[0]} was not selected")
            val item = expected[source] as? Map<*, *> ?: throw GradleException("$catalog: unrecorded original $source")
            check(fields[2] in setOf("CC0", "CC BY-SA 4.0", "CC BY 3.0") && fields[2] == item["license"] && fields[9] == item["author"]) { "$catalog: unreviewed licence/author for $source" }
            check(fields[4] == item["sha256"] && fields[5].toLongOrNull() == (item["bytes"] as Number).toLong() && fields[6] == item["url"] && fields[8] == item["source_page"]) {
                "$catalog: identity/provenance differs for $source; regenerate from the reviewed manifest, never accept changed bytes automatically"
            }
            check(source == "Audio/Adhan/${fields[0]}.${source.substringAfterLast('.')}" && fields[7] == "objects/${fields[4]}/${source.substringAfterLast('/')}") { "$catalog: wrong original/publication path for $source" }
            check(fields[10].toIntOrNull()?.let { it in 0..60_000 } == true && fields[11].split(',').let { prayers -> prayers.isNotEmpty() && prayers.distinct() == prayers && prayers.all { it in setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA") } }) {
                "$catalog: invalid playback start or supported prayers for $source"
            }
            check(fields[12].isNotBlank() && fields[13].isNotBlank()) { "$catalog: source title and processing notice are required for $source" }
            check(fields[14].toIntOrNull()?.let { it in 1_000..600_000 && it > fields[10].toInt() } == true) { "$catalog: the length of $source must be whole milliseconds and longer than its playback start" }
            check(fields[1] == voice["name"] && fields[2] == voice["license"] && fields[9] == voice["author"] && fields[12] == voice["file"] &&
                fields[10].toLong() == (voice["start_ms"] as Number).toLong() && fields[11] == (voice["prayers"] as List<*>).joinToString(",") &&
                fields[14].toLong() == (voice["duration_ms"] as Number).toLong()) {
                "$catalog: name, source title, prayer support, playback start or length differs from $selection for $source"
            }
            when (voice["kind"]) {
                "original" -> check(fields[10] == "0" && item["made_from"] == null && fields[13] == "Original audio file delivered unchanged; playback starts at its beginning.") {
                    "$catalog: an unprepared original must remain unchanged and play from its beginning: $source"
                }
                "video-audio" -> checkOpening(selection, voice, item, expected)
                else -> throw GradleException("$selection: unsupported source kind ${voice["kind"]}")
            }
            fields[6] = "${baseUrl.trimEnd('/')}/${fields[7]}"
            fields.joinToString("|")
        }
        check(rows.size >= 2 && seen == selected.keys) { "$catalog: expected every selected adhan exactly once, missing=${selected.keys - seen}" }
        return rows.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    }

    private fun checkOpening(selection: File, voice: Map<*, *>, item: Map<*, *>, manifest: Map<*, *>) {
        val name = voice["preparation"] as String
        check(name.matches(Regex("[A-Z][A-Za-z0-9]+"))) { "$selection: unsafe preparation source $name" }
        val folder = File(selection.parentFile, "Preparation/Reviews/$name")
        fun record(name: String) = JsonSlurper().parse(File(folder, "$name.json")) as Map<*, *>
        fun hash(name: String) = MessageDigest.getInstance("SHA-256").digest(File(folder, "$name.json").readBytes()).joinToString("") { "%02x".format(it) }
        val stream = record("stream")
        val analysis = record("voice")
        val approval = record("approval")
        val original = manifest[item["made_from"]] as? Map<*, *> ?: throw GradleException("$selection: original video is not recorded for $name")
        check(stream["purpose"] == "adhan-original-video-review" && stream["status"] == "technical-review-only" && stream["adopted"] == false &&
            (stream["source"] as? Map<*, *>)?.get("bytes").toString() == original["bytes"].toString() && stream["audio_sha256"] == item["sha256"] &&
            stream["decoded_pcm_sha256"] == item["decoded_pcm_sha256"] && analysis["purpose"] == "adhan-leading-energy-analysis" &&
            analysis["review_sha256"] == hash("stream") && analysis["audio_sha256"] == item["sha256"] && approval["accepted"] == true &&
            (approval["reviewed"] as? String)?.isNotBlank() == true && (approval["basis"] as? String)?.isNotBlank() == true) {
            "$selection: full source, analysis or owner acceptance differs from the retained audio: $name"
        }
        // Zero starts are reviewed originals. They must not acquire a fabricated trim/preparation record.
        if (voice["opening"] == "original") {
            check(approval["schema"] == 2 && approval["purpose"] == "owner-adhan-original-opening-review" &&
                approval["source_review_sha256"] == hash("stream") && approval["analysis_review_sha256"] == hash("voice") &&
                approval["start_ms"] == 0 && voice["start_ms"] == 0 &&
                approval["prayers"] == voice["prayers"]) {
                "$selection: this exact original opening/prayer scope has no retained owner acceptance: $name"
            }
            return
        }
        check(voice["opening"] == "reviewed-cue") { "$selection: unsupported explicit opening mode ${voice["opening"]}: $name" }
        val prepared = record("prepared")
        check(prepared["source_review_sha256"] == hash("stream") && prepared["analysis_sha256"] == hash("voice") &&
            prepared["source_audio_sha256"] == item["sha256"] && stream["audio_sha256"] == item["sha256"] &&
            (prepared["retained_margin_ms"] as Number).toLong() >= 750 && (prepared["start_ms"] as Number).toLong() == (voice["start_ms"] as Number).toLong()) {
            "$selection: prepared opening no longer belongs to the reviewed full audio: $name"
        }
        check(approval["schema"] == 1 && approval["purpose"] == "owner-adhan-opening-review" && approval["accepted"] == true &&
            approval["source_review_sha256"] == hash("stream") && approval["prepared_review_sha256"] == hash("prepared") &&
            (approval["start_ms"] as Number).toLong() == (voice["start_ms"] as Number).toLong()) {
            "$selection: this exact prepared opening has no retained owner acceptance: $name"
        }
    }
}
