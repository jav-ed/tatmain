package com.example.quran.offscreen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.LocalStatusBarInsets
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.example.quran.App
import com.example.quran.catalogue.ComponentCatalogue
import com.example.quran.EmblemsPreview
import com.example.quran.PlatformServices
import com.example.quran.LoaderPreview
import com.example.quran.SplashPreview
import com.example.quran.utcToday
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.personal.ReadingGoal
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.createSettingsStore
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import com.example.quran.offscreen.standins.OffscreenNetwork
import com.example.quran.offscreen.standins.OffscreenSharing
import com.example.quran.offscreen.standins.SilentAudioEngine
import com.example.quran.offscreen.standins.SilentAudioLibrary
import com.example.quran.offscreen.standins.SilentSpokenLibrary
import com.example.quran.offscreen.standins.offscreenDownloads
import com.example.quran.offscreen.standins.offscreenReadingStore
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.system.exitProcess

/**
 * Runs the real app with no window, no display and no real input, and takes pictures of it. Nothing takes the
 * desktop focus, so it can run while the owner works. Driven by `.agents/skills/app-skills/Code/Preview/offscreen.py`
 * through the Gradle task `:desktopApp:offscreen`, which passes `file=<script>`.
 *
 * The script is a text file with one `name: value` per line (blank lines and lines starting with # are skipped).
 * Setup lines come first, see OffscreenSetup.kt: size, density, route or position, theme, follow, lightTheme,
 * darkTheme, systemDark, fontScale (1.5 is a phone set to large text), direction (ltr or rtl), reduceMotion, blur (`off` is a device that cannot blur, Android below 12), statusBar (the height in dp of the status bar of a phone, `statusBar: 28`; see LocalStatusBarInsets), splash (the loading screen on its own, with `clock` run by hand: `wait: 1500`, then `shot:`), layout, font, sizes,
 * translation, downloads (instant, halfway or offline: what the scripted network does, an app that can download), downloaded (translation ids already on the phone, like de.aburida, or other pack ids such as drawing:town), reciter, autoScroll (Off, Slow, Medium or Fast), focus (on or off: the focus mode), moreTranslations (the ids shown under the chosen translation, like de.aburida,ur.jalandhry), places (the history, like 2:34,18:10, newest first), searches (what was searched lately, like mercy | baqara 34, newest first), highlights (marked ayat, like 2:34=Gold,2:35=Green), saved (saved places, like 2:255,36:1-12), notes (like 2:34=my words | 18:10-12=more words), collections (like Patience=2:34,18:10 | Mother=2:255), goal (ayat a day, like 100) with goalStart (the number of the ayah it began at, 0 is 1:1) and goalMarks (ayat marked on days counted from today, like -2=100,-1=100,0=40), audio (on or missing: whether the silent player has files to play), celebration and touchFeedback (on or off), prayer (the prayer times choices as key=value pairs, like `place=Makkah;method=MuslimWorldLeague`, see parsePrayer) now (the moment the prayer times believe it is, like 2026-10-09T12:30:00Z) and locate (what "Use my place" gives: found 21.4225,39.8262, or denied, blocked, off, none, timeout; without it there is no button), call (what the phone allows for the call to prayer: all, notices, alarms or neither; without it there is no call), callAsk (what the phone answers when asked to allow notices: allowed, denied or blocked), callOn (the prayers that get a call, like FAJR,ISHA) and callReminder (minutes before, like 10), calendar (the calendar choices written like count=TabularCivil;adjust=-1;week=Saturday, see parseCalendar), home (the choices of the home written like picture=Moon;light=Fixed;place=InFront;up=Prayer;right=Quran;left=Calendar;down=AllFeatures;line=on;arrows=on;hint=unseen, see parseHome), clock (hand or settled: with hand, time passes only through wait, so a shot shows an exact moment of an animation). Then steps, see OffscreenSteps.kt: tap, type, clear, enter, hold, press, scroll, scrollto, see, missing, wait, sleep.
 * `shot: <file.png>` writes the current picture, as often as wanted. With a moving background (`background: OliveGrove`
 * and `animate: on`) or an auto-scroll speed, time only passes through `wait: <ms>`, in app time, so a shot after `wait: 3000` shows the scene
 * exactly three seconds in. The settings go through the real settings
 * store and the app loads them the normal way, so a picture also shows that saving and loading work.
 */
