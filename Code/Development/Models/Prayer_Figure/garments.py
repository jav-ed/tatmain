"""
The shapes the cloth starts from: a white kameez (long shirt with side slits and long sleeves) and a shalwar (loose trousers gathered at the ankle).
Each is made as a closed solid from lofted tubes, united by a voxel remesh into one even mesh (a skin of triangles about a centimetre wide), then cut
open where the cloth is open: the neck, the wrists, the hem, the ankles, the slits. Blender only.
"""
import math

import bmesh
import bpy
import numpy as np

import dims
import engine
import mesh_tools as mt

LAT, FWD, UP = np.array([0, 1.0, 0]), np.array([1.0, 0, 0]), np.array([0, 0, 1.0])


def _cut(obj, point, normal, keep_side, only_near=None, radius=0.12):
    """Cut along a plane and drop one side. `only_near` limits the cut to the part of the mesh within `radius` of that point (the end of a sleeve)."""
    bm = bmesh.new()
    bm.from_mesh(obj.data)
    geom = list(bm.verts) + list(bm.edges) + list(bm.faces)
    if only_near is not None:
        near = [v for v in bm.verts if np.linalg.norm(np.array(v.co) - only_near) < radius]
        geom = near + list({e for v in near for e in v.link_edges}) + list({f for v in near for f in v.link_faces})
    normal = np.asarray(normal, float)
    bmesh.ops.bisect_plane(bm, geom=geom, plane_co=tuple(point), plane_no=tuple(normal), clear_inner=(keep_side > 0), clear_outer=(keep_side < 0))
    bm.to_mesh(obj.data)
    bm.free()
    obj.data.update()


def _slit(obj, side, width=0.016):
    """Open the side seam of the kameez from the hem up to the slit line: the cloth between two vertical planes is removed."""
    bm = bmesh.new()
    bm.from_mesh(obj.data)

    def region():
        faces = [f for f in bm.faces if f.calc_center_median()[2] < dims.KAMEEZ_SLIT + 0.03 and side * f.calc_center_median()[1] > 0.12]
        return list({v for f in faces for v in f.verts}) + list({e for f in faces for e in f.edges}) + faces

    for x in (-width / 2, width / 2):
        bmesh.ops.bisect_plane(bm, geom=region(), plane_co=(x, 0, 0), plane_no=(1, 0, 0))
    gone = [f for f in bm.faces if abs(f.calc_center_median()[0]) < width / 2 - 1e-5 and side * f.calc_center_median()[1] > 0.12 and f.calc_center_median()[2] < dims.KAMEEZ_SLIT]
    bmesh.ops.delete(bm, geom=gone, context="FACES")
    bm.to_mesh(obj.data)
    bm.free()
    obj.data.update()


def _tidy(obj):
    bm = bmesh.new()
    bm.from_mesh(obj.data)
    bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context="VERTS")
    bmesh.ops.recalc_face_normals(bm, faces=list(bm.faces))
    bm.to_mesh(obj.data)
    bm.free()
    obj.data.polygons.foreach_set("use_smooth", [True] * len(obj.data.polygons))
    obj.data.update()


def kameez(collection):
    bm = bmesh.new()
    mt.loft(bm, [(np.array([cx, 0, z]), LAT, FWD, ry, rx) for z, ry, rx, cx in dims.KAMEEZ_TRUNK], n=56)
    cuffs = {}
    for s in "LR":
        upper, fore, hand = (engine.REST.bones[f"{b}.{s}"] for b in ("upper_arm", "forearm", "hand"))
        d = upper["dir"]
        u = FWD
        v = np.cross(d, u)
        start, wrist = upper["head"] - d * 0.035, fore["tail"]
        end = wrist + d * 0.045
        along = [(start, dims.SLEEVE_RADIUS[0]), (upper["head"] + d * 0.04, dims.SLEEVE_RADIUS[1]), (upper["tail"], dims.SLEEVE_RADIUS[2]), (wrist, dims.SLEEVE_RADIUS[3]), (end, dims.SLEEVE_RADIUS[4])]
        mt.loft(bm, [(c, u, v, r * 1.02, r) for c, r in along], n=28)
        cuffs[s] = (wrist + d * 0.012, d)
    obj = mt.to_object("Kameez", bm, collection, shade_smooth=False)
    mt.voxel_union(obj, dims.CLOTH_VOXEL)
    _cut(obj, (0, 0, dims.KAMEEZ_HEM), UP, +1)                      # the hem: drop what is below
    _cut(obj, (0, 0, dims.KAMEEZ_TRUNK[-1][0] - 0.012), UP, -1)     # the neck: drop what is above
    for s, (point, d) in cuffs.items():
        _cut(obj, point, d, -1, only_near=point, radius=0.10)       # the wrists
    for s in (1, -1):
        _slit(obj, s)
    _tidy(obj)
    return obj


def shalwar(collection):
    bm = bmesh.new()
    for s in "LR":
        k = dims.SIGN[s]
        mt.loft(bm, [(np.array([0.0, k * 0.105, z]), LAT, FWD, ry, rx) for z, ry, rx in dims.SHALWAR_LEG], n=40)
    # the belly part that joins the legs under the kameez
    mt.loft(bm, [(np.array([0.0, 0, z]), LAT, FWD, ry, rx) for z, ry, rx in ((1.03, 0.140, 0.120), (0.96, 0.190, 0.135), (0.80, 0.215, 0.140))], n=48)
    obj = mt.to_object("Shalwar", bm, collection, shade_smooth=False)
    mt.voxel_union(obj, dims.CLOTH_VOXEL * 0.6)
    print("SHALWAR united", len(obj.data.vertices))
    # part the legs below the crotch: remove the volume between them, then rebuild an even skin
    gap = bmesh.new()
    top = dims.CROTCH - 0.012
    rings = [(np.array([0, 0, 0.0]), FWD, LAT, 0.40, 0.013), (np.array([0, 0, top]), FWD, LAT, 0.40, 0.013)]
    for a in (25, 50, 70, 82, 88):                                           # the top of the gap is rounded like the crotch of the trousers
        t = math.radians(a)
        rings.append((np.array([0, 0, top + 0.013 * math.sin(t)]), FWD, LAT, 0.40 * math.cos(t), 0.013 * math.cos(t)))
    mt.loft(gap, rings, n=32)
    slab = mt.to_object("Gap", gap, collection, shade_smooth=False)
    mod = obj.modifiers.new("part", "BOOLEAN")
    mod.operation, mod.object, mod.solver = "DIFFERENCE", slab, "EXACT"
    new = mt.evaluated_mesh(obj)
    obj.modifiers.remove(mod)
    old, obj.data = obj.data, new
    bpy.data.meshes.remove(old)
    bpy.data.objects.remove(slab)
    print("SHALWAR parted", len(obj.data.vertices))
    mt.voxel_union(obj, dims.CLOTH_VOXEL)
    print("SHALWAR remeshed", len(obj.data.vertices))
    _cut(obj, (0, 0, dims.SHALWAR_TOP - 0.02), UP, -1)                        # the waist: open at the top
    _cut(obj, (0, 0, dims.SHALWAR_LEG[-1][0] + 0.012), UP, +1)               # the ankles: open at the bottom
    _tidy(obj)
    return obj
