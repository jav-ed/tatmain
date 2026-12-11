package com.example.quran.core.audio

import com.example.quran.core.model.AyahRef

/** The word of [ayah] that is recited now: [word] counts its words from 1 as the source of the word times does, which counts [words] in it. */
data class LitWord(val ayah: AyahRef, val word: Int, val words: Int)
