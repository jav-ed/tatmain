"""The Blender armature of the figure, and the way a pose of the engine is written onto it. Blender only."""
import bpy
from mathutils import Matrix, Vector

import engine

# bones that start where their parent ends
CONNECTED = {"spine1", "spine2", "chest", "neck", "head"} | {f"{b}.{s}" for s in "LR" for b in ("forearm", "hand", "shin", "foot", "toe")}


def build(collection):
    data = bpy.data.armatures.new("Figure")
    obj = bpy.data.objects.new("Figure", data)
    collection.objects.link(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    for name in engine.REST.order:
        bone = engine.REST.bones[name]
        eb = data.edit_bones.new(name)
        eb.head, eb.tail, eb.roll = Vector(bone["head"]), Vector(bone["tail"]), 0.0
    for name in engine.REST.order:
        parent = engine.REST.bones[name]["parent"]
        if parent:
            data.edit_bones[name].parent = data.edit_bones[parent]
            data.edit_bones[name].use_connect = name in CONNECTED
    bpy.ops.object.mode_set(mode="OBJECT")
    data.display_type = "STICK"
    return obj


def apply(obj, posed, keyframe=None):
    """Write the engine's posed bones onto the armature. With `keyframe` (a frame number) the transforms are keyed there."""
    rest = {b.name: b.matrix_local.copy() for b in obj.data.bones}
    pose_matrix = {}
    for name in engine.REST.order:
        p = posed[name]
        m = (Matrix(p["delta"].tolist()) @ rest[name].to_3x3()).to_4x4()
        m.translation = Vector(p["head"])
        pose_matrix[name] = m
        parent = engine.REST.bones[name]["parent"]
        basis = rest[name].inverted() @ m if parent is None else rest[name].inverted() @ rest[parent] @ pose_matrix[parent].inverted() @ m
        pb = obj.pose.bones[name]
        pb.rotation_mode = "QUATERNION"
        pb.rotation_quaternion = basis.to_quaternion()
        shift = basis.to_translation()
        if parent is None:
            pb.location = shift
        elif shift.length > 1e-4:
            raise ValueError(f"bone {name} is {shift.length:.5f} m away from where its parent holds it: the engine and the rest bones disagree")
        if keyframe is not None:
            pb.keyframe_insert("rotation_quaternion", frame=keyframe)
            if parent is None:
                pb.keyframe_insert("location", frame=keyframe)
