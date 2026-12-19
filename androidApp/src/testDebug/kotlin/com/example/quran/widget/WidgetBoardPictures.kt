package com.example.quran.widget

import android.app.Application
import com.example.quran.core.data.QuranRepository
import com.example.quran.widget.design.drawing.WidgetDrawing
import com.example.quran.widget.design.pickerFace
import com.example.quran.widget.design.sampleData
import kotlinx.coroutines.runBlocking
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.ViewGroup
import android.widget.ScrollView
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.time.Duration

// Not a test: a picture maker. It draws WidgetBoardActivity (the debug board of every widget face) on the JVM with Robolectric's real drawing,
// so the faces can be seen without an emulator or a phone. Code/Development/Widgets/widget_pictures.py runs it and builds the page that shows the pictures;
// a plain test run skips it, because it draws only when it is given a folder (widgetBoard.out).
// The plain Application keeps QuranApplication's start-up out: the board draws fixed samples and reads no store.
// The picture is copied from the window as Android's hardware renderer draws it (robolectric.pixelCopyRenderMode=hardware, set by the Gradle task), because
// only that renderer clips the widget's rounded corners. The window is a Pixel's width and tall enough for the longest board, so nothing scrolls away.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w411dp-h2400dp-xxhdpi")
class WidgetBoardPictures {

    @Test
    fun drawBoard() {
        val out = System.getProperty("widgetBoard.out")
        assumeTrue("The widget board is drawn only on request, by widget_pictures.py (widgetBoard.out is not set)", !out.isNullOrBlank())
        val folder = File(checkNotNull(out)).apply { mkdirs() }
        val themes = listProperty("widgetBoard.themes")
        val scales = listProperty("widgetBoard.scales")
        val parts = listProperty("widgetBoard.parts")
        if ("picker" in parts) drawPicker(folder)
        for (theme in themes) for (scale in scales) for (part in parts - "picker") {
            val file = File(folder, "board_${theme}_${scale}_$part.png")
            drawOne(theme, scale.toFloat(), part, file)
            println("widget board: $file")
        }
    }

    // The packaged previews use the same sample day in every build.
    private fun drawPicker(folder: File) = runBlocking {
        val drawing = WidgetDrawing(RuntimeEnvironment.getApplication())
        val sample = sampleData(QuranRepository().loadMetadata(), now = 1797678000L)
        for (kind in WidgetKind.entries) {
            val face = drawing.pickerFace(kind, sample)
            val file = File(folder, "widget_preview_${kind.name.lowercase()}.webp")
            file.outputStream().use {
                check(face.bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 92, it)) { "Could not write $file" }
            }
        }
    }

    private fun drawOne(theme: String, scale: Float, part: String, file: File) {
        ShadowLog.clear()
        val intent = Intent(RuntimeEnvironment.getApplication(), WidgetBoardActivity::class.java)
            .putExtra("theme", theme).putExtra("scale", scale).putExtra("part", part)
        val controller = Robolectric.buildActivity(WidgetBoardActivity::class.java, intent).setup()
        waitUntilDrawn(theme, scale, part)
        val activity = controller.get()
        val board = (activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as ScrollView).getChildAt(0)
        val window = Bitmap.createBitmap(activity.window.decorView.width, activity.window.decorView.height, Bitmap.Config.ARGB_8888)
        var result = -1
        PixelCopy.request(activity.window, window, { result = it }, Handler(Looper.getMainLooper()))
        shadowOf(Looper.getMainLooper()).idle()
        check(result == PixelCopy.SUCCESS) { "PixelCopy of the widget board failed with result $result for $theme at $scale, part $part" }
        check(board.height <= window.height) { "The board for $theme at $scale, part $part, is ${board.height} px tall and the window only ${window.height} px: make the window taller in @Config" }
        val picture = Bitmap.createBitmap(window, 0, 0, window.width, board.height)
        file.outputStream().use { stream -> check(picture.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "Could not write $file" } }
        controller.pause().stop().destroy()
    }

    // Glance composes off the main thread and the board finishes on it, so the main looper is turned until the board logs "drawn".
    private fun waitUntilDrawn(theme: String, scale: Float, part: String) {
        val main = shadowOf(Looper.getMainLooper())
        repeat(400) {
            if (ShadowLog.getLogsForTag(WIDGET_BOARD_TAG).any { it.msg.startsWith("drawn") }) return
            main.idleFor(Duration.ofMillis(10))
            Thread.sleep(10)
        }
        error("The widget board for $theme at $scale, part $part, was not drawn within 8 s; its log: ${ShadowLog.getLogsForTag(WIDGET_BOARD_TAG).map { it.msg }}")
    }

    private fun listProperty(name: String): List<String> =
        checkNotNull(System.getProperty(name)) { "$name is not set; widget_pictures.py passes it" }.split(",").map(String::trim).filter(String::isNotEmpty)

    private companion object {
        const val WIDGET_BOARD_TAG = "WidgetBoard"
    }
}
