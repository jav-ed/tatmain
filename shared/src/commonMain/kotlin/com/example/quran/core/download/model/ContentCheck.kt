package com.example.quran.core.download.model

/**
 * The last word on what a pack fetched, for content the catalog cannot pin: Tanzil's Quran text may change at the source without telling us, so it has
 * no hash and no exact size (Project_Manag/Docs/First_Run). It runs after the transfer and before anything is placed. It reads the files and throws
 * [com.example.quran.core.download.transfer.DownloadFailure.ChangedAtSource] with the exact reason when they are not what the app can use. A file that
 * passes is placed as it arrived, byte for byte; a check never changes a byte.
 */
fun interface ContentCheck {
    fun verify(files: List<StagedFile>)
}

/** A fetched file as a [ContentCheck] sees it: the place it is going to ([path], as in [PackFile.path]) and its bytes. */
class StagedFile(val path: String, val bytes: ByteArray)
