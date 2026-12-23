package com.example.quran.feature.reader

import com.example.quran.feature.reader.share.ImageSharer

/**
 * What the device gives the reader, handed in by the app so the reader never imports the platform. [shareText] hands a text to the system's share sheet, or is null where the
 * platform has none (then the actions offer no Share). [shareImage] hands a picture of an ayah to it, or is null where the platform has none (then the actions offer no card,
 * feature P9). [keepScreenOn] keeps the screen on or lets it go, for the reading aid of that name (feature R13).
 */
class ReaderDevice(
    val shareText: ((text: String) -> Unit)?,
    val shareImage: ImageSharer?,
    val keepScreenOn: (Boolean) -> Unit,
    /** The app and its version, for a letter about a mistake; null where the platform does not say it. */
    val appVersion: String?,
)
