package quran.profiling

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.core.search.translation.TranslationSearch
import com.example.quran.core.search.translation.translationSearchKey
import com.example.quran.core.search.translation.translationSearchWords
import java.security.MessageDigest

/** Compare source keys and exact original-result/range identities across builds without logging any text. */
private class Fingerprint {
    private val digest = MessageDigest.getInstance("SHA-256")
    fun add(text: String) {
        // Length-delimited UTF-16 avoids ambiguous concatenations and matches the app's offset coordinate system.
        number(text.length)
        for (character in text) { digest.update((character.code ushr 8).toByte()); digest.update(character.code.toByte()) }
    }
    fun number(value: Int) {
        for (shift in listOf(24, 16, 8, 0)) digest.update((value ushr shift).toByte())
    }
    fun finish(): String = digest.digest().joinToString("") { "%02x".format(it) }
}

fun resultFingerprint(result: TranslationResults): String {
    val digest = Fingerprint()
    digest.number(result.total)
    result.hits.forEach { hit ->
        digest.add(hit.source.id)
        digest.number(hit.ref.surah)
        digest.number(hit.ref.ayah)
        digest.add(hit.text)
        digest.number(hit.ranges.size)
        hit.ranges.forEach { digest.number(it.first); digest.number(it.last) }
    }
    return digest.finish()
}

suspend fun translationEquivalence(loaded: Map<String, Translation>) {
    val engine = TranslationSearch(load = { loaded.getValue(it) })
    for ((id, translation) in loaded) {
        val digest = Fingerprint()
        for (surah in 1..114) translation.plain.surah(surah).forEach { digest.add(translationSearchKey(it)) }
        report("key_fingerprint", mapOf("source" to id, "sha256" to digest.finish()))
        for ((at, ref) in listOf(AyahRef(1, 2), AyahRef(2, 255), AyahRef(96, 1)).withIndex()) {
            val query = translationSearchWords(translation.plain.ayah(ref)).first { it.length >= 3 }
            val result = engine.search(listOf(id), query, 50)
            report("result_fingerprint", mapOf("name" to "$id.source_case$at", "total" to result.total, "sha256" to resultFingerprint(result)))
        }
    }
}
