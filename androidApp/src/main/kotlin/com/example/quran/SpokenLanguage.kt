package com.example.quran

import android.app.Application
import android.content.Context
import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.Words
import com.example.quran.core.language.words.InterfaceLanguage
import java.util.Locale
import kotlinx.coroutines.runBlocking

/**
 * The language of the app for a process that starts without its screens: a call to prayer, a widget, a notice. The settings are read later and in the background, so the app leaves the name
 * of the language in a small file of its own, and it is spoken before anything else is said.
 */
internal object SpokenLanguage {
    private const val KEY = "language"
    private fun file(context: Context) = context.getSharedPreferences("spoken_language", Context.MODE_PRIVATE)

    fun start(application: Application) {
        InterfaceLanguages.offersUnfinished = BuildConfig.DEBUG
        followPhone()
        val spoken = file(application).getString(KEY, null)?.let(InterfaceLanguage::valueOf) ?: InterfaceLanguages.forPhone
        // English is in the code and needs no file, so most starts read nothing here.
        if (spoken != InterfaceLanguage.English) runBlocking { Words.speak(spoken) }
    }

    /** The phone's language may have changed while the process lived on. */
    fun followPhone() {
        InterfaceLanguages.phoneTag = Locale.getDefault().language
    }

    fun remember(context: Context, language: InterfaceLanguage) = file(context).edit().putString(KEY, language.name).apply()
}
