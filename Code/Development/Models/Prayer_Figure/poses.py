"""
The postures of the prayer, each a function that returns a pose for the engine (see engine.default_pose). Metres, degrees; the person faces +X.
The feet are placed by the ball of the foot, so a foot on its toes stays put while the heel rises. Hands that rest on something (the knees, the
floor) are placed from where that thing is, found by posing the legs first.
"""
import math

import numpy as np

import dims
import engine

K = dims.SIGN
TOE_DOWN_AT_REST = 3.8          # the toes of the rest foot point this far below the foot's own flat line


def _pose():
    return engine.default_pose()


def _ball(pose, side, x, y, z=dims.BALL[1], pitch=0.0, toe=None):
    leg = pose["legs"][side]
    leg["ball"] = np.array([x, K[side] * y, z])
    leg["pitch"] = pitch
    leg["toe"] = (-(pitch + TOE_DOWN_AT_REST) if toe is None else toe) if pitch else 0.0      # toes lie along the floor whatever the heel does


def _arm(pose, side, wrist, d, n, pole, thumb=0.0, index=0.0):
    a = pose["arms"][side]
    a["wrist"], a["hand_d"], a["hand_n"], a["pole"], a["thumb"], a["index"] = np.asarray(wrist, float), np.asarray(d, float), np.asarray(n, float), np.asarray(pole, float), thumb, index


def stand():
    """Standing at ease, the arms down at the sides."""
    return _pose()


def takbeer():
    """The hands raised beside the ears, palms to the front, thumbs toward the earlobes."""
    p = _pose()
    p["head"] = 4
    for s in "LR":
        # the elbows stay low and a little forward, the forearms lean back toward the ears
        _arm(p, s, (0.090, K[s] * 0.210, 1.490), (0, 0, 1), (1, 0, 0), (0.7, K[s] * 0.5, -0.55))
    return p


def qiyam():
    """The hands folded below the chest, the right over the left."""
    p = _pose()
    p["head"] = 8
    _arm(p, "L", (0.138, 0.030, 1.120), (0, -1, 0), (-1, 0, 0), (-0.3, 1.0, -0.4))
    _arm(p, "R", (0.172, -0.045, 1.150), (0, 1, 0), (-1, 0, 0), (-0.3, -1.0, -0.4))
    return p


def _hands_on_knees(p):
    knees = engine.evaluate(p, arms=False)
    for s in "LR":
        knee = knees[f"shin.{s}"]["head"]
        _arm(p, s, knee + np.array([0.045, 0, 0.045]), (0.35, -K[s] * 0.12, -1.0), (-1, 0, -0.1), (-0.5, K[s] * 1.0, 0.25))


def ruku():
    """The bow: the back flat and level, the head in line with it, the hands on the knees."""
    p = _pose()
    p["pelvis"] = np.array([-0.15, 0.0, 0.884])
    p["pelvis_pitch"] = 86
    p["head"] = -20
    _hands_on_knees(p)
    return p


def _on_toes(p, side, y=0.095, pitch=80.0, ball_x=dims.BALL[0]):
    """The foot on its toes, the heel up: the ball of the foot stays where it was."""
    _ball(p, side, ball_x, y, z=0.026, pitch=pitch)


def sujud():
    """The prostration: forehead and nose on the floor between the hands, knees and toes on the floor, elbows up and away from the sides."""
    p = _pose()
    for s in "LR":
        _on_toes(p, s)
    p["pelvis"] = np.array([0.294, 0.0, 0.40])        # found so the knees rest on the floor (see Docs: prayer_Figure)
    p["pelvis_pitch"] = 114
    p["head"] = 0                                        # with this torso the forehead and the nose touch the floor together
    for s in "LR":
        p["legs"][s]["pole"] = np.array([1.0, K[s] * 0.1, -0.6])
    shoulders = engine.evaluate(p, arms=False)
    for s in "LR":
        sh = shoulders[f"_shoulder.{s}"]
        _arm(p, s, (sh[0] + 0.10, K[s] * 0.20, 0.028), (1, 0, 0), (0, 0, -1), (-0.6, K[s] * 0.5, 0.9))
    return p


