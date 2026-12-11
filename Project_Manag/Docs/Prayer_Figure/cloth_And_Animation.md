# Prayer figure: the cloth and the animation of the prayer

The owner asked on 2026-10-12 for the two fard rak'ahs of Fajr as an animation of the figure, and said later that we decide how it is used inshallah (the prayer times page is one idea, several people praying another). On the same day, seeing the cloth problem below, the owner said: **write it down and move on.** So the animation is parked, with everything that was learned, so the next try does not start from zero.

## What is built for the animation

- The **pose engine** and the postures: standing, takbeer, qiyam (the hands folded), ruku, sujud (forehead, nose, palms, knees and toes touch the floor, measured), the sitting between the prostrations and the last sitting (`iftirash`, the left foot flat and the right one upright), and the rest pose. Each was drawn from three sides and checked.
- The **timeline** that blends keyed poses with eased steps, and the path from a timeline to the armature to the cloth, frame by frame (`scene.play`), which works.
- The garments as cloth with pins, colliders and a stable solver setting (below).

Missing: the **in-between poses** (the way down to ruku and sujud, the rise from them and from the sitting), the keys of the whole prayer, and cloth that survives the floor.

## What the cloth taught us (all measured on 2026-10-12)

| Finding | What to do |
| --- | --- |
| Blender's cloth mass is per vertex, and with our stiffness the mesh must be about 2.2 cm. At 1.6 cm it explodes, at 1.1 cm it crumples. | `dims.CLOTH_VOXEL = 0.022`. Both garments are about 7,000 vertices and settle at about 0.7 s a frame. |
| A sleeve collapses on itself without help. | Pin the cuffs to the forearm and hand bones. |
| The kameez sinks into the shalwar. | The shalwar is a collider for the kameez. |
| Cloth that collides with itself jitters at the cuffs and the hem. | Self-collision is off. Sitting and prostration may need it, not tried. |
| When the yoke of the kameez is tied to the upper arms, the shoulders flare out like a coat hanger when the arms rise. | The yoke follows the torso bones only, the top of each sleeve follows its upper arm. |
| Solidify with even thickness makes long spikes at sharp folds. | Off (see [How it is built](how_It_Is_Built.md)). |

## The problem that parked it

**When the arms rise from hanging to the takbeer, the kameez rides up.** Its hem is designed at 0.60 m and stays at 0.61 to 0.64 m while the figure stands with the arms down. In the takbeer it ends at 0.79 to 0.83 m, the cloth gathers in horizontal folds across the chest and the kameez looks like a short jacket. For the still picture this was good enough (the crescent was moved in the rest shape so it ends up on the chest). For a whole prayer it is not: the folds would have to survive a bow, two prostrations and a sitting, and the first bend would show the same fault again.

Where it probably comes from (reasoned, not proven): each sleeve is one skin with the body, the cuff is pinned to the forearm and moves 0.7 m up, so the sleeve pulls the cloth beside the armpit with it, and the friction of the colliders (12 on the body, 6 on the shalwar) keeps the pulled cloth from sliding back down.

## What was not tried

1. **Less friction.** The test was made and **did not run**: three runs with other frictions all used the default because of a shell slip (see the notes), so nothing is known yet. This is the cheapest next step (`still.py friction=2,1`).
2. Sleeves **sewn on at the shoulder** as separate pieces, pinned only at the cuff and the shoulder line, so the body is not pulled when the arm moves.
3. A **longer kameez** in the rest shape so that it ends where we want after the ride-up, if the ride-up cannot be removed.
4. Starting the cloth already in the pose (it is built around the rest pose and falls into the takbeer).
5. **No cloth for the animation.** Skin the garments to the armature like the body, with a few helper bones for the hem and the legs of the shalwar, and keep the cloth simulation for stills only. A clay-like look may even suit a small animation better than real folds. Untested.

## The plan of the prayer (names of postures only)

Standing with the takbeer, qiyam, ruku, rising to stand, sujud, the sitting between, the second sujud, rising to the second rak'ah, qiyam, ruku, rising, sujud, the sitting, the second sujud, the last sitting, and the salam to the right and to the left (the head turns). About a minute at a calm pace. The recitation is not shown and not typed: the animation is a body only.

**For the owner to decide when the animation is taken up** ([to decide](../../Live_Working/Owner_Checks/to_Decide.md)): which last sitting is shown (the schools differ: `iftirash` or `tawarruk`), where the hands are after the ruku (also differs), and whether the prayer is one figure or several people side by side (and then the dresses, [the figure](linker_Prayer_Figure.md) is white for now).
