package com.example.quran.offscreen.checks

import java.util.Locale

/**
 * A profile of one thread without a profiler: every millisecond it takes the stack of the thread it watches and counts where the thread was, by the deepest frame that belongs to a part we know
 * ([PARTS]: our own code, composition, layout, drawing, the shaping of text, Skia, the test host), and which method it stood in. It samples at safepoints, so a short method is seen less than it ran:
 * read the shares as a direction (text is a third of the move, composition a tenth) and not as exact times. The numbers of a bench in [scrubBench] come from the clock, not from here.
 *
 * The test host draws the window on the CPU (the drawing into Skia is most of every move there, and on a phone it is the GPU's work on another thread), so the second half of the report leaves it out:
 * where the thread was and in which methods when it was *not* drawing, which is the work the main thread of a phone has too, and [ourFrames], the deepest frame of our own code on the stack at those moments.
 */
internal class StackSampler(private val watched: Thread = eventThread()) {
    private val where = HashMap<String, Int>()
    private val methods = HashMap<String, Int>()
    private val methodsOutside = HashMap<String, Int>()
    private val ourFrames = HashMap<String, Int>()
    private var samples = 0
    private var outside = 0

    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        running = true
        thread = Thread({
            while (running) {
                val stack = watched.stackTrace
                if (stack.isNotEmpty()) record(stack)
                Thread.sleep(1)
            }
        }, "stack-sampler").apply { isDaemon = true; start() }
    }

    private fun record(stack: Array<StackTraceElement>) {
        samples++
        val part = stack.firstNotNullOfOrNull { frame -> PARTS.firstOrNull { (_, prefixes) -> prefixes.any { frame.className.startsWith(it) } }?.first } ?: "other (${stack[0].className.substringBeforeLast('.')})"
        where.merge(part, 1, Int::plus)
        val method = "${stack[0].className.substringAfterLast('.')}.${stack[0].methodName}"
        methods.merge(method, 1, Int::plus)
        if (part == SKIA) return
        outside++
        methodsOutside.merge(method, 1, Int::plus)
        // The class without its lambda suffix (`PlayerAyahLensKt$PlayerAyahLens$1` is `PlayerAyahLensKt`), so the lambdas of one file count together.
        stack.firstOrNull { it.className.startsWith(OURS) }?.let { ourFrames.merge(it.className.removePrefix(OURS).substringBefore('$'), 1, Int::plus) }
    }

    /** The share, 0 to 1, of the samples in which the thread was in Skia drawing: only valid after [stop]. */
    val drawingShare: Double get() = if (samples == 0) 0.0 else (where[SKIA] ?: 0).toDouble() / samples

    /** Stops the sampling and says where the thread was, the most often first. */
    fun stop(top: Int = 10): String {
        running = false
        thread?.join()
        fun share(count: Int, of: Int) = "%5.1f %%".format(Locale.ROOT, 100.0 * count / of)
        fun lines(counts: Map<String, Int>, of: Int) = counts.entries.sortedByDescending { it.value }.take(top).joinToString("\n") { "  ${share(it.value, of)}  ${it.key}" }
        return buildString {
            appendLine("Where the thread was ($samples samples):")
            appendLine(lines(where, samples))
            appendLine("Not drawing ($outside samples), in which method:")
            appendLine(lines(methodsOutside, outside))
            appendLine("Not drawing, the deepest frame of our own code (com.example.quran.):")
            appendLine(lines(ourFrames, outside))
        }
    }

    private companion object {
        const val SKIA = "Skia (drawing, native)"
        const val OURS = "com.example.quran."

        // The test host runs the app on the event thread of AWT (the thread of the test waits for it, 99 % of the samples of that thread are `Object.wait`), so that is the thread to watch.
        fun eventThread(): Thread = checkNotNull(Thread.getAllStackTraces().keys.firstOrNull { it.name.startsWith("AWT-EventQueue") }) { "The test host runs the app on the AWT event thread, and none is running" }

        // The first part whose prefix matches the frame nearest to the top of the stack names where the thread was; the order matters only between prefixes of the same frame (a text layout is a Skia call too).
        val PARTS = listOf(
            "text shaping and layout" to listOf("org.jetbrains.skia.paragraph", "androidx.compose.ui.text", "androidx.compose.foundation.text"),
            SKIA to listOf("org.jetbrains.skia", "org.jetbrains.skiko"),
            "composition" to listOf("androidx.compose.runtime"),
            "measure and layout" to listOf("androidx.compose.ui.node", "androidx.compose.ui.layout", "androidx.compose.foundation.layout"),
            "drawing (Compose)" to listOf("androidx.compose.ui.graphics", "androidx.compose.ui.draw", "androidx.compose.foundation.Canvas"),
            "animation" to listOf("androidx.compose.animation"),
            "test host" to listOf("androidx.compose.ui.test", "kotlinx.coroutines.test", "androidx.compose.ui.platform", "androidx.compose.ui.scene"),
            "our code" to listOf(OURS),
        )
    }
}
