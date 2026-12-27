package com.example.quran.offscreen

import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.place.FixedPlaceLocator
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.offscreen.standins.offscreenReadingPack
import kotlinx.coroutines.runBlocking

/** How the app is started for an offscreen run: size, start screen and the saved choices it finds. */
class Setup(
    val widthDp: Int,
    val heightDp: Int,
    val density: Float,
    /** The start screen text of StartRoute.kt, or null to open as a real relaunch does. */
    val route: String?,
    val settings: ReadingSettings,
    /** The last position saved before the start, so the app resumes there. */
    val position: AyahRef?,
    /** Where a recitation of the last visit stopped, which then waits in the player bar. */
    val listening: AyahRef?,
    /** The history of places saved before the start, newest first. */
    val places: List<AyahRef>,
    /** What was searched lately, saved before the start (feature N8), newest first. */
    val searches: List<String>,
    /** The ayat marked with a colour before the start (feature P5). */
    val highlights: Map<AyahRef, HighlightColor>,
    /** The places saved before the start (feature P1): an ayah or a run of ayat each. */
    val saved: List<SavedPassage>,
    /** The notes written before the start (feature P4): the place and the words. */
    val notes: List<Pair<SavedPassage, String>>,
    /** The collections made before the start (feature P2): a name and the places in it. */
    val collections: List<Pair<String, List<SavedPassage>>>,
    /** A reading goal started before the run (feature P6): ayat a day, the number of the ayah it began at, and the ayat marked on days counted from today (0 is today, -1 yesterday). Null for none. */
    val goal: SeededGoal?,
    /** What the system's light or dark setting says, which only matters when the settings follow the system. */
    val systemDark: Boolean,
    /** Whether the silent library has the audio files, so a play button works, or none, so the player says the audio is missing. */
    val audioPresent: Boolean,
    /** Explicit silent visual scenarios, never a claim about provider transport or real buffering. */
    val audioMode: String = "on",
    /** With audio: downloaded, preflight uses the real downloaded file layout and the engine remains silent. */
    val audioFromDownloads: Boolean,
    /** What the scripted network does (`instant`, `halfway`, `offline`, `changed` or `interrupted`, see ScriptedFetcher), or null for an app that cannot download. */
    val downloads: String?,
    /** Translation IDs (de.aburida) or full recording group IDs (juz:ar.husary:30) seeded through the installer before startup. */
    val downloaded: List<String>,
    /** Translation IDs of which our list names a newer version, so the place for updates has something to say (`newerVersions: en.sarwar`). */
    val newerVersions: List<String>,
    val downloadNetwork: com.example.quran.core.download.policy.DownloadNetwork?,
    val wifiOnly: Boolean,
    /** Whether the clock of the app is driven by hand (`clock: hand`): time passes only through `wait:`, so a shot shows an exact moment of an animation. */
    val handClock: Boolean,
    val settledClock: Boolean,
    /** The prayer times choices saved before the start (see [parsePrayer]); nothing chosen when the line is missing. */
    val prayer: PrayerSettings,
    /** The moment the prayer times page believes it is now, in whole seconds since 1970 in UTC, or null for the real time. */
    val nowUtcSeconds: Long?,
    /** What a tap on "Use my place" gives, or null when there is no such button (the desktop has no way to tell where it is); see [parseLocate]. */
    val locator: PlaceLocator?,
    /** The calendar choices saved before the start (see [parseCalendar]); the defaults when the line is missing. */
    val calendar: CalendarSettings,
    /** The phone's way of making the call to prayer (see [parseCallScheduler]), or null when there is none, as on the desktop. */
    val callScheduler: CallScheduler?,
    /** The calls chosen before the start (see [parseCallSettings]); none on when the lines are missing. */
    val callSettings: CallSettings,
    /** The choices of the home saved before the start (see [parseHome]); the defaults, with the hint of the first start already seen, when the line is missing. */
    val home: HomeSettings,
    /** The text size the phone's own setting asks for, as a factor of the normal (`fontScale: 1.5`): the check of DESIGN.md for large text. */
    val fontScale: Float,
    /** Whether the layout runs from right to left (`direction: rtl`): the check of DESIGN.md for right-to-left. Arabic text is right to left in either. */
    val rtl: Boolean?,
    /** Whether the system asks for less motion (`reduceMotion: on`). */
    val reduceMotion: Boolean,
    /** Whether the device can blur behind a surface (`blur: off` is Android below 12). */
    val blur: Boolean,
    /** The height in dp of a status bar the picture stands in for (`statusBar: 28`), so the layouts that keep clear of the clock are seen with their room; null is the driver's own, which has none. */
    val statusBarDp: Float?,
    /** Whether the run shows the splash on its own (`splash: on`): the first moment of the app, which the driver cannot otherwise hold, see SplashPreview. */
    val splash: Boolean,
    /** Whether the run shows the emblems of the duas on their own (`emblems: on`): a gallery at the sizes the pages use, with the clock driven by hand like the splash's, see EmblemsPreview. */
    val emblems: Boolean,
    /** Whether the Quran text is on the phone when the run starts (`text: installed`, the default) or not (`text: none`, the first start itself: needs a `downloads` mode). */
    val readingText: Boolean,
    /** The bar of the first-run loader on its own in a state the driver cannot hold (`loader: downloading|checking|adding|done|waiting|offline|all`), see LoaderPreview, or null. */
    val loader: List<com.example.quran.core.download.ReadingLoad>?,
    /** The text of the duas file the build holds (`duas: path/to/duas.json`), or null for a build with none, so the section is not there. Made-up rows for a look, never the real list. */
    val duasFile: String?,
    /** The ids of the duas saved before the start (block Z-D14 of the duas redesign), the first one the newest: "Your duas" lists them in this order. */
    val savedDuas: List<String>,
)

