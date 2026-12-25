package com.example.quran.viewmodel.arriving

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.list.TranslationListFiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okio.FileSystem

/**
 * Looks once a day whether our address has a newer list of translations ([TranslationListFiles]), so a phone learns of a corrected text and of a newly found mistake without a new app
 * (owner, 2026-12-24). It asks for one small file and says nothing about the reader or what is on the phone. The list is used from the next start on.
 */
internal class TranslationListUpdate(private val files: TranslationListFiles, private val fetcher: FileFetcher, private val scope: CoroutineScope, private val today: () -> Long) {
    fun start(current: TranslationList) {
        val day = today()
        if (files.lookedOn() == day) return
        scope.launch {
            FileSystem.SYSTEM.createDirectories(checkNotNull(files.arriving.parent) { "No folder for the list of translations" })
            FileSystem.SYSTEM.delete(files.arriving, mustExist = false)
            try {
                fetcher.fetch(FetchRequest(TranslationListFiles.URL, files.arriving, TranslationListFiles.SIZE_GUESS, sizeIsHint = true))
            } catch (failure: DownloadFailure) {
                // No connection is an ordinary moment: the list on the phone stays, and the next start asks again.
                println("The list of translations could not be fetched, the next start asks again: ${failure.message}")
                return@launch
            }
            files.keepArrived(current)
            files.setLookedOn(day)
        }
    }
}
