package com.javedab.motionlab

import android.content.Context
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.viewinterop.AndroidView
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.renderers.RiveArtboardRenderer
import io.github.alexzhirkevich.compottie.LottieComposition
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

enum class Player { Compose, Compottie, Rive }

class Artwork(
    val layers: List<Layer>,
    val lottie: LottieComposition,
    val rive: ByteArray,
    val journal: ByteArray,
)

suspend fun loadArtwork(context: Context): Artwork {
    val files = context.assets
    val paths = JSONArray(files.open("canvas.json").bufferedReader().use { it.readText() })
    val layers = List(paths.length()) { Layer(paths.getJSONObject(it)) }
    // Only the single named vector scene is needed. No remote assets or expressions.
    val json = ZipInputStream(files.open("dawn.lottie")).use { archive ->
        while (checkNotNull(archive.nextEntry) { "dawn.lottie is missing a/dawn.json" }.name != "a/dawn.json") {
            archive.closeEntry()
        }
        archive.readBytes().decodeToString()
    }
    return Artwork(
        layers.asReversed(),
        LottieCompositionSpec.JsonString(json).load(),
        files.open("dawn.riv").use { it.readBytes() },
        files.open("journal.glb").use { it.readBytes() }
    )
}

private fun JSONArray.f(i: Int) = getDouble(i).toFloat()
private fun JSONObject.f(key: String) = getDouble(key).toFloat()

// Dawn has one level of nesting. Resolve the parent before reversing the drawing order.
class Layer(source: JSONObject) {
    private val parent = source.getInt("parent")
    private val angle = source.f("angle")
    private val x = source.f("x")
    private val y = source.f("y")
    private val keys = source.getJSONObject("keys")
    private fun samples(id: String, constant: Float): FloatArray {
        if (!keys.has(id)) return floatArrayOf(constant)
        val track = keys.getJSONArray(id)
        require(track.length() == 37) { "Dawn channel $id needs 37 samples" }
        return FloatArray(37) { track.f(it) }
    }
    private val horizontal = samples("13", x)
    private val vertical = samples("14", y)
    private val scale = samples("16", 1f)
    private val opacity = samples("18", 1f)
    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val alpha: Int
    private val group = !source.has("kind")

    init {
        if (!group) {
            when (val type = source.getString("kind")) {
                "sh" -> {
                    val vertices = source.getJSONArray("points")
                    for (i in 0 until vertices.length()) {
                        val point = vertices.getJSONArray(i)
                        if (i == 0) path.moveTo(point.f(0), point.f(1)) else path.lineTo(point.f(0), point.f(1))
                    }
                    path.close()
                }
                "rc", "el" -> {
                    val size = source.getJSONArray("size")
                    val w = size.f(0) / 2
                    val h = size.f(1) / 2
                    if (type == "rc") path.addRect(-w, -h, w, h, Path.Direction.CW)
                    else path.addOval(-w, -h, w, h, Path.Direction.CW)
                }
                else -> error("Unsupported Dawn shape $type")
            }
            when (val value = source.get("paint")) {
                is Number -> paint.color = value.toInt()
                is JSONArray -> {
                    val stops = value.getJSONArray(2)
                    paint.shader = LinearGradient(
                        0f, value.f(0), 0f, value.f(1),
                        IntArray(stops.length()) { stops.getJSONArray(it).getLong(1).toInt() },
                        FloatArray(stops.length()) { stops.getJSONArray(it).f(0) },
                        Shader.TileMode.CLAMP
                    )
                }
                else -> error("Unknown Dawn paint $value")
            }
        }
        alpha = paint.alpha
    }

    private fun FloatArray.at(t: Float): Float {
        if (size == 1) return this[0]
        val i = t.toInt().coerceAtMost(35)
        return this[i] + (this[i + 1] - this[i]) * (t - i)
    }

    fun draw(canvas: AndroidCanvas, layers: List<Layer>, t: Float) {
        if (group) return
        canvas.save()
        if (parent > 0) {
            val p = layers[layers.size - parent]
            canvas.translate(p.horizontal.at(t), p.vertical.at(t))
        }
        canvas.translate(horizontal.at(t), vertical.at(t))
        canvas.rotate(angle)
        canvas.scale(scale.at(t), 1f)
        paint.alpha = (alpha * opacity.at(t)).roundToInt()
        canvas.drawPath(path, paint)
        canvas.restore()
    }
}

// Seek on Rive's own render thread so the view cannot drift when scrubbing backwards.
private class DawnView(context: Context) : RiveAnimationView(context) {
    @Volatile var seconds = 0f

    override fun createRenderer() = object : RiveArtboardRenderer(controller = controller) {
        override fun advance(elapsed: Float) {
            this@DawnView.controller.animations.forEach { it.time(seconds) }
            // A zero elapsed step may leave the artboard uncommitted after a seek.
            super.advance(.000001f)
        }
    }
}

@Composable
fun Dawn(player: Player, art: Artwork, time: State<Float>, modifier: Modifier) {
    when (player) {
        Player.Compose -> Canvas(modifier) {
            val canvas = drawContext.canvas.nativeCanvas
            val t = time.value * 36
            canvas.save()
            canvas.scale(size.width / 900f, size.height / 504f)
            for (layer in art.layers) layer.draw(canvas, art.layers, t)
            canvas.restore()
        }
        Player.Compottie -> Image(
            painter = rememberLottiePainter(art.lottie, progress = { time.value }),
            contentDescription = null,
            modifier = modifier
        )
        Player.Rive -> AndroidView(
            factory = { context ->
                DawnView(context).apply {
                    setRiveBytes(art.rive, animationName = "Breathe", autoplay = true)
                    isClickable = false
                }
            },
            modifier = modifier,
            update = { it.seconds = time.value * 6 }
        )
    }
}
