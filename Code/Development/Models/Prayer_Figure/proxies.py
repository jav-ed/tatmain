"""
The body under the clothes: a plain, light shape for every part, skinned to the same bones. The cloth collides with these, and in a preview they
show the figure without clothes. They are never rendered in the final pictures. Blender only.
"""
import numpy as np

import bmesh
import dims
import engine
import mesh_tools as mt

# the trunk: (height, half width side to side, half depth front to back)
TRUNK = ((0.80, 0.120, 0.100), (0.88, 0.165, 0.118), (1.00, 0.160, 0.112), (1.13, 0.150, 0.104), (1.27, 0.168, 0.112), (1.34, 0.176, 0.104),
         (1.385, 0.120, 0.082), (1.42, 0.066, 0.064), (1.46, 0.054, 0.054))
UP, LAT, FWD = np.array([0, 0, 1.0]), np.array([0, 1.0, 0]), np.array([1.0, 0, 0])


def _trunk_weights(p):
    z = p[2]
    edges = [("pelvis", 0.0, dims.HIP_Z + dims.PELVIS), ("spine1", dims.HIP_Z + dims.PELVIS, dims.HIP_Z + dims.PELVIS + dims.SPINE1),
             ("spine2", dims.HIP_Z + dims.PELVIS + dims.SPINE1, dims.HIP_Z + dims.PELVIS + dims.SPINE1 + dims.SPINE2),
             ("chest", dims.HIP_Z + dims.PELVIS + dims.SPINE1 + dims.SPINE2, dims.CHEST_TOP), ("neck", dims.CHEST_TOP, 9.0)]
    w = {}
    blend = 0.05                                    # each bone's weight fades over this height around the joint
    for i, (name, lo, hi) in enumerate(edges):
        a = 1.0 if i == 0 else mt.smoothstep((z - (lo - blend)) / (2 * blend))
        b = 1.0 if i == len(edges) - 1 else 1 - mt.smoothstep((z - (hi - blend)) / (2 * blend))
        w[name] = a * b
    return w


def trunk(collection, armature):
    bm = bmesh.new()
    mt.loft(bm, [(np.array([0, 0, z]), LAT, FWD, ry, rx) for z, ry, rx in TRUNK], n=32)
    obj = mt.to_object("Proxy.trunk", bm, collection)
    mt.weigh(obj, _trunk_weights)
    mt.skin(obj, armature)
    return obj


def _rigid(collection, armature, name, bone, make):
    bm = bmesh.new()
    make(bm)
    obj = mt.to_object(f"Proxy.{name}", bm, collection)
    mt.weigh(obj, lambda p: {bone: 1.0})
    mt.skin(obj, armature)
    return obj


def limbs(collection, armature):
    made = []
    for s in "LR":
        k = dims.SIGN[s]
        rb = engine.REST.bones
        made.append(_rigid(collection, armature, f"thigh.{s}", f"thigh.{s}", lambda bm: mt.capsule(bm, rb[f"thigh.{s}"]["head"], rb[f"thigh.{s}"]["tail"], 0.088, 0.062, n=20)))
        made.append(_rigid(collection, armature, f"shin.{s}", f"shin.{s}", lambda bm: mt.capsule(bm, rb[f"shin.{s}"]["head"], rb[f"shin.{s}"]["tail"], 0.060, 0.040, n=16)))
        made.append(_rigid(collection, armature, f"upper_arm.{s}", f"upper_arm.{s}", lambda bm: mt.capsule(bm, rb[f"upper_arm.{s}"]["head"], rb[f"upper_arm.{s}"]["tail"], 0.054, 0.045, n=16)))
        made.append(_rigid(collection, armature, f"forearm.{s}", f"forearm.{s}", lambda bm: mt.capsule(bm, rb[f"forearm.{s}"]["head"], rb[f"forearm.{s}"]["tail"], 0.046, 0.034, n=16)))
        hand = rb[f"hand.{s}"]
        made.append(_rigid(collection, armature, f"hand.{s}", f"hand.{s}", lambda bm: mt.ellipsoid(bm, hand["head"] + hand["dir"] * 0.085, (0.022, 0.095, 0.046), hand["frame"], u=16, v=8)))
        made.append(_rigid(collection, armature, f"foot.{s}", f"foot.{s}", lambda bm: mt.ellipsoid(bm, np.array([0.065, k * 0.105, 0.04]), (0.14, 0.050, 0.040), u=16, v=8)))
    made.append(_rigid(collection, armature, "head", "head", lambda bm: mt.ellipsoid(bm, np.array([0, 0, dims.NECK_TOP + dims.HEAD_CENTER_UP]), (0.118, 0.100, 0.148), u=24, v=12)))
    return made
