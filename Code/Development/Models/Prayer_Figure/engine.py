"""
The pose engine: from a short description of a posture to the head, direction and roll of every bone. numpy only, so it runs in Blender and
in a plain Python check alike.

A pose names where the pelvis is, how the spine and the head are bent, where each ankle and each wrist is and how the foot and the hand are
turned. The engine bends the knees and the elbows by two-bone IK (so the feet stay on the floor and the hands on the knees at every moment
of a movement) and returns, for each bone, `delta`: the rotation that carries the bone from its rest frame to its posed frame. The caller
turns that into a pose matrix.
"""
import math

import numpy as np

import dims


def unit(v):
    v = np.asarray(v, float)
    n = np.linalg.norm(v)
    if n < 1e-12:
        raise ValueError(f"a zero vector has no direction: {v}")
    return v / n


def rot(axis, angle):
    """The rotation about `axis` by `angle` (radians), right-handed."""
    a = unit(axis)
    c, s = math.cos(angle), math.sin(angle)
    x, y, z = a
    return np.array([
        [c + x * x * (1 - c), x * y * (1 - c) - z * s, x * z * (1 - c) + y * s],
        [y * x * (1 - c) + z * s, c + y * y * (1 - c), y * z * (1 - c) - x * s],
        [z * x * (1 - c) - y * s, z * y * (1 - c) + x * s, c + z * z * (1 - c)],
    ])


def Rx(a): return rot((1, 0, 0), a)
def Ry(a): return rot((0, 1, 0), a)      # positive: up turns toward the front, forward turns down
def Rz(a): return rot((0, 0, 1), a)


def frame(d, s):
    """A right-handed frame whose y axis is `d` and whose x axis is `s` made perpendicular to it."""
    y = unit(d)
    x = np.asarray(s, float) - np.dot(s, y) * y
    if np.linalg.norm(x) < 1e-6:
        raise ValueError(f"the side vector {s} is along the bone {d}, so the roll is not defined")
    x = unit(x)
    return np.column_stack([x, y, np.cross(x, y)])


def two_bone(root, target, l1, l2, pole):
    """The middle joint of a two-bone chain that reaches `target` from `root`, bent toward `pole`. Returns (middle, reach_used)."""
    to = np.asarray(target, float) - root
    d = np.linalg.norm(to)
    reach = l1 + l2
    if d > reach + 2e-3:
        raise ValueError(f"the target {np.round(target, 3)} is {d - reach:.3f} m beyond the reach of the limb (root {np.round(root, 3)}, reach {reach:.3f}): the pose is not possible")
    u = to / np.linalg.norm(to)
    d = min(d, reach - 1e-7)          # a limb that is exactly straight keeps a defined bend direction
    a = (l1 * l1 - l2 * l2 + d * d) / (2 * d)
    h = math.sqrt(max(l1 * l1 - a * a, 0.0))
    p = np.asarray(pole, float) - np.dot(pole, u) * u
    if np.linalg.norm(p) < 1e-6:
        raise ValueError(f"the pole {pole} is along the limb {u}: the bend has no direction")
    p = unit(p)
    return root + a * u + h * p, p


class Rest:
    """The rest bones and what a posed bone needs from them."""

    def __init__(self):
        self.bones = {}
        self.order = []
        for name, parent, head, tail, side in dims.rest_bones():
            head, tail = np.asarray(head, float), np.asarray(tail, float)
            d = unit(tail - head)
            self.bones[name] = dict(parent=parent, head=head, tail=tail, dir=d, side=np.asarray(side, float), length=float(np.linalg.norm(tail - head)),
                                    frame=frame(d, side))
            self.order.append(name)


REST = Rest()


