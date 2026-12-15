"""
The figure as one Blender scene: the body, the cap, both garments with their cloth, their materials, and the stepping of the cloth through a timeline.
Pictures (preview.py, still.py) and the prayer animation are all made from this. Blender only.
"""
import time
from types import SimpleNamespace

import bpy

import armature
import cloth_rig
import engine
import garments
import look
import proxies
import skin_parts

FPS = 24


def new_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene
    col = bpy.data.collections.new("Figure")
    sc.collection.children.link(col)
    sc.render.fps = FPS
    return sc, col


def build_body(col):
    """The armature, the parts of the body that show and the low colliders for the cloth (which show nowhere in a render)."""
    arm = armature.build(col)
    parts = [skin_parts.head(col, arm), skin_parts.foot(col, arm, "L"), skin_parts.foot(col, arm, "R")]
    for s in "LR":
        parts += skin_parts.hand(col, arm, s)
    body = [proxies.trunk(col, arm)] + proxies.limbs(col, arm)
    for o in body:
        if o.name.split(".")[1] in ("head", "hand", "foot"):        # the skin parts show in their place; these are only for the cloth
            o.hide_viewport = o.hide_render = True
    return arm, parts, body


def dress(col, arm, body, cloth=None, friction=(12.0, 6.0)):
    """The cap and the two garments with their cloth. The kameez drapes over the shalwar, so the shalwar is solid for it. `cloth` overrides solver settings by name.
    `friction` is how much cloth sticks to the body and how much the kameez sticks to the shalwar."""
    cap = skin_parts.cap(col, arm)
    cloth_rig.make_colliders(body, friction[0])
    kameez, shalwar = garments.kameez(col), garments.shalwar(col)
    look.store_rest(kameez)
    cloth_rig.pin_kameez(kameez)
    cloth_rig.pin_shalwar(shalwar)
    for g in (kameez, shalwar):
        cloth_rig.make_cloth(g, arm, col, cloth or {})
    shalwar.modifiers.new("Collision", "COLLISION")
    shalwar.collision.thickness_outer = 0.004
    shalwar.collision.cloth_friction = friction[1]
    return cap, kameez, shalwar


def build(cloth=None, friction=(12.0, 6.0)):
    """The whole figure. Returns (scene, figure) where figure holds the armature, the skin parts, the colliders, the cap and the garments."""
    sc, col = new_scene()
    arm, parts, body = build_body(col)
    cap, kameez, shalwar = dress(col, arm, body, cloth, friction)
    return sc, SimpleNamespace(collection=col, arm=arm, parts=parts, body=body, cap=cap, kameez=kameez, shalwar=shalwar)


def dress_up(fig, even=False, smooth=True):
    """Materials for the final pictures, and the cloth given its thickness and its smooth finish (they work at render time only, the simulation stays light)."""
    skin = look.skin_material()
    for o in fig.parts:
        o.data.materials.append(skin)
    cotton = look.cotton("Cotton")
    fig.cap.data.materials.append(cotton)
    fig.shalwar.data.materials.append(cotton)
    fig.kameez.data.materials.append(look.cotton("Kameez", moon=look.MOON))
    for g in (fig.kameez, fig.shalwar):
        look.finish_cloth(g, even, smooth)


def lowest(fig):
    """The lowest point of each garment in the current frame, in metres (the hem of the kameez and the cuffs of the shalwar)."""
    depsgraph = bpy.context.evaluated_depsgraph_get()
    out = []
    for g in (fig.kameez, fig.shalwar):
        mesh = g.evaluated_get(depsgraph).to_mesh()
        out.append(round(min(v.co.z for v in mesh.vertices), 3))
        g.evaluated_get(depsgraph).to_mesh_clear()
    return out


def play(sc, fig, timeline, frames, say=print, every=12, after_frame=None):
    """Run the cloth from the first frame to `frames`, one frame at a time, the body following the timeline. `after_frame(frame)` is called after each frame."""
    sc.frame_start, sc.frame_end = 1, frames
    sc.frame_set(1)
    armature.apply(fig.arm, engine.evaluate(timeline.at(0.0)))
    t0 = time.time()
    for frame in range(1, frames + 1):
        armature.apply(fig.arm, engine.evaluate(timeline.at((frame - 1) / FPS)))
        cloth_rig.step_to(sc, frame)
        bpy.context.view_layer.update()
        if frame % every == 0 or frame == frames:
            say(f"frame {frame}/{frames} after {time.time() - t0:.0f} s, lowest points of kameez and shalwar {lowest(fig)}")
        if after_frame:
            after_frame(frame)
