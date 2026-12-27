package quran.build.words

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Writes phone.json of every language as Android string resources: what the phone itself shows of us (the widgets in the launcher's list), which it reads without starting the app. They follow
 * the language of the phone, not the choice in the app. A sentence a language lacks is left out, and Android then shows the English one.
 */
abstract class GeneratePhoneLabels : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val wordsDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val folder = wordsDir.get().asFile
        val out = outputDir.get().asFile.apply { deleteRecursively() }
        readLanguages(folder).forEach { language ->
            val area = readAreas(folder, language).singleOrNull { it.path == "phone" }
            if (language.tag == "en") requireNotNull(area) { "$folder/en/phone.json is missing: the manifest and the widgets name its labels" }
            if (area == null) return@forEach
            val rows = area.sentences.joinToString("") { sentence ->
                require(!sentence.counted && sentence.names.isEmpty()) { "${sentence.key} of ${language.name} stands in Android's own files, which take neither counted sentences nor names in braces" }
                "    <string name=\"${resourceName(sentence.key.substringAfterLast('.'))}\">${escaped(sentence.forms.getValue(""))}</string>\n"
            }
            val place = out.resolve(if (language.tag == "en") "values" else "values-${language.tag}").apply { mkdirs() }
            place.resolve("phone_labels.xml").writeText("<resources>\n    <!-- Written from words/${language.tag}/phone.json. -->\n$rows</resources>\n")
        }
    }
}

// prayerWidgetLabel is @string/prayer_widget_label in the manifest and the layouts.
private fun resourceName(key: String) = key.replace(Regex("[A-Z]")) { "_" + it.value.lowercase() }

private fun escaped(text: String): String {
    val plain = text.replace("\\", "\\\\").replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace("\"", "\\\"").replace("\n", "\\n")
    return if (plain.startsWith("@") || plain.startsWith("?")) "\\$plain" else plain
}
