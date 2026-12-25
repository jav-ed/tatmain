package quran.milli

import com.example.quran.core.data.TranslationParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.search.translation.translationSearchKey
import com.example.quran.core.search.translation.translationSearchWords
import kotlinx.serialization.json.*
import quran.profiling.Source
import java.io.File
import java.security.MessageDigest

data class Row(val id: Int, val source: String, val ref: AyahRef)
data class Case(val id: String, val key: String, val category: String, val target: Int? = null)

/** Imports exact verified files through the production parser. Export contains derived keys, never published text. */
class Corpus(root: File) {
    val sources = File(root, "inputs.tsv").readLines().map { it.split('\t') }
        .filter { !it[0].startsWith("arabic-") }.associate { fields ->
            check(fields.size == 3) { "Malformed source descriptor" }
            fields[0] to Source(File(root, fields[1]), fields[2])
        }.toSortedMap()
    val translations: Map<String, Translation> = sources.mapValues { (id, source) -> TranslationParser.parse(id, source.read()) }
    val rows = buildList {
        for (surah in 1..114) {
            val count = translations.values.first().plain.surah(surah).size
            check(translations.values.all { it.plain.surah(surah).size == count }) { "Source reference sets differ" }
            for (ayah in 1..count) for (source in sources.keys) add(Row(size, source, AyahRef(surah, ayah)))
        }
    }
    val rowIds = rows.associate { Pair(it.source, it.ref) to it.id }
    private val plainHashes = mutableMapOf<Int, String>()
    private val keyHashes = mutableMapOf<Int, String>()

    fun original(row: Row): String = translations.getValue(row.source).plain.ayah(row.ref)
    fun plainHash(row: Row): String = plainHashes.getOrPut(row.id) { utf16Hash(original(row)) }
    fun keyHash(row: Row): String = keyHashes.getOrPut(row.id) { bytesHash(translationSearchKey(original(row)).encodeToByteArray()) }

    fun cases(): List<Case> = buildList {
        listOf("mercy", "patient", "qzxvvzznomatch", "mercy patient").forEachIndexed { at, key -> add(Case("literal_$at", key, "literal")) }
        listOf("merccy", "patiennt").forEachIndexed { at, key -> add(Case("typo_$at", key, "typo")) }
        for ((sourceAt, source) in sources.keys.withIndex()) {
            for ((at, ref) in listOf(AyahRef(1, 2), AyahRef(2, 255), AyahRef(96, 1)).withIndex()) {
                val row = rows[rowIds.getValue(Pair(source, ref))]
                val word = translationSearchWords(original(row)).first { it.length >= 5 && it.none(Char::isSurrogate) }
                add(Case("source_${sourceAt}_$at", word, "source_token", row.id))
                if (at == 0) {
                    add(Case("prefix_$sourceAt", word.dropLast(1), "prefix", row.id))
                    add(Case("inside_$sourceAt", word.substring(1, word.lastIndex), "inside_word", row.id))
                }
            }
        }
    }

    fun export(output: File) {
        output.mkdirs()
        File(output, "documents.jsonl").bufferedWriter().use { writer ->
            for (row in rows) writer.appendLine(buildJsonObject {
                put("id", row.id); put("source", row.source); put("surah", row.ref.surah); put("ayah", row.ref.ayah)
                put("key", translationSearchKey(original(row))); put("plain_sha256", plainHash(row))
            }.toString())
        }
        File(output, "queries.jsonl").bufferedWriter().use { writer ->
            cases().forEach { case -> writer.appendLine(buildJsonObject {
                put("id", case.id); put("key", case.key); put("category", case.category)
                case.target?.let { put("target", it) }
            }.toString()) }
        }
        println(buildJsonObject { put("kind", "export"); put("documents", rows.size); put("sources", sources.size); put("queries", cases().size) })
    }
}

fun bytesHash(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
fun utf16Hash(text: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    for (ch in text) { digest.update((ch.code ushr 8).toByte()); digest.update(ch.code.toByte()) }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