/** See [Setup.goal]. */
class SeededGoal(val ayahsPerDay: Int, val startIndex: Int, val marks: Map<Int, Int>)

/** The names that set up the run, as written on a line of the script (`theme: Dark`). */
val SETUP_NAMES = setOf("text", "loader", "size", "density", "fontScale", "direction", "reduceMotion", "blur", "statusBar", "splash", "emblems", "savedDuas", "route", "position", "listening", "theme", "layout", "font", "arabicSize", "translationSize", "translation", "background", "animate", "follow", "lightTheme", "darkTheme", "systemDark", "reciter", "audio", "autoScroll", "explanations", "focus", "places", "searches", "moreTranslations", "highlights", "saved", "notes", "collections", "goal", "goalStart", "goalMarks", "downloads", "downloaded", "newerVersions", "downloadNetwork", "wifiOnly", "clock", "celebration", "touchFeedback", "interfaceFont", "language", "phoneLanguage", "translationFont", "prayer", "now", "locate", "calendar", "calendarNotices", "call", "callAsk", "callOn", "callReminder", "home", "duas")

/** Builds the setup from the lines whose name is a setup name. Anything that does not fit stops the run. */
fun parseSetup(values: Map<String, String>): Setup {
    require(values.keys.all { it in SETUP_NAMES }) { "Unknown setup names: ${values.keys - SETUP_NAMES}" }

    val (width, height) = (values["size"] ?: "$DEFAULT_WIDTH_DP" + "x$DEFAULT_HEIGHT_DP").split("x").map { it.toInt() }
    val defaults = ReadingSettings()
    val translation = values["translation"]
    val settings = ReadingSettings(
        interfaceLanguage = values["language"]?.let(InterfaceLanguage::valueOf),
        layout = values["layout"]?.let(ReaderLayout::valueOf) ?: defaults.layout,
        arabicFont = values["font"]?.let(ArabicFont::valueOf) ?: defaults.arabicFont,
        interfaceFont = values["interfaceFont"]?.let(LatinFont::valueOf) ?: defaults.interfaceFont,
        translationFont = values["translationFont"]?.let(LatinFont::valueOf) ?: defaults.translationFont,
        arabicSize = values["arabicSize"]?.toFloat() ?: defaults.arabicSize,
        translationSize = values["translationSize"]?.toFloat() ?: defaults.translationSize,
        theme = values["theme"]?.let(AppTheme::valueOf) ?: defaults.theme,
        // A line that names a theme means that theme: without a follow line the run does not follow the phone.
        followSystem = values["follow"]?.let { it == "on" } ?: ("theme" !in values && defaults.followSystem),
        lightTheme = values["lightTheme"]?.let(AppTheme::valueOf) ?: defaults.lightTheme,
        darkTheme = values["darkTheme"]?.let(AppTheme::valueOf) ?: defaults.darkTheme,
        translationId = if (translation == null) defaults.translationId else translation.takeIf { it != "none" },
        extraTranslationIds = values["moreTranslations"]?.split(",")?.map { it.trim() } ?: defaults.extraTranslationIds,
        background = values["background"]?.let(ReaderBackground::valueOf) ?: defaults.background,
        animateBackground = values["animate"]?.let { it == "on" } ?: defaults.animateBackground,
        reciterId = values["reciter"] ?: defaults.reciterId,
        autoScroll = values["autoScroll"]?.let(AutoScrollSpeed::valueOf) ?: defaults.autoScroll,
        focusMode = values["focus"]?.let { it == "on" } ?: defaults.focusMode,
        explanationsOpen = values["explanations"]?.let { it == "on" } ?: defaults.explanationsOpen,
        celebration = values["celebration"]?.let { it == "on" } ?: defaults.celebration,
        touchFeedback = values["touchFeedback"]?.let { it == "on" } ?: defaults.touchFeedback,
    )
    return Setup(
        widthDp = width,
        heightDp = height,
        density = values["density"]?.toFloat() ?: DEFAULT_DENSITY,
        route = values["route"],
        settings = settings,
        position = values["position"]?.let(::parsePosition),
        listening = values["listening"]?.let(::parsePosition),
        places = values["places"]?.split(",")?.map { parsePosition(it.trim()) } ?: emptyList(),
        searches = values["searches"]?.split("|")?.map { it.trim() } ?: emptyList(),
        highlights = values["highlights"]?.split(",")?.associate { entry ->
            val (place, color) = entry.trim().split("=", limit = 2).also { require(it.size == 2) { "A highlight is written like 2:34=Gold, not '$entry'" } }
            parsePosition(place) to HighlightColor.valueOf(color.trim())
        } ?: emptyMap(),
        saved = values["saved"]?.split(",")?.filter { it.isNotBlank() }?.map { SavedPassage.parse(it.trim()) } ?: emptyList(),
        notes = values["notes"]?.split("|")?.map { entry ->
            val (place, body) = entry.trim().split("=", limit = 2).also { require(it.size == 2) { "A note is written like 2:34=my words, not '$entry'" } }
            SavedPassage.parse(place.trim()) to body.trim()
        } ?: emptyList(),
        collections = values["collections"]?.split("|")?.map { entry ->
            val (name, places) = entry.trim().split("=", limit = 2).also { require(it.size == 2) { "A collection is written like Patience=2:34,18:10, not '$entry'" } }
            name.trim() to places.split(",").filter { it.isNotBlank() }.map { SavedPassage.parse(it.trim()) }
        } ?: emptyList(),
        goal = values["goal"]?.let { perDay ->
            SeededGoal(
                ayahsPerDay = perDay.trim().toInt(),
                startIndex = values["goalStart"]?.trim()?.toInt() ?: 0,
                marks = values["goalMarks"]?.split(",")?.filter { it.isNotBlank() }?.associate { entry ->
                    val (offset, ayahs) = entry.trim().split("=", limit = 2).also { require(it.size == 2) { "A goal mark is written like -1=100, not '$entry'" } }
                    offset.trim().toInt() to ayahs.trim().toInt()
                } ?: emptyMap(),
            )
        },
        systemDark = values["systemDark"]?.let { it == "on" } ?: false,
        audioPresent = values["audio"]?.also { require(it in setOf("on", "missing", "downloaded", "preparing", "again", "buffering", "retry")) { "audio is on, missing, downloaded, preparing, again, buffering or retry, not '$it'" } }?.let { it !in setOf("missing", "downloaded") } ?: true,
        audioMode = values["audio"] ?: "on",
        audioFromDownloads = values["audio"] == "downloaded",
        downloads = values["downloads"]?.also { require(it in setOf("instant", "halfway", "offline", "changed", "interrupted", "hosted")) { "downloads is instant, halfway, offline, changed, interrupted or hosted, not '$it'" } },
        downloaded = values["downloaded"]?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        newerVersions = values["newerVersions"]?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        downloadNetwork = values["downloadNetwork"]?.let(com.example.quran.core.download.policy.DownloadNetwork::valueOf),
        wifiOnly = values["wifiOnly"]?.let { parseOnOff("wifiOnly", it) } ?: false,
        handClock = values["clock"]?.also { require(it in setOf("hand", "settled")) { "clock is hand or settled, not '$it'" } } == "hand",
        settledClock = values["clock"] == "settled",
        prayer = values["prayer"]?.let(::parsePrayer) ?: PrayerSettings(),
        nowUtcSeconds = values["now"]?.let { kotlin.time.Instant.parse(it).epochSeconds },
        locator = values["locate"]?.let(::parseLocate),
        calendar = values["calendar"]?.let(::parseCalendar) ?: CalendarSettings(),
        callScheduler = parseCallScheduler(values["call"], values["callAsk"]),
        callSettings = parseCallSettings(values["callOn"], values["callReminder"]),
        home = values["home"]?.let(::parseHome) ?: HomeSettings(hintSeen = true),
        fontScale = values["fontScale"]?.toFloat()?.also { require(it > 0f) { "fontScale is a factor above 0, like 1.5, not '$it'" } } ?: 1f,
        rtl = values["direction"]?.also { require(it in setOf("ltr", "rtl")) { "direction is ltr or rtl, not '$it'" } }?.let { it == "rtl" },
        reduceMotion = values["reduceMotion"]?.let { it == "on" } ?: false,
        blur = values["blur"]?.also { require(it in setOf("on", "off")) { "blur is on or off, not '$it'" } } != "off",
        statusBarDp = values["statusBar"]?.toFloat()?.also { require(it > 0f) { "statusBar is the height of the status bar in dp, like 28, not '$it'" } },
        splash = values["splash"]?.let { it == "on" } ?: false,
        emblems = values["emblems"]?.let { it == "on" } ?: false,
        readingText = values["text"]?.also { require(it in setOf("installed", "none")) { "text is installed or none, not '$it'" } } != "none",
        loader = values["loader"]?.let(::parseLoader),
        duasFile = values["duas"]?.let { java.io.File(it).readText() },
        savedDuas = values["savedDuas"]?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
    )
}

