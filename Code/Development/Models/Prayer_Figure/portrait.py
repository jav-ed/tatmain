"""Make a still portrait in takbeer. The head and hands use the original rig.
The sculpted kameez is tailored to this one pose. Only the full-body model runs the cloth solver.
"""

from pathlib import Path
import math
import sys

import bpy
import bmesh
import numpy as np
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

sys.path.insert(0, str(Path(__file__).resolve().parent))
import armature
import dims
import engine
import look
import mesh_tools as mt
import poses
import scene
import skin_parts

if "--" not in sys.argv or len(sys.argv) != sys.argv.index("--") + 2:
    raise ValueError("Run portrait.py in Blender with -- OUTPUT_DIRECTORY (a new directory)")
out = Path(sys.argv[-1]).resolve()
out.mkdir(parents=True, exist_ok=False)
sc, col = scene.new_scene()
rig = armature.build(col)
skin = look.skin_material()
cloth = look.cotton("White cotton")
parts = [skin_parts.head(col, rig)]
pose = poses.takbeer()
for side in "LR":
    parts += skin_parts.hand(col, rig, side)
    pose["arms"][side]["pole"] = np.array([0.67, 0.33 * dims.SIGN[side], -0.84])
bones = engine.evaluate(pose)
for obj in parts:
    obj.data.materials.append(skin)
cap = skin_parts.cap(col, rig)
cap.data.materials.append(cloth)
# Smooth the cut edge and give it a continuous rolled hem before the pose is evaluated.
for face in cap.data.polygons:
    face.use_smooth = True
cap.modifiers["Thickness"].use_quality_normals = True
cap.modifiers.new("Finish", "SUBSURF").levels = 2
armature.apply(rig, bones)


def finish(bm, name, mat=cloth):
    obj = mt.to_object(name, bm, col)
    obj.data.materials.append(mat)
    smooth = obj.modifiers.new("Soft edge", "SUBSURF")
    smooth.levels = smooth.render_levels = 2
    return obj


def tailor(name, rings, mat=cloth):
    bm = bmesh.new()
    mt.loft(bm, [((0, 0, z), (1, 0, 0), (0, 1, 0), x, y) for z, x, y in rings], n=64)
    return finish(bm, name, mat)


# The mark is placed on the finished chest. Nothing depends on the state of a running cloth simulation.
badge = dict(centre=(0.092, 1.278), outer=0.043, cut=0.035, shift=(0.016, 0.009))
shirt = tailor(
    "Kameez",
    [
        (0.92, 0.133, 0.206),
        (1.01, 0.128, 0.202),
        (1.13, 0.124, 0.198),
        (1.27, 0.124, 0.205),
        (1.335, 0.114, 0.215),
        (1.366, 0.091, 0.215),
        (1.383, 0.08, 0.157),
        (1.403, 0.063, 0.078),
        (1.408, 0.056, 0.053),
    ],
    look.cotton("Chest", moon=badge),
)
look.store_rest(shirt)
tailor(
    "Standing collar",
    [
        (1.375, 0.083, 0.086),
        (1.383, 0.083, 0.086),
        (1.421, 0.076, 0.077),
        (1.426, 0.073, 0.075),
        (1.426, 0.067, 0.067),
        (1.419, 0.066, 0.067),
        (1.391, 0.062, 0.060),
    ],
)
# A raised placket puts the buttons on a seam that follows the front of the kameez.
bm = bmesh.new()
mt.loft(
    bm,
    [
        ((x, 0, z), (1, 0, 0), (0, 1, 0), 0.005, 0.014)
        for x, z in [
            (0.121, 1.161),
            (0.122, 1.164),
            (0.123, 1.203),
            (0.125, 1.253),
            (0.120, 1.303),
            (0.107, 1.35),
            (0.078, 1.39),
            (0.072, 1.399),
        ]
    ],
)
finish(bm, "Placket")
for i, (x, z) in enumerate(((0.100, 1.353), (0.117, 1.303), (0.123, 1.253), (0.124, 1.203))):
    bm = bmesh.new()
    mt.ellipsoid(bm, (x + 0.008, 0, z), (0.004, 0.007, 0.007), u=18, v=12)
    finish(bm, f"Button {i + 1}")


