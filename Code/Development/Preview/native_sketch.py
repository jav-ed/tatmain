"""Shared native mockup material: the app's bundled Latin fonts, Light palette and existing Lucide paths.

For composition previews only; the real Compose renderer proves the implemented screen.
"""
import base64
import html
import re
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]


def icon(name: str, size: int = 22) -> str:
    source = (REPO / "shared/src/commonMain/kotlin/com/example/quran/core/design/icons/LucideIcons.kt").read_text()
    matches = [line for line in source.splitlines() if f"val {name}:" in line]
    if len(matches) != 1:
        raise ValueError(f"Expected one existing Lucide icon {name}, got {len(matches)}")
    paths = re.findall(r'stroke\("([^\"]+)"\)', matches[0])
    if not paths:
        raise ValueError(f"Icon {name} has no supported stroke paths; do not substitute a different drawing")
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + "".join(f'<path d="{html.escape(path)}"/>' for path in paths) + "</svg>"


def document(title: str, body: str, styles: str, width: int = 360, height: int = 844) -> str:
    source = (REPO / "shared/src/commonMain/kotlin/com/example/quran/core/design/theme/AppTheme.kt").read_text()
    matches = [line for line in source.splitlines() if line.strip().startswith('Light("Light",')]
    if len(matches) != 1:
        raise ValueError(f"Expected one Light palette in AppTheme.kt, got {len(matches)}")
    light = matches[0]
    palette = dict(re.findall(r"(paper|raised|ink|accent|gold) = Color\(0xFF([0-9A-F]{6})\)", light))
    if len(palette) != 5:
        raise ValueError("The Light palette shape changed; update the sketch reader against AppTheme.kt")
    fonts = []
    for face, filename in [("Figtree", "figtree.ttf"), ("Newsreader", "newsreader.ttf")]:
        data = base64.b64encode((REPO / "shared/build/generated/appResources/font" / filename).read_bytes()).decode()
        fonts.append(f'@font-face{{font-family:{face};src:url(data:font/ttf;base64,{data}) format("truetype");font-weight:100 900;font-display:block}}')
    variables = ";".join(f"--{name}:#{value}" for name, value in palette.items())
    base = f"*{{box-sizing:border-box}}html,body{{margin:0;width:{width}px;height:{height}px;overflow:hidden}}body{{{variables};background:var(--paper);color:var(--ink);font:16px/1.375 Figtree,sans-serif}}"
    return f'<!doctype html>\n<html lang="en"><head><meta charset="utf-8"><title>{html.escape(title)}</title><style>{"".join(fonts)}{base}{styles}</style></head><body>{body}</body></html>\n'
