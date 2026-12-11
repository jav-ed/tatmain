package quran.build

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import java.io.File
import java.net.URI

/** The build ships only the reviewed font selection, with the original manifest identities and mandatory OFL notices. */
object FontCatalogCheck {
    fun verified(catalog: File, manifest: File, selection: File, baseUrl: String): ByteArray {
        val selected = (JsonSlurper().parse(selection) as Map<*, *>)["families"] as List<*>
        // Where each family sits in the assets folder: Fonts/<group>/<folder>, with the group (Latin, ...) named by the reviewed selection.
        val directories = selected.associate { item ->
            val family = item as Map<*, *>
            val folder = family["folder"] as String
            val group = family["group"] as? String
            check(group != null && group.matches(Regex("[A-Za-z]+"))) { "$selection: font family $folder needs its group (Latin, ...)" }
            folder to "Fonts/$group/$folder"
        }
        val expected = (JsonSlurper().parse(manifest) as Map<*, *>)["files"] as Map<*, *>
        val sources = selected.flatMap { item ->
            val family = item as Map<*, *>
            check(family["license"] == "OFL-1.1") { "$selection: unreviewed font licence for ${family["folder"]}" }
            val folder = family["folder"] as String
            val directory = directories.getValue(folder)
            val notice = "$directory/OFL.txt"
            check((expected[notice] as Map<*, *>)["url"] == family["evidence"]) { "$selection: the original OFL evidence differs for $folder" }
            ((family["files"] as List<*>).map { "$directory/$it" } + notice)
        }.toSet()
        val lines = catalog.readLines().filter { it.isNotEmpty() }
        val seen = mutableSetOf<String>()
        val base = deliveryBase(baseUrl)
        val output = lines.mapIndexed { index, line ->
            val fields = line.split('|').toMutableList()
            check(fields.size == 8) { "$catalog:${index + 1}: expected eight font fields" }
            val family = fields[0]
            val role = fields[1]
            val source = fields[2]
            val hash = fields[3]
            val bytes = fields[4]
            val url = fields[5]
            val objectPath = fields[6]
            val variant = fields[7]
            check(source in sources && seen.add(source)) { "$catalog:${index + 1}: unreviewed or duplicate font source $source" }
            val entry = expected[source] as Map<*, *>
            check(hash == entry["sha256"] && bytes.toLongOrNull() == (entry["bytes"] as Number).toLong() && url == entry["url"]) {
                "$catalog: $source differs from the original manifest; regenerate with Hosting/font_catalog.py, never adopt changed bytes automatically"
            }
            val name = source.substringAfterLast('/')
            val notice = name == "OFL.txt"
            val directory = directories[family] ?: throw GradleException("$catalog:${index + 1}: the family $family is not in the reviewed selection $selection")
            val noticeUrl = (expected["$directory/OFL.txt"] as Map<*, *>)["url"] as String
            val expectedVariant = when {
                notice -> "notice"
                name.endsWith("-Regular.ttf") -> "400"
                name.endsWith("-Bold.ttf") -> "700"
                else -> "variable"
            }
            check(source == "$directory/$name" && role == (if (notice) "notice" else "font")) { "$catalog: incorrect family/role for $source" }
            check(objectPath == "objects/$hash/$name" && variant == expectedVariant) { "$catalog: incorrect immutable path/font variant for $source" }
            check(url.startsWith("https://") && url.substringBeforeLast('/') == noticeUrl.substringBeforeLast('/')) { "$catalog: font and notice must share the pinned HTTPS upstream folder: $source" }
            fields[5] = "$base/$objectPath"
            fields.joinToString("|")
        }
        check(seen == sources) { "$catalog: missing reviewed font or mandatory notice: ${sources - seen}" }
        return output.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
    }

    private fun deliveryBase(value: String): String {
        check(value.isNotBlank()) { "quran.assets.fontBaseUrl must name our HTTPS asset service. Direct upstream font delivery is not permitted." }
        val uri = URI(value)
        check(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null && uri.query == null && uri.fragment == null && uri.normalize() == uri) {
            "quran.assets.fontBaseUrl must be a plain HTTPS publication base with no credentials, query, fragment or parent traversal: $value"
        }
        check(uri.host !in setOf("raw.githubusercontent.com", "github.com", "fonts.googleapis.com", "fonts.gstatic.com")) {
            "Fonts must come from our own asset service, not an upstream font host: ${uri.host}"
        }
        return value.trimEnd('/')
    }

    private fun check(condition: Boolean, message: () -> String) {
        if (!condition) throw GradleException(message())
    }
}