def sleeve(name, start, end, rings, *, folds=True):
    u, v = mt.basis_for(end - start)
    bm = bmesh.new()
    for i, vert in enumerate(mt.loft(bm, [(start + t * (end - start), u, v, r, r) for t, r in rings], n=48)):
        # Gentle taper and folds around the sleeve, blending into a smooth cuff.
        t, r = rings[i // 48]
        a = math.tau * (i % 48) / 48
        if folds:
            fold = 0.0026 * math.sin(7 * a + 4 * t) * math.sin(math.pi * t)
            vert.co += Vector(fold * (u * math.cos(a) + v * math.sin(a)))
    return finish(bm, name)


# Each sleeve profile is (distance along the posed bone as a fraction of its length, radius in metres).
# Extra rings beyond each end round the junction at the elbow.
for side in "LR":
    shoulder = bones[f"upper_arm.{side}"]["head"]
    elbow = bones[f"forearm.{side}"]["head"]
    wrist = bones[f"hand.{side}"]["head"]
    sleeve(
        "Upper sleeve." + side,
        shoulder,
        elbow,
        [(-0.20, 0.016), (-0.13, 0.062), (-0.04, 0.076), (0.22, 0.078), (0.54, 0.075), (0.9, 0.074), (1.06, 0.067), (1.20, 0.026)],
    )
    sleeve(
        "Lower sleeve." + side,
        elbow,
        wrist,
        [
            (-0.275, 0.012),
            (-0.262, 0.042),
            (-0.18, 0.064),
            (0.06, 0.080),
            (0.22, 0.072),
            (0.40, 0.070),
            (0.48, 0.063),
            (0.54, 0.069),
            (0.62, 0.065),
            (0.68, 0.057),
            (0.74, 0.062),
            (0.80, 0.054),
            (0.84, 0.043),
            (0.87, 0.037),
        ],
    )
    sleeve(
        "Cuff." + side,
        elbow,
        wrist,
        [
            (0.79, 0.042),
            (0.79, 0.048),
            (0.81, 0.048),
            (0.91, 0.044),
            (0.925, 0.043),
            (0.94, 0.045),
            (0.97, 0.042),
            (0.97, 0.037),
            (0.96, 0.034),
            (0.87, 0.032),
        ],
        folds=False,
    )
    # A wrist runs into the sleeve even where the angle of the palm differs from that of the forearm.
    bm = bmesh.new()
    mt.capsule(bm, wrist, (elbow - wrist) * 0.26 + wrist, 0.026, 0.031)
    finish(bm, "Wrist." + side, skin)
look.lights(target=(0, 0, 1.43))
look.render_settings(sc, (720, 700), 40)
sc.render.threads_mode = "FIXED"
sc.render.threads = 4
sc.view_settings.exposure = -0.04
cam = look.camera(sc, (0.24, 0, 1.414), 0.825, -5, 2)
bpy.context.view_layer.update()
deps = bpy.context.evaluated_depsgraph_get()
for obj in col.objects:
    if obj.type != "MESH":
        continue
    posed = obj.evaluated_get(deps)
    bounds = [world_to_camera_view(sc, cam, posed.matrix_world @ v.co) for v in posed.data.vertices]
    coords = np.array([v[:2] for v in bounds])
    if not np.isfinite(coords).all():
        raise ValueError(f"{obj.name}: invalid projected position")
    if coords[:, 0].min() < 0.025 or coords[:, 0].max() > 0.975 or coords[:, 1].max() > 0.96:
        raise ValueError(f"{obj.name} too close to the camera edge: {coords.min(axis=0)}, {coords.max(axis=0)}")
    if obj != shirt and coords[:, 1].min() < 0:
        raise ValueError(f"Only the kameez can meet the lower edge: {obj.name}")
    print("Frame", obj.name, coords.min(axis=0), coords.max(axis=0))
sc.render.filepath = "//portrait.png"
bpy.ops.wm.save_as_mainfile(filepath=str(out / "portrait.blend"), relative_remap=False)
bpy.ops.render.render(write_still=True)
