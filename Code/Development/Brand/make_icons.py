#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = ["pillow"]
# ///
"""Draw the default water drop and optional Classic icon from one source for each mark.

The default icon is a drop drawn as one line, with a dot at its heart, in cream on black (owner, 2026-12-04): the Quran comes to the heart
the way water comes to dead earth. The website draws the same drop from the same numbers (Tatmain_Web src/Utils/Brand/drop_Geometry.ts,
its reasons in Tatmain_Web Project_Manag/Docs/Decisions/the_Mark.md); change both together. It carries no letters on purpose. The
Arabic word of the name is shown inside the app, taken from the imported text, and not on a home screen icon
(Project_Manag/Docs/Brand/app_Name.md).

    make_icons.py            # writes the Android resources, the iOS app icon and the desktop window icon
    make_icons.py --check    # check both launcher marks
    make_icons.py --check PATH_TO_BUILD_TREE  # check an isolated copy using this checkout's generator

Android gets an adaptive icon (a vector foreground, a colour background and a one-colour version for themed icons, Android 13) and
plain pictures for Android 7, which has no adaptive icons. iOS gets one 1024 picture without transparency, which is what Xcode
wants. Desktop gets one 512 picture for the window.
"""
import argparse
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

import classic_star

ROOT = Path(__file__).resolve().parents[3]

CREAM = "#F2EFE8"
GROUND = "#0B0B0C"

# The drop as shares of the icon's square tile (Tatmain_Web drop_Geometry.ts, DROP): the point, the round part's centre and
# radius, the line's width, and the dot under the round part's centre.
TIP = 10 / 64
CENTRE = 34 / 64
RADIUS = 13 / 64
STROKE = 3.4 / 64
DOT_Y = 35 / 64
DOT_R = 4.6 / 64
# How the sides run from the point into the round part (drop_Geometry.ts: SHOULDER, NECK, SIDE).
SHOULDER = 0.45
NECK = 0.35
SIDE = 0.9

VECTOR_SIZE = 108
# An adaptive icon shows the middle 72 of its 108 (the rest is cut by the launcher's mask), so the tile of the drop is that middle.
VECTOR_TILE = 72


def drop_curves(cx: float, top: float, cy: float, r: float) -> tuple[list[tuple[float, float]], list[tuple[float, float]]]:
    """The two cubic sides of the drop, from the point down to the round part's left and right ends, as four control points each."""
    k = (cy - top) * SHOULDER
    right = [(cx, top), (cx + k * NECK, top + k), (cx + r, cy - r * SIDE), (cx + r, cy)]
    left = [(cx - r, cy), (cx - r, cy - r * SIDE), (cx - k * NECK, top + k), (cx, top)]
    return right, left


def drop_data(cx: float, top: float, cy: float, r: float) -> str:
    """The drop's outline as path data, the same commands as drop_Outline in drop_Geometry.ts."""
    right, left = drop_curves(cx, top, cy, r)
    f = lambda p: f"{p[0]:.2f},{p[1]:.2f}"
    return (f"M{f(right[0])} C{f(right[1])} {f(right[2])} {f(right[3])} A{r:.2f},{r:.2f} 0 0 1 {f(left[0])} "
            f"C{f(left[1])} {f(left[2])} {f(left[3])} Z")


def drop_points(cx: float, top: float, cy: float, r: float, steps: int = 96) -> list[tuple[float, float]]:
    """The drop's outline as a closed run of points, for drawing a picture (Pillow draws no curves)."""
    def bezier(p: list[tuple[float, float]], t: float) -> tuple[float, float]:
        u = 1 - t
        return (u**3 * p[0][0] + 3 * u * u * t * p[1][0] + 3 * u * t * t * p[2][0] + t**3 * p[3][0],
                u**3 * p[0][1] + 3 * u * u * t * p[1][1] + 3 * u * t * t * p[2][1] + t**3 * p[3][1])
    right, left = drop_curves(cx, top, cy, r)
    points = [bezier(right, i / steps) for i in range(steps + 1)]
    # The round part, from the right end through the bottom to the left end (angles 0 to pi, y grows downwards).
    points += [(cx + r * math.cos(math.pi * i / steps), cy + r * math.sin(math.pi * i / steps)) for i in range(1, steps)]
    points += [bezier(left, i / steps) for i in range(steps + 1)]
    return points


def circle_data(cx: float, cy: float, r: float) -> str:
    return f"M{cx - r:.2f},{cy:.2f} a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0 Z"


def vector(color: str) -> str:
    """The foreground as an Android vector drawable: the drop as a stroked line and the dot, on the middle 72 of the 108."""
    o = (VECTOR_SIZE - VECTOR_TILE) / 2
    t = VECTOR_TILE
    drop = drop_data(o + t / 2, o + t * TIP, o + t * CENTRE, t * RADIUS)
    dot = circle_data(o + t / 2, o + t * DOT_Y, t * DOT_R)
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{VECTOR_SIZE}dp" android:height="{VECTOR_SIZE}dp" '
        f'android:viewportWidth="{VECTOR_SIZE}" android:viewportHeight="{VECTOR_SIZE}">\n'
        f'    <path android:fillColor="#00000000" android:strokeColor="{color}" android:strokeWidth="{t * STROKE:.2f}" '
        f'android:strokeLineJoin="round" android:pathData="{drop}" />\n'
        f'    <path android:fillColor="{color}" android:pathData="{dot}" />\n'
        '</vector>\n'
    )


