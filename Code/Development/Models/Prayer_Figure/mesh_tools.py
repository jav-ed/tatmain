"""Small bmesh helpers for the figure: ellipsoids, lofted tubes and capsules, voxel union, skin weights. Blender only."""
import math

import bmesh
import bpy
import numpy as np


def ellipsoid(bm, center, radii, axes=None, u=40, v=20):
    """An ellipsoid with the given radii along the columns of `axes` (the world axes when None)."""
    axes = np.eye(3) if axes is None else np.asarray(axes, float)
    made = bmesh.ops.create_uvsphere(bm, u_segments=u, v_segments=v, radius=1.0)
    for vert in made["verts"]:
        vert.co = np.asarray(center, float) + axes @ (np.asarray(radii, float) * np.array(vert.co))
    return made["verts"]


def basis_for(direction):
    """Two unit vectors perpendicular to `direction` and to each other, steady along a smooth path."""
    d = np.asarray(direction, float) / np.linalg.norm(direction)
    ref = np.array([1.0, 0, 0]) if abs(d[0]) < 0.9 else np.array([0, 1.0, 0])
    u = np.cross(d, ref)
    u /= np.linalg.norm(u)
    return u, np.cross(d, u)


def loft(bm, rings, n=24, caps=True):
    """Join elliptical rings (center, u, v, ru, rv) into a closed tube. The first and last ring are closed with a flat cap."""
    angles = [2 * math.pi * i / n for i in range(n)]
    verts = []
    for c, u, v, ru, rv in rings:
        verts.append([bm.verts.new(np.asarray(c) + np.asarray(u) * ru * math.cos(a) + np.asarray(v) * rv * math.sin(a)) for a in angles])
    for r in range(len(rings) - 1):
        for i in range(n):
            j = (i + 1) % n
            bm.faces.new([verts[r][i], verts[r][j], verts[r + 1][j], verts[r + 1][i]])
    if caps:
        bm.faces.new(verts[0][::-1])
        bm.faces.new(verts[-1])
    bmesh.ops.recalc_face_normals(bm, faces=list(bm.faces))
    return [v for ring in verts for v in ring]


def capsule(bm, p0, p1, r0, r1, n=16, cap_steps=5):
    """A tapered tube from p0 to p1 with rounded ends (the rounding is a quarter circle of each end's radius)."""
    p0, p1 = np.asarray(p0, float), np.asarray(p1, float)
    d = (p1 - p0) / np.linalg.norm(p1 - p0)
    u, v = basis_for(d)
    rings = []
    for k in range(cap_steps):
        a = (math.pi / 2) * k / cap_steps               # from the tip of the start cap toward its equator
        rings.append((p0 - d * r0 * math.cos(a), u, v, r0 * math.sin(a) + 1e-5, r0 * math.sin(a) + 1e-5))
    rings.append((p0, u, v, r0, r0))
    rings.append((p1, u, v, r1, r1))
    for k in range(cap_steps - 1, -1, -1):
        a = (math.pi / 2) * k / cap_steps
        rings.append((p1 + d * r1 * math.cos(a), u, v, r1 * math.sin(a) + 1e-5, r1 * math.sin(a) + 1e-5))
    return loft(bm, rings, n=n, caps=False)


def to_object(name, bm, collection, shade_smooth=True):
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    if shade_smooth:
        mesh.polygons.foreach_set("use_smooth", [True] * len(mesh.polygons))
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    collection.objects.link(obj)
    return obj


def evaluated_mesh(obj):
    """The mesh of `obj` with its modifiers applied, as a new mesh datablock."""
    return bpy.data.meshes.new_from_object(obj.evaluated_get(bpy.context.evaluated_depsgraph_get()))


def voxel_union(obj, size, smooth_iterations=0, smooth_factor=0.5):
    """Replace the mesh with the voxel union of its (possibly overlapping) closed parts, then soften the creases where they met."""
    mod = obj.modifiers.new("union", "REMESH")
    mod.mode = "VOXEL"
    mod.voxel_size = size
    mod.adaptivity = 0.0
    mod.use_smooth_shade = True
    new = evaluated_mesh(obj)
    obj.modifiers.remove(mod)
    old = obj.data
    obj.data = new
    bpy.data.meshes.remove(old)
    if smooth_iterations:
        bm = bmesh.new()
        bm.from_mesh(obj.data)
        for _ in range(smooth_iterations):
            bmesh.ops.smooth_vert(bm, verts=list(bm.verts), factor=smooth_factor, use_axis_x=True, use_axis_y=True, use_axis_z=True)
        bm.to_mesh(obj.data)
        bm.free()
    obj.data.polygons.foreach_set("use_smooth", [True] * len(obj.data.polygons))
    obj.data.update()
    return obj


def clip_below(obj, z):
    """Cut off everything under the plane z (the flat sole of a foot)."""
    bm = bmesh.new()
    bm.from_mesh(obj.data)
    cut = bmesh.ops.bisect_plane(bm, geom=list(bm.verts) + list(bm.edges) + list(bm.faces), plane_co=(0, 0, z), plane_no=(0, 0, 1), clear_inner=True)
    edges = [e for e in cut["geom_cut"] if isinstance(e, bmesh.types.BMEdge)]
    if edges:
        bmesh.ops.contextual_create(bm, geom=edges)           # close the cut so the part is a solid again
    bm.to_mesh(obj.data)
    bm.free()
    obj.data.update()


def smoothstep(x):
    x = min(max(x, 0.0), 1.0)
    return x * x * (3 - 2 * x)


def weigh(obj, weight_of):
    """Vertex groups from a function: point -> {bone name: weight}. The weights of one vertex are normalised."""
    groups = {}
    for vert in obj.data.vertices:
        w = {k: x for k, x in weight_of(np.array(vert.co)).items() if x > 1e-4}
        total = sum(w.values())
        if total <= 0:
            raise ValueError(f"{obj.name}: vertex {vert.index} at {tuple(vert.co)} has no bone weight")
        for bone, x in w.items():
            if bone not in groups:
                groups[bone] = obj.vertex_groups.new(name=bone)
            groups[bone].add([vert.index], x / total, "REPLACE")


def skin(obj, armature_obj):
    mod = obj.modifiers.new("Armature", "ARMATURE")
    mod.object = armature_obj
    obj.parent = None
    return mod
