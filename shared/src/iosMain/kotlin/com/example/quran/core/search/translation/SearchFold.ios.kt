package com.example.quran.core.search.translation

import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCompatibilityMapping

internal actual fun decomposeSearchKey(text: String): String = (text as NSString).decomposedStringWithCompatibilityMapping