/**
 * The prayer times choices of a run, written as `key=value` pairs separated by semicolons: `place=Makkah` (the first place of the city list that begins so) or
 * `place=21.4,39.8,Asia/Riyadh,Name` (latitude, longitude, zone and an optional name), `method=MuslimWorldLeague` (a name of CalculationMethod), `madhab=HANAFI`,
 * `rule=SEVENTH_OF_THE_NIGHT`, `adjust=0,0,2,0,0,0` (Fajr, sunrise, Dhuhr, Asr, Maghrib, Isha), `clock=Hours12`, `polar=Parallel48`, `shafaq=AHMER`.
 * Anything else stops the run.
 */
private fun parsePrayer(text: String): PrayerSettings {
    var settings = PrayerSettings()
    for (part in text.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
        val pair = part.split("=", limit = 2)
        require(pair.size == 2) { "A prayer choice is written like method=Karachi, not '$part'" }
        val (key, value) = pair[0].trim() to pair[1].trim()
        settings = when (key) {
            "place" -> settings.copy(place = prayerPlace(value))
            "method" -> settings.copy(method = CalculationMethod.valueOf(value))
            "madhab" -> settings.copy(madhab = Madhab.valueOf(value))
            "rule" -> settings.copy(highLatitudeRule = HighLatitudeRule.valueOf(value))
            "adjust" -> settings.copy(adjustments = value.split(",").map { it.trim().toInt() }.also { require(it.size == 6) { "adjust is six numbers, not '$value'" } }.let { PrayerAdjustments(it[0], it[1], it[2], it[3], it[4], it[5]) })
            "clock" -> settings.copy(clock = ClockStyle.valueOf(value))
            "polar" -> settings.copy(polar = PolarChoice.valueOf(value))
            "shafaq" -> settings.copy(shafaq = Shafaq.valueOf(value))
            "imsak" -> settings.copy(imsakMinutes = value.toInt())
            else -> error("Unknown prayer choice '$key', it is place, method, madhab, rule, adjust, clock, polar, shafaq or imsak")
        }
    }
    return settings
}