def adaptive(name: str) -> str:
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        f'    <background android:drawable="@color/{name}_background" />\n'
        f'    <foreground android:drawable="@drawable/{name}_foreground" />\n'
        f'    <monochrome android:drawable="@drawable/{name}_monochrome" />\n'
        '</adaptive-icon>\n'
    )


def picture(size: int, corner: float, drop_scale: float) -> Image.Image:
    """The icon as a picture: drawn four times larger and brought down, which gives smooth edges. drop_scale shrinks the drop
    for the round icon, whose circle cuts more of the tile."""
    big = size * 4
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    if corner > 0:
        draw.rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * corner), fill=GROUND)
    else:
        draw.rectangle((0, 0, big, big), fill=GROUND)
    # The drop on a tile of `t` centred in the picture, so a smaller drop stays centred.
    t = big * drop_scale
    o = (big - t) / 2
    outline = drop_points(o + t / 2, o + t * TIP, o + t * CENTRE, t * RADIUS)
    # The line as a round brush along the outline: Pillow's line joints leave ticks where many short segments meet, a brush
    # leaves a smooth edge and a round join at the point, as the vector's strokeLineJoin does.
    w = t * STROKE / 2
    for (x0, y0), (x1, y1) in zip(outline, outline[1:] + outline[:1]):
        steps = max(1, math.ceil(math.dist((x0, y0), (x1, y1)) / (w / 8)))
        for i in range(steps):
            x, y = x0 + (x1 - x0) * i / steps, y0 + (y1 - y0) * i / steps
            draw.ellipse((x - w, y - w, x + w, y + w), fill=CREAM)
    c, r = o + t * DOT_Y, t * DOT_R
    draw.ellipse((big / 2 - r, c - r, big / 2 + r, c + r), fill=CREAM)
    return image.resize((size, size), Image.Resampling.LANCZOS)


def classic_vector(color: str) -> str:
    return classic_star.vector(color, circle_data)


def files() -> dict[Path, bytes | Image.Image]:
    res = ROOT / "androidApp/src/main/res"
    ios = ROOT / "iosApp/iosApp/Assets.xcassets"
    previews = ROOT / "shared/src/commonMain/composeResources/drawable"
    out: dict[Path, bytes | Image.Image] = {
        ROOT / "desktopApp/src/main/resources/icon.png": picture(512, corner=0.22, drop_scale=1.0),
    }
    # Keep both the chooser and the platform artwork in step with the same two drawings.
    for name, asset, preview, ground, foreground, draw, scale, rounded in (
        ("ic_launcher", "AppIcon", "drop", GROUND, vector, picture, 1.0, 0.88),
        ("ic_classic", "Classic", "classic", classic_star.GREEN, classic_vector, classic_star.picture, 0.34, 0.30),
    ):
        ink = CREAM if name == "ic_launcher" else classic_star.GOLD
        out[res / f"drawable/{name}_foreground.xml"] = foreground(ink).encode()
        out[res / f"drawable/{name}_monochrome.xml"] = foreground("#FF000000").encode()
        out[res / f"values/{name}_background.xml"] = (
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
            f'<resources>\n    <color name="{name}_background">{ground}</color>\n</resources>\n'
        ).encode()
        for suffix in ("", "_round"):
            out[res / f"mipmap-anydpi-v26/{name}{suffix}.xml"] = adaptive(name).encode()
        out[ios / f"{asset}.appiconset/icon-1024.png"] = draw(1024, 0, scale)
        out[previews / f"app_icon_{preview}.png"] = draw(192, 0, scale)
        for folder, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
            out[res / f"mipmap-{folder}/{name}.png"] = draw(size, 0.18, scale)
            out[res / f"mipmap-{folder}/{name}_round.png"] = draw(size, 0.5, rounded)
    return out


def encode(content: bytes | Image.Image) -> bytes:
    if isinstance(content, bytes):
        return content
    from io import BytesIO

    buffer = BytesIO()
    # No metadata and a fixed compression, so the same picture is always the same bytes.
    content.save(buffer, "PNG", optimize=True)
    return buffer.getvalue()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    # A previous checkout can contain a perfectly consistent generator and icon for a retired mark.
    parser.add_argument("--check", nargs="?", const=ROOT, type=Path, metavar="TREE",
                        help="check both app icons against the platform files in TREE (default: this checkout) without writing")
    args = parser.parse_args()
    target = args.check.resolve() if args.check is not None else ROOT
    if not (target / "androidApp/src/main/AndroidManifest.xml").is_file():
        parser.error(f"Cannot check Tatmain icons in {target}: expected androidApp/src/main/AndroidManifest.xml")
    differing = []
    for path, content in files().items():
        data = encode(content)
        if args.check is not None:
            actual = target / path.relative_to(ROOT)
            if not actual.is_file() or actual.read_bytes() != data:
                differing.append(actual)
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        print(f"wrote {path.relative_to(ROOT)}")
    if differing:
        print(f"Expected the Water drop and Classic app icons in {target}. Missing or outdated files:", file=sys.stderr)
        for path in differing:
            print(f"  {path.relative_to(target)}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
