"""
Quick looks at the figure in Workbench (a fraction of a second a picture): `blender -b --factory-startup -P preview.py -- OUT_DIR pose1 pose2 ...`
Each named pose of poses.py is drawn from the front, the side and a three-quarter view, side by side in one PNG per pose.
"""
import sys

import bpy
import numpy as np
from mathutils import Vector

sys.path.insert(0, __file__.rsplit("/", 1)[0])
import armature
import engine
import poses
import scene

SKIN = (0.82, 0.55, 0.40, 1)
CLAY = (0.86, 0.85, 0.82, 1)
VIEWS = {"front": (1, 0, 0.08), "side": (0, -1, 0.08), "three": (0.75, -0.65, 0.22)}


def colour(obj, rgba):
    obj.color = rgba


def build_body(col):
    arm, parts, body = scene.build_body(col)
    for o in parts:
        colour(o, SKIN)
    for o in body:
        colour(o, CLAY)
    return arm, parts, body


def setup_render(sc, size, scale, centre):
    sc.render.engine = "BLENDER_WORKBENCH"
    sc.render.resolution_x, sc.render.resolution_y = size
    sc.render.film_transparent = False
    sh = sc.display.shading
    sh.light, sh.color_type, sh.show_cavity, sh.cavity_type = "STUDIO", "OBJECT", True, "BOTH"
    sh.background_type, sh.background_color = "VIEWPORT", (0.96, 0.95, 0.92)
    sc.world = bpy.data.worlds.new("w")
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    cam.data.type, cam.data.ortho_scale = "ORTHO", scale
    bpy.context.scene.collection.objects.link(cam)
    sc.camera = cam
    return cam


def frame_of(objects):
    """The centre and the largest extent of everything drawn, from the evaluated meshes."""
    depsgraph = bpy.context.evaluated_depsgraph_get()
    pts = []
    for o in objects:
        if o.hide_viewport:
            continue
        ev = o.evaluated_get(depsgraph)
        mesh = ev.to_mesh()
        pts += [(o.matrix_world @ v.co)[:] for v in mesh.vertices]
        ev.to_mesh_clear()
    a = np.array(pts)
    lo, hi = a.min(axis=0), a.max(axis=0)
    return (lo + hi) / 2, float((hi - lo).max())


def aim(cam, centre, direction):
    d = Vector(direction).normalized()
    cam.location = Vector(centre) + d * 8
    cam.rotation_euler = (-d).to_track_quat("-Z", "Y").to_euler()


def report_floor(name, objects):
    """The lowest point of every part that reaches below 6 cm, so contacts with the floor are measured."""
    depsgraph = bpy.context.evaluated_depsgraph_get()
    lows = {}
    for o in objects:
        mesh = o.evaluated_get(depsgraph).to_mesh()
        z = min((o.matrix_world @ v.co).z for v in mesh.vertices)
        o.evaluated_get(depsgraph).to_mesh_clear()
        if z < 0.06 or o.name in ("Head", "Hand.L", "Foot.L"):
            lows[o.name] = round(z, 3)
    print("FLOOR", name, lows)


def main():
    out = sys.argv[sys.argv.index("--") + 1:]
    out_dir, names = out[0], out[1:]
    sc, col = scene.new_scene()
    arm, parts, body = build_body(col)
    cam = setup_render(sc, (480, 480), 2.1, (0, 0, 0.9))
    for name in names:
        pose = getattr(poses, name)()
        armature.apply(arm, engine.evaluate(pose))
        bpy.context.view_layer.update()
        report_floor(name, parts + body)
        centre, extent = frame_of(parts + body)
        cam.data.ortho_scale = extent * 1.18
        for view, dirn in VIEWS.items():
            aim(cam, centre, dirn)
            sc.render.filepath = f"{out_dir}/{name}_{view}.png"
            bpy.ops.render.render(write_still=True)
    print("PREVIEW DONE", names)


if __name__ == "__main__":
    main()
