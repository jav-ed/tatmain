package com.example.quran.viewmodel

import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.Words
import com.example.quran.core.language.words.DownloadsWordsText
import okio.Path.Companion.toPath
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.core.translations.list.TranslationListFiles
import com.example.quran.core.translations.updates.TranslationUpdates
import com.example.quran.core.updates.Updates
import com.example.quran.core.app.AppState
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.data.TextCheck
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.CataloguePhase
import com.example.quran.core.download.CatalogueTiming
import com.example.quran.core.download.ReadingLoad
import com.example.quran.core.download.ReadingLoader
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.RecitationSetup
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.PackInstaller
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.fonts.FontLibrary
import com.example.quran.core.personal.PersonalData
import com.example.quran.viewmodel.prayer.PrayerChoices
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.translation.TranslationSizeChoices
import com.example.quran.core.settings.withoutMissing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.quran.core.audio.faces.ReciterFaceFiles
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.pack
import com.example.quran.viewmodel.arriving.ReadingTextInstall
import com.example.quran.viewmodel.arriving.ReciterFacesUpdate
import com.example.quran.viewmodel.arriving.TranslationListUpdate
import com.example.quran.viewmodel.arriving.bringFirstBackground
import com.example.quran.viewmodel.arriving.withFirstBackground
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.measureTimedValue
import com.example.quran.core.data.SpokenDownloads

/**
 * Loads the tables of the Quran, its text and the saved choices once and holds the reader's choices. A failure to read the files
 * is not caught: the coroutine throws and the app stops, because a Quran app must not run on text it
 * cannot trust, and a broken settings file must be seen, not hidden.
 *
 * It only puts the parts together and runs the start. What the app can do lies in the parts, one subject each (the files of this folder), and the screens reach them through
 * [AppActions][com.example.quran.AppActions] and the controls of the features.
 */
