"""
The measurements of the praying figure and its skeleton in the rest pose (standing, arms a little out).

Metres. The person faces +X, his left is +Y, up is +Z, the floor is z = 0. One place holds them so the pose code (numpy only) and the
Blender builders agree on every bone. A bone is (name, parent, head, tail, side): `side` is the reference vector that fixes the roll of
the bone in this pose and in every other (see engine.frame): the lateral axis for the torso, the direction the knee or elbow points to
for a leg or an arm, the palm normal for a hand, the top of the foot for a foot.
"""
import math

import numpy as np

# ---- the body
HIP_Y = 0.095            # a hip joint is this far from the midline
SHOULDER_Y = 0.185
HIP_Z = 0.90             # height of the hip joints standing
THIGH = 0.42
SHIN = 0.40
ANKLE_Z = HIP_Z - THIGH - SHIN          # 0.08, the ankle joint above the sole
FOOT_BACK = 0.065        # ankle to the back of the heel
BALL = (0.13, 0.03)      # the ball of the foot from the ankle: forward, height above the floor
TOE_LEN = 0.075          # ball to the tip of the toes

PELVIS = 0.08            # hip centre to the lowest spine joint
SPINE1 = 0.15
SPINE2 = 0.14
CHEST = 0.12
NECK = 0.075
HEAD = 0.26              # from the neck joint to the top of the head
SHOULDER_UP = 0.09       # shoulder joint above the chest bone's head

UPPER_ARM = 0.30
FOREARM = 0.26
HAND = 0.18              # wrist to the tip of the middle finger
ARM_OUT = math.radians(24)     # how far the rest arms are out from the body

CHEST_TOP = HIP_Z + PELVIS + SPINE1 + SPINE2 + CHEST
SHOULDER_Z = HIP_Z + PELVIS + SPINE1 + SPINE2 + SHOULDER_UP
NECK_TOP = CHEST_TOP + NECK
HEAD_TOP = NECK_TOP + HEAD

# The head: an egg a little larger than life, a nose and two ears, nothing else on the face.
HEAD_CENTER_UP = 0.115   # centre of the cranium above the neck joint
CRANIUM = (0.115, 0.098, 0.145)         # radii: front-back, side to side, up-down

L, R = "L", "R"
SIGN = {L: 1.0, R: -1.0}     # +Y is the left


def mirror(v):
    return np.array([v[0], -v[1], v[2]], float)


def _side(name, s):
    return f"{name}.{s}"


