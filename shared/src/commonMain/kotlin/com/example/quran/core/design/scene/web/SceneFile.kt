package com.example.quran.core.design.scene.web

import com.example.quran.core.scene.web.WebPlace
import com.example.quran.resources.Res
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One adhan scene of Tatmain_Web as Code/Development/Design/Web_Scenes/import_into_app.py brought it in: the
 * website's shader text and the geometry its modules build, never retyped. `frame` is the shape of the web canvas
 * ("painting", or "screen" for Al-Aqsa); `composite` is how the canvas meets the page ("screen" blends its light
 * over the painting as the CSS does, "copy" shows it whole). Al-Aqsa's reference cloth, made by the website's own
 * update(), lives with its test, not in the app (jvmTest resources, web_scenes/aqsa_reference.json).
 */
@Serializable
internal class SceneFile(
    val source: String,
    val frame: String,
    val composite: String,
    val passes: List<ScenePass>,
    val projection: List<Float>? = null,
)

@Serializable
internal class ScenePass(val target: String, val mipmaps: Boolean, val depth: Boolean, val meshes: List<SceneMesh>)

/** Uniforms the frame feeds are named only; a fixed number (a curtain's layer) travels as its value. */
@Serializable
internal class SceneUniforms(val names: List<String>, val fixed: Map<String, Float>)

/** A live mesh (the Al-Aqsa cloth) has empty position and normal data: the phone computes them every frame. */
@Serializable
internal class SceneAttribute(val size: Int, val count: Int, val data: List<Float>)

@Serializable
internal class SceneMesh(
    val vertex: String,
    val fragment: String,
    val defines: List<String>,
    val blending: String,
    val depthTest: Boolean,
    val depthWrite: Boolean,
    val live: Boolean,
    val uniforms: SceneUniforms,
    val attributes: Map<String, SceneAttribute>,
    val index: List<Int>,
)

private val sceneJson = Json { ignoreUnknownKeys = false }

/** Reads a bundled scene and checks what a renderer relies on, so a wrong import fails here with its name. */
internal suspend fun loadSceneFile(file: String): SceneFile {
    val path = "files/web_scenes/$file.json"
    val scene = sceneJson.decodeFromString<SceneFile>(Res.readBytes(path).decodeToString(throwOnInvalidSequence = true))
    checkScene(path, scene)
    return scene
}

internal fun checkScene(path: String, scene: SceneFile) {
    check(scene.source == "Tatmain_Web") { "$path was not exported from Tatmain_Web; run Code/Development/Design/Web_Scenes/import_into_app.py" }
    check(scene.frame == "painting" || scene.frame == "screen") { "$path has frame ${scene.frame}, which the renderer does not know" }
    val canvas = when (scene.composite) {
        "screen" -> "light"
        "copy" -> "frame"
        else -> error("$path has composite ${scene.composite}, which the renderer does not know")
    }
    check(scene.passes.any { it.target == canvas }) { "$path composites $canvas but no pass draws it" }
    for (mesh in scene.passes.flatMap { it.meshes }) {
        check(mesh.blending in setOf("none", "additive", "normal")) { "$path has a mesh with blending ${mesh.blending}" }
        // The renderer draws with 16-bit indices; a bigger mesh must fail here, not draw garbage.
        check(mesh.index.all { it in 0..0xFFFF }) { "$path has a mesh index beyond 16 bits" }
        for ((name, attribute) in mesh.attributes) {
            val computed = mesh.live && (name == "position" || name == "normal")
            val expected = if (computed) 0 else attribute.size * attribute.count
            check(attribute.data.size == expected) { "$path: attribute $name holds ${attribute.data.size} numbers, expected $expected" }
        }
    }
    val live = scene.passes.flatMap { it.meshes }.count { it.live }
    val expected = if (path == "files/web_scenes/${WebPlace.Aqsa.file}.json") 1 else 0
    check(live == expected) { "$path has $live live meshes; only Al-Aqsa has one, its cloth" }
}
