package com.example.quran.core.fonts

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.data.sha256Hex
import kotlinx.coroutines.runBlocking
import java.io.File

/** The existing rendering regressions need real optional faces after package exclusion. Only original, manifest-verified bytes are drawn. */
fun installedFontFixture(): FontSnapshot = runBlocking {
    val assets = File(System.getProperty("quran.assets.dir"))
    val families = FontCatalog.load().associate { entry ->
        val bytes = entry.pack.files.associateWith { file ->
            val original = File(assets, "Fonts/Latin/${entry.font.name}/${file.path.substringAfterLast('/')}").readBytes()
            check(original.size.toLong() == file.bytes && sha256Hex(original) == file.sha256) { "Font regression fixture changed: ${file.path}" }
            original
        }
        entry.font to FontFamily(entry.faces.flatMap { face -> face.weights.map { weight ->
            memoryFont("${face.file.sha256}:$weight", bytes.getValue(face.file), FontWeight(weight), face.variable, assets.path)
        } })
    }
    FontSnapshot(checked = true, families = families)
}