def rest_bones():
    """Every bone as (name, parent, head, tail, side), in an order where a parent comes before its children."""
    up, lat, fwd = np.array([0, 0, 1.0]), np.array([0, 1.0, 0]), np.array([1.0, 0, 0])
    bones = []
    z = HIP_Z
    bones.append(("pelvis", None, (0, 0, z), (0, 0, z + PELVIS), lat))
    z += PELVIS
    bones.append(("spine1", "pelvis", (0, 0, z), (0, 0, z + SPINE1), lat))
    z += SPINE1
    bones.append(("spine2", "spine1", (0, 0, z), (0, 0, z + SPINE2), lat))
    z += SPINE2
    bones.append(("chest", "spine2", (0, 0, z), (0, 0, z + CHEST), lat))
    z += CHEST
    bones.append(("neck", "chest", (0, 0, z), (0, 0, z + NECK), lat))
    z += NECK
    bones.append(("head", "neck", (0, 0, z), (0, 0, z + HEAD), lat))

    out = np.array([0, 1.0, 0])
    for s in (L, R):
        k = SIGN[s]
        arm_dir = np.array([0, k * math.sin(ARM_OUT), -math.cos(ARM_OUT)])
        shoulder = np.array([0, k * SHOULDER_Y, SHOULDER_Z])
        elbow = shoulder + UPPER_ARM * arm_dir
        wrist = elbow + FOREARM * arm_dir
        tip = wrist + HAND * arm_dir
        palm_n = np.array([0, -k * math.cos(ARM_OUT), -math.sin(ARM_OUT)])      # the palm faces the thigh
        thumb_side = np.cross(palm_n, arm_dir) * k                             # toward the front
        bones.append((_side("upper_arm", s), "chest", shoulder, elbow, -fwd))
        bones.append((_side("forearm", s), _side("upper_arm", s), elbow, wrist, -fwd))
        bones.append((_side("hand", s), _side("forearm", s), wrist, tip, palm_n))
        thumb_head = wrist + 0.035 * arm_dir + 0.030 * thumb_side
        bones.append((_side("thumb", s), _side("hand", s), thumb_head, thumb_head + 0.065 * (arm_dir * 0.8 + thumb_side * 0.5), palm_n))
        index_head = wrist + 0.085 * arm_dir - 0.020 * thumb_side
        bones.append((_side("index", s), _side("hand", s), index_head, wrist + HAND * arm_dir - 0.020 * thumb_side, palm_n))

    for s in (L, R):
        k = SIGN[s]
        hip = np.array([0, k * HIP_Y, HIP_Z])
        knee = hip + np.array([0, 0, -THIGH])
        ankle = knee + np.array([0, 0, -SHIN])
        ball = ankle + np.array([BALL[0], 0, BALL[1] - ANKLE_Z])
        toe = ball + np.array([TOE_LEN, 0, -0.005])
        dorsal = np.cross(np.array([0, 1.0, 0]), ball - ankle)       # up from the foot's axis, in the sagittal plane
        dorsal = -dorsal / np.linalg.norm(dorsal) if dorsal[2] < 0 else dorsal / np.linalg.norm(dorsal)
        bones.append((_side("thigh", s), "pelvis", hip, knee, fwd))
        bones.append((_side("shin", s), _side("thigh", s), knee, ankle, fwd))
        bones.append((_side("foot", s), _side("shin", s), ankle, ball, dorsal))
        bones.append((_side("toe", s), _side("foot", s), ball, toe, dorsal))
    return bones


# ---- the clothes (a white shalwar kameez): the shapes the cloth starts from, in the rest pose
KAMEEZ_HEM = 0.60                # the kameez ends a hand above the knee
KAMEEZ_SLIT = 0.80               # the side slits go up to here
SHALWAR_TOP = 1.00               # the waist of the shalwar, under the kameez
CROTCH = 0.70                    # where the two legs of the shalwar part
CLOTH_VOXEL = 0.022              # the size of a triangle of the cloth, metres (a finer mesh needs smaller time steps and goes unstable with these settings)

# the trunk of the kameez: (height, half width side to side, half depth front to back, how far forward its middle is)
KAMEEZ_TRUNK = ((0.52, 0.268, 0.178, 0.0), (0.75, 0.250, 0.168, 0.0), (0.92, 0.226, 0.152, 0.0), (1.10, 0.202, 0.146, 0.004), (1.25, 0.200, 0.140, 0.008),
                (1.33, 0.206, 0.124, 0.004), (1.40, 0.208, 0.106, 0.0), (1.41, 0.185, 0.098, 0.0), (1.418, 0.120, 0.088, 0.0), (1.425, 0.080, 0.080, 0.0), (1.436, 0.074, 0.074, 0.0))
SLEEVE_RADIUS = (0.056, 0.063, 0.060, 0.052, 0.050)      # at the shoulder, 4 cm down, the elbow, the wrist and the cuff
# the legs of the shalwar: (height, half width side to side, half depth), the middle line is the leg's own
SHALWAR_LEG = ((0.99, 0.112, 0.118), (0.86, 0.120, 0.130), (0.74, 0.116, 0.140), (0.60, 0.108, 0.138), (0.48, 0.098, 0.120), (0.34, 0.082, 0.098),
               (0.20, 0.068, 0.078), (0.13, 0.062, 0.070), (0.04, 0.060, 0.068))