/**
 * The calendar choices of a run, written as `key=value` pairs separated by semicolons: `count=TabularCivil` (a name of HijriCount), `adjust=-1` (days, -2 to 2, the sign of the converter: -1 is a day later)
 * `week=Saturday` (a name of WeekStart) and `lead=Gregorian` (a name of DateLead: the calendar a date is written in first, Hijri when the line says nothing). Anything else stops the run.
 */
private fun parseCalendar(text: String): CalendarSettings {
    var settings = CalendarSettings()
    for (part in text.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
        val pair = part.split("=", limit = 2)
        require(pair.size == 2) { "A calendar choice is written like count=TabularCivil, not '$part'" }
        val (key, value) = pair[0].trim() to pair[1].trim()
        settings = when (key) {
            "count" -> settings.copy(count = HijriCount.valueOf(value))
            "adjust" -> settings.copy(adjustmentDays = value.toInt())
            "week" -> settings.copy(weekStart = WeekStart.valueOf(value))
            "lead" -> settings.copy(lead = DateLead.valueOf(value))
            else -> error("Unknown calendar choice '$key', it is count, adjust, week or lead")
        }
    }
    return settings
}

/**
 * The choices of the home of a run, written as `key=value` pairs separated by semicolons: `picture=Moon` (a name of ScenePicture), `light=Fixed` (a name of SceneLight), `movement=Rain` (a name of SceneMovement) and `moving=off` (the movement stands still), `up=Prayer`, `right=Quran`, `left=Calendar`, `down=AllFeatures`
 * (a name of HomeContent each; one content on two directions stops the run, as the settings do), `line=off` (the next prayer line, on when the line says nothing), `arrows=on` (keep the edge arrows after the home is
 * learned, off when the line says nothing) and `hint=unseen` (the hint of the first start still to be shown; a run without the word has seen it, so the pictures of the other pages stay calm).
 */
