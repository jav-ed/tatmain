"""
Everything that makes the garments cloth: which vertices follow the body (pins) and which bone they follow, the solver settings, the bodies the cloth
may not enter, and the stepping of the frames. Blender only.

The pins are the part of a garment that a real person's body holds up: the shoulders and the neck for the kameez, the waist and the ankle cuffs for
the shalwar. Their weight fades to nothing so the cloth falls freely below. The settings began as those of the Dark Knight's garments in the Ludo
project (Game_Dev/Code/Blender/Characters/Dark_Knight/Native/cloth_solver.py) and were tuned here for cotton.
"""
import numpy as np

import bpy

import dims
import engine
import mesh_tools as mt


def _segment_distance(p, a, b):
    ab = b - a
    t = np.clip(np.dot(p - a, ab) / np.dot(ab, ab), 0.0, 1.0)
    return float(np.linalg.norm(p - (a + t * ab)))


def _follow(point, bones):
    """How strongly each of `bones` carries a point: the nearer bone carries it more."""
    w = {}
    for name in bones:
        b = engine.REST.bones[name]
        w[name] = 1.0 / (_segment_distance(point, b["head"], b["tail"]) + 0.02) ** 3
    return w


def _fade(value, full, none):
    """1 at `full`, 0 at `none`, smooth between (works in either direction)."""
    return mt.smoothstep((value - none) / (full - none))


def pin_kameez(obj):
    """The yoke and the collar follow the torso, the top of each sleeve follows its upper arm, each cuff its forearm; the rest of the kameez hangs.
    The yoke is not tied to the arms: a shirt does not lift its shoulders when the hands go up."""
    pins = obj.vertex_groups.new(name="pin")
    skin = {}
    for v in obj.data.vertices:
        p = np.array(v.co)
        side = "L" if p[1] > 0 else "R"
        arm = engine.REST.bones[f"upper_arm.{side}"]
        along = float(np.dot(p - arm["head"], arm["dir"]))                 # how far down the arm axis (shoulder 0, wrist 0.56)
        in_sleeve = np.linalg.norm(p - (arm["head"] + arm["dir"] * along)) < 0.09 and p[1] * dims.SIGN[side] > 0.12 and along > -0.06
        yoke = _fade(p[2], 1.30, 1.16)
        top = _fade(along, 0.05, 0.13) if in_sleeve else 0.0
        cuff = _fade(along, dims.UPPER_ARM + dims.FOREARM - 0.04, dims.UPPER_ARM + dims.FOREARM - 0.16) if in_sleeve else 0.0
        w = max(yoke, top, cuff)
        if w <= 0.001:
            continue
        pins.add([v.index], w, "REPLACE")
        if cuff >= max(yoke, top):
            skin[v.index] = _follow(p, (f"forearm.{side}", f"hand.{side}", f"upper_arm.{side}"))
        elif top > yoke:
            skin[v.index] = {f"upper_arm.{side}": 1.0}
        else:
            skin[v.index] = _follow(p, ("chest", "spine2", "neck"))
    _skin_groups(obj, skin)


def pin_shalwar(obj):
    """The waist follows the pelvis; each ankle cuff follows its shin."""
    pins = obj.vertex_groups.new(name="pin")
    skin = {}
    for v in obj.data.vertices:
        p = np.array(v.co)
        side = "L" if p[1] > 0 else "R"
        waist = _fade(p[2], dims.SHALWAR_TOP - 0.06, dims.SHALWAR_TOP - 0.14)
        cuff = _fade(p[2], dims.SHALWAR_LEG[-1][0] + 0.05, dims.SHALWAR_LEG[-1][0] + 0.12)
        w = max(waist, cuff)
        if w > 0.001:
            pins.add([v.index], w, "REPLACE")
            skin[v.index] = _follow(p, ("pelvis", "spine1") if waist >= cuff else (f"shin.{side}", f"foot.{side}"))
    _skin_groups(obj, skin)


def _skin_groups(obj, skin):
    groups = {}
    for index, w in skin.items():
        total = sum(w.values())
        for bone, x in w.items():
            if x / total > 1e-3:
                if bone not in groups:
                    groups[bone] = obj.vertex_groups.new(name=bone)         # one group per bone, made once
                groups[bone].add([index], x / total, "REPLACE")


def make_cloth(obj, armature, collection, override=None):
    """The armature carries the pinned vertices (it comes first), then the cloth falls from them. `override` changes a solver setting by its Blender name (tests of other values)."""
    mt.skin(obj, armature)
    mod = obj.modifiers.new("Cloth", "CLOTH")
    st = mod.settings
    st.quality, st.mass, st.air_damping = 12, 0.3, 5.0
    st.tension_stiffness, st.compression_stiffness, st.shear_stiffness, st.bending_stiffness = 32, 30, 18, 1.0
    st.tension_damping, st.compression_damping, st.shear_damping, st.bending_damping = 8, 8, 6, 1
    st.vertex_group_mass, st.pin_stiffness = "pin", 1.0
    col = mod.collision_settings
    col.use_collision, col.distance_min, col.collision_quality = True, 0.004, 4
    col.use_self_collision, col.self_distance_min, col.self_friction = False, 0.004, 8     # self-collision made the cuffs and the hem jitter; see the notes
    for name, value in (override or {}).items():
        target = st if hasattr(st, name) else col
        if not hasattr(target, name):
            raise ValueError(f"the cloth has no setting called {name!r}")
        setattr(target, name, value)
    mod.point_cache.frame_start, mod.point_cache.frame_end = 1, 4000
    return mod


def make_colliders(objects, friction):
    """The bodies under the clothes: skinned like the figure, then made solid for the cloth. `friction` is how much the cloth sticks to them."""
    for o in objects:
        o.modifiers.new("Collision", "COLLISION")
        o.collision.thickness_outer = 0.004
        o.collision.cloth_friction = friction
        o.hide_render = True


def step_to(scene, frame):
    """Advance the simulation one frame at a time (a frame skipped is a simulation never run)."""
    if frame != scene.frame_current + 1 and frame != scene.frame_current:
        raise ValueError(f"the cloth is stepped frame by frame: at {scene.frame_current}, asked for {frame}")
    scene.frame_set(frame)
