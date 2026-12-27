package com.example.quran.entries

import com.example.quran.core.language.words.CalendarSettingsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.feature.settings.LanguageScreen
import com.example.quran.navigation.LanguagePage
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.State
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.navigation.BackupPage
import com.example.quran.navigation.CalendarSettingsPage
import com.example.quran.navigation.Contact
import com.example.quran.navigation.ContactAboutCheck
import com.example.quran.navigation.Credits
import com.example.quran.navigation.SignaturePage
import com.example.quran.core.design.components.loading.QuranTextPage
import com.example.quran.feature.welcome.signature.SignatureScreen
import com.example.quran.navigation.HomeSettingsPage
import com.example.quran.navigation.DownloadKindPage
import com.example.quran.navigation.DownloadsPage
import com.example.quran.navigation.PrayerCallPage
import com.example.quran.navigation.Privacy
import com.example.quran.navigation.Reader
import com.example.quran.navigation.ReadingSettingsPage
import com.example.quran.navigation.ReadingAppearance
import com.example.quran.feature.settings.reading.ReadingAppearanceScreen
import com.example.quran.navigation.ReciterPage
import com.example.quran.navigation.ReciterJuzPage
import com.example.quran.navigation.RecitersPage
import com.example.quran.navigation.SettingsPage
import com.example.quran.navigation.SettingsTopicPage
import com.example.quran.navigation.TextCheckPage
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.juzSpan
import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.model.words.BrandName
import com.example.quran.core.app.AppState
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.entries.home.WithPageScene
import com.example.quran.feature.downloads.kind.DownloadKindScreen
import com.example.quran.feature.home.HomeWords
import com.example.quran.feature.prayer.call.callRowLine
import com.example.quran.feature.downloads.hub.DownloadsScreen
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.feature.reciters.ReciterScreen
import com.example.quran.feature.reciters.JuzDownloadsScreen
import com.example.quran.feature.reciters.RecitersScreen
import com.example.quran.feature.settings.SettingsLinks
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.feature.prayer.PrayerWords
import com.example.quran.feature.prayer.settings.MethodWords
import com.example.quran.feature.settings.HomeScenePreview
import com.example.quran.feature.settings.SettingsScreen
import com.example.quran.navigation.PrayerSettingsPage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.feature.settings.SettingsTopicScreen
import com.example.quran.feature.settings.about.PrivacyScreen
import com.example.quran.feature.settings.about.contact.ContactScreen
import com.example.quran.feature.settings.about.mistakes.KnownMistakesScreen
import com.example.quran.navigation.KnownMistakesPage
import com.example.quran.feature.settings.reading.ReadingSettingsScreen
import com.example.quran.feature.settings.reading.TextSample
import com.example.quran.feature.textcheck.TextCheckScreen
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.feature.reciters.spoken.SpokenLanguagesScreen
import com.example.quran.feature.reciters.spoken.SpokenVoiceScreen
import com.example.quran.navigation.SpokenLanguagesPage
import com.example.quran.navigation.SpokenVoicePage

