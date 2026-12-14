package com.example.quran.core.design.backdrop

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * One olive branch of the grove scene, in units of the screen: where it grows from, in which direction, how it
 * curves and how it sways. The layout is placed by hand (see OLIVE_BRANCHES) so the picture is designed, not random:
 * branches come in from all four sides, and the movement is the wind leaning each one and a slow sway of its own.
 */
class OliveBranch(
    /** Where the branch grows from, as a share of the width and height. Just outside the screen on purpose. */
    val anchorX: Float,
    val anchorY: Float,
    /** The direction it grows in, in radians on the screen: 0 is to the right, a quarter turn is down. */
    val angle: Float,
    /** Its length as a share of the longer side of the screen. */
    val length: Float,
    /** How far it curves along its length, in radians. */
    val bend: Float,
    /** How strong and how near it is, 0 far and faint to 1 near and clear. */
    val depth: Float,
    val swayRadians: Float,
    val swaySeconds: Float,
    val phase: Float,
) {
    /** The points of the branch along its curve, each with the direction it points in there. Length 1 as the unit. */
    val spine: List<SpinePoint> = buildSpine()

    /** The leaves on the spine, alternating sides, a little different from each other but the same on every run. */
    val leaves: List<Leaf> = buildLeaves()

    private fun buildSpine(): List<SpinePoint> {
        val points = ArrayList<SpinePoint>(SPINE_STEPS + 1)
        var x = 0f
        var y = 0f
        for (step in 0..SPINE_STEPS) {
            val along = step.toFloat() / SPINE_STEPS
            val direction = angle + bend * along + .125f * sin(phase + along * 7f)
            points += SpinePoint(x, y, direction, along)
            x += cos(direction) / SPINE_STEPS
            y += sin(direction) / SPINE_STEPS
        }
        return points
    }

    private fun buildLeaves(): List<Leaf> {
        val random = Random(seed = (anchorX * 1000).toInt() * 31 + (anchorY * 1000).toInt())
        return (FIRST_LEAF_STEP..SPINE_STEPS).map { step ->
            val side = if (step % 2 == 0) 1f else -1f
            val along = step.toFloat() / SPINE_STEPS
            Leaf(
                spineIndex = step,
                side = side,
                // Leaves are longest in the middle of the branch and shrink towards the tip.
                size = (1f - 0.45f * along) * (0.85f + 0.3f * random.nextFloat()),
                spreadRadians = LEAF_SPREAD + 0.56f * (random.nextFloat() - 0.5f),
                flutterPhase = random.nextFloat() * 2 * PI.toFloat(),
                isGold = step % GOLD_EVERY == 0,
            )
        }
    }

    private companion object {
        const val SPINE_STEPS = 24
        const val FIRST_LEAF_STEP = 4
        const val GOLD_EVERY = 5
        const val LEAF_SPREAD = 0.95f
    }
}

class SpinePoint(val x: Float, val y: Float, val direction: Float, val along: Float)

class Leaf(
    val spineIndex: Int,
    /** 1 on one side of the branch, -1 on the other. */
    val side: Float,
    val size: Float,
    /** The angle between the leaf and the branch where it grows, in radians. */
    val spreadRadians: Float,
    val flutterPhase: Float,
    /** A few leaves are drawn in the ornament color instead of the accent color, like light catching them. */
    val isGold: Boolean,
)

/**
 * The wind at a moment: a number between -1 and 1 that swings slowly (a gust period of some 20 seconds, with a
 * second, faster wave on top). Every branch leans with it, so the grove moves as one breeze, not as separate toys.
 */
fun windAt(seconds: Float): Float = 0.65f * sin(seconds * 0.31f) + 0.35f * sin(seconds * 0.77f + 1.1f)

/** How strong the breeze is at a moment, between 0.3 and 1: it comes and goes. */
fun breezeStrengthAt(seconds: Float): Float = 0.65f + 0.35f * sin(seconds * 0.13f + 0.5f)

/**
 * The angle, in radians, that a branch is turned at a moment: its own slow sway, scaled by how strong the breeze is,
 * plus a lean with the wind. Near branches sway and lean more than far ones, which gives depth.
 */
fun swayAt(branch: OliveBranch, seconds: Float): Float {
    val own = sin(seconds * 2 * PI.toFloat() / branch.swaySeconds + branch.phase) * branch.swayRadians
    val lean = windAt(seconds) * branch.swayRadians * 0.8f
    return (own * breezeStrengthAt(seconds) + lean) * (0.5f + 0.5f * branch.depth)
}

/** The extra angle of one leaf: a small quick flutter that grows with the breeze. */
fun flutterAt(leaf: Leaf, seconds: Float): Float =
    sin(seconds * 1.9f + leaf.flutterPhase) * 0.09f * (0.35f + 0.65f * abs(windAt(seconds)))

/** The grove: eight branches from all four sides, two of them far away, small and faint. */
val OLIVE_BRANCHES: List<OliveBranch> = listOf(
    OliveBranch(anchorX = -0.02f, anchorY = -0.02f, angle = 0.95f, length = 0.60f, bend = 0.55f, depth = 1.0f, swayRadians = 0.050f, swaySeconds = 9f, phase = 0.0f),
    OliveBranch(anchorX = 1.02f, anchorY = -0.02f, angle = PI.toFloat() - 0.90f, length = 0.52f, bend = -0.45f, depth = 0.8f, swayRadians = 0.055f, swaySeconds = 11f, phase = 1.7f),
    OliveBranch(anchorX = -0.03f, anchorY = 0.45f, angle = 0.95f, length = 0.34f, bend = -0.86f, depth = 0.6f, swayRadians = 0.060f, swaySeconds = 13f, phase = 3.1f),
    OliveBranch(anchorX = 1.03f, anchorY = 0.64f, angle = PI.toFloat() + 1.27f, length = 0.42f, bend = -0.73f, depth = 0.7f, swayRadians = 0.050f, swaySeconds = 10f, phase = 4.2f),
    OliveBranch(anchorX = 0.05f, anchorY = 1.03f, angle = -1.20f, length = 0.44f, bend = 0.40f, depth = 0.9f, swayRadians = 0.055f, swaySeconds = 8f, phase = 2.4f),
    OliveBranch(anchorX = 0.95f, anchorY = 1.03f, angle = -PI.toFloat() + 1.25f, length = 0.40f, bend = -0.35f, depth = 0.5f, swayRadians = 0.060f, swaySeconds = 12f, phase = 5.0f),
    OliveBranch(anchorX = 0.55f, anchorY = -0.03f, angle = 1.45f, length = 0.28f, bend = 0.30f, depth = 0.25f, swayRadians = 0.070f, swaySeconds = 14f, phase = 0.9f),
    OliveBranch(anchorX = 0.40f, anchorY = 1.03f, angle = -1.65f, length = 0.26f, bend = -0.30f, depth = 0.25f, swayRadians = 0.070f, swaySeconds = 15f, phase = 3.6f),
)
