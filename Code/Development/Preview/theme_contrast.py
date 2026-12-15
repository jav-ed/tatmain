#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Measure the contrast of every colour role in every theme, from the palettes in the Kotlin source (WCAG 2.x), and mark what is too weak.

The sibling of contrast.py: that one measures the pixels of a picture, this one measures the palettes themselves, theme by theme and role by role, on the surface the role
really sits on (a translucent role is laid over its surface first, as ThemeContrastTest does). The palettes, the opacity steps and the maths of `toColors()` (including the
text gold, the gold and the quiet lines of the dark glass, which are moved only as far as they need to read) are read from `core/design/theme/` (ThemePalette.kt, AppTheme.kt,
themes/ink/InkPalettes.kt, Contrast.kt), so there is nothing to retype and a new theme shows up by itself. When `toColors()` changes, change `derive()` below the same way.

  theme_contrast.py                     the table of all themes, a "!" after a ratio that is under what its role needs
  theme_contrast.py --only Light,Night  only these themes
  theme_contrast.py --fails             only the rows where some theme fails
  theme_contrast.py --md                the same as a Markdown table (for a record page)

Needs: 4.5 for text under 24 sp (18.7 sp when bold: the strict WCAG reading of "large text", so the 14 sp Medium labels and the 22 sp entries are NOT large), 3.0 for large text and
for the parts of a control that tell what it is or what state it is in (WCAG 1.4.11). Decoration (hairlines, the lattice, the frame of a card) needs nothing and is shown
as information only. Compose mixes two colours in the Oklab space (`lerp`), and so does this script; a gradient and an overlay are mixed in sRGB.

Importable too (`from theme_contrast import themes, ratio, over, mix`), for drawing versions of a colour before building one.
"""
import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
THEME_DIR = ROOT / "shared/src/commonMain/kotlin/com/example/quran/core/design/theme"
COMPONENTS = ROOT / "shared/src/commonMain/kotlin/com/example/quran/core/design/components"

TEXT, SIGN = 4.5, 3.0


def parse_hex(value):
    number = int(value, 16)
    return ((number >> 16 & 255) / 255, (number >> 8 & 255) / 255, (number & 255) / 255)


def to_hex(rgb):
    return "".join(f"{round(max(0, min(1, channel)) * 255):02X}" for channel in rgb)


def linear(channel):
    return channel / 12.92 if channel <= 0.04045 else ((channel + 0.055) / 1.055) ** 2.4


def luminance(rgb):
    red, green, blue = (linear(channel) for channel in rgb)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue


def ratio(a, b):
    la, lb = luminance(a), luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)


def over(ink, alpha, behind):
    """The colour `ink` at `alpha` laid over `behind`, mixed in sRGB as the screen does."""
    return tuple(i * alpha + b * (1 - alpha) for i, b in zip(ink, behind))


def mix(a, b, share):
    """Compose's `lerp(a, b, share)`: a straight line between the two colours in the Oklab space."""
    la, lb = to_oklab(a), to_oklab(b)
    return from_oklab(tuple(x + (y - x) * share for x, y in zip(la, lb)))


def to_oklab(rgb):
    red, green, blue = (linear(channel) for channel in rgb)
    l = (0.4122214708 * red + 0.5363325363 * green + 0.0514459929 * blue) ** (1 / 3)
    m = (0.2119034982 * red + 0.6806995451 * green + 0.1073969566 * blue) ** (1 / 3)
    s = (0.0883024619 * red + 0.2817188376 * green + 0.6299787005 * blue) ** (1 / 3)
    return (
        0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s,
    )


def from_oklab(lab):
    big_l, a, b = lab
    l = (big_l + 0.3963377774 * a + 0.2158037573 * b) ** 3
    m = (big_l - 0.1055613458 * a - 0.0638541728 * b) ** 3
    s = (big_l - 0.0894841775 * a - 1.2914855480 * b) ** 3
    channels = (
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
    )
    return tuple(max(0.0, min(1.0, 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055)) for c in channels)


def readable(color, toward, surfaces, minimum):
    """Contrast.kt `readable`: `color` moved toward `toward` by the least share (1% steps) that reads on every surface, and itself where it reads already."""
    if all(ratio(color, surface) >= minimum for surface in surfaces):
        return color
    for percent in range(1, 101):
        moved = mix(color, toward, percent / 100)
        if all(ratio(moved, surface) >= minimum for surface in surfaces):
            return moved
    raise SystemExit(f"theme_contrast.py: {to_hex(color)} cannot be read on {[to_hex(s) for s in surfaces]} even when it is all {to_hex(toward)}")


