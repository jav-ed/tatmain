package com.example.quran.core.download

/** Opt-in preparation measurements contain counts and elapsed time, never resource contents or reader data. */
data class CatalogueTiming(val phase: CataloguePhase, val micros: Long, val packs: Int, val fileReferences: Int)

enum class CataloguePhase { Packs, Streams, Inventory }
