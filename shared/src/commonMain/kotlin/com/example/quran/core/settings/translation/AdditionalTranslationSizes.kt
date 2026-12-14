package com.example.quran.core.settings.translation

import com.example.quran.core.settings.MAX_TRANSLATION_SIZE
import com.example.quran.core.settings.MIN_TRANSLATION_SIZE

/** Sizes belong to source ids, so removing or reordering translations keeps the reader's choices (R7). */
data class AdditionalTranslationSizes(val overrides: Map<String, Float> = emptyMap()) {
    init {
        overrides.forEach { (id, size) ->
            require(id.isNotBlank() && id.none { it.isWhitespace() }) { "Additional translation size has an invalid source id: '$id'" }
            require(size.isFinite() && size in MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE) {
                "Additional translation $id has size $size; expected a finite value from $MIN_TRANSLATION_SIZE to $MAX_TRANSLATION_SIZE sp"
            }
        }
    }

    /** Missing means explicitly following the shared Translation size, including for older installations. */
    fun sizeFor(id: String, sharedSize: Float): Float = overrides[id] ?: sharedSize

    fun adjusted(id: String, sharedSize: Float, delta: Float): AdditionalTranslationSizes {
        require(sharedSize in MIN_TRANSLATION_SIZE..MAX_TRANSLATION_SIZE && delta.isFinite()) { "Cannot adjust $id from shared size $sharedSize by $delta sp" }
        val size = (sizeFor(id, sharedSize) + delta).coerceIn(MIN_TRANSLATION_SIZE, MAX_TRANSLATION_SIZE)
        return copy(overrides = overrides + (id to size))
    }

    fun followingSharedSize(id: String): AdditionalTranslationSizes = copy(overrides = overrides - id)

    /** Pinching scales only visible overrides; inherited sizes follow the shared setting's existing zoom. */
    fun zoomed(ids: List<String>, factor: Float): AdditionalTranslationSizes {
        require(factor.isFinite() && factor > 0f) { "Cannot zoom additional translations by factor $factor; expected a positive finite number" }
        if (ids.isEmpty() || overrides.isEmpty()) return this
        return copy(overrides = overrides.mapValues { (id, size) ->
            if (id in ids) (size * factor).coerceIn(MIN_TRANSLATION_SIZE, MAX_TRANSLATION_SIZE) else size
        })
    }
}