def _leg_by_joints(p, side, knee, ankle, pitch, toe):
    """A leg given by where its knee and ankle are (both on the floor when kneeling). The pelvis must already be where the thigh is the right length."""
    hip = engine.hips(p)[side]
    thigh, shin = np.asarray(knee, float) - hip, np.asarray(ankle, float) - np.asarray(knee, float)
    for what, vec, length in (("thigh", thigh, dims.THIGH), ("shin", shin, dims.SHIN)):
        if abs(np.linalg.norm(vec) - length) > 0.004:
            raise ValueError(f"the {what} of the {side} leg is {np.linalg.norm(vec):.3f} m long between the joints given, it must be {length} m (hip {np.round(hip, 3)}, knee {np.round(knee, 3)})")
    mid = (hip + np.asarray(ankle, float)) / 2
    p["legs"][side] = dict(thigh=thigh / np.linalg.norm(thigh), shin=shin / np.linalg.norm(shin), side=np.asarray(knee, float) - mid, pitch=pitch, yaw=0.0, toe=toe)


def _sit(p, shift=0.03):
    """Sitting on the left foot with the right foot upright on its toes: the knees stay where the prostration left them, the pelvis comes back and down onto the left heel."""
    knee_x, y_l, y_r = 0.543, 0.10, -0.10
    hip_l_y = shift + dims.HIP_Y
    knee_z = 0.062
    hip_z = 0.17
    dy = hip_l_y - y_l
    hip_x = knee_x - math.sqrt(dims.THIGH ** 2 - (hip_z - knee_z) ** 2 - dy ** 2)
    p["pelvis"] = np.array([hip_x, shift, hip_z])
    along = engine.REST.bones["foot.L"]["tail"] - engine.REST.bones["foot.L"]["head"]
    flat_pitch = 180.0 - math.degrees(math.atan2(-along[2], along[0]))           # the left foot lies on its instep, the toes pointing back
    _leg_by_joints(p, "L", (knee_x, y_l, knee_z), (knee_x - dims.SHIN, y_l, knee_z), flat_pitch, 0.0)
    ankle_r = (knee_x - math.sqrt(dims.SHIN ** 2 - 0.105 ** 2), y_r, knee_z + 0.105)    # the same foot on its toes as in the prostration
    _leg_by_joints(p, "R", (knee_x, y_r, knee_z), ankle_r, 80.0, -(80.0 + TOE_DOWN_AT_REST))
    return hip_x


def _hands_on_thighs(p, hip_x):
    for s in "LR":
        _arm(p, s, (hip_x + 0.27, K[s] * 0.12, 0.205), (1, 0, -0.1), (0, 0, -1), (-0.5, K[s] * 0.8, 0.3))


def jalsa():
    """The short sitting between the two prostrations: back straight, hands on the thighs, eyes down."""
    p = _pose()
    hip_x = _sit(p)
    p["head"] = 10
    _hands_on_thighs(p, hip_x)
    return p


def tashahhud():
    """The last sitting: the same, with the index finger of the right hand raised."""
    p = jalsa()
    p["arms"]["R"]["index"] = 28
    return p


def rest():
    """The pose the clothes are made around: standing, the arms a little out. The cloth starts here."""
    p = _pose()
    p["pelvis"] = np.array([0.0, 0.0, dims.HIP_Z])
    for s in "LR":
        _ball(p, s, dims.BALL[0], 0.095)
        p["legs"][s]["pole"] = np.array([1.0, 0.0, 0.0])
        hand, fore, upper = (engine.REST.bones[f"{b}.{s}"] for b in ("hand", "forearm", "upper_arm"))
        _arm(p, s, fore["tail"], hand["dir"], hand["side"], upper["side"])
    return p
