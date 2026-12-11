"""The parts of the body that show: head with the nose and the ears, hands, feet and the lower legs. Everything else is under the clothes. Blender only."""
import math

import bmesh
import numpy as np

import dims
import engine
import mesh_tools as mt

I3 = np.eye(3)


def head(collection, armature):
    """One smooth egg for the head, a small tiny nose and nothing else on it: no eyes, no mouth, no ears, no beard. The neck goes down from it."""
    pivot = np.array([0, 0, dims.NECK_TOP])
    centre = pivot + [0, 0, dims.HEAD_CENTER_UP]
    bm = bmesh.new()
    made = bmesh.ops.create_uvsphere(bm, u_segments=64, v_segments=32, radius=1.0)
    rx, ry, rz = dims.CRANIUM
    for vert in made["verts"]:
        x, y, z = vert.co
        narrow = 1 - 0.20 * mt.smoothstep(-z)                  # the egg is narrower toward the chin, with no seam anywhere
        vert.co = centre + np.array([rx * x * (1 - 0.04 * mt.smoothstep(-z)), ry * y * narrow, rz * z])
    mt.ellipsoid(bm, pivot + [0.110, 0, 0.104], (0.012, 0.007, 0.022), engine.Ry(math.radians(-10)), u=20, v=10)      # the bridge of the nose
    mt.ellipsoid(bm, pivot + [0.121, 0, 0.078], (0.014, 0.011, 0.013), u=20, v=10)                   # its tip
    mt.ellipsoid(bm, pivot + [-0.012, 0, -0.045], (0.055, 0.052, 0.095), u=32, v=16)                 # the neck going down into the collar
    obj = mt.to_object("Head", bm, collection)
    mt.voxel_union(obj, 0.0035, smooth_iterations=7, smooth_factor=0.45)

    def weights(p):
        up = mt.smoothstep((p[2] - (dims.NECK_TOP - 0.025)) / 0.05)
        return {"head": up, "neck": 1 - up}
    mt.weigh(obj, weights)
    mt.skin(obj, armature)
    return obj


def hand(collection, armature, side):
    """The hand in the bone's own axes (x palm normal, y fingers, z thumb side for the left hand, the other way for the right), put on the rest bone."""
    k = dims.SIGN[side]
    bone = engine.REST.bones[f"hand.{side}"]
    F = bone["frame"]
    origin = bone["head"]

    def at(local):
        local = np.asarray(local, float) * np.array([1, 1, k])
        return origin + F @ local

    bm = bmesh.new()
    mt.ellipsoid(bm, at([0, -0.015, 0]), (0.0270, 0.050, 0.0270), F, u=24, v=12)                      # the wrist
    mt.ellipsoid(bm, at([0, 0.050, -0.009]), (0.0165, 0.055, 0.0415), F, u=32, v=16)                  # the palm
    for z, tip, r in ((0.001, 0.180, 0.0108), (-0.0195, 0.172, 0.0104), (-0.039, 0.150, 0.0097)):     # middle, ring and little finger
        mt.ellipsoid(bm, at([0, 0.075 + (tip - 0.075) / 2, z]), (0.0125, (tip - 0.075) / 2 + 0.002, r), F, u=20, v=12)
    obj = mt.to_object(f"Hand.{side}", bm, collection)
    mt.voxel_union(obj, 0.0020, smooth_iterations=3, smooth_factor=0.4)
    mt.weigh(obj, lambda p: {f"hand.{side}": 1.0})
    mt.skin(obj, armature)

    bm = bmesh.new()
    mt.capsule(bm, at([0, 0.070, 0.0225]), at([0, 0.166, 0.0225]), 0.0114, 0.0098, n=14, cap_steps=4)
    index = mt.to_object(f"Index.{side}", bm, collection)
    mt.weigh(index, lambda p: {f"index.{side}": 1.0})
    mt.skin(index, armature)

    thumb_bone = engine.REST.bones[f"thumb.{side}"]
    bm = bmesh.new()
    mt.capsule(bm, thumb_bone["head"] - thumb_bone["dir"] * 0.012, thumb_bone["tail"] + thumb_bone["dir"] * 0.012, 0.0185, 0.0125, n=14, cap_steps=4)
    thumb = mt.to_object(f"Thumb.{side}", bm, collection)
    mt.weigh(thumb, lambda p: {f"thumb.{side}": 1.0})
    mt.skin(thumb, armature)
    return [obj, index, thumb]


