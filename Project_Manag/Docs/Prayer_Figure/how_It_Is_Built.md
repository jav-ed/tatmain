# Prayer figure: how it is built

Blender 5.2.1 LTS without a window, our own Python in `Code/Development/Models/Prayer_Figure/` (every file is under 300 lines). The general Blender way of working is in the `blender` skill; what is here is only what belongs to this figure.

## Make the portrait

From the repository root, choose a fresh directory under Scratch. This CPU render writes the editable scene and a transparent still. The camera check uses the evaluated meshes to catch a hand or sleeve near the edge. Only the kameez may continue below the frame.

```bash
blender -t 4 --background --factory-startup --python-exit-code 1 --python Code/Development/Models/Prayer_Figure/portrait.py -- Scratch/Design/Figure/Takbeer
cwebp -quiet -q 94 -m 6 -resize 180 175 Scratch/Design/Figure/Takbeer/portrait.png -o shared/src/commonMain/composeResources/drawable/prayer_figure.webp
```

Keep the complete camera frame when exporting. The transparent margin separates the hands and cap from the frame. Check the packaged WebP on the menu at phone size in both light and dark themes. Only this small still goes into the app.

The portrait uses the existing takbeer pose with an adjusted elbow direction. The forearm and cuff profiles follow the posed bone axes. The crescent uses the same cotton shader with the badge positioned on the finished chest. Open the saved file to adjust the composition, then carry any lasting change into the script.

## Make the full-body picture again

```bash
# the cloth settles over the takbeer (about a minute), then Cycles draws the views (about a minute each at this size)
blender -b --factory-startup --python-exit-code 1 -P Code/Development/Models/Prayer_Figure/still.py -- OUT_DIR NAME samples=96 size=1152x1536 views=front,three
# Optional crop of the simulated full-body study, with a preview on paper colour
python3 Code/Development/Models/Prayer_Figure/finish.py OUT_DIR/NAME_front.png OUT_DIR/prayer_figure --bust --height 192
```

`still.py` also takes `pose=` (any function of `poses.py`), `frames=`, `friction=body,shalwar` and `cloth.<setting>=value` for a solver setting of the cloth. Progress goes to `OUT_DIR/NAME.log` because Blender's own output is buffered when it is redirected. Then look at the picture on paper colour before it goes into the app, and check it with the offscreen driver in Light and Dark.

## The scripts

| File | What it does |
| --- | --- |
| `dims.py` | Every measurement (the body is 1.72 m, +X is forward, +Y the left, +Z up) and the rest skeleton, plus the sizes of the garments. The one place the pose code and the Blender builders agree on. |
| `engine.py`, `poses.py`, `timeline.py` | The pose engine (numpy only): a pose is a handful of numbers (pelvis, spine, head, feet by the ball of the foot, wrists with the hand direction and the elbow side), two-bone IK that **stops with an error beyond the reach of a limb** instead of stretching. `poses.py` holds the postures, `timeline.py` blends keyed poses with eased steps. |
| `armature.py` | The Blender armature and the writing of an engine pose onto it, bone by bone (no dependency updates). |
| `mesh_tools.py`, `skin_parts.py`, `proxies.py` | Small mesh helpers, the parts that show (head with the tiny nose, hands, feet and lower legs, the cap) and the plain bodies the cloth collides with (never rendered). |
| `garments.py` | The kameez and the shalwar as closed lofted solids, joined by a voxel remesh into one even skin, then cut open at the neck, wrists, hem, ankles, waist and the slits (the legs of the shalwar are parted by an exact Boolean). |
| `cloth_rig.py` | Which vertices follow the body (pins), the solver settings, the colliders, the stepping of frames. |
| `look.py` | Materials (cotton, skin, the crescent), the three area lights, the camera, Cycles settings, the render-only thickness and smoothing of the cloth. |
| `scene.py` | Puts it all in one scene (`build`, `dress_up`, `play`). `still.py` makes a picture, `preview.py` and `sheet.py` make quick Workbench looks of poses (0.7 s a picture), `finish.py` cuts and exports. |

## What is behind the picture

- **The crescent** is painted by the shader from a per-vertex attribute that holds where each vertex was in the rest shape (two circles, one cut out of the other), so it stays on the cloth whatever the cloth does. `look.MOON` is in rest coordinates: in the takbeer the kameez rides up by about 0.2 m, so the crescent is placed at 1.00 m to end up on the chest (a pose with the arms down will show it lower than that).
- **White on cream.** The cotton albedo is 0.8, the lights are weak (the key gives about 2.2 where it hits) and the exposure is +0.45, so the cloth reads as white on the cream paper and still keeps its shading. A figure darker than the paper reads as grey cloth.
- **No floor in the render.** A shadow catcher on a plane made one long dark shadow across the picture; the render keeps a transparent background and `finish.py` adds a soft shadow under the feet to the full-body version only.
- **Cloth at render time.** A thickness of 1.4 mm (Solidify) and two levels of Subdivision are added to the garments for the picture only (`show_viewport` off), so the simulation stays on the light mesh.

## Time and machine

javPc, 12 threads. Building the body and both garments takes a few seconds (a two frame test with a tiny render is 5 s in all), the cloth about 45 to 70 s for 72 frames alone (about 2 minutes when three runs share the machine), Cycles on the CPU about a minute a view at 1152 by 1536 and 96 samples. Two views from start to finish took 3.5 minutes. The GPU (2 GB) is not used.

## Found on the way

- **Solidify with "even thickness" makes long spikes** wherever the cloth folds sharply (a sliver as long as the figure through the head). Keep it off.
- **Cloth mass in Blender is per vertex**, and with our stiffness settings the mesh must be about 2.2 cm (`CLOTH_VOXEL`): 1.6 cm explodes and 1.1 cm crumples.
- **Apply a modifier stack with** `bpy.data.meshes.new_from_object(obj.evaluated_get(depsgraph))`; do not use operators that need a window.
- **A shell slip:** zsh does not split an unquoted variable, so a loop that builds arguments from `$v` passes them as one word. A cloth test that was meant to compare three frictions ran three times with the default and told nothing. Pass arguments as an array or write them out.
- **Never** `pkill -f <pattern>` with a pattern that is also in your own command line: it kills your shell. Use `pgrep -x blender` and the process ids.
