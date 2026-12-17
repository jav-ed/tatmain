package com.example.quran.feature.prayer.adhan.player.scene

import com.example.quran.feature.prayer.adhan.player.scene.web.AqsaCloth
import com.example.quran.feature.prayer.adhan.player.scene.web.WebPlace
import com.example.quran.feature.prayer.adhan.player.scene.web.loadSceneFile
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Al-Aqsa's cloth is the only scene code we wrote ourselves (flag.ts, scene.ts and olives.ts ported to Kotlin).
 * The website's own update() wrote reference frames (every 17th point), which import_into_app.py keeps here in the
 * test's resources (web_scenes/aqsa_reference.json), out of the app; a port that drifts from them
 * would wave a different flag than Tatmain_Web, so this holds it to the website's numbers.
 */
class AqsaClothTest {
    private val scene = runBlocking { loadSceneFile(WebPlace.Aqsa.file) }
    private val index = scene.passes.flatMap { it.meshes }.single { it.live }.index.toIntArray()

    @Test
    fun clothFollowsTheWebsiteFrameByFrame() {
        val file = javaClass.getResource("/web_scenes/aqsa_reference.json")
            ?: error("web_scenes/aqsa_reference.json is missing from the test resources; run Code/Development/Design/Web_Scenes/import_into_app.py")
        val frames = Json.parseToJsonElement(file.readText()).jsonArray.map { it as JsonObject }
        assertEquals(3, frames.size, "aqsa_reference.json should carry three reference frames; run import_into_app.py again")
        for (frame in frames) check(frame)
    }

    private fun check(frame: JsonObject) {
        val seconds = frame.number("seconds").double
        val twilight = frame.number("twilight").boolean
        // Both Al-Aqsa portraits are 863×1823 (backgrounds.json), as export.ts gives the website.
        val cloth = AqsaCloth(twilight, 863, 1823, index)
        cloth.update(seconds, frame.number("width").int, frame.number("height").int)
        val label = "Al-Aqsa at $seconds s, twilight $twilight"
        val every = frame.number("every").int
        agree(label, "crop", cloth.crop, frame.floats("crop"), 1e-6f)
        agree(label, "hoist", cloth.hoist, frame.floats("hoist"), 1e-6f)
        agree(label, "anchor", cloth.anchor, frame.floats("anchor"), 1e-6f)
        agree(label, "position", sampled(cloth.position, every), frame.floats("position"), 1e-5f)
        // Normals of near-flat neighbours amplify a last-bit difference in position, so they get more room.
        agree(label, "normal", sampled(cloth.normal, every), frame.floats("normal"), 1e-3f)
    }
}

private fun JsonObject.number(name: String) = getValue(name).jsonPrimitive
private fun JsonObject.floats(name: String) = getValue(name).jsonArray.map { it.jsonPrimitive.float }.toFloatArray()

// export.ts sampled(): the points whose number is a multiple of `every`, three values each.
private fun sampled(values: FloatArray, every: Int) = values.filterIndexed { i, _ -> (i / 3) % every == 0 }.toFloatArray()

private fun agree(label: String, name: String, ours: FloatArray, web: FloatArray, tolerance: Float) {
    assertEquals(web.size, ours.size, "$label: $name has ${ours.size} numbers, the website ${web.size}")
    val worst = ours.indices.maxBy { abs(ours[it] - web[it]) }
    val off = abs(ours[worst] - web[worst])
    assertTrue(off <= tolerance, "$label: $name[$worst] is ${ours[worst]}, the website has ${web[worst]} (off by $off)")
}
