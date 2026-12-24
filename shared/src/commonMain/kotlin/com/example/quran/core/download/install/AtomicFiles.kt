package com.example.quran.core.download.install

import okio.FileSystem
import okio.Path
import okio.use

/** One store/queue owns each metadata path; shared mutations use its lock. Interruption leaves the previous complete record readable, never a truncated replacement. */
internal fun FileSystem.writeAtomically(path: Path, contents: String, onDisk: Boolean = true) {
    val parent = checkNotNull(path.parent) { "An atomic download record needs a parent folder: $path" }
    createDirectories(parent)
    val temporary = parent / "${path.name}.tmp"
    write(temporary) { writeUtf8(contents) }
    if (onDisk) moveOnDisk(temporary, path) else atomicMove(temporary, path)
}

/** Forces the bytes onto the disk before the rename. Without it a power loss can keep the new name and lose the content: the file is then there with 0 bytes. */
internal fun FileSystem.moveOnDisk(source: Path, target: Path) {
    openReadWrite(source, mustExist = true).use { it.flush() }
    atomicMove(source, target)
}

/**
 * The text of a saved file, or null when there is none. One that a power loss left empty or filled with zeros is removed and named, and counts as not there: it can be fetched again, and it must
 * not stop the app at every start. With [lines] every line ends with a line break, so a cut one is found too. Content that is whole but wrong is not judged here, that stays a hard error.
 */
internal fun FileSystem.readUnlessLost(path: Path, lines: Boolean = false): String? {
    if (!exists(path)) return null
    val text = read(path) { readUtf8() }
    if (text.isNotEmpty() && '\u0000' !in text && (!lines || text.endsWith('\n'))) return text
    println("A saved file lost its content, probably because the phone went off while it was written. It is removed: $path, characters=${text.length}")
    delete(path)
    return null
}
