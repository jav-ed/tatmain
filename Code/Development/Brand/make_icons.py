#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = ["pillow"]
# ///
"""Draws the app icon of Tatmain and writes it for every platform from one description, so the icon is never edited by hand in three places.

The icon is the eight-pointed star of the Mushaf (the shape that numbers the ayahs in the app, see StarBadge.kt, sixteen points
alternating between the outer radius and 0.74 of it): a gold star ring on the deep green of the light theme, with a small gold
dot in the middle. It carries no letters on purpose. The Arabic word of the name is shown inside the app, taken from the imported
text, and not on a home screen icon (Project_Manag/Docs/Brand/app_Name.md).

    make_icons.py            # writes the Android resources, the iOS app icon and the desktop window icon
    make_icons.py --check    # fails when what is on disk is not what this script would write

Android gets an adaptive icon (a vector foreground, a colour background and a one-colour version for themed icons, Android 13) and
plain pictures for Android 7, which has no adaptive icons. iOS gets one 1024 picture without transparency, which is what Xcode
wants. Desktop gets one 512 picture for the window.
"""
import argparse
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]

GREEN = "#0E5C4A"
GOLD = "#D9B45E"

OUTER_TO_CANVAS = 28 / 108  # the star's tips lie inside the 66 of 108 that an adaptive icon always shows
INNER_RATIO = 0.74  # the plump star, as StarBadge draws it
HOLE_TO_STAR = 0.58  # how much of the star is cut out to make the ring
DOT_TO_STAR = 0.17
VECTOR_SIZE = 108


def star_points(cx: float, cy: float, radius: float) -> list[tuple[float, float]]:
    points = []
    for point in range(16):
        r = radius if point % 2 == 0 else radius * INNER_RATIO
        angle = -math.pi / 2 + point * (2 * math.pi / 16)
        points.append((cx + r * math.cos(angle), cy + r * math.sin(angle)))
    return points


def path_data(points: list[tuple[float, float]]) -> str:
    moves = " ".join(f"{'M' if i == 0 else 'L'}{x:.2f},{y:.2f}" for i, (x, y) in enumerate(points))
    return moves + " Z"


def circle_data(cx: float, cy: float, r: float) -> str:
    return f"M{cx - r:.2f},{cy:.2f} a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0 Z"


def vector(color_ring: str, color_dot: str | None) -> str:
    """The foreground as an Android vector drawable: the ring is a star with a star cut out (even-odd fill), and the dot on top."""
    c = VECTOR_SIZE / 2
    outer = VECTOR_SIZE * OUTER_TO_CANVAS
    ring = path_data(star_points(c, c, outer)) + " " + path_data(star_points(c, c, outer * HOLE_TO_STAR))
    dot = circle_data(c, c, outer * DOT_TO_STAR)
    dot_color = color_dot or color_ring
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{VECTOR_SIZE}dp" android:height="{VECTOR_SIZE}dp" '
        f'android:viewportWidth="{VECTOR_SIZE}" android:viewportHeight="{VECTOR_SIZE}">\n'
        f'    <path android:fillColor="{color_ring}" android:fillType="evenOdd" android:pathData="{ring}" />\n'
        f'    <path android:fillColor="{dot_color}" android:pathData="{dot}" />\n'
        '</vector>\n'
    )


def adaptive(round_icon: bool) -> str:
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@color/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        '</adaptive-icon>\n'
    )


def picture(size: int, corner: float, star_scale: float) -> Image.Image:
    """The icon as a picture: drawn four times larger and brought down, which gives smooth edges."""
    big = size * 4
    image = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    if corner > 0:
        draw.rounded_rectangle((0, 0, big - 1, big - 1), radius=int(big * corner), fill=GREEN)
    else:
        draw.rectangle((0, 0, big, big), fill=GREEN)
    c = big / 2
    outer = big * star_scale
    draw.polygon(star_points(c, c, outer), fill=GOLD)
    draw.polygon(star_points(c, c, outer * HOLE_TO_STAR), fill=GREEN)
    r = outer * DOT_TO_STAR
    draw.ellipse((c - r, c - r, c + r, c + r), fill=GOLD)
    return image.resize((size, size), Image.LANCZOS)


def files() -> dict[Path, bytes | Image.Image]:
    res = ROOT / "androidApp/src/main/res"
    out: dict[Path, bytes | Image.Image] = {
        res / "drawable/ic_launcher_foreground.xml": vector(GOLD, None).encode(),
        res / "drawable/ic_launcher_monochrome.xml": vector("#FF000000", None).encode(),
        res / "values/ic_launcher_background.xml": (
            '<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
            f'<resources>\n    <color name="ic_launcher_background">{GREEN}</color>\n</resources>\n'
        ).encode(),
        res / "mipmap-anydpi-v26/ic_launcher.xml": adaptive(False).encode(),
        res / "mipmap-anydpi-v26/ic_launcher_round.xml": adaptive(True).encode(),
        ROOT / "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon-1024.png": picture(1024, corner=0, star_scale=0.34),
        ROOT / "desktopApp/src/main/resources/icon.png": picture(512, corner=0.22, star_scale=0.34),
    }
    # Android 7 and older show a plain picture: a rounded square, and a round one for the launchers that ask for it.
    for folder, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        out[res / f"mipmap-{folder}/ic_launcher.png"] = picture(size, corner=0.18, star_scale=0.34)
        out[res / f"mipmap-{folder}/ic_launcher_round.png"] = picture(size, corner=0.5, star_scale=0.30)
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
    parser.add_argument("--check", action="store_true", help="fail when a file on disk differs from what would be written")
    args = parser.parse_args()
    differing = []
    for path, content in files().items():
        data = encode(content)
        if args.check:
            if not path.is_file() or path.read_bytes() != data:
                differing.append(path)
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        print(f"wrote {path.relative_to(ROOT)}")
    if differing:
        for path in differing:
            print(f"differs: {path.relative_to(ROOT)}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
