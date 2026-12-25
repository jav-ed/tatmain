package quran.build.words

import groovy.json.JsonOutput
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Turns the word files (shared/src/commonMain/words) into Kotlin and into one file per language. English is written into the code, so it is there from the first frame and stands in
 * for a sentence a language does not have yet. A translation that names an unknown sentence or other {names}, and a gap in a language marked complete, stop the build.
 * How to add a sentence or a language: Project_Manag/Docs/Languages/linker_Languages.md
 */
abstract class GenerateWords : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val wordsDir: DirectoryProperty

    @get:OutputDirectory
    abstract val kotlinDir: DirectoryProperty

    @get:OutputDirectory
    abstract val resourcesDir: DirectoryProperty

    /** missing.txt says what each language lacks, and a page per language (de.md) has English and the translation side by side, for whoever reads it through. */
    @get:OutputDirectory
    abstract val reportsDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val folder = wordsDir.get().asFile
        val languages = readLanguages(folder)
        val english = readAreas(folder, languages.first())
        val source = english.flatMap { it.sentences }.associateBy { it.key }

        val code = kotlinDir.get().asFile.apply { deleteRecursively() }.resolve("com/example/quran/core/language/words").apply { mkdirs() }
        code.resolve("InterfaceLanguage.kt").writeText(languagesCode(languages))
        english.forEach { code.resolve("${objectName(it)}.kt").writeText(areaCode(it)) }

        val files = resourcesDir.get().asFile.apply { deleteRecursively() }.resolve("files/words").apply { mkdirs() }
        val reports = reportsDir.get().asFile.apply { deleteRecursively(); mkdirs() }
        val lines = mutableListOf<String>()
        languages.drop(1).forEach { language ->
            val translated = readAreas(folder, language).flatMap { it.sentences }
            translated.forEach { check(language, it, source[it.key]) }
            val missing = source.keys - translated.map { it.key }.toSet()
            require(!language.complete || missing.isEmpty()) { "${language.name} is marked complete in languages.json and lacks ${missing.size} sentences: ${missing.joinToString()}" }
            lines += "${language.name} (${language.tag}): ${translated.size} of ${source.size} sentences, ${missing.size} missing"
            lines += missing.map { "  ${language.tag} $it" }
            // A counted sentence is one entry per form, "home.slides#one", so the app reads one flat table.
            val flat = translated.flatMap { sentence -> sentence.forms.map { (form, text) -> (if (form.isEmpty()) sentence.key else "${sentence.key}#$form") to text } }.toMap()
            files.resolve("${language.tag}.json").writeText(JsonOutput.toJson(flat))
            reports.resolve("${language.tag}.md").writeText(sideBySide(language, english, translated.associateBy { it.key }))
        }
        reports.resolve("missing.txt").writeText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun check(language: WordLanguage, translated: Sentence, source: Sentence?) {
        requireNotNull(source) { "${language.name} translates ${translated.key}, which English does not have" }
        require(translated.counted == source.counted) { "${translated.key} is ${if (source.counted) "counted" else "plain"} in English and not in ${language.name}" }
        require(translated.names.toSet() - "count" == source.names.toSet() - "count") { "${translated.key} takes ${source.names} in English and ${translated.names} in ${language.name}" }
    }
}

private fun objectName(area: Area) = area.path.split('/').joinToString("") { part -> part.replaceFirstChar { it.uppercase() } } + "Text"

private fun sideBySide(language: WordLanguage, english: List<Area>, translated: Map<String, Sentence>) = buildString {
    fun cell(sentence: Sentence?) = sentence?.forms?.entries?.joinToString("<br>") { (form, text) -> if (form.isEmpty()) text else "$form: $text" }?.replace("|", "\\|") ?: "**missing**"
    appendLine("# English and ${language.name}\n\nWritten by the build from the word files. Correct the files, not this page.")
    english.forEach { area ->
        appendLine("\n## ${area.path}\n\n| Key | English | ${language.name} |\n| --- | --- | --- |")
        area.sentences.forEach { appendLine("| ${it.key.substringAfterLast('.')} | ${cell(it)} | ${cell(translated[it.key])} |") }
    }
}

private fun quoted(text: String) = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("\n", "\\n") + "\""

private fun languagesCode(languages: List<WordLanguage>) = buildString {
    appendLine("package com.example.quran.core.language.words\n")
    appendLine("/** The languages of the interface, written from words/languages.json. The names of the constants are saved on the phone. */")
    appendLine("enum class InterfaceLanguage(val tag: String, val ownName: String, val rightToLeft: Boolean, val plural: String, val complete: Boolean) {")
    languages.forEach { appendLine("    ${it.name}(${quoted(it.tag)}, ${quoted(it.ownName)}, ${it.rightToLeft}, ${quoted(it.plural)}, ${it.complete}),") }
    appendLine("}")
}

private fun areaCode(area: Area) = buildString {
    appendLine("package com.example.quran.core.language.words\n")
    appendLine("import com.example.quran.core.language.Words\n")
    appendLine("/** Written from words/en/${area.path}.json. */")
    appendLine("object ${objectName(area)} {")
    area.sentences.forEach { sentence ->
        val name = sentence.key.substringAfterLast('.')
        val names = sentence.names.filter { !(sentence.counted && it == "count") }
        val given = names.joinToString("") { ", ${quoted(it)} to $it" }
        when {
            sentence.counted -> {
                val parameters = (listOf("count: Int") + names.map { "$it: Any" }).joinToString()
                val forms = sentence.forms.entries.joinToString { (form, text) -> "${quoted(form)} to ${quoted(text)}" }
                appendLine("    fun $name($parameters): String = Words.counted(${quoted(sentence.key)}, count, mapOf($forms)$given)")
            }
            names.isEmpty() -> appendLine("    val $name: String get() = Words.say(${quoted(sentence.key)}, ${quoted(sentence.forms.getValue(""))})")
            else -> appendLine("    fun $name(${names.joinToString { "$it: Any" }}): String = Words.say(${quoted(sentence.key)}, ${quoted(sentence.forms.getValue(""))}$given)")
        }
    }
    appendLine("}")
}