def quiet_opacity(ink, surface, floor, minimum):
    """Contrast.kt `quietOpacity`: the least opacity from `floor` up at which `ink` reads on `surface`."""
    for percent in range(round(floor * 100), 101):
        if ratio(over(ink, percent / 100, surface), surface) >= minimum:
            return percent / 100
    raise SystemExit(f"theme_contrast.py: {to_hex(ink)} cannot be read on {to_hex(surface)} even when it is opaque")


def constant(source, name):
    match = re.search(rf"\b{name}\s*=\s*([\d.]+)f?\b", source)
    if match is None:
        raise SystemExit(f"theme_contrast.py: the constant {name} is not in the source any more, update the script")
    return float(match.group(1))


def read_constants():
    palette = (THEME_DIR / "ThemePalette.kt").read_text()
    steps = {}
    pattern = r"val (\w+) = OpacitySteps\(secondaryText = ([\d.]+)f, divider = ([\d.]+)f, highlight = ([\d.]+)f, scrim = ([\d.]+)f, veil = ([\d.]+)f, edge = ([\d.]+)f\)"
    for name, *values in re.findall(pattern, palette):
        steps[name] = dict(zip(("secondary", "divider", "highlight", "scrim", "veil", "edge"), map(float, values)))
    gold_light = re.search(r"HERO_GOLD_LIGHT = Color\(0xFF([0-9A-Fa-f]{6})\)", palette)
    if not steps or gold_light is None:
        raise SystemExit("theme_contrast.py: ThemePalette.kt changed shape (OpacitySteps or HERO_GOLD_LIGHT not found), update the script")
    hero = {name: constant(palette, name) for name in ("HERO_SHADE", "HERO_SINK_TOP", "HERO_SINK_BOTTOM", "HERO_GOLD_SHARE", "HERO_QUIET_FLOOR", "LENS_LIFT", "LENS_SINK", "LENS_QUIET_FLOOR")}
    hero["HERO_GOLD_LIGHT"] = parse_hex(gold_light.group(1))
    hero["READABLE"] = constant((THEME_DIR / "Contrast.kt").read_text(), "READABLE_CONTRAST")
    signs = {
        "off_knob": constant((COMPONENTS / "rows/SwitchRow.kt").read_text(), "OFF_KNOB"),
    }
    return steps, hero, signs


def derive(raw, steps, hero):
    """The Python mirror of `ThemePalette.toColors()`: every role of a theme as an sRGB triple (a translucent role keeps its alpha beside it)."""
    dark = raw["isDark"]
    step = raw["inlineSteps"] or steps[raw["steps"] or ("DARK_STEPS" if dark else "LIGHT_STEPS")]
    paper, raised, ink, accent, gold = (raw[key] for key in ("paper", "raised", "ink", "accent", "gold"))
    tint = raw["highlightTint"] or gold
    line = raw["lineTint"] or gold
    foot, on_foot = raw["foot"] or accent, raw["onFoot"] or paper
    highlighted = over(tint, step["highlight"], paper)
    readable_at = hero["READABLE"]
    hero_start = mix(accent, paper, hero["HERO_SINK_TOP"]) if dark else accent
    on_hero = ink if dark else paper
    hero_gold = gold if dark else mix(gold, hero["HERO_GOLD_LIGHT"], hero["HERO_GOLD_SHARE"])
    lens = mix(paper, ink, hero["LENS_LIFT"]) if dark else mix(ink, (0, 0, 0), hero["LENS_SINK"])
    on_lens = ink if dark else paper
    return {
        "paper": paper, "raised": raised, "ink": ink, "accent": accent, "gold": gold, "onAccent": paper, "line": line, "foot": foot, "onFoot": on_foot,
        "secondary_alpha": step["secondary"], "divider_alpha": step["divider"], "edge_alpha": step["edge"],
        "highlighted": highlighted,
        "ornamentText": readable(gold, ink, [paper, raised, highlighted], readable_at),
        "hero": hero_start,
        "heroDeep": mix(accent, paper, hero["HERO_SINK_BOTTOM"]) if dark else mix(accent, (0, 0, 0), hero["HERO_SHADE"]),
        "onHero": on_hero,
        "heroOrnament": readable(hero_gold, hero["HERO_GOLD_LIGHT"], [hero_start], readable_at),
        "heroQuiet_alpha": quiet_opacity(on_hero, hero_start, hero["HERO_QUIET_FLOOR"], readable_at),
        "lens": lens,
        "onLens": on_lens,
        "lensGold": readable(hero_gold, hero["HERO_GOLD_LIGHT"], [lens], readable_at),
        "lensQuiet_alpha": quiet_opacity(on_lens, lens, hero["LENS_QUIET_FLOOR"], readable_at),
    }


