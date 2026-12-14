package com.example.quran.offscreen.checks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.quran.offscreen.tapTarget
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.Locale

/**
 * `scrubbench: Go to an ayah | 8 | 64 | 14 | 20 | 6` times a finger that drags a seek bar and says what each move costs. The values: the element, how far from its left the finger comes down (dp), how
 * high above the bar it goes first (dp, 0 to stay on the bar), how far each move goes sideways (dp), how many moves a sweep has and how many sweeps there are. The sweeps go to and fro, so the finger
 * never stands at the end of the bar, where nothing changes. Each move is sent and the app is waited for until it is idle, with the frame drawn: what is timed is what a move costs the main thread of the
 * app from the finger to the drawn frame (the cost of the test host is in it, the same for every run). The first sweep is the cold one (the code is not compiled yet); the others are what counts.
 * It says the time of a move, the memory allocated for each move, the collections of the garbage collector, and where the thread was ([StackSampler]). The numbers are those of this machine's JVM and
 * are meant for comparing one version of the code with another, never for a promise about a phone.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.scrubBench(value: String) {
    val usage = "scrubbench takes an element and five numbers, as in 'scrubbench: Go to an ayah | 8 | 64 | 14 | 20 | 6', got '$value'"
    val parts = value.split(" | ").also { require(it.size == 6) { usage } }
    val numbers = parts.drop(1).map { checkNotNull(it.toFloatOrNull()) { usage } }
    val (fromLeft, lift, move) = numbers
    val movesPerSweep = numbers[3].toInt()
    val sweeps = numbers[4].toInt()
    require(movesPerSweep >= 1 && sweeps >= 2) { "scrubbench needs a move at least in a sweep and two sweeps at least (the first is the cold one): $usage" }
    // The dp become pixels with the density of the run, outside the touch scope: the scope of a finger counts 1 pixel to the dp (see `fingerdown` in OffscreenSteps.kt).
    val moveX = with(density) { move.dp.toPx() }
    val liftSteps = 8
    val liftEach = with(density) { lift.dp.toPx() } / liftSteps
    val left = with(density) { fromLeft.dp.toPx() }
    tapTarget(parts[0]).performTouchInput { down(Offset(left, centerY)) }
    waitForIdle()
    // Up to the height first, in small steps that are not timed; a finger on the bar stays on it.
    if (lift != 0f) {
        repeat(liftSteps) { onRoot().performTouchInput { moveBy(Offset(0f, -liftEach)) } }
        waitForIdle()
    }

    val collections = ManagementFactory.getGarbageCollectorMXBeans()
    val sweepTimes = List(sweeps) { DoubleArray(movesPerSweep) }
    var allocatedBefore = 0L
    var collectionsBefore = 0L
    var sampler: StackSampler? = null
    for (sweep in 0 until sweeps) {
        // What is measured starts with the second sweep: the first has the code cold.
        if (sweep == 1) {
            allocatedBefore = allocatedBytes()
            collectionsBefore = collections.sumOf { it.collectionCount }
            sampler = StackSampler().also { it.start() }
        }
        val direction = if (sweep % 2 == 0) 1f else -1f
        for (index in 0 until movesPerSweep) {
            val started = System.nanoTime()
            onRoot().performTouchInput { moveBy(Offset(direction * moveX, 0f)) }
            waitForIdle()
            sweepTimes[sweep][index] = (System.nanoTime() - started) / NANOS_PER_MILLI
        }
    }
    val watching = checkNotNull(sampler)
    val profile = watching.stop()
    val allocated = allocatedBytes() - allocatedBefore
    val collected = collections.sumOf { it.collectionCount } - collectionsBefore
    onRoot().performTouchInput { up() }

    val warm = sweepTimes.drop(1).flatMap { it.toList() }
    println("scrubbench '${parts[0]}' lift $lift dp, $move dp a move, $movesPerSweep moves a sweep, $sweeps sweeps")
    println("  cold sweep:  ${describe(sweepTimes[0].toList())}")
    println("  warm sweeps: ${describe(warm)}")
    println("  per warm sweep, mean ms: ${sweepTimes.drop(1).joinToString { "%.2f".format(Locale.ROOT, it.average()) }}")
    // The drawing is the CPU's here and the GPU's on a phone: what is left of a move without it is the work the main thread of a phone has too (composing, measuring, shaping text, our own code).
    println("  a move without the drawing into Skia: about ${"%.2f".format(Locale.ROOT, warm.average() * (1 - watching.drawingShare))} ms (drawing is ${"%.1f".format(Locale.ROOT, 100 * watching.drawingShare)} % of the samples)")
    println("  allocated per move: ${"%.1f".format(Locale.ROOT, allocated / 1024.0 / warm.size)} KB, garbage collections in the warm sweeps: $collected")
    println(profile)
}

private fun describe(times: List<Double>): String {
    val sorted = times.sorted()
    fun at(share: Double) = sorted[((sorted.size - 1) * share).toInt()]
    return "mean ${"%.2f".format(Locale.ROOT, times.average())}, p50 ${"%.2f".format(Locale.ROOT, at(0.5))}, p90 ${"%.2f".format(Locale.ROOT, at(0.9))}, p99 ${"%.2f".format(Locale.ROOT, at(0.99))}, max ${"%.2f".format(Locale.ROOT, sorted.last())} ms"
}

// What the threads of this JVM have allocated so far, the ones that are gone not counted.
private fun allocatedBytes(): Long {
    val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
    return threads.getThreadAllocatedBytes(threads.allThreadIds).filter { it >= 0 }.sum()
}

private const val NANOS_PER_MILLI = 1_000_000.0