private fun parseHome(text: String): HomeSettings {
    val standard = HomeSettings()
    var picture = standard.picture
    var light = standard.light
    var movement = standard.movement
    var moving = standard.moving
    val contents = FingerDirection.entries.associateWith(standard::contentOf).toMutableMap()
    var line = standard.showPrayerLine
    var arrows = standard.showArrows
    var seen = true
    for (part in text.split(";").map { it.trim() }.filter { it.isNotEmpty() }) {
        val pair = part.split("=", limit = 2)
        require(pair.size == 2) { "A home choice is written like picture=Moon, not '$part'" }
        val (key, value) = pair[0].trim() to pair[1].trim()
        when (key) {
            "picture" -> picture = ScenePicture.valueOf(value)
            "light" -> light = SceneLight.valueOf(value)
            "movement" -> movement = SceneMovement.valueOf(value)
            "moving" -> moving = parseOnOff(key, value)
            "up", "right", "left", "down" -> contents[FingerDirection.valueOf(key.replaceFirstChar { it.uppercase() })] = HomeContent.valueOf(value)
            "line" -> line = parseOnOff(key, value)
            "arrows" -> arrows = parseOnOff(key, value)
            "hint" -> seen = when (value) {
                "seen" -> true
                "unseen" -> false
                else -> error("hint is seen or unseen, not '$value'")
            }
            else -> error("Unknown home choice '$key', it is picture, light, movement, moving, up, right, left, down, line, arrows or hint")
        }
    }
    return HomeSettings(
        picture, contents.getValue(FingerDirection.Up), contents.getValue(FingerDirection.Right), contents.getValue(FingerDirection.Left), contents.getValue(FingerDirection.Down), line, arrows, hintSeen = seen, light = light, movement = movement, moving = moving,
    )
}

