package com.javedab.motionlab.scenes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * One adhan scene of Tatmain_Web as exported by Design/Web_Scenes/export.ts: shader text and geometry, never retyped.
 * `frame` is the shape the web gives its canvas (the painting's, or the screen's for Al-Aqsa); `composite` is how
 * the canvas meets the page (screened over the painting, or copied whole). `reference` holds Al-Aqsa's cloth frames.
 */
internal class SceneData(
    val name: String,
    val frame: String,
    val composite: String,
    val passes: List<Pass>,
    val projection: FloatArray?,
    val reference: JSONArray?,
)

internal class Pass(val target: String, val mipmaps: Boolean, val depth: Boolean, val meshes: List<MeshData>)

internal enum class Blending { None, Additive, Normal }

internal class MeshData(
    val vertex: String,
    val fragment: String,
    val defines: List<String>,
    val blending: Blending,
    val depthTest: Boolean,
    val depthWrite: Boolean,
    val live: Boolean,
    val uniformNames: List<String>,
    val fixed: Map<String, Float>,
    val attributes: Map<String, Attribute>,
    val index: ShortArray,
)

internal class Attribute(val size: Int, val data: FloatArray)

// The web scenes the prototype knows: the website's place name, the exported data file, the portrait painting.
// The focus is the CSS object-position of a portrait screen (Tatmain_Web, src/Styles/Pages/Adhan/Fjord/fjord.css
// and landscapes.css); Al-Aqsa fills the screen instead. Both Al-Aqsa scenes share one scene, blue hour or not.
internal enum class WebScene(val place: String, val data: String, val portrait: String, val title: String, val focusX: Float, val focusY: Float) {
    Aqsa("aqsa", "aqsa", "aqsa-portrait", "Al-Aqsa", .5f, .5f),
    AqsaBlue("aqsa-blue", "aqsa", "aqsa-blue-portrait", "Al-Aqsa blue", .5f, .5f),
    Makkah("makkah", "makkah", "makkah-portrait", "Makkah", .5f, .8f),
    Madinah("madinah", "madinah", "madinah-portrait", "Madinah", .5f, .8f),
    Java("java", "java", "java-portrait", "Java", .5f, .8f),
    Sahel("sahel", "sahel", "sahel-portrait", "Sahel", .5f, .8f),
    Andalusia("andalusia", "andalusia", "andalusia-portrait", "Andalusia", .5f, .8f),
    Dusk("dusk", "dusk", "dusk-portrait", "Dusk", .5f, .8f),
    Fjord("fjord", "fjord", "fjord-portrait", "Fjord", .28f, .6f),
}

internal fun loadScene(context: Context, scene: WebScene): SceneData {
    val path = "web_scenes/${scene.data}.json"
    val text = try {
        context.assets.open(path).bufferedReader().use { it.readText() }
    } catch (e: java.io.IOException) {
        throw IllegalStateException("Missing $path. Run uv run Code/Development/Design/MotionLab/art/web_scenes.py.", e)
    }
    val root = JSONObject(text)
    check(root.getString("source") == "Tatmain_Web") { "$path was not exported from Tatmain_Web" }
    val passes = root.getJSONArray("passes").objects().map { pass ->
        Pass(pass.getString("target"), pass.getBoolean("mipmaps"), pass.getBoolean("depth"), pass.getJSONArray("meshes").objects().map(::mesh))
    }
    // Only the Fjord has a camera and only Al-Aqsa has cloth frames; the other scenes carry neither.
    val projection = if (root.has("projection")) root.getJSONArray("projection").floats() else null
    val reference = if (root.has("reference")) root.getJSONArray("reference") else null
    return SceneData(scene.data, root.getString("frame"), root.getString("composite"), passes, projection, reference)
}

private fun mesh(json: JSONObject): MeshData {
    val uniforms = json.getJSONObject("uniforms")
    val fixedJson = uniforms.getJSONObject("fixed")
    val attributesJson = json.getJSONObject("attributes")
    val index = json.getJSONArray("index")
    // Every exported mesh is small enough for 16-bit indices; a bigger one must fail here, not draw garbage.
    val indices = ShortArray(index.length()) { i ->
        val v = index.getInt(i)
        check(v in 0..65535) { "Index $v does not fit a 16-bit index buffer" }
        v.toShort()
    }
    return MeshData(
        vertex = json.getString("vertex"),
        fragment = json.getString("fragment"),
        defines = json.getJSONArray("defines").strings(),
        blending = when (val b = json.getString("blending")) {
            "additive" -> Blending.Additive
            "normal" -> Blending.Normal
            "none" -> Blending.None
            else -> error("Unknown blending $b")
        },
        depthTest = json.getBoolean("depthTest"),
        depthWrite = json.getBoolean("depthWrite"),
        live = json.getBoolean("live"),
        uniformNames = uniforms.getJSONArray("names").strings(),
        fixed = fixedJson.keys().asSequence().associateWith { fixedJson.getDouble(it).toFloat() },
        attributes = attributesJson.keys().asSequence().associateWith {
            val a = attributesJson.getJSONObject(it)
            Attribute(a.getInt("size"), a.getJSONArray("data").floats())
        },
        index = indices,
    )
}

internal fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
private fun JSONArray.strings() = (0 until length()).map { getString(it) }
internal fun JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
