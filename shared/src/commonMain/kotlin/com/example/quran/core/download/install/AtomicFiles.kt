package com.example.quran.core.download.install

import okio.FileSystem
import okio.Path

/** One store/queue owns each metadata path; shared mutations use its lock. Interruption leaves the previous complete record readable, never a truncated replacement. */
internal fun FileSystem.writeAtomically(path: Path, contents: String) {
    val parent = checkNotNull(path.parent) { "An atomic download record needs a parent folder: $path" }
    createDirectories(parent)
    val temporary = parent / "${path.name}.tmp"
    write(temporary) { writeUtf8(contents) }
    atomicMove(temporary, path)
}