private fun parseOnOff(key: String, value: String): Boolean = when (value) {
    "on" -> true
    "off" -> false
    else -> error("$key is on or off, not '$value'")
}

/** `locate: found 21.4225,39.8262` gives that place, `denied`, `blocked`, `off`, `none` or `timeout` give that problem (see LocateProblem). Without the line there is no button. */
private fun parseLocate(value: String): PlaceLocator {
    val problems = mapOf("denied" to LocateProblem.PermissionDenied, "blocked" to LocateProblem.PermissionBlocked, "off" to LocateProblem.LocationOff, "none" to LocateProblem.NoSource, "timeout" to LocateProblem.TimedOut)
    problems[value]?.let { return FixedPlaceLocator(LocateResult.Failed(it)) }
    require(value.startsWith("found ")) { "locate is found <latitude>,<longitude> or one of ${problems.keys}, not '$value'" }
    val point = value.removePrefix("found ").split(",").map { it.trim().toDouble() }
    require(point.size == 2) { "locate found takes latitude,longitude, not '$value'" }
    return FixedPlaceLocator(LocateResult.Found(Coordinates(point[0], point[1])))
}

private fun prayerPlace(value: String): PrayerPlace {
    val parts = value.split(",").map { it.trim() }
    if (parts.size == 1) return requireNotNull(runBlocking { WorldPlaces.load() }.search(value).firstOrNull()) { "No place of the city list begins like '$value'" }
    require(parts.size in 3..4) { "A typed place is latitude,longitude,zone and an optional name, not '$value'" }
    return PrayerPlace(parts.getOrNull(3) ?: "${parts[0]}, ${parts[1]}", null, Coordinates(parts[0].toDouble(), parts[1].toDouble()), parts[2])
}

private fun parsePosition(text: String): AyahRef {
    val parts = text.split(":")
    require(parts.size == 2) { "position looks like surah:ayah, got '$text'" }
    return AyahRef(parts[0].toInt(), parts[1].toInt())
}

private const val DEFAULT_WIDTH_DP = 412
private const val DEFAULT_HEIGHT_DP = 892
private const val DEFAULT_DENSITY = 2f

/** The loader of the first start in one moment of it (`loader: downloading`, `checking`, `adding`, `done`, `waiting` for Wi-Fi or `offline`), or in all of them one under the other (`loader: all`), for the bar on its own. */
fun parseLoader(value: String): List<com.example.quran.core.download.ReadingLoad> {
    val pack = offscreenReadingPack()
    val moments = value.trim().let { if (it == "all") LOADER_MOMENTS else listOf(it) }
    return moments.map { moment ->
        val state = when (moment) {
            "downloading" -> com.example.quran.core.download.model.PackState.Working(com.example.quran.core.download.model.InstallProgress.Fetching(1_000_000, 2_177_263, 1, 2))
            "checking" -> com.example.quran.core.download.model.PackState.Working(com.example.quran.core.download.model.InstallProgress.Checking(1, 2))
            "adding" -> com.example.quran.core.download.model.PackState.Ready
            "done" -> com.example.quran.core.download.model.PackState.Ready
            "waiting" -> com.example.quran.core.download.model.PackState.WaitingForWifi
            "offline" -> com.example.quran.core.download.model.PackState.Failed(com.example.quran.core.download.transfer.DownloadFailure.NoConnection())
            else -> error("loader is downloading, checking, adding, done, waiting, offline or all, not '$value'")
        }
        com.example.quran.core.download.readingLoadOf(state, pack, textRead = moment == "done")
    }
}

private val LOADER_MOMENTS = listOf("downloading", "checking", "adding", "done", "waiting", "offline")