@OptIn(ExperimentalTestApi::class)
fun main(args: Array<String>) {
    val script = File(args.singleOrNull()?.removePrefix("file=") ?: error("Usage: file=<script>"))
    val lines = script.readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map(::toStep)
    val (setupLines, actions) = lines.partition { it.name in SETUP_NAMES }
    val setup = parseSetup(setupLines.associate { it.name to it.value })
    // The language the phone itself is set to ("phoneLanguage: de"), for a reader who chose none in the app.
    setupLines.firstOrNull { it.name == "phoneLanguage" }?.let { com.example.quran.core.language.InterfaceLanguages.phoneTag = it.value }
    val calendarNoticeService = when (val mode = setupLines.lastOrNull { it.name == "calendarNotices" }?.value) {
        null -> null
        "allowed" -> com.example.quran.core.calendar.notices.FixedCalendarNoticeScheduler(true)
        "ask" -> com.example.quran.core.calendar.notices.FixedCalendarNoticeScheduler(false)
        "denied" -> com.example.quran.core.calendar.notices.FixedCalendarNoticeScheduler(false, com.example.quran.core.notifications.NoticeAnswer.Denied)
        "blocked" -> com.example.quran.core.calendar.notices.FixedCalendarNoticeScheduler(false, com.example.quran.core.notifications.NoticeAnswer.Blocked)
        else -> error("calendarNotices takes allowed, ask, denied or blocked; got '$mode'")
    }

    val store = createSettingsStore(File.createTempFile("offscreen", ".preferences_pb").apply { delete(); deleteOnExit() }.absolutePath)
    runBlocking {
        store.saveSettings(setup.settings)
        if (setup.wifiOnly) store.downloads.saveWifiOnly(true)
        if (setup.prayer != com.example.quran.core.prayer.PrayerSettings()) store.prayer.save(setup.prayer)
        if (setup.calendar != com.example.quran.core.calendar.CalendarSettings()) store.calendar.save(setup.calendar)
        if (setup.callSettings != com.example.quran.core.prayer.call.CallSettings()) store.call.save(setup.callSettings)
        // Always saved: the default of a run has the hint of the first start seen, which is not the default of the app.
        store.home.save(setup.home)
        setup.position?.let { store.savePosition(it) }
        setup.listening?.let { store.listening.save(com.example.quran.core.audio.resting.ListeningPlace(it)) }
        if (setup.places.isNotEmpty()) store.saveRecentPlaces(setup.places)
        if (setup.searches.isNotEmpty()) store.saveRecentSearches(setup.searches)
    }
    // The reader's own data of this run, in memory.
    val personalData = createJvmPersonalData()
    runBlocking {
        setup.highlights.forEach { (ayah, color) -> personalData.setHighlight(ayah, color) }
        if (setup.saved.isNotEmpty()) personalData.replaceSavedPassages(setup.saved.toSet())
        setup.notes.forEach { (passage, body) -> personalData.addNote(passage, body) }
        // A millisecond apart, so the first id of the line is the newest and "Your duas" lists them in the order they are written.
        setup.savedDuas.reversed().forEach { id ->
            personalData.setDuaSaved(id, true)
            kotlinx.coroutines.delay(2)
        }
        setup.goal?.let { goal ->
            val today = utcToday()
            personalData.setReadingGoal(ReadingGoal(goal.ayahsPerDay, goal.startIndex, startedOn = today + (goal.marks.keys.minOrNull() ?: 0).coerceAtMost(0)))
            goal.marks.forEach { (offset, ayahs) -> personalData.setReadingDay(today + offset, ayahs) }
        }
        setup.collections.forEach { (name, places) ->
            val made = personalData.addCollection(name)
            places.forEach { personalData.addToCollection(made.id, it) }
        }
    }
    require(setup.readingText || setup.downloads != null) { "text: none needs a downloads mode, the app has no way to bring the text without one" }
    val downloads = setup.downloads?.let { offscreenDownloads(it, setup.downloaded, OffscreenNetwork.configure(setup.downloadNetwork), setup.readingText, setup.newerVersions) }
    // The app does not carry the Quran text: a run without downloads reads it from a store of its own, installed from the held files.
    val readingText = if (downloads == null) offscreenReadingStore() else null
    val library = if (setup.audioFromDownloads) {
        val support = checkNotNull(downloads) { "audio: downloaded requires a downloads mode and its isolated folder" }
        com.example.quran.core.audio.engine.FolderAudioLibrary("${support.root}/Audio")
    } else SilentAudioLibrary(setup.audioPresent, setup.audioMode)
    val player = PlaybackController(SilentAudioEngine(buffering = setup.audioMode == "buffering"), library, spoken = SilentSpokenLibrary(), memory = com.example.quran.core.audio.resting.ListeningMemory(store.listening))
    // The second player makes no sound either; Unconfined so that what it reports reaches the screen in the step that caused it, as the driver's clock only moves through `wait:`.
    val secondPlayer = com.example.quran.core.audio.SecondPlayer(player, PlaybackController(SilentAudioEngine(buffering = setup.audioMode == "buffering"), library), kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
    val noticeNavigation = com.example.quran.core.notifications.NoticeNavigation()
    // Without a window nobody provides the owner of the view models, so it is provided here.
    val viewModelOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    // What the phone of this run brings: the system theme and clock, captured shares, scripted downloads, place and call.
    val sharing = OffscreenSharing()
    val platform = PlatformServices(
        systemIsDark = { setup.systemDark },
        // Show the phone's text-share action, without logging its payload or opening another app.
        shareText = sharing.text,
        shareImage = sharing.image,
        downloads = downloads,
        quranTextStore = readingText,
        zonedClock = JavaZonedClock(now = setup.nowUtcSeconds?.let { fixed -> { fixed } } ?: { System.currentTimeMillis() / 1000 }),
        placeLocator = setup.locator,
        callScheduler = setup.callScheduler,
        adhanPlayer = setup.callScheduler?.let { com.example.quran.core.prayer.adhan.FixedAdhanPlayer { id -> runBlocking { com.example.quran.core.prayer.adhan.AdhanVoices.byId(id).lengthMs } } },
        calendarNotices = calendarNoticeService,
        noticeNavigation = noticeNavigation,
        systemReducesMotion = { setup.reduceMotion },
        blursBackdrop = setup.blur,
        duasFile = setup.duasFile,
        // Pictures are made while the owner has not checked everything yet, so the drafts of ours show, as in a debug build.
        oursDrafts = com.example.quran.core.dua.ours.Drafts.Allowed,
        secondPlayer = secondPlayer,
    )

    // The size is in pixels, the setup is in dp.
    runSkikoComposeUiTest(
        size = Size(setup.widthDp * setup.density, setup.heightDp * setup.density),
        density = Density(setup.density, fontScale = setup.fontScale),
    ) {
        val restoration = OffscreenRestoration()
        // `setContent` waits for idle with the clock running by itself, which would play the draw-on of the emblems (it ends, unlike the light of the splash) to its end before the first picture.
        // So their clock is in the hand from the first frame on and `wait:` is the only time there is.
        if (setup.emblems) mainClock.autoAdvance = false
        setContent {
            restoration.Content {
                val direction = setup.rtl?.let { if (it) LayoutDirection.Rtl else LayoutDirection.Ltr }
                CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelOwner, LocalLayoutDirection provides (direction ?: LayoutDirection.Ltr), LocalStatusBarInsets provides setup.statusBarDp?.let { WindowInsets(top = it.dp) }) {
                    // The app takes the direction of the language it speaks (interfaceDirection). A `direction` line overrides it, so a mirrored layout can be looked at in English too.
                    when {
                        setup.splash -> SplashPreview(setup.settings, platform)
                        setup.loader != null -> LoaderPreview(setup.loader, setup.settings, platform)
                        setup.emblems -> EmblemsPreview(setup.settings, platform)
                        setup.route == "components" -> ComponentCatalogue(setup.settings, setup.systemDark, setup.reduceMotion)
                        else -> App(store, personalData, player, setup.route?.let(::parseStartRoute), platform, layoutDirection = direction)
                    }
                }
            }
        }
        // A moving background never gives a still picture, so then the clock of the app is driven by hand: time only
        // passes when a step says so (`wait:`), which also makes the pictures of a moving scene exactly repeatable.
        // The auto-scroll asks for a frame all the time once it is started, so a chosen speed also needs the hand-driven clock.
        // The star and the light of the loading banner never stand still while a download runs, so a run with downloads has its clock driven by hand too.
        // So has a run that asks for it (`clock: hand`), which is how a film strip of any animation is taken.
        val moving = (setup.settings.background.moves && setup.settings.animateBackground) || setup.settings.autoScroll != AutoScrollSpeed.Off ||
            (setup.downloads != null && !setup.settledClock) || setup.handClock || setup.splash || setup.loader != null || setup.emblems
        if (moving) mainClock.autoAdvance = false
        // The splash is the loading screen itself, so there is no real screen to wait for: its light moves for ever and time passes only through `wait:`. The emblems have none either: they draw themselves on from the first frame.
        if (setup.splash || setup.loader != null || setup.emblems) waitForIdle() else settle(minMillis = FIRST_SETTLE_MILLIS, moving)
        for ((index, step) in actions.withIndex()) {
            // Log the step number, not its text, so a native renderer stall can be located without exposing fixture content.
            println("Offscreen step ${index + 1}/${actions.size}: ${step.name}")
            when {
                step.name == "shot" -> writePicture(File(step.value))
                step.name == "image" -> sharing.writeImage(File(step.value))
                step.name == "sharedimage" -> sharing.assertImage(step.value)
                step.name == "sharedtext" -> sharing.assertText(step.value)
                step.name == "callvoices" -> assertCallVoices(setup.callScheduler, step.value)
                step.name == "callchoices" -> {
                    val savedCalls = runBlocking { store.call.load() }
                    println("Saved call kinds: ${savedCalls.kinds}; voices: ${savedCalls.voiceIds}")
                    step.value.split(',').forEach { entry ->
                        val pair = entry.split('=')
                        check(savedCalls.kindOf(com.example.quran.core.prayer.model.Prayer.valueOf(pair[0])).name == pair[1]) { "Saved prayer sound differs for ${pair[0]}" }
                    }
                }
                step.name == "callvolume" -> check(runBlocking { store.call.load() }.volume.name == step.value) { "Saved adhan volume stream differs from ${step.value}" }
                step.name == "adhanmissing" -> runBlocking {
                    val support = checkNotNull(downloads) { "adhanmissing needs the isolated offscreen download store" }
                    val pack = com.example.quran.core.prayer.adhan.AdhanVoices.byId(step.value).pack
                    val installed = File(support.root, pack.files.single().path)
                    check(installed.isFile && installed.delete()) { "Cannot remove the isolated installed adhan file: $installed" }
                }
                step.name == "adhanplay" || step.name == "adhancall" -> {
                    // Silent capture. Unlike a preview, a scheduled call has an explicit, eligible prayer.
                    val audio = checkNotNull(platform.adhanPlayer as? com.example.quran.core.prayer.adhan.FixedAdhanPlayer) {
                        "An adhan capture needs a simulated call scheduler"
                    }
                    val request = step.value.split('|').map { it.trim() }
                    val voice = runBlocking { com.example.quran.core.prayer.adhan.AdhanVoices.byId(request.first()) }
                    val route = setup.route?.takeIf { it.startsWith("adhan:") && it != "adhan:look" }
                    val prayerName = if (step.name == "adhancall") request.getOrNull(1) ?: error("Use adhancall: voice | PRAYER") else route?.substringAfter(':')?.uppercase()
                    if (prayerName == null) audio.preview(voice.id) else {
                        val prayer = com.example.quran.core.prayer.model.Prayer.valueOf(prayerName)
                        require(voice.canChooseFor(prayer)) { "${voice.id} is not a recording for $prayer" }
                        audio.state.value = com.example.quran.core.prayer.adhan.AdhanPlayback.Playing(voice.id, prayer)
                        audio.progress.value = com.example.quran.core.prayer.adhan.AdhanProgress(0, voice.lengthMs)
                        noticeNavigation.open(com.example.quran.core.notifications.NoticeDestination.ActiveAdhan)
                    }
                }
                step.name == "adhanat" -> {
                    // Holds the preview that plays at this second of its length, for a picture of the player.
                    val audio = checkNotNull(platform.adhanPlayer as? com.example.quran.core.prayer.adhan.FixedAdhanPlayer) { "adhanat needs captured audio; it never operates a native player" }
                    audio.seekTo((step.value.toDouble() * 1000).toInt())
                }
                step.name == "adhanfailure" -> {
                    val audio = checkNotNull(platform.adhanPlayer as? com.example.quran.core.prayer.adhan.FixedAdhanPlayer) { "adhanfailure needs captured audio; it never operates a native player" }
                    audio.state.value = com.example.quran.core.prayer.adhan.AdhanPlayback.Failed(step.value, "The chosen adhan recording is missing. Download it again before this prayer can play.")
                }
                step.name == "restore" -> {
                    require(step.value == "local") { "Only restore: local is supported; this does not emulate Android/iOS state encoding or process death" }
                    restoration.restoreLocal(this)
                }
                step.name == "restart" -> {
                    require(step.value == "saved") { "Only restart: saved is supported; this reloads stores without emulating OS process death" }
                    restoration.restartFromStorage(this) { viewModelOwner.viewModelStore.clear() }
                    settle(minMillis = FIRST_SETTLE_MILLIS, moving)
                }
                step.name == "calendarplan" -> {
                    val plan = runBlocking { com.example.quran.core.calendar.notices.calendarNoticePlan(store.calendar.load(), store.calendarNotices.load(), platform.zonedClock) }
                    when (step.value) {
                        "off" -> check(plan == com.example.quran.core.calendar.notices.CalendarNoticeOutlook.Off) { "Calendar notices are still selected in the saved store" }
                        "on" -> check(plan is com.example.quran.core.calendar.notices.CalendarNoticeOutlook.Planned && plan.notices.isNotEmpty()) { "The saved calendar choices have no coming notices: $plan" }
                        else -> error("calendarplan takes on or off; got '${step.value}'")
                    }
                    println("Saved calendar plan matched ${step.value}")
                }
                step.name == "calendarsample" -> {
                    require(step.value == "shown") { "calendarsample takes shown" }
                    check(calendarNoticeService?.shown != null) { "No calendar notice preview reached the captured platform callback" }
                }
                step.name == "calendarnoticesettings" -> {
                    require(step.value == "opened") { "calendarnoticesettings takes opened" }
                    check(calendarNoticeService?.settingsOpened == true) { "The calendar notice service was not asked to open phone settings" }
                }
                step.name == "notice" -> {
                    val destination = when (step.value) {
                        "calendar" -> com.example.quran.core.notifications.NoticeDestination.Calendar
                        "prayer" -> com.example.quran.core.notifications.NoticeDestination.PrayerTimes
                        else -> error("notice takes calendar or prayer; got '${step.value}'")
                    }
                    noticeNavigation.open(destination)
                }
                step.name == "wait" && moving -> mainClock.advanceTimeBy(step.value.toLong())
                else -> perform(step)
            }
            settle(minMillis = 0, moving)
        }
    }
    // The preferences store keeps a background scope alive, so the process is ended here.
    exitProcess(0)
}

