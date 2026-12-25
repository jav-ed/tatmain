package com.example.quran.core.model.words

/** A count with its noun, said right for 1, 2 and many ("1 reciter", "2 reciters"). Our own words only, never a Quran or translation text. */
fun plural(count: Int, one: String, many: String): String = if (count == 1) "1 $one" else "$count $many"
