package com.example.quran.credits

import com.example.quran.core.audio.ReciterPictures
import com.example.quran.core.credits.CreditInventory
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** Development metadata only: no app, network, device settings or Quran/translation file is opened. */
fun main(args: Array<String>) = runBlocking {
    val output = Path.of(checkNotNull(args.singleOrNull()) { "Pass one .json output path to export credit metadata" }).toAbsolutePath()
    require(output.fileName.toString().endsWith(".json")) { "Credit metadata output must be a .json file: $output" }
    require(!Files.isSymbolicLink(output) && (!Files.exists(output) || Files.isRegularFile(output))) { "Refusing to replace a non-regular credit metadata path: $output" }
    val inventory = CreditInventory.create(emptyList(), ReciterPictures.load().allCredits, com.example.quran.core.prayer.adhan.AdhanVoices.load())
    Files.createDirectories(output.parent)
    val temporary = Files.createTempFile(output.parent, "credits-", ".json")
    try {
        Files.writeString(temporary, inventory.metadataJson())
        Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        Files.deleteIfExists(temporary)
    }
    println("Exported ${inventory.sections.size} credit groups, ${inventory.sections.sumOf { it.entries.size }} assets and ${inventory.providers.size} providers to $output")
}
