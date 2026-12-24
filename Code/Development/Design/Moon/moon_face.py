#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.11"
# dependencies = ["pillow", "numpy"]
# ///
"""Paint the full face of the moon that the calendar shows (feature/calendar/month/sky/MoonDisc.kt lights the part of it that the phase asks for).

ORIGIN: ours. The seas and the ground follow lunarDisc() of home_landscapes/moon.frag, with larger seas, because the calendar shows the disc at 136 dp and not as a whole landscape.
Run from anywhere: uv run Code/Development/Design/Moon/moon_face.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parents[4] / "shared/src/commonMain/composeResources/drawable/moon_face.webp"
SIDE = 480  # 136 dp on a phone of 3.5 px per dp


def hashed(x, y):
    a = np.stack([x * .1031, y * .1030, x * .0973]) % 1
    a = a + (a * (a[[1, 2, 0]] + 33.33)).sum(0)
    return ((a[0] + a[1]) * a[2]) % 1


def noise(x, y):
    ix, iy = np.floor(x), np.floor(y)
    fx, fy = x - ix, y - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    top = hashed(ix, iy) * (1 - fx) + hashed(ix + 1, iy) * fx
    low = hashed(ix, iy + 1) * (1 - fx) + hashed(ix + 1, iy + 1) * fx
    return top * (1 - fy) + low * fy


def cloud(x, y):
    value = .52 * noise(x, y)
    for shift, weight in ((13, .26), (17, .14), (0, .08)):
        x, y = 1.71 * x + 1.23 * y + shift, -1.23 * x + 1.71 * y + shift
        value = value + weight * noise(x, y)
    return value


def smooth(low, high, value):
    t = np.clip((value - low) / (high - low), 0, 1)
    return t * t * (3 - 2 * t)


def main() -> None:
    # Painted at twice the size and brought down, so the edge and the small craters are smooth.
    line = (np.arange(SIDE * 2) + .5) / SIDE - 1
    x, y = np.meshgrid(line, line)
    r = np.hypot(x, y)
    z = np.sqrt(np.clip(1 - r * r, 0, 1))
    # The pattern lies on a ball: it closes up towards the edge.
    sx, sy = x / (1 + .61 * z), y / (1 + .61 * z)
    minerals = cloud(sx * 2.7 + 3.14, sy * 2.7 + 8.17) * .80 + .20 * cloud(sx * 14, sy * 14)
    ground = .985 - .25 * smooth(.40, .72, minerals) + .077 * noise(sx * 63, sy * 63)
    face = np.array([1, .942, .799])[:, None, None] * ground * (.799 + .226 * np.sqrt(z))
    alpha = 1 - smooth(.985, 1., r)
    pixels = (np.clip(np.concatenate([face, alpha[None]]), 0, 1).transpose(1, 2, 0) * 255).astype("uint8")
    Image.fromarray(pixels, "RGBA").resize((SIDE, SIDE), Image.LANCZOS).save(OUT, quality=82, method=6)
    print(f"{OUT.name}: {OUT.stat().st_size / 1024:.1f} KB")


if __name__ == "__main__":
    main()