def default_pose():
    """Standing at ease: feet apart under the hips, the arms hanging, nothing bent."""
    return dict(
        pelvis=np.array([0.0, 0.0, dims.HIP_Z - 0.004]), pelvis_pitch=0.0, pelvis_roll=0.0, pelvis_yaw=0.0,
        spine=(0.0, 0.0, 0.0), spine_yaw=0.0, neck=0.0, head=0.0, head_yaw=0.0, head_roll=0.0,
        legs={s: dict(ball=np.array([dims.BALL[0], dims.SIGN[s] * 0.105, dims.BALL[1]]), pitch=0.0, yaw=0.0, toe=0.0, pole=np.array([1.0, dims.SIGN[s] * 0.08, 0.0]))
              for s in "LR"},
        arms={s: dict(wrist=np.array([0.04, dims.SIGN[s] * 0.245, 0.84]), hand_d=np.array([0.0, 0.0, -1.0]), hand_n=np.array([0.0, -dims.SIGN[s], 0.0]),
                      pole=np.array([-1.0, dims.SIGN[s] * 0.3, 0.0]), thumb=0.0, index=0.0) for s in "LR"},
    )


def _put(out, name, head, d, s):
    """Record the posed bone: where its head is and the rotation from its rest frame."""
    bone = REST.bones[name]
    f1 = frame(d, s)
    out[name] = dict(head=np.asarray(head, float), dir=unit(d), side=unit(s), delta=f1 @ bone["frame"].T,
                     tail=np.asarray(head, float) + unit(d) * bone["length"])


def foot_rotation(leg):
    return Rz(math.radians(leg["yaw"])) @ Ry(math.radians(leg["pitch"]))


def ankle_of(leg, side):
    """The ankle that puts the ball of the foot where the pose says, with the foot turned as the pose says."""
    foot = REST.bones[f"foot.{side}"]
    return np.asarray(leg["ball"], float) - foot_rotation(leg) @ (foot["tail"] - foot["head"])


