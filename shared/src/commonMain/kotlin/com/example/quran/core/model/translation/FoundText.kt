package com.example.quran.core.model.translation

import com.example.quran.core.model.AyahRef
import kotlinx.serialization.Serializable

/** What a search found at an ayah and the reader is sent to: the translation that holds the words, or, with [explanation], the explanation of that number in it. */
@Serializable
data class FoundText(val ref: AyahRef, val translationId: String, val explanation: Int? = null)