def palette(source):
    """The fields of one `ThemePalette(...)` call, as `derive()` takes them; a field the call leaves out is None."""
    raw = {key: parse_hex(value[2:]) for key, value in re.findall(r"\b(paper|raised|ink|accent|gold|highlightTint|lineTint|foot|onFoot) = Color\(0x(\w{8})\)", source)}
    for key in ("highlightTint", "lineTint", "foot", "onFoot"):
        raw.setdefault(key, None)
    raw["isDark"] = "isDark = true" in source
    inline = re.search(r"steps = OpacitySteps\(", source)
    named = re.search(r"steps = (\w+)", source)
    raw["steps"] = None if inline or not named else named.group(1)
    raw["inlineSteps"] = None
    if inline:
        values = dict((name, float(value)) for name, value in re.findall(r"(secondaryText|divider|highlight|scrim|veil|edge) = ([\d.]+)f", source))
        values["secondary"] = values.pop("secondaryText")
        raw["inlineSteps"] = values
    return raw


def ink_palettes():
    """The faces of the Ink look, by the name AppTheme.kt calls them (`InkPalettes.light`)."""
    source = (THEME_DIR / "themes/ink/InkPalettes.kt").read_text()
    found = {}
    for name, body in re.findall(r"val (\w+) = ThemePalette\((.*?)\n    \)\n", source, re.S):
        found[f"InkPalettes.{name}"] = palette(body)
    if not found:
        raise SystemExit("theme_contrast.py: no palette found in InkPalettes.kt, update the script")
    return found


def themes():
    """All themes of AppTheme.kt: {name: derived colours}, and the sizes of the signs. The order is the order of the enum."""
    steps, hero, signs = read_constants()
    named = ink_palettes()
    found = {}
    for line in (THEME_DIR / "AppTheme.kt").read_text().splitlines():
        head = re.match(r'\s*(\w+)\("([^"]+)",\s*Look\.\w+,\s*(ThemePalette\(|InkPalettes\.\w+)', line)
        if head is None:
            continue
        raw = palette(line) if head.group(3) == "ThemePalette(" else named[head.group(3)]
        found[head.group(2)] = derive(raw, steps, hero)
    if not found:
        raise SystemExit("theme_contrast.py: no theme found in AppTheme.kt, update the script")
    return found, signs