def evaluate(pose, arms=True):
    """The posed bones of `pose`, a dict name -> head, dir, side, delta, tail. With arms=False the arms are left out (to find the knees first)."""
    out = {}
    pelvis_R = Rz(math.radians(pose["pelvis_yaw"])) @ Ry(math.radians(pose["pelvis_pitch"])) @ Rx(math.radians(pose["pelvis_roll"]))
    up, lat, fwd = pelvis_R @ [0, 0, 1.0], pelvis_R @ [0, 1.0, 0], pelvis_R @ [1.0, 0, 0]
    hip_centre = np.asarray(pose["pelvis"], float)
    _put(out, "pelvis", hip_centre, up, lat)

    # the spine: each joint bends about the lateral axis, the twist turns about the spine's own axis
    tail = hip_centre + up * dims.PELVIS
    chain = ("spine1", "spine2", "chest")
    pitch = pose["spine"]
    twist = math.radians(pose["spine_yaw"]) / len(chain)
    cur_R = pelvis_R
    for name, p in zip(chain, pitch):
        cur_R = cur_R @ Ry(math.radians(p)) @ Rz(twist)
        d, s = cur_R @ [0, 0, 1.0], cur_R @ [0, 1.0, 0]
        _put(out, name, tail, d, s)
        tail = out[name]["tail"]
    chest_R = cur_R
    neck_R = chest_R @ Ry(math.radians(pose["neck"]))
    _put(out, "neck", tail, neck_R @ [0, 0, 1.0], neck_R @ [0, 1.0, 0])
    tail = out["neck"]["tail"]
    head_R = neck_R @ Ry(math.radians(pose["head"])) @ Rz(math.radians(pose["head_yaw"])) @ Rx(math.radians(pose["head_roll"]))
    _put(out, "head", tail, head_R @ [0, 0, 1.0], head_R @ [0, 1.0, 0])
    out["_frames"] = dict(pelvis=pelvis_R, chest=chest_R, head=head_R)

    chest_head = out["chest"]["head"]
    for s in "LR":
        k = dims.SIGN[s]
        # ---- the leg: hip joint from the pelvis, the knee by IK, the foot turned as asked
        hip = hip_centre + lat * k * dims.HIP_Y
        leg = pose["legs"][s]
        if "thigh" in leg:
            knee = hip + unit(leg["thigh"]) * dims.THIGH
            ankle = knee + unit(leg["shin"]) * dims.SHIN
            pole = np.asarray(leg["side"], float)
        else:
            ankle = ankle_of(leg, s)
            knee, pole = two_bone(hip, ankle, dims.THIGH, dims.SHIN, leg["pole"])
        _put(out, f"thigh.{s}", hip, knee - hip, pole)
        _put(out, f"shin.{s}", knee, ankle - knee, pole)
        ankle = out[f"shin.{s}"]["tail"]
        foot_R = foot_rotation(leg)
        foot = REST.bones[f"foot.{s}"]
        fd, fs = foot_R @ foot["dir"], foot_R @ foot["side"]
        _put(out, f"foot.{s}", ankle, fd, fs)
        ball = out[f"foot.{s}"]["tail"]
        toe_R = rot(foot_R @ [0, 1.0, 0], math.radians(leg["toe"]))
        toe = REST.bones[f"toe.{s}"]
        _put(out, f"toe.{s}", ball, toe_R @ (foot_R @ toe["dir"]), toe_R @ (foot_R @ toe["side"]))

        # ---- the arm: shoulder from the chest, the elbow by IK to the wrist, the hand turned as asked
        shoulder = chest_head + chest_R @ np.array([0, k * dims.SHOULDER_Y, dims.SHOULDER_UP])
        out[f"_shoulder.{s}"] = shoulder
        if not arms:
            continue
        arm = pose["arms"][s]
        wrist = np.asarray(arm["wrist"], float)
        elbow, apex = two_bone(shoulder, wrist, dims.UPPER_ARM, dims.FOREARM, arm["pole"])
        _put(out, f"upper_arm.{s}", shoulder, elbow - shoulder, apex)
        _put(out, f"forearm.{s}", elbow, wrist - elbow, apex)
        wrist = out[f"forearm.{s}"]["tail"]
        hd, hn = unit(arm["hand_d"]), unit(arm["hand_n"])
        _put(out, f"hand.{s}", wrist, hd, hn)
        hand_f = frame(hd, hn)
        rest_hand = REST.bones[f"hand.{s}"]
        hand_delta = out[f"hand.{s}"]["delta"]
        for finger, key in (("thumb", "thumb"), ("index", "index")):
            fb = REST.bones[f"{finger}.{s}"]
            head = wrist + hand_delta @ (fb["head"] - rest_hand["head"])
            flex = rot(hand_f[:, 2], math.radians(arm[key]))            # about the hand's z axis: lifts the finger off the palm
            _put(out, f"{finger}.{s}", head, flex @ (hand_delta @ fb["dir"]), flex @ (hand_delta @ fb["side"]))
    return out


def hips(pose):
    """Where the two hip joints are for the pelvis of `pose`."""
    R = Rz(math.radians(pose["pelvis_yaw"])) @ Ry(math.radians(pose["pelvis_pitch"])) @ Rx(math.radians(pose["pelvis_roll"]))
    return {s: np.asarray(pose["pelvis"], float) + R @ np.array([0, dims.SIGN[s] * dims.HIP_Y, 0]) for s in "LR"}


def legs_to_bones(pose):
    """The same pose with each leg given by the directions of its bones. Everything that is not a leg is unchanged."""
    posed = evaluate(pose, arms=False)
    out = dict(pose)
    out["legs"] = {}
    for s in "LR":
        leg = pose["legs"][s]
        out["legs"][s] = dict(thigh=posed[f"thigh.{s}"]["dir"], shin=posed[f"shin.{s}"]["dir"], side=posed[f"thigh.{s}"]["side"], pitch=leg["pitch"], yaw=leg["yaw"], toe=leg["toe"])
    return out
