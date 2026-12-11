import com.example.quran.core.prayer.times.PrayerTimes as OurTimes
import com.example.quran.core.prayer.times.Qibla as OurQibla
import com.example.quran.core.prayer.times.SunnahTimes as OurSunnah
import com.example.quran.core.prayer.times.PrayerTimesUnavailable
import com.example.quran.core.prayer.model.CalculationMethod as OurMethod
import com.example.quran.core.prayer.model.Coordinates as OurCoordinates
import com.example.quran.core.prayer.model.HighLatitudeRule as OurRule
import com.example.quran.core.prayer.model.Madhab as OurMadhab
import com.example.quran.core.prayer.model.Rounding as OurRounding
import com.example.quran.core.prayer.model.Shafaq as OurShafaq
import com.example.quran.core.time.CalendarDay
import com.batoulapps.adhan2.CalculationMethod as UpMethod
import com.batoulapps.adhan2.Coordinates as UpCoordinates
import com.batoulapps.adhan2.HighLatitudeRule as UpRule
import com.batoulapps.adhan2.Madhab as UpMadhab
import com.batoulapps.adhan2.PrayerTimes as UpTimes
import com.batoulapps.adhan2.Qibla as UpQibla
import com.batoulapps.adhan2.SunnahTimes as UpSunnah
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.model.Rounding as UpRounding
import com.batoulapps.adhan2.model.Shafaq as UpShafaq

// Our port (core/prayer) against Adhan's own code on the same inputs, to the second: every day of 2026 and 2028 (a leap year), twelve methods, both madhabs,
// the four high latitude settings, every shafaq, rounding to the minute and not at all, at 24 places from the equator to 78 degrees north, including the date line
// and the poles' edge. Both must give the same six times to the second, or both must stop. The number of cases and of differences is printed, and the first 20 differences.
private data class Spot(val name: String, val lat: Double, val lon: Double)

private val spots = listOf(
    Spot("Makkah", 21.4225, 39.8262), Spot("Cairo", 30.0444, 31.2357), Spot("London", 51.5074, -0.1278), Spot("Jakarta", -6.2088, 106.8456),
    Spot("Sydney", -33.8688, 151.2093), Spot("NewYork", 40.7128, -74.0060), Spot("Istanbul", 41.0082, 28.9784), Spot("Berlin", 52.52, 13.405),
    Spot("Oslo", 59.9139, 10.7522), Spot("Tromso", 69.6492, 18.9553), Spot("Reykjavik", 64.1466, -21.9426), Spot("Fairbanks", 64.8378, -147.7164),
    Spot("Wellington", -41.2865, 174.7762), Spot("Suva", -18.1248, 178.4501), Spot("Anadyr", 64.7337, 177.5155), Spot("Kiritimati", 1.8721, -157.4278),
    Spot("Ushuaia", -54.8019, -68.3030), Spot("Longyearbyen", 78.2232, 15.6267), Spot("Quito", -0.1807, -78.4678), Spot("Singapore", 1.3521, 103.8198),
    Spot("Nairobi", -1.2921, 36.8219), Spot("Dateline", 0.0, 180.0), Spot("Greenwich", 51.4769, 0.0), Spot("Taveuni", -16.85, -179.95),
)

private fun upRule(r: OurRule?): UpRule? = r?.let { UpRule.valueOf(it.name) }

private fun seconds(t: UpTimes): List<Long> = listOf(t.fajr, t.sunrise, t.dhuhr, t.asr, t.maghrib, t.isha).map { it.epochSeconds }

fun equivalence() {
    // The methods are paired by name (without the underscores); the ones Adhan does not have are not part of this comparison, they are checked against Aladhan (Ours.kt).
    fun upstreamOf(method: OurMethod): UpMethod? = UpMethod.entries.firstOrNull { it.name.replace("_", "").lowercase() == method.name.lowercase() }
    val paired = OurMethod.entries.filter { upstreamOf(it) != null }
    check(paired.size == UpMethod.entries.size) { "Only ${paired.size} of Adhan's ${UpMethod.entries.size} methods are in our table" }
    var cases = 0
    var differences = 0
    var bothStopped = 0
    fun report(text: String) { differences++; if (differences <= 20) println("DIFFERENCE $text") }
    val rules = listOf<OurRule?>(null, OurRule.MIDDLE_OF_THE_NIGHT, OurRule.SEVENTH_OF_THE_NIGHT, OurRule.TWILIGHT_ANGLE)
    for (year in listOf(2026, 2028)) {
        val days = if (year == 2028) 366 else 365
        for (offset in 0 until days) {
            val day = CalendarDay(year, 1, 1).plusDays(offset)
            val upDay = DateComponents(day.year, day.month, day.day)
            for (spot in spots) {
                for (method in paired) {
                    for (madhab in OurMadhab.entries) for (rule in rules) for (rounding in OurRounding.entries) {
                        for (shafaq in if (method == OurMethod.MoonsightingCommittee) OurShafaq.entries else listOf(OurShafaq.GENERAL)) {
                            cases++
                            val ours = method.parameters.copy(madhab = madhab, highLatitudeRule = rule, rounding = rounding, shafaq = shafaq)
                            val up = upstreamOf(method)!!.parameters.copy(
                                madhab = UpMadhab.valueOf(madhab.name), highLatitudeRule = upRule(rule), rounding = UpRounding.valueOf(rounding.name), shafaq = UpShafaq.valueOf(shafaq.name),
                            )
                            val label = "$day ${spot.name} ${method.name} ${madhab.name} rule=$rule rounding=$rounding shafaq=$shafaq"
                            val mine = try { OurTimes(OurCoordinates(spot.lat, spot.lon), day, ours) } catch (e: PrayerTimesUnavailable) { check(e.message!!.isNotBlank()); null }
                            val theirs = try { UpTimes(UpCoordinates(spot.lat, spot.lon), upDay, up) } catch (e: IllegalStateException) { null }
                            if (mine == null && theirs == null) { bothStopped++; continue }
                            if (mine == null || theirs == null) { report("$label: ours ${if (mine == null) "stopped" else "gave times"}, Adhan ${if (theirs == null) "stopped" else "gave times"}"); continue }
                            val a = listOf(mine.fajr, mine.sunrise, mine.dhuhr, mine.asr, mine.maghrib, mine.isha)
                            val b = seconds(theirs)
                            if (a != b) report("$label: ours $a, Adhan $b")
                            if (rounding == OurRounding.NEAREST && madhab == OurMadhab.SHAFI && rule == null && shafaq == OurShafaq.GENERAL && offset % 30 == 0) {
                                val sm = OurSunnah(mine); val st = UpSunnah(theirs)
                                if (sm.middleOfTheNight != st.middleOfTheNight.epochSeconds || sm.lastThirdOfTheNight != st.lastThirdOfTheNight.epochSeconds) report("$label: sunnah times differ")
                                val qm = OurQibla(OurCoordinates(spot.lat, spot.lon)).direction; val qt = UpQibla(UpCoordinates(spot.lat, spot.lon)).direction
                                if (qm != qt) report("$label: qibla $qm against $qt")
                            }
                        }
                    }
                }
            }
        }
    }
    println("cases=$cases bothStopped=$bothStopped differences=$differences")
}
