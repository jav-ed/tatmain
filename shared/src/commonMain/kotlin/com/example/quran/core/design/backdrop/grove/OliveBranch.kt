package com.example.quran.core.design.backdrop.grove

import com.example.quran.core.design.motion.canvas.Lcg
import kotlin.math.PI

/** A leaf at a node: [side] is -1 or 1 across the twig and 0 for the one at its tip. */
internal class OliveLeaf(val side: Int, val spread: Float, val size: Float, val phase: Float, val tint: Float, val showsUnderside: Boolean)

/** One step of a stem or a twig: how far it turns there (radians), its leaves, the olive that hangs there ([fruit], its ripeness from 0 to 1) and the twigs that begin there. */
internal class OliveNode(val turn: Float, val leaves: List<OliveLeaf>, val fruit: Float?, val twigs: List<OliveTwig>)

/** A twig: the [side] it leaves its stem at, the angle between them, and its length as a share of the page. */
internal class OliveTwig(val side: Int, val spread: Float, val length: Float, val nodes: List<OliveNode>)

/**
 * One olive branch. [x] and [y] say where it grows from as shares of the page, just outside of it on purpose, [angle] the direction it grows in (0 is right, a quarter turn is down), [length] and [leaf]
 * are shares of the page's length and [bend] how far it curves along its way. [depth] is 0 far away, soft and pale, and 1 near and clear. The branches are placed by hand ([OLIVE_BRANCHES]); the
 * [seed] only gives their leaves the small differences of a real one, the same on every phone.
 */
internal class OliveBranch(
    seed: Long, val x: Float, val y: Float, val angle: Float, val length: Float, bend: Float, steps: Int, val leaf: Float, val depth: Float, fruit: Float,
) {
    val isFar = depth < .3f
    val stem: List<OliveNode> = grow(seed, bend, steps, fruit)

    private fun grow(seed: Long, bend: Float, steps: Int, fruit: Float): List<OliveNode> {
        val chance = Lcg(seed * 9973 + 17)
        repeat(2) { chance.next() }
        val turns = List(steps + 1) { if (it == 0) 0f else bend / steps + .05f * (chance.next() - .5f) }
        return turns.mapIndexed { i, turn ->
            if (i < 2) return@mapIndexed OliveNode(turn, emptyList(), null, emptyList())
            val along = i.toFloat() / steps
            val twigs = if (i < steps && i % 3 == 0) listOf(twig(chance, along, fruit)) else emptyList()
            OliveNode(turn, leaves(chance, along, last = i == steps), if (i < steps - 1) olive(chance, fruit) else null, twigs)
        }
    }

    private fun twig(chance: Lcg, along: Float, fruit: Float): OliveTwig {
        val side = if (chance.next() < .5f) -1 else 1
        val steps = 4 + (chance.next() * 3).toInt()
        val spread = .55f + .35f * chance.next()
        val length = length * (.34f - .13f * along) * (.85f + .3f * chance.next())
        return OliveTwig(side, spread, length, List(steps + 1) { j ->
            val turn = if (j == 0) 0f else -side * .10f + .10f * (chance.next() - .5f)
            OliveNode(turn, leaves(chance, j.toFloat() / steps, last = j == steps), if (j in 1 until steps) olive(chance, fruit) else null, emptyList())
        })
    }

    // Olive leaves stand in pairs across the twig, with one missing here and there, and three close together at the tip. They grow smaller towards it.
    private fun leaves(chance: Lcg, along: Float, last: Boolean): List<OliveLeaf> = (if (last) listOf(-1, 1, 0) else listOf(-1, 1)).mapNotNull { side ->
        if (!last && chance.next() < .12f) return@mapNotNull null
        val spread = if (side == 0) .1f * (chance.next() - .5f) else (.62f + .5f * chance.next()) * if (last) .5f else 1f
        OliveLeaf(side, spread, (.82f + .36f * chance.next()) * (1f - .28f * along), chance.next() * 2f * PI.toFloat(), chance.next(), chance.next() < .24f)
    }

    private fun olive(chance: Lcg, share: Float): Float? = if (chance.next() < share) chance.next() else null
}

/** The grove, far branches first: one comes in from the upper right and one from the lower left, and the middle of the page, where the words stand, holds only the soft far ones. */
internal val OLIVE_BRANCHES: List<OliveBranch> = listOf(
    OliveBranch(11, x = 1.05f, y = -.015f, angle = 2.46f, length = .50f, bend = .42f, steps = 13, leaf = .064f, depth = .12f, fruit = 0f),
    OliveBranch(23, x = -.07f, y = .33f, angle = .30f, length = .31f, bend = .85f, steps = 9, leaf = .058f, depth = .10f, fruit = 0f),
    OliveBranch(37, x = 1.07f, y = .66f, angle = 3.62f, length = .33f, bend = -.75f, steps = 10, leaf = .060f, depth = .16f, fruit = 0f),
    OliveBranch(44, x = .62f, y = 1.05f, angle = -1.05f, length = .24f, bend = -.5f, steps = 8, leaf = .058f, depth = .13f, fruit = 0f),
    OliveBranch(5, x = 1.05f, y = .035f, angle = 2.70f, length = .43f, bend = -.86f, steps = 13, leaf = .048f, depth = 1f, fruit = .24f),
    OliveBranch(71, x = -.06f, y = -.03f, angle = .75f, length = .19f, bend = .55f, steps = 7, leaf = .040f, depth = .6f, fruit = .14f),
    OliveBranch(91, x = -.06f, y = .965f, angle = -1.12f, length = .40f, bend = .80f, steps = 12, leaf = .050f, depth = .95f, fruit = .24f),
)