private fun toStep(line: String): Step {
    val parts = line.split(":", limit = 2)
    require(parts.size == 2) { "A line looks like 'name: value', got '$line'" }
    return Step(parts[0].trim(), parts[1].trim())
}

// The Quran and the fonts load in the background, and animations take a moment. The scene is captured again
// and again until the picture stops changing (several equal frames in a row, after a minimum time), or the run
// stops with an error.
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.settle(minMillis: Long, moving: Boolean) {
    if (moving) return settleMoving(minMillis)
    val start = System.nanoTime()
    var previous: ByteArray? = null
    var equalFrames = 0
    while (true) {
        val elapsedMillis = (System.nanoTime() - start) / NANOS_PER_MILLI
        check(elapsedMillis < GIVE_UP_MILLIS) { "The screen did not settle within ${GIVE_UP_MILLIS / 1000} seconds" }
        val png = picture()
        equalFrames = if (previous?.contentEquals(png) == true) equalFrames + 1 else 0
        previous = png
        if (elapsedMillis >= minMillis && equalFrames >= SETTLED_FRAMES) return
        Thread.sleep(FRAME_PAUSE_MILLIS)
    }
}

// Real time passes while the Quran loads in the background, the app clock moves only a little with it. The first
// settle waits until the loading screen (a handful of elements) has given way to a real screen.
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.settleMoving(minMillis: Long) {
    if (minMillis == 0L) return waitForIdle()
    val start = System.nanoTime()
    while (true) {
        val elapsedMillis = (System.nanoTime() - start) / NANOS_PER_MILLI
        check(elapsedMillis < GIVE_UP_MILLIS) { "The app did not finish loading within ${GIVE_UP_MILLIS / 1000} seconds" }
        mainClock.advanceTimeBy(FRAME_PAUSE_MILLIS)
        if (elapsedMillis >= minMillis && onAllNodes(SemanticsMatcher("any element") { true }).fetchSemanticsNodes().size > LOADING_SCREEN_NODES) return
        Thread.sleep(FRAME_PAUSE_MILLIS)
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.picture(): ByteArray {
    // Finish pending composition/animation before comparing pixels; otherwise a frozen transition can look settled.
    waitForIdle()
    return Image.makeFromBitmap(onRoot().captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.writePicture(file: File) {
    file.absoluteFile.parentFile.mkdirs()
    file.writeBytes(picture())
    println("Wrote ${file.path}")
}

private const val NANOS_PER_MILLI = 1_000_000L
private const val FRAME_PAUSE_MILLIS = 100L
private const val FIRST_SETTLE_MILLIS = 2_000L
private const val SETTLED_FRAMES = 4
private const val GIVE_UP_MILLIS = 60_000L
private const val LOADING_SCREEN_NODES = 6
