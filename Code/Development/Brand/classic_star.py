"""Geometry of Tatmain's original gold star. Only make_icons.py writes platform resources."""
import math
from collections.abc import Callable

from PIL import Image, ImageDraw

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


def vector(color: str, circle_data: Callable[[float, float, float], str]) -> str:
    """The foreground as an Android vector drawable: the ring is a star with a star cut out (even-odd fill), and the dot on top."""
    c = VECTOR_SIZE / 2
    outer = VECTOR_SIZE * OUTER_TO_CANVAS
    ring = path_data(star_points(c, c, outer)) + " " + path_data(star_points(c, c, outer * HOLE_TO_STAR))
    dot = circle_data(c, c, outer * DOT_TO_STAR)
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Written by Code/Development/Brand/make_icons.py, do not edit by hand. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{VECTOR_SIZE}dp" android:height="{VECTOR_SIZE}dp" '
        f'android:viewportWidth="{VECTOR_SIZE}" android:viewportHeight="{VECTOR_SIZE}">\n'
        f'    <path android:fillColor="{color}" android:fillType="evenOdd" android:pathData="{ring}" />\n'
        f'    <path android:fillColor="{color}" android:pathData="{dot}" />\n'
        '</vector>\n'
    )


def picture(size: int, corner: float, star_scale: float) -> Image.Image:
    """Draw at four times the final size to smooth the edges."""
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
    return image.resize((size, size), Image.Resampling.LANCZOS)