class AppViewModel(
    private val settingsStore: SettingsStore,
    private val personalData: PersonalData,
    /** What the platform gives for downloading, or null where it cannot: the app then offers only what its build holds. */
    private val downloadSupport: DownloadSupport? = null,
    /** Where the installed Quran text is read from when there is no [downloadSupport]: only a test or a tool has one (see PlatformServices.quranTextStore). */
    quranTextStore: DownloadStore? = null,
) : ViewModel() {
    private val downloadStore = downloadSupport?.store
    private val recitationSetup = downloadSupport?.let {
        it.recitationSetup ?: RecitationSetup(settingsStore, viewModelScope, it.network, it.qudTimes, it.recitationStreaming)
    }
    private val repository = QuranRepository(downloadStore ?: quranTextStore)
    private var downloadCenter: DownloadCenter? = null
    private val holder = AppStateHolder()

    /** What the whole app needs to draw: nothing until the tables of the Quran, its text and the saved choices are read, then everything. */
    val state = holder.state
    val feedback = settingsStore.feedback
    val updates = settingsStore.updates

    suspend fun availableUpdate(current: String, day: Long): String? {
        val support = checkNotNull(downloadSupport) { "A GitHub build needs the Android download transport to check for releases" }
        val policy = checkNotNull(downloadCenter?.policy) { "Cannot check releases before the Wi-Fi policy is loaded" }
        return updates.available(current, day) {
            com.example.quran.core.release.latestRelease(PolicyFileFetcher(support.fetcher, policy), support.fontCacheRoot.toPath())
        }
    }

    // Where the first install of the Quran text stands, for the loader; it stays quiet when the text was there from the start.
    private val readingLoad = MutableStateFlow<ReadingLoad>(ReadingLoad.Quiet)

    // Counts up when the first list of the reciters' faces arrived, so the app reads its pictures again and the faces show without a restart.
    private val _facesRevision = MutableStateFlow(0)
    val facesRevision: StateFlow<Int> = _facesRevision.asStateFlow()

    /** What on the phone has a newer version, for every page that says so. Null where the platform cannot download, and before the center of the downloads stands. */
    private val _contentUpdates = MutableStateFlow<Updates?>(null)
    val contentUpdates: StateFlow<Updates?> = _contentUpdates.asStateFlow()
    private var readingInstall: ReadingTextInstall? = null
    val readingLoader = ReadingLoader(readingLoad) { action ->
        checkNotNull(readingInstall) { "The loader has nothing to do while the Quran text is not being installed" }.perform(action)
    }

    val translations = Translations(repository) { downloadCenter }
    val spokenDownloads = SpokenDownloads(repository) { downloadCenter }
    val translationSizes = TranslationSizeChoices(settingsStore.translationSizes, viewModelScope)
    val fonts = FontLibrary(downloadStore, viewModelScope, downloadSupport?.fontCacheRoot)
    val reading = ReadingChoices(holder, settingsStore, repository, translations, viewModelScope, fonts::choosing, fonts::saved)
    val places = ReadingPlaces(settingsStore, viewModelScope)
    val saved = SavedPlaces(holder, personalData, viewModelScope)
    val personal = PersonalActions(holder, personalData, viewModelScope)
    val searches = SearchHistory(holder, settingsStore, viewModelScope)

    // The choices kept apart from the state: PrayerChoices also owns the saved-place migration; SavedChoice holds the call, home and calendar settings.
    val prayer = PrayerChoices(settingsStore.prayer, personalData.prayerPlaces, viewModelScope)
    val call = SavedChoice(CallSettings(), viewModelScope) { settingsStore.call.save(it) }
    val home = SavedChoice(HomeSettings(), viewModelScope) { settingsStore.home.save(it) }
    val adhanLook = SavedChoice(com.example.quran.core.prayer.adhan.look.AdhanLook(), viewModelScope) { settingsStore.adhanLook.save(it) }
    val calendar = SavedChoice(CalendarSettings(), viewModelScope) { settingsStore.calendar.save(it) }
    val calendarNotices = SavedChoice(com.example.quran.core.calendar.notices.CalendarNoticeSettings(), viewModelScope) { settingsStore.calendarNotices.save(it) }
    val needs = SavedChoice(com.example.quran.core.download.need.NeedMemory(), viewModelScope) { settingsStore.needs.save(it) }
    val translationOffers = TranslationOffers(settingsStore.offeredTranslations, viewModelScope)

    init {
        viewModelScope.launch {
            // The Quran's metadata needs none of the saved choices, so it is read beside them from the first moment.
            val metadataLoad = async { repository.loadMetadata() }
            // Before anything looks into the downloads folder: an older start of the app may still be writing there (DownloadTurn).
            val downloading = downloadSupport?.turn?.take(viewModelScope)
            // The saved choices are small and come first, so the splash already has the reader's theme while the Quran is read.
            val stored = settingsStore.load()
            // Before the first words are shown, so nobody sees them change from English.
            Words.speak(stored.settings.interfaceLanguage ?: InterfaceLanguages.forPhone)
            translationSizes.load()
            fonts.load(stored.settings)
            holder.show(AppState.Loading(stored.settings))
            val metadata = metadataLoad.await()
            val readingPack = repository.readingPack(metadata)
            // An installed text is read beside the rest of the start, not after it, and awaited before the app is shown: the reader who comes back sees no "on its way" card flash.
            // One that is not installed is installed by itself once the app is shown, the home view first (First run: Project_Manag/Docs/First_Run).
            val textLoad = if ((downloadStore ?: quranTextStore)?.isReady(readingPack) == true) async { repository.loadQuran(metadata, readingPack) } else null
            prayer.load()
            call.load(settingsStore.call.load())
            calendar.load(settingsStore.calendar.load())
            calendarNotices.load(settingsStore.calendarNotices.load())
            needs.load(settingsStore.needs.load())
            translationOffers.load()
            home.load(settingsStore.home.load())
            adhanLook.load(settingsStore.adhanLook.load())
            stored.lastPosition?.let { check(metadata.contains(it)) { "The saved position $it does not exist" } }
            // Saved places that an older version kept in the settings file are moved to the database once. The file is cleared only after the database has them.
            if (stored.legacyFavorites.isNotEmpty()) {
                personalData.replaceSavedPassages(personalData.savedPassages() + stored.legacyFavorites)
                settingsStore.clearLegacyFavorites()
            }
            val favorites = personalData.savedPassages()
            favorites.forEach { check(metadata.contains(it.first) && metadata.contains(it.last)) { "The saved place $it does not exist" } }
            stored.recentPlaces.forEach { check(metadata.contains(it)) { "The recent place $it does not exist" } }
            places.load(stored.lastPosition, stored.recentPlaces)
            // A newer list of faces waits for this moment: before the center holds the faces' pack, the faces a take-down removed leave the phone.
            // In the scope of the downloads, so a newer start of the app also stops this.
            val center = downloading?.async {
                downloadStore?.let { ReciterFaceFiles(it).applyNext() }
                openDownloadCenter(readingPack, downloading)
            }?.await()
            center?.let(fonts::follow)
            val choices = repository.translationChoices()
            // A downloaded translation the reader took away from outside the app (a file manager, the system's storage page) cannot be shown any more: it goes from what is shown, and that is saved.
            val firstRun = !stored.welcomed && stored.lastPosition == null
            val settings = stored.settings.withoutMissing(choices).let { if (firstRun && center != null) it.withFirstBackground() else it }
            if (settings != stored.settings) settingsStore.saveSettings(settings)
            holder.show(AppState.Ready(metadata, textLoad?.let { QuranTextState.Available(it.await()) } ?: QuranTextState.Coming, settings, choices, translation = null, extraTranslations = emptyMap(), stored.lastPosition, favorites, stored.recentSearches, firstRun = firstRun, downloads = center))
            center?.let(reading::followDownloads)
            if (textLoad == null) readingInstall = ReadingTextInstall(holder, repository, metadata, readingPack, viewModelScope, readingLoad).also { it.start(center) }
            if (firstRun) center?.let { downloading.bringFirstBackground(it, home) }
            // The recitations are thousands of lines: the app is shown first, they join the center when they are read.
            center?.let { downloading.launch {
                val setup = checkNotNull(recitationSetup)
                val (recitations, construction) = measureTimedValue { setup.packs(repository, metadata) }
                reportCatalogue(CataloguePhase.Packs, construction, recitations)
                val (_, streaming) = measureTimedValue {
                    setup.register(recitations)
                }
                reportCatalogue(CataloguePhase.Streams, streaming, recitations)
                val (_, inventory) = measureTimedValue { it.finishCatalogue(recitations + repository.heldSpokenPacks(metadata)) }
                reportCatalogue(CataloguePhase.Inventory, inventory, recitations)
            } }
            reading.loadShown(settings)
        }
    }

    private fun reportCatalogue(phase: CataloguePhase, duration: Duration, packs: List<DownloadPack>) {
        val observer = downloadSupport?.onCatalogueTiming ?: return
        observer(CatalogueTiming(phase, duration.inWholeMicroseconds, packs.size, packs.sumOf { it.files.size }))
    }

    // The center of the downloads, built from the catalog the build shipped. The translations the build holds are part of it as ready packs that cannot be removed.
    private suspend fun openDownloadCenter(readingPack: DownloadPack, scope: CoroutineScope): DownloadCenter? {
        val support = downloadSupport ?: return null
        val store = downloadStore ?: return null
        store.removeWithdrawnAdhan()
        store.removeWithdrawnDrawings()
        val builtIn = repository.bundledTranslations().map { TranslationPacks.ID_PREFIX + it.id }.toSet()
        val policy = checkNotNull(recitationSetup).policy()
        val transport = PolicyFileFetcher(support.fetcher, policy)
        val backgrounds = com.example.quran.core.scene.web.WebBackgrounds(
            store, transport, settingsStore.adhanLook, scope,
            // First use: the adhan stands on Al-Aqsa at sunset, as on the website.
            firstChoice = { place ->
                val picture = com.example.quran.core.scene.ScenePicture.entries.single { it.place == place }
                adhanLook.update { it.copy(picture = com.example.quran.core.prayer.adhan.look.AdhanPicture.of(picture)) }
            })
        val installer = PackInstaller(transport, store, freeBytes = support.freeBytes, alongside = { pack, onRetry -> support.qudTimes?.prepareFor(pack, onRetry) })
        val center = DownloadCenter(repository.downloadCatalog() + fonts.catalog.map { it.pack } + PaintedLandscape.entries.mapNotNull { it.pack } + backgrounds.restore() + readingPack, installer, store,
            scope, builtIn, policy, catalogueComplete = false, backgrounds = backgrounds, timingSource = support.timingSource?.invoke())
        center.timings?.start(center, transport, scope)
        // The app reads this text: a removal of all downloads leaves it, and the page says why.
        center.protect(mapOf(readingPack.id to DownloadsWordsText.inReadingUse), owner = "reading")
        downloadCenter = center
        // The faces of the reciters arrive by themselves, once (owner, 2026-12-02); the reader sees them in Downloads.
        ReciterFacesUpdate(ReciterFaceFiles(store), transport, center, scope) { _facesRevision.value += 1 }.start()
        val list = repository.translationList()
        TranslationListUpdate(TranslationListFiles(store), transport, scope) { deviceZonedClock().run { dayAt(deviceZoneId, nowUtcSeconds()).epochDay } }.start(list)
        _contentUpdates.value = Updates(listOf(TranslationUpdates(list, center, store, scope)), scope, settingsStore.closedUpdates, center::update)
        return center
    }

    /** Our list of the translations, for the page of the known mistakes. */
    suspend fun translationList() = repository.translationList()

    /** Reads the text files of the app again and measures them against the build's fingerprints (feature SD8). */
    suspend fun checkText(): TextCheck = repository.checkText()

    /** The first-run page has been shown: it is not shown again, whatever the reader chose or skipped there. */
    fun markWelcomed() {
        viewModelScope.launch { settingsStore.saveWelcomed() }
    }
}
