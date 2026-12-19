#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = ["pillow", "resvg-py==0.5.0"]
# ///
"""Draw the default water drop and optional Classic icon from one source for each mark.

The default icon is Morning Dew, the same cream silhouette on black as the shared app mark.
Only the platform tile and safe margins differ. See Project_Manag/Docs/Brand/app_Name.md.

    make_icons.py            # writes the Android resources, the iOS app icon and the desktop window icon
    make_icons.py --check    # check both launcher marks
    make_icons.py --check PATH_TO_BUILD_TREE  # check an isolated copy using this checkout's generator

Android gets an adaptive icon (a vector foreground, a colour background and a one-colour version for themed icons, Android 13) and
plain pictures for Android 7, which has no adaptive icons. iOS gets one 1024 picture without transparency, which is what Xcode
wants. Desktop gets one 512 picture for the window.
"""
import argparse
from io import BytesIO
import re

from resvg_py import svg_to_bytes
import sys
from pathlib import Path

from PIL import Image, ImageDraw

import classic_star

ROOT = Path(__file__).resolve().parents[3]

CREAM = "#F2EFE8"
GROUND = "#0B0B0C"

MARK = ROOT / "shared/src/commonMain/kotlin/com/example/quran/core/design/marks/tatmain/TatmainDrop.kt"
DROP, = re.findall(r'^internal const val MORNING_DEW = "([^"]+)"$', MARK.read_text(), re.MULTILINE)
# Preserve the launcher's existing visual weight inside its mask (48 of 72 visible units).
SCALE = 2 / 3


def circle_data(cx: float, cy: float, r: float) -> str:
    return f"M{cx - r:.2f},{cy:.2f} a{r:.2f},{r:.2f} 0 1,0 {2 * r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {-2 * r:.2f},0 Z"


def vector(color: str, *, scale: float = 72 * SCALE / 64) -> str:
    """The adaptive icon shows the middle 72 of 108. Keep the 64-unit path unmodified."""
    inset = (108 - 64 * scale) / 2
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <group android:scaleX="{scale}" android:scaleY="{scale}" android:translateX="{inset}" android:translateY="{inset}">
        <path android:fillColor="{color}" android:fillType="evenOdd" android:pathData="{DROP}" />
    </group>
</vector>
'''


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
    scale = SCALE * drop_scale
    inset = 32 * (1 - scale)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" width="{big}" height="{big}" viewBox="0 0 64 64">
        <path transform="translate({inset} {inset}) scale({scale})" fill="{CREAM}" fill-rule="evenodd" d="{DROP}"/>
    </svg>'''
    image.alpha_composite(Image.open(BytesIO(svg_to_bytes(svg_string=svg))).convert("RGBA"))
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
    # Android's splash draws the drop of the launcher icon at the same place and size whichever icon the reader chose, in the ink of the
    # theme it will open in (splash_themes.xml); the loading screen puts its own drop on the same pixels (LoadingScreen.kt).
    out[res / "drawable/splash_drop.xml"] = vector("?attr/splashDrop").encode()
    out[res / "drawable/ic_countdown.xml"] = vector("#FFFFFFFF", scale=108 / 64).encode()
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
