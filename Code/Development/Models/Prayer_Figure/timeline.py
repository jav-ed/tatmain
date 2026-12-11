"""Poses over time: blend two poses, and play a list of keyed poses with eased movement between them. numpy only."""
import numpy as np

import engine


def ease(t):
    t = min(max(t, 0.0), 1.0)
    return t * t * (3 - 2 * t)


def _mix(a, b, t, name=""):
    """Blend any piece of a pose: numbers and positions linearly, directions by their normalised blend, dictionaries field by field."""
    if isinstance(a, dict):
        return {k: _mix(a[k], b[k], t, k) for k in a}
    if isinstance(a, tuple):
        return tuple(_mix(x, y, t) for x, y in zip(a, b))
    if isinstance(a, np.ndarray):
        m = (1 - t) * a + t * b
        if name in ("hand_d", "hand_n", "pole", "side", "thigh", "shin"):
            return m / np.linalg.norm(m)
        return m
    return (1 - t) * a + t * b


def blend(a, b, t):
    a_ball, b_ball = all("ball" in a["legs"][s] for s in "LR"), all("ball" in b["legs"][s] for s in "LR")
    if not (a_ball and b_ball):                              # the legs blend as bone directions unless both feet are placed by the ball
        a, b = (x if all("thigh" in x["legs"][s] for s in "LR") else engine.legs_to_bones(x) for x in (a, b))
    return _mix(a, b, t)


class Timeline:
    """keys: [(seconds, pose)] in order. The pose at a time is the eased blend of the two keys around it; before the first and after the last it holds."""

    def __init__(self, keys):
        self.keys = keys
        for (t0, _), (t1, _) in zip(keys, keys[1:]):
            if t1 <= t0:
                raise ValueError(f"the keys of a timeline must be in time order: {t0} then {t1}")

    @property
    def length(self):
        return self.keys[-1][0]

    def at(self, seconds):
        if seconds <= self.keys[0][0]:
            return self.keys[0][1]
        for (t0, a), (t1, b) in zip(self.keys, self.keys[1:]):
            if seconds <= t1:
                return blend(a, b, ease((seconds - t0) / (t1 - t0)))
        return self.keys[-1][1]
