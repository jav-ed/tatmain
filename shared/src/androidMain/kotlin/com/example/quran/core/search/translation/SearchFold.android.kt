package com.example.quran.core.search.translation

import java.text.Normalizer

internal actual fun decomposeSearchKey(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKD)