def rows(signs):
    """The roles: (group, label, need, function that takes a theme's colours and returns (ink, behind)). A label names the role so a reader can find the call sites."""

    def secondary(c, behind):
        return over(c["ink"], c["secondary_alpha"], behind)

    def edge(c, surface):
        return over(c["ink"], c["edge_alpha"], c[surface])

    def quiet(c, end):
        return over(c["onHero"], c["heroQuiet_alpha"], c[end])

    text = [
        ("ink", "Body ink on the page", TEXT, lambda c: (c["ink"], c["paper"])),
        ("ink", "Body ink on a raised card", TEXT, lambda c: (c["ink"], c["raised"])),
        ("secondary", "Caption / hint / unchosen tab on the page", TEXT, lambda c: (secondary(c, c["paper"]), c["paper"])),
        ("secondary", "Caption / hint / unchosen tab on a raised card", TEXT, lambda c: (secondary(c, c["raised"]), c["raised"])),
        ("accent", "Accent text (chosen name, link) on the page", TEXT, lambda c: (c["accent"], c["paper"])),
        ("accent", "Accent text on a raised card", TEXT, lambda c: (c["accent"], c["raised"])),
        ("accent", "Button label (paper on the accent)", TEXT, lambda c: (c["onAccent"], c["accent"])),
        ("gold", "Gold text (ornamentText: label, caption) on the page", TEXT, lambda c: (c["ornamentText"], c["paper"])),
        ("gold", "Gold text on a raised card", TEXT, lambda c: (c["ornamentText"], c["raised"])),
        ("gold", "Gold text on the ayah that is highlighted", TEXT, lambda c: (c["ornamentText"], c["highlighted"])),
        ("gold", "Gold 34 sp title (ornament, large text) on the page", SIGN, lambda c: (c["gold"], c["paper"])),
        ("foot", "Word on the foot of a sheet (onFoot on foot)", TEXT, lambda c: (c["onFoot"], c["foot"])),
        ("hero", "Number on the dark glass, lighter end", TEXT, lambda c: (c["onHero"], c["hero"])),
        ("hero", "Number on the dark glass, deeper end", TEXT, lambda c: (c["onHero"], c["heroDeep"])),
        ("hero", "Quiet words (heroQuiet) on the dark glass, lighter end", TEXT, lambda c: (quiet(c, "hero"), c["hero"])),
        ("hero", "Quiet words on the dark glass, deeper end", TEXT, lambda c: (quiet(c, "heroDeep"), c["heroDeep"])),
        ("lens", "Number on the edge lens (onLens)", TEXT, lambda c: (c["onLens"], c["lens"])),
        ("lens", "Words and ruler figures on the edge lens (lensQuiet)", TEXT, lambda c: (over(c["onLens"], c["lensQuiet_alpha"], c["lens"]), c["lens"])),
        ("lens", "Gold pointer on the edge lens (lensGold)", SIGN, lambda c: (c["lensGold"], c["lens"])),
    ]
    sign = [
        ("sign", "Gold line / ring / icon (ornament) on the page", SIGN, lambda c: (c["gold"], c["paper"])),
        ("sign", "Gold pointer on the dark glass (heroOrnament)", SIGN, lambda c: (c["heroOrnament"], c["hero"])),
        ("sign", "Edge of an unchosen ring on the page", SIGN, lambda c: (edge(c, "paper"), c["paper"])),
        ("sign", "Edge of an unchosen ring on a raised card", SIGN, lambda c: (edge(c, "raised"), c["raised"])),
        ("sign", "Switch outline when off (edge) on the page", SIGN, lambda c: (edge(c, "paper"), c["paper"])),
        ("sign", f"Switch knob when off ({signs['off_knob']:g} of the ink) on the page", SIGN, lambda c: (over(c["ink"], signs["off_knob"], c["paper"]), c["paper"])),
        ("sign", "Field outline (edge) on the raised field", SIGN, lambda c: (edge(c, "raised"), c["raised"])),
        ("sign", "Field outline against the page around it", SIGN, lambda c: (edge(c, "raised"), c["paper"])),
        ("info", "Hairline (the divider) on the page: decoration", None, lambda c: (over(c["line"], c["divider_alpha"], c["paper"]), c["paper"])),
        ("info", "Ground of a sheet's foot against the sheet: its word names it", None, lambda c: (c["foot"], c["raised"])),
    ]
    return text, sign


def collect(only=None):
    found, signs = themes()
    if only:
        missing = [name for name in only if name not in found]
        if missing:
            raise SystemExit(f"theme_contrast.py: no theme called {missing}, the themes are {list(found)}")
        found = {name: found[name] for name in only}
    text, sign = rows(signs)
    table = []
    for group, label, need, measure in text + sign:
        values = []
        for colors in found.values():
            ink, behind = measure(colors)
            values.append(ratio(ink, behind))
        table.append((group, label, need, values))
    return list(found), table


def cell(value, need, md=False):
    mark = "!" if need is not None and value < need else " "
    return f"**{value:.2f}**" if md and mark == "!" else f"{value:.2f}{'' if md else mark}"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--only", help="comma separated theme names, e.g. Light,Night")
    parser.add_argument("--fails", action="store_true", help="only the rows where at least one theme is under its need")
    parser.add_argument("--md", action="store_true", help="print a Markdown table")
    args = parser.parse_args()
    names, table = collect(args.only.split(",") if args.only else None)
    if args.fails:
        table = [row for row in table if row[2] is not None and min(row[3]) < row[2]]
    if args.md:
        print("| Role | Needs | " + " | ".join(names) + " |")
        print("| --- | --- | " + " | ".join("---:" for _ in names) + " |")
        for _, label, need, values in table:
            print(f"| {label} | {'' if need is None else f'{need:g}'} | " + " | ".join(cell(v, need, md=True) for v in values) + " |")
        return
    width = max(len(label) for _, label, _, _ in table) if table else 0
    print(f"{'':{width}}  need  " + " ".join(f"{name[:8]:>8}" for name in names))
    last = None
    for group, label, need, values in table:
        if last is not None and group != last and group in ("sign", "info"):
            print()
        last = group
        print(f"{label:{width}}  {'' if need is None else f'{need:g}':>4}  " + " ".join(f"{cell(v, need):>8}" for v in values))
    print("\n! = under what the role needs (4.5 text, 3 large text and signs). The order of the columns is the order of AppTheme.")


if __name__ == "__main__":
    sys.exit(main())