/** Settings and everything behind it: the topics and the page of all the reading choices, the downloads, the reciters, the proof of the text, the credits and the privacy page. */
internal fun EntryProviderScope<NavKey>.settingsEntries(wiring: State<ScreenWiring>) {
    entry<SettingsPage> {
        with(wiring.value) {
            val gallery = platform.widgets
            val showingWidgets = rememberSaveable { mutableStateOf(false) }
            if (showingWidgets.value) {
                checkNotNull(gallery) { "A restored widget gallery needs a widget provider" }(state.downloads, rememberHomeMoment(prayer, calendar).sky) { showingWidgets.value = false }
                return@with
            }
            SettingsScreen(
                appIcons = platform.appIcons,
                settings = state.settings,
                translations = state.translationChoices,
                calendarSummary = CalendarSettingsText.summary(calendar.settings.lead.label, CalendarNames.countLine(calendar.settings)),
                homeSummary = HomeWords.summaryOf(home.settings),
                homePreview = { modifier -> HomeScenePreview(home.settings.scene, rememberHomeMoment(prayer, calendar).sky, modifier) },
                prayerSummary = prayer.settings.place?.let { it.title + " · " + MethodWords.current(prayer.settings.method) } ?: PrayerWords.CHOOSE_PLACE,
                // Only a phone that can make a call has the line, and it says what the page of the call says about itself.
                callSummary = prayer.call?.let { callRowLine(it) },
                links = SettingsLinks(
                    openWidgets = gallery?.let { { showingWidgets.value = true } },
                    // The reciter has a page of its own with every voice on it, the other topics are one choice each.
                    openTopic = { open(if (it == SettingsTopic.Reciter) RecitersPage else SettingsTopicPage(it)) },
                    openLanguage = { open(LanguagePage) },
                    openAllReading = { open(ReadingSettingsPage) },
                    updatesWait = waitingUpdates.isNotEmpty(),
                    openDownloads = state.downloads?.let { { open(DownloadsPage) } },
                    openCall = prayer.call?.let { { open(PrayerCallPage) } },
                    openBackup = { open(BackupPage) },
                    openCalendar = { open(CalendarSettingsPage) },
                    openHome = { open(HomeSettingsPage) },
                    // First use goes straight to the picker. Once set up, the same row opens the preferences.
                    openPrayer = { open(if (prayer.settings.place == null) PrayerTimesPage else PrayerSettingsPage) },
                    openSignature = { open(SignaturePage) },
                    openCredits = { open(Credits) },
                    openTextCheck = { open(TextCheckPage) },
                    openPrivacy = { open(Privacy) },
                    openMistakes = { open(KnownMistakesPage) },
                    openContact = { open(Contact) },
                ),
                onBack = { back() },
                reciterPreview = { ReciterPortrait(state.settings.reciter, 36.dp) },
                onChange = actions.changeSettings,
            )
        }
    }
    entry<LanguagePage> {
        with(wiring.value) { LanguageScreen(state.settings, actions.changeSettings, onBack = { back() }) }
    }
    entry<SettingsTopicPage> { route ->
        with(wiring.value) {
            WithTranslationPicker { openTranslations ->
                WithPageScene {
                    SettingsTopicScreen(route.topic, state.settings, state.translationChoices, actions.changeSettings, sample = textSample(state), onBack = { back() }, onOpenReciters = { open(RecitersPage) }, onOpenTranslations = openTranslations)
                }
            }
        }
    }
    entry<ReadingAppearance> {
        with(wiring.value) {
            WithTranslationPicker { openTranslations ->
                WithPageScene {
                    ReadingAppearanceScreen(
                        state.settings, state.translationChoices, textSample(state), actions.changeSettings,
                        onOpenSettings = { open(SettingsPage) }, onOpenTranslations = openTranslations, onBack = { back() },
                    )
                }
            }
        }
    }
    entry<ReadingSettingsPage> {
        with(wiring.value) {
            WithTranslationPicker { openTranslations ->
                WithPageScene {
                    ReadingSettingsScreen(state.settings, state.translationChoices, actions.changeSettings, onBack = { back() }, onOpenReciters = { open(RecitersPage) }, onOpenTranslations = openTranslations)
                }
            }
        }
    }
    entry<DownloadsPage> {
        with(wiring.value) {
            val center = state.downloads ?: error("The downloads page was opened on a platform that cannot download")
            // The recitations are listed by reciter on the page of the reciters, the translations read aloud by language, the other kinds as a list of packs.
            DownloadsScreen(center, platform.downloads, onOpenKind = { open(when (it) { AssetKind.Recitation -> RecitersPage; AssetKind.SpokenTranslation -> SpokenLanguagesPage; else -> DownloadKindPage(it) }) }, onUse = useDownloaded, onBack = { back() }, onBeforeAudioRemoval = player::stop, readsTranslations = player.readsTranslations, updates = contentUpdates)
        }
    }
    entry<DownloadKindPage> { route ->
        with(wiring.value) {
            val center = state.downloads ?: error("A download page was opened on a platform that cannot download")
            DownloadKindScreen(route.kind, center, onUse = useDownloaded, onBack = { back() })
        }
    }
    entry<RecitersPage> {
        with(wiring.value) {
            RecitersScreen(
                chosenId = state.settings.reciterId,
                center = state.downloads,
                player = player,
                playerState = playerState,
                metadata = state.metadata,
                onChoose = { voice -> actions.changeSettings { it.copy(reciterId = voice.id) } },
                onOpen = { open(ReciterPage(it.id)) },
                onBack = { back() },
                needs = needs,
                onDeclineNeed = declineNeed,
            )
        }
    }
    entry<ReciterPage> { route ->
        with(wiring.value) {
            val reciter = Reciters.byId(route.reciterId)
            ReciterScreen(
                reciter = reciter,
                chosen = state.settings.reciterId == reciter.id,
                center = state.downloads,
                player = player,
                playerState = playerState,
                metadata = state.metadata,
                onChoose = { actions.changeSettings { it.copy(reciterId = reciter.id) } },
                onOpenJuz = { open(ReciterJuzPage(reciter.id)) },
                onOpenPictures = { open(com.example.quran.navigation.ReciterPortraitsPage(reciter.id)) },
                onBack = { back() },
            )
        }
    }
    entry<ReciterJuzPage> { route ->
        with(wiring.value) {
            val reciter = Reciters.byId(route.reciterId)
            val center = state.downloads ?: error("Juz downloads were opened on a platform that cannot download")
            JuzDownloadsScreen(reciter, center, onListen = { juz ->
                actions.changeSettings { it.copy(reciterId = reciter.id) }
                player.playSpan(reciter, state.metadata.juzSpan(juz))
            }, onBack = { back() })
        }
    }
    entry<SpokenLanguagesPage> {
        with(wiring.value) {
            val center = state.downloads ?: error("The translations read aloud were opened on a platform that cannot download")
            SpokenLanguagesScreen(center, actions.spokenDownloads, player.streamsTranslations, onOpen = { open(SpokenVoicePage(it.id)) }, onBack = { back() })
        }
    }
    entry<SpokenVoicePage> { route ->
        with(wiring.value) {
            val voice = TranslationVoices.byId(route.voiceId)
            val center = state.downloads ?: error("The downloads of ${voice.id} were opened on a platform that cannot download")
            val chosen = state.settings.listenTo != ListenTo.Arabic && state.settings.translationVoice == voice
            SpokenVoiceScreen(voice, chosen, center, actions.spokenDownloads, state.metadata, onChoose = { hearWith(voice) }, onUse = useDownloaded, onBack = { back() })
        }
    }
    entry<TextCheckPage> {
        with(wiring.value) {
            TextCheckScreen(state.translationChoices, check = actions.checkText, onContact = { open(ContactAboutCheck(it)) }, onBack = { back() })
        }
    }
    entry<com.example.quran.navigation.AppNews> {
        with(wiring.value) {
            com.example.quran.feature.settings.about.news.AppNewsScreen(platform.feedbackVersion, onBack = { back() })
        }
    }
    entry<Privacy> {
        with(wiring.value) {
            PrivacyScreen(onBack = { back() })
        }
    }
    entry<KnownMistakesPage> {
        with(wiring.value) {
            KnownMistakesScreen(state.translationChoices, surahName = { state.metadata.surah(it).transliteratedName }, load = actions.loadTranslationList, loadTranslation = actions.loadTranslation, onContact = { open(Contact) }, onBack = { back() })
        }
    }
    entry<Contact> {
        with(wiring.value) {
            ContactScreen(onBack = { back() })
        }
    }
    entry<ContactAboutCheck> { route ->
        with(wiring.value) {
            ContactScreen(onBack = { back() }, found = route.found)
        }
    }
    entry<SignaturePage> {
        with(wiring.value) {
            QuranTextPage(state.text, SharedPagesText.theName, onBack = { back() }) { quran ->
                SignatureScreen(state.settings.welcomeScene, quran,
                    onChoose = { scene -> actions.changeSettings { it.copy(welcomeScene = scene) } }, onBack = { back() })
            }
        }
    }
    entry<Credits> {
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.ThanksScreen(
                state.translationChoices,
                onGiver = { open(com.example.quran.navigation.CreditGiverPage(it)) },
                onReciters = { open(com.example.quran.navigation.CreditCategoryPage("recitations")) },
                onSources = { open(com.example.quran.navigation.CreditSourcesPage) },
                onBack = { back() },
            )
        }
    }
    entry<com.example.quran.navigation.CreditGiverPage> { route ->
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.GiverScreen(state.translationChoices, route.giverId,
                onKind = { open(com.example.quran.navigation.CreditCategoryPage(it)) }, onBack = { back() })
        }
    }
    entry<com.example.quran.navigation.CreditSourcesPage> {
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.kinds.SourcesScreen(
                state.translationChoices,
                arabicName = (state.text as? QuranTextState.Available)?.quran?.let { BrandName.arabic(it.arabic) },
                onOpenAyah = { open(Reader(it.surah, it.ayah)) },
                onBack = { back() },
                onOpenCategory = { open(com.example.quran.navigation.CreditCategoryPage(it)) },
            )
        }
    }
    entry<com.example.quran.navigation.CreditCategoryPage> { route ->
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.kinds.CreditCategoryScreen(state.translationChoices, route.categoryId,
                onReciter = { open(com.example.quran.navigation.CreditReciterPage(it)) }, onBack = { back() })
        }
    }
    entry<com.example.quran.navigation.CreditReciterPage> { route ->
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.people.CreditReciterScreen(state.translationChoices, route.reciterId,
                onPhotograph = { open(com.example.quran.navigation.PhotoCreditPage(it.reciterId, it.file)) }, onBack = { back() })
        }
    }
    entry<com.example.quran.navigation.ReciterPortraitsPage> { route ->
        with(wiring.value) {
            com.example.quran.feature.reciters.portraits.PortraitsScreen(Reciters.byId(route.reciterId), state.downloads,
                onCredits = { open(com.example.quran.navigation.PhotoCreditPage(it.reciterId, it.file)) }, onBack = { back() })
        }
    }
    entry<com.example.quran.navigation.PhotoCreditPage> { route ->
        with(wiring.value) {
            com.example.quran.feature.settings.about.credits.people.PhotoCreditScreen(route.reciterId, route.file,
                onGallery = { open(com.example.quran.navigation.ReciterPortraitsPage(route.reciterId)) }, onBack = { back() })
        }
    }
}

// The words of the preview on the text size page: the first ayah in the script the reader chose and its line of the chosen translation, exactly as imported, and the name of the place.
// Null while the text is on its way: the page then has no preview.
private fun textSample(state: AppState.Ready): TextSample? {
    val quran = (state.text as? QuranTextState.Available)?.quran ?: return null
    val first = AyahRef(1, 1)
    val surah = state.metadata.surah(first.surah)
    return TextSample(quran.arabicIn(state.settings.arabicFont.script).ayah(first), state.translation?.plain?.ayah(first), "${surah.transliteratedName} ${first.surah}:${first.ayah}")
}