def foot(collection, armature, side):
    """A bare foot with five toes and a flat sole, and the lower leg above it. The toes bend at the ball of the foot."""
    k = dims.SIGN[side]
    ankle = np.array([0, k * 0.105, dims.ANKLE_Z])
    bm = bmesh.new()
    mt.ellipsoid(bm, ankle + [-0.030, 0, -0.040], (0.050, 0.042, 0.040), u=28, v=14)
    mt.ellipsoid(bm, ankle + [0.040, 0, -0.035], (0.080, 0.043, 0.040), u=28, v=14)
    mt.ellipsoid(bm, ankle + [0.100, 0, -0.048], (0.060, 0.050, 0.028), u=28, v=14)
    for dy, cx, rx, ry, rz in ((-0.026, 0.172, 0.032, 0.0145, 0.0165), (-0.004, 0.176, 0.026, 0.0115, 0.0145), (0.014, 0.170, 0.024, 0.0108, 0.0135),
                               (0.030, 0.162, 0.021, 0.0100, 0.0125), (0.043, 0.150, 0.018, 0.0092, 0.0115)):
        mt.ellipsoid(bm, ankle + [cx, k * dy, -0.058], (rx, ry, rz), u=14, v=8)
    mt.capsule(bm, ankle + [0, 0, -0.02], ankle + [0, 0, 0.22], 0.036, 0.040, n=20, cap_steps=3)      # the lower leg
    obj = mt.to_object(f"Foot.{side}", bm, collection)
    mt.voxel_union(obj, 0.0025, smooth_iterations=3, smooth_factor=0.4)
    mt.clip_below(obj, 0.0)

    def weights(p):
        t = mt.smoothstep((p[0] - (ankle[0] + 0.105)) / 0.05)             # the toes, past the ball of the foot
        leg = mt.smoothstep((p[2] - (dims.ANKLE_Z + 0.025)) / 0.08)       # the lower leg, above the ankle
        return {f"toe.{side}": t * (1 - leg), f"shin.{side}": leg, f"foot.{side}": (1 - t) * (1 - leg)}
    mt.weigh(obj, weights)
    mt.skin(obj, armature)
    return obj


def cap(collection, armature):
    """A white skullcap (taqiyah) that follows the head: the top of the egg, a little larger, with a rim that is lower at the nape than at the forehead."""
    centre = np.array([0, 0, dims.NECK_TOP + dims.HEAD_CENTER_UP])
    rx, ry, rz = (r * f for r, f in zip(dims.CRANIUM, (1.05, 1.06, 1.045)))
    bm = bmesh.new()
    made = bmesh.ops.create_uvsphere(bm, u_segments=64, v_segments=32, radius=1.0)
    for vert in made["verts"]:
        x, y, z = vert.co
        vert.co = centre + np.array([rx * x, ry * y, rz * z])
    slope = math.tan(math.radians(20))
    rim_z = centre[2] + 0.02                               # at the middle of the head; higher in front, lower behind
    bmesh.ops.bisect_plane(bm, geom=list(bm.verts) + list(bm.edges) + list(bm.faces), plane_co=(0, 0, rim_z), plane_no=(-slope, 0, 1), clear_inner=True)
    obj = mt.to_object("Cap", bm, collection)
    solid = obj.modifiers.new("Thickness", "SOLIDIFY")
    solid.thickness, solid.offset = 0.004, -1.0
    mt.weigh(obj, lambda p: {"head": 1.0})
    mt.skin(obj, armature)
    return obj
