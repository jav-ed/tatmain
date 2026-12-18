#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Draws the reference images of the navigation and look of the app (Project_Manag/Docs/Design/Navigation/linker_Navigation.md).

The images are the target the real screens are built and compared against, so they use the real thing wherever it exists: the colors of AppTheme.kt, the Lucide icons from the
Repos/lucide clone, the fonts the app ships (Newsreader for titles and numbers, Figtree for the interface, Amiri Quran for the Arabic names). Edit a screen below, run this file,
look at the PNG, and repeat until it is right.
  uv run mockups.py                          every screen, light and dark
  uv run mockups.py home light               one screen, one theme
Needs chromium and ImageMagick (magick) on the PATH. The text of the Quran is never drawn here: only the names of the surahs, which are the app's own labels.

The thesis, in one line: the page of a mushaf held in the hand. Calm and spacious, the Arabic big and beautiful, deep green as the one saturated color, gold only as a fine line
or a small mark, a serif for the voice and numbers, and exactly one strong moment per page (the hero of Continue reading, the sun arc, the live previews in Settings).

The structure (owner, 2026-10-12): the app opens on a main menu that shows the features themselves, laid out like the contents page of a book: the Quran's block on top, then
one calm line per feature that already says something (the next prayer, the day of the month, how many ayat are saved). A new feature is one more line, so the menu grows
without a new level. Every other page is opened from it and has a way back, and Settings is behind the gear.
"""
import math
import re
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[4]
LUCIDE = REPO / "Repos/lucide/icons"
FONTS = REPO.parent / "02_Quran_Resources/Fonts"
W, H = 412, 892  # dp of the phone the pictures are drawn for, shot at two pixels per dp
TALL = {"home_grown": 1250, "settings_tall": 1420}

THEMES = {
    "light": dict(paper="#FBF7EE", raised="#FFFFFF", ink="#1F2420", accent="#0E5C4A", gold="#A9812B", secondary=0.68, divider=0.22, tint=0.14,
                  hero="linear-gradient(150deg,#0F6A55 0%,#0B4A3C 100%)", hero_ink="#F8F2E4", hero_gold="#E3C77E"),
    "dark": dict(paper="#0F1512", raised="#17211C", ink="#E9E5D8", accent="#4FB59A", gold="#D2AE5C", secondary=0.62, divider=0.20, tint=0.18,
                 hero="linear-gradient(150deg,#1E4F42 0%,#13322A 100%)", hero_ink="#F3EEDF", hero_gold="#E3C77E"),
}


def icon(name, size=24, cls="", sw=None):
    svg = (LUCIDE / f"{name}.svg").read_text()
    svg = re.sub(r"<!--.*?-->", "", svg, flags=re.S)
    # The size is on the root tag, whose attributes are on lines of their own. A rect inside has a width and height too, on one line, and must keep them.
    svg, changed = re.subn(r'width="24"\s+height="24"', f'width="{size}" height="{size}"', svg, count=1)
    if changed != 1:
        sys.exit(f"The icon {name} has no 24 by 24 root tag, so its size cannot be set.")
    if sw:
        svg = svg.replace('stroke-width="2"', f'stroke-width="{sw}"')
    return svg.replace("<svg", f'<svg class="ic {cls}"', 1)


def lattice(color, opacity):
    """A field of overlapping circles, the six-fold lattice of Islamic geometry, so faint that it is felt more than seen. It is not the eight-pointed star."""
    r = 26
    dx, dy = r * 2, r * math.sqrt(3)
    return (f'<svg class="lat" width="100%" height="100%"><defs><pattern id="p" width="{dx}" height="{dy * 2}" patternUnits="userSpaceOnUse">'
            + "".join(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="{color}" stroke-opacity="{opacity}" stroke-width="1"/>'
                      for cx, cy in [(0, 0), (dx, 0), (r, dy), (0, dy * 2), (dx, dy * 2)])
            + '</pattern></defs><rect width="100%" height="100%" fill="url(#p)"/></svg>')


def css(theme):
    t = THEMES[theme]
    fig, news, amiri = FONTS / "Figtree/Figtree.ttf", FONTS / "Newsreader/Newsreader.ttf", FONTS / "Amiri/AmiriQuran.ttf"
    return f"""
@font-face {{ font-family:'Figtree'; src:url('file://{fig}'); font-weight:300 900; }}
@font-face {{ font-family:'Newsreader'; src:url('file://{news}'); font-weight:200 800; }}
@font-face {{ font-family:'Amiri Quran'; src:url('file://{amiri}'); }}
:root {{ --paper:{t['paper']}; --raised:{t['raised']}; --ink:{t['ink']}; --accent:{t['accent']}; --gold:{t['gold']}; --hero:{t['hero']}; --hero-ink:{t['hero_ink']}; --hero-gold:{t['hero_gold']};
  --secondary: color-mix(in srgb, {t['ink']} {int(t['secondary']*100)}%, transparent);
  --divider: color-mix(in srgb, {t['gold']} {int(t['divider']*100)}%, transparent);
  --tint: color-mix(in srgb, {t['gold']} {int(t['tint']*100)}%, transparent);
  --moon: color-mix(in srgb, {t['gold']} 26%, {t['raised']});
  --sans:'Figtree','Noto Sans',sans-serif; --serif:'Newsreader',serif; --arabic:'Amiri Quran',serif; }}
* {{ box-sizing:border-box; margin:0; padding:0; }}
html {{ background:var(--paper); }}
body {{ width:{W}px; background:var(--paper); color:var(--ink); font-family:var(--sans); font-size:16px; overflow:hidden; position:relative; -webkit-font-smoothing:antialiased; }}
.ic {{ flex:none; stroke:currentColor; }}
.status {{ height:28px; display:flex; justify-content:space-between; align-items:center; padding:0 22px; font-size:13px; font-weight:600; }}
.status .r {{ display:flex; gap:6px; align-items:center; }}
.screen {{ position:absolute; top:28px; bottom:0; left:0; right:0; display:flex; flex-direction:column; }}
.scroll {{ flex:1; min-height:0; overflow:hidden; }}
.body {{ padding:0 20px; }}
.title {{ font-family:var(--serif); font-size:38px; font-weight:450; letter-spacing:-0.02em; line-height:1.1; }}
.head {{ display:flex; align-items:flex-end; justify-content:space-between; padding:20px 20px 6px; min-height:72px; }}
.sub {{ font-size:14px; color:var(--secondary); }}
.cap {{ font-size:13.5px; color:var(--secondary); line-height:1.3; }}
.label {{ font-size:14px; font-weight:500; color:var(--gold); padding:26px 0 6px; }}
.link {{ display:flex; align-items:center; gap:6px; height:40px; padding:0 12px 0 14px; border-radius:20px; border:1px solid var(--divider); font-size:14px; font-weight:600; color:var(--ink); }}
.link .ic {{ color:var(--accent); }}
.row {{ display:flex; align-items:center; gap:16px; padding:13px 0; min-height:60px; }}
.row + .row {{ border-top:1px solid var(--divider); }}
.row .ic.lead {{ color:var(--accent); }}
.row .txt {{ flex:1; display:flex; flex-direction:column; gap:2px; min-width:0; }}
.row .t {{ font-weight:600; font-size:16.5px; }}
.row .val {{ font-family:var(--serif); font-size:21px; color:var(--ink); font-variant-numeric:lining-nums; }}
.row .chev {{ color:var(--gold); opacity:.9; }}
.prev {{ display:flex; align-items:center; gap:5px; }}
.sw {{ width:16px; height:16px; border-radius:8px; border:1px solid var(--divider); }}
.aa {{ font-family:var(--serif); color:var(--ink); line-height:1; }}
.mark {{ width:34px; height:34px; border-radius:17px; border:1px solid var(--gold); display:flex; align-items:center; justify-content:center; color:var(--gold); font-family:var(--serif); font-size:14px; }}
/* Quran */
.hero {{ position:relative; margin:14px 20px 4px; border-radius:18px; background:var(--hero); color:var(--hero-ink); overflow:hidden; padding:20px 20px 18px; min-height:176px; box-shadow:0 1px 0 rgba(255,255,255,.08) inset; }}
.hero .lat {{ position:absolute; inset:0; }}
.hero::after {{ content:''; position:absolute; inset:8px; border:1px solid var(--hero-gold); opacity:.38; border-radius:12px; pointer-events:none; }}
.hero .in {{ position:relative; display:flex; justify-content:space-between; align-items:flex-end; height:100%; min-height:138px; }}
.hero .lab {{ font-size:11.5px; font-weight:650; letter-spacing:.11em; text-transform:uppercase; color:var(--hero-gold); }}
.hero .ar {{ font-family:var(--arabic); font-size:46px; line-height:1.55; margin-top:2px; }}
.hero .en {{ font-family:var(--serif); font-size:21px; margin-top:0; }}
.hero .meta {{ font-size:13.5px; opacity:.75; margin-top:6px; }}
.hero .go {{ width:50px; height:50px; border-radius:25px; background:var(--hero-gold); color:#0B3F33; display:flex; align-items:center; justify-content:center; }}
.hero .prog {{ position:absolute; left:20px; right:20px; bottom:0; height:3px; background:rgba(255,255,255,.14); }}
.hero .prog i {{ display:block; height:3px; width:89%; background:var(--hero-gold); }}
.search {{ margin:14px 20px 12px; height:48px; border-radius:14px; background:var(--raised); border:1px solid var(--divider); display:flex; align-items:center; gap:12px; padding:0 14px; color:var(--secondary); font-size:15px; }}
.chips {{ display:flex; gap:8px; padding:0 20px; overflow:hidden; margin-bottom:6px; white-space:nowrap; }}
.chip {{ height:36px; padding:0 16px; border-radius:18px; border:1px solid var(--divider); display:flex; align-items:center; font-size:14px; }}
.chip.on {{ background:var(--accent); color:var(--paper); border-color:var(--accent); font-weight:600; }}
.surah {{ display:flex; align-items:center; gap:16px; padding:11px 20px; min-height:68px; }}
.surah + .surah {{ border-top:1px solid var(--divider); margin:0 20px; padding:11px 0; }}
.surah .n {{ width:34px; height:34px; border-radius:17px; border:1px solid var(--gold); color:var(--gold); display:flex; align-items:center; justify-content:center; font-family:var(--serif); font-size:15.5px; font-variant-numeric:lining-nums; flex:none; }}
.surah .m {{ flex:1; display:flex; flex-direction:column; gap:1px; min-width:0; }}
.surah .nm {{ font-weight:600; font-size:16.5px; }}
.surah .e {{ display:flex; flex-direction:column; align-items:flex-end; }}
.surah .e .ar {{ font-family:var(--arabic); font-size:25px; line-height:1.35; padding-bottom:10px; }}
.surah .e .cap {{ font-size:12px; line-height:1; }}
/* Prayer */
.next {{ padding:6px 20px 0; }}
.next .nm {{ font-family:var(--serif); font-size:22px; font-style:italic; color:var(--secondary); }}
.next .time {{ font-family:var(--serif); font-size:84px; line-height:1; font-weight:380; letter-spacing:-0.03em; color:var(--accent); font-variant-numeric:lining-nums; margin-top:2px; }}
.next .in {{ font-size:15px; color:var(--secondary); margin-top:6px; }}
.arc {{ margin:-4px 12px 0; }}
.times {{ padding:0 20px; margin-top:6px; }}
.times .tr {{ display:flex; align-items:center; height:54px; }}
.times .tr + .tr {{ border-top:1px solid var(--divider); }}
.times .tr .e {{ flex:1; font-size:16.5px; }}
.times .tr .a {{ width:96px; text-align:center; font-family:var(--arabic); font-size:21px; color:var(--secondary); }}
.times .tr .h {{ width:66px; text-align:right; font-family:var(--serif); font-size:21px; font-variant-numeric:lining-nums; }}
.times .tr.now .e, .times .tr.now .h {{ color:var(--accent); font-weight:650; }}
.times .tr.now .a {{ color:var(--accent); }}
.dot {{ width:7px; height:7px; border-radius:4px; background:var(--gold); margin-right:10px; }}
/* Library */
.goal {{ margin:10px 20px 6px; padding:16px 16px 16px 18px; border-radius:16px; background:var(--raised); border:1px solid var(--divider); display:flex; gap:16px; align-items:center; }}
.goal .big {{ font-family:var(--serif); font-size:30px; font-variant-numeric:lining-nums; line-height:1; color:var(--accent); }}
.notches {{ display:flex; gap:5px; margin-top:9px; }}
.notches i {{ width:12px; height:12px; border-radius:6px; border:1.4px solid var(--gold); display:block; }}
.notches i.f {{ background:var(--gold); }}
/* Main menu */
.gear {{ width:44px; height:44px; display:flex; align-items:center; justify-content:center; margin:0 -10px 0 0; align-self:flex-start; }}
.book {{ margin:14px 20px 0; border-radius:18px; overflow:hidden; background:var(--raised); border:1px solid var(--divider); }}
.book .hero {{ margin:0; border-radius:0; min-height:0; padding:14px 20px 20px; }}
.book .hero .in {{ min-height:0; }}
.book .hero .ar {{ line-height:1.25; padding-bottom:22px; margin-top:0; }}
.book .hero .prog {{ left:0; right:0; }}
.book .hero::after {{ bottom:11px; }}
.book .all .chev {{ color:var(--gold); }}
.book .all {{ display:flex; align-items:center; gap:18px; height:70px; padding:0 12px 0 20px; }}
.book .all .ic.lead {{ color:var(--accent); }}
.book .all .n {{ font-family:var(--serif); font-size:22px; font-weight:450; letter-spacing:-0.01em; line-height:1.2; }}
.book .all .ar {{ font-family:var(--arabic); font-size:22px; color:var(--secondary); padding-bottom:6px; }}
.sec {{ font-family:var(--serif); font-size:22px; font-weight:450; letter-spacing:-0.01em; padding:26px 20px 11px; }}
.body .sec {{ padding:28px 0 2px; }}
/* Yours: one block, the goal on top and what the reader keeps under it, so it is not one more row of boxes */
.yours {{ margin:0 20px; background:var(--raised); border:1px solid var(--divider); border-radius:16px; overflow:hidden; }}
.yours .g {{ display:flex; align-items:center; gap:14px; padding:14px 16px 14px 16px; }}
.yours .g .ic {{ color:var(--accent); }}
.yours .g .t {{ font-weight:600; font-size:16px; }}
.yours .g .notches {{ margin:0; }}
.yours .cells {{ display:flex; border-top:1px solid var(--divider); }}
.yours .cell {{ flex:1; padding:13px 14px 13px 16px; display:flex; flex-direction:column; gap:10px; min-width:0; }}
.yours .cell + .cell {{ border-left:1px solid var(--divider); }}
.yours .cell .top {{ display:flex; justify-content:space-between; align-items:center; }}
.yours .cell .top .ic {{ color:var(--accent); }}
.yours .cell .v {{ font-family:var(--serif); font-size:24px; line-height:.95; font-variant-numeric:lining-nums; }}
.yours .cell .t {{ font-weight:600; font-size:14.5px; white-space:nowrap; }}
.grid {{ display:grid; grid-template-columns:1fr 1fr; gap:12px; padding:0 20px; }}
.tile {{ background:var(--raised); border:1px solid var(--divider); border-radius:16px; padding:14px 16px 13px; display:flex; flex-direction:column; justify-content:space-between; gap:14px; min-height:90px; min-width:0; }}
.tile.wide {{ grid-column:span 2; }}
.tile.slim {{ min-height:0; flex-direction:row; align-items:center; gap:14px; justify-content:flex-start; }}
.tile.slim .top {{ order:0; display:contents; }}
.tile.slim .top .v {{ order:3; margin-left:auto; }}
.tile.slim > div:last-child {{ order:1; }}
.tile.live {{ min-height:152px; }}
.tile .top {{ display:flex; justify-content:space-between; align-items:flex-start; }}
.tile .top .ic {{ color:var(--accent); }}
.tile .v {{ font-family:var(--serif); font-size:26px; line-height:.95; font-variant-numeric:lining-nums; }}
.tile.live .v {{ font-size:32px; color:var(--accent); letter-spacing:-0.02em; }}
.tile .t {{ font-weight:600; font-size:16px; }}
.tile .cap {{ margin-top:1px; white-space:nowrap; }}
/* The main menu as a contents page: names in the serif, a quiet line under them, the figure at the right, a hairline between */
.menu {{ padding:0 20px; }}
.mlabel {{ font-size:14px; font-weight:500; color:var(--gold); padding:30px 0 4px; }}
.mrow {{ display:flex; align-items:center; gap:18px; min-height:68px; padding:11px 2px 11px 2px; }}
.mrow + .mrow {{ border-top:1px solid var(--divider); }}
.mrow .ic {{ color:var(--accent); }}
.mrow .n {{ font-family:var(--serif); font-size:22px; font-weight:450; letter-spacing:-0.01em; line-height:1.2; }}
.mrow .x {{ flex:1; min-width:0; }}
.mrow .v {{ font-family:var(--serif); font-size:23px; font-variant-numeric:lining-nums; line-height:1; }}
.mrow .v.live {{ color:var(--accent); }}
.mrow .notches {{ margin:0; }}
/* The top of a page that was opened from the menu */
.bar {{ display:flex; align-items:center; height:62px; padding:8px 8px 0 6px; }}
.bar .b {{ width:44px; height:44px; display:flex; align-items:center; justify-content:center; }}
.bar .title {{ flex:1; font-size:28px; padding-left:2px; }}
/* bars */
.tabs {{ position:relative; height:74px; border-top:1px solid var(--divider); background:var(--paper); display:flex; padding:0 8px; }}
.tab {{ flex:1; position:relative; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:5px; font-size:11.5px; letter-spacing:.02em; color:var(--secondary); padding-top:2px; }}
.tab .ic {{ stroke-width:1.7; }}
.tab.on {{ color:var(--accent); font-weight:650; }}
.tab.on::before {{ content:''; position:absolute; top:0; left:50%; width:28px; margin-left:-14px; height:3px; border-radius:0 0 3px 3px; background:var(--gold); }}
.gesture {{ position:absolute; bottom:6px; left:50%; width:120px; margin-left:-60px; height:4px; border-radius:2px; background:var(--ink); opacity:.5; }}
.mini {{ position:relative; height:58px; margin:0 12px 8px; border-radius:16px; background:var(--raised); border:1px solid var(--divider); display:flex; align-items:center; gap:12px; padding:0 8px 0 10px; overflow:hidden; }}
.mini .txt {{ flex:1; display:flex; flex-direction:column; min-width:0; }}
.mini .pp {{ width:42px; height:42px; border-radius:21px; background:var(--accent); color:var(--paper); display:flex; align-items:center; justify-content:center; }}
.mini .pr {{ position:absolute; left:0; right:0; bottom:0; height:2px; background:var(--divider); }}
.mini .pr i {{ display:block; height:2px; width:41%; background:var(--gold); }}
.foot {{ text-align:center; padding:26px 0 8px; }}
/* Pages of what the reader keeps */
.hint {{ padding:10px 20px 0; }}
.place {{ display:flex; align-items:center; gap:16px; padding:11px 20px; min-height:68px; }}
.place + .place {{ border-top:1px solid var(--divider); margin:0 20px; padding:11px 0; }}
.place .n {{ width:34px; height:34px; border-radius:17px; border:1px solid var(--gold); color:var(--gold); display:flex; align-items:center; justify-content:center; font-family:var(--serif); font-size:15.5px; font-variant-numeric:lining-nums; flex:none; }}
.place .m {{ flex:1; display:flex; flex-direction:column; gap:1px; min-width:0; }}
.place .nm {{ font-weight:600; font-size:16.5px; }}
.place .end {{ color:var(--gold); }}
.note {{ padding:16px 0 18px; }}
.note + .note {{ border-top:1px solid var(--divider); }}
.note .top {{ display:flex; align-items:center; justify-content:space-between; }}
.note .pl {{ font-size:14px; font-weight:500; color:var(--gold); }}
.note .more {{ color:var(--secondary); margin-right:-4px; }}
.note .tx {{ font-family:var(--serif); font-size:19.5px; line-height:1.42; margin-top:5px; letter-spacing:-0.005em; }}
.col {{ display:flex; align-items:center; gap:18px; min-height:68px; padding:11px 2px; }}
.col + .col {{ border-top:1px solid var(--divider); }}
.col .ic.lead {{ color:var(--accent); }}
.col .n {{ font-family:var(--serif); font-size:22px; font-weight:450; letter-spacing:-0.01em; line-height:1.2; }}
.col .x {{ flex:1; min-width:0; }}
.col .chev {{ color:var(--gold); }}
.today {{ margin:10px 20px 0; border-radius:18px; background:var(--hero); color:var(--hero-ink); position:relative; overflow:hidden; padding:20px 20px 20px; }}
.today .lat {{ position:absolute; inset:0; }}
.today::after {{ content:''; position:absolute; inset:8px; border:1px solid var(--hero-gold); opacity:.38; border-radius:12px; pointer-events:none; }}
.today .in {{ position:relative; }}
.today .lab {{ font-size:14px; font-weight:500; color:var(--hero-gold); }}
.today .big {{ font-family:var(--serif); font-size:30px; line-height:1.15; margin-top:6px; letter-spacing:-0.01em; }}
.today .meta {{ font-size:14px; opacity:.78; margin-top:6px; }}
.today .acts {{ display:flex; align-items:center; gap:18px; margin-top:20px; }}
.today .btn {{ height:46px; padding:0 22px; border-radius:23px; background:var(--hero-gold); color:#0B3F33; font-weight:650; font-size:15.5px; display:flex; align-items:center; }}
.today .alt {{ font-size:15px; font-weight:600; color:var(--hero-ink); opacity:.9; }}
.seam {{ margin:0 20px; padding-top:26px; }}
.seam .fig {{ display:flex; align-items:baseline; gap:8px; }}
.seam .fig .v {{ font-family:var(--serif); font-size:34px; line-height:1; font-variant-numeric:lining-nums; color:var(--accent); }}
.seam .bar2 {{ height:4px; border-radius:2px; background:var(--tint); margin-top:12px; overflow:hidden; }}
.seam .bar2 i {{ display:block; height:4px; width:3%; background:var(--gold); }}
.week {{ display:flex; justify-content:space-between; margin-top:16px; }}
.week .d {{ display:flex; flex-direction:column; align-items:center; gap:7px; font-size:12.5px; color:var(--secondary); width:40px; }}
.week .d i {{ width:22px; height:22px; border-radius:11px; border:1.4px solid var(--gold); display:block; }}
.week .d.f i {{ background:var(--gold); }}
.week .d.t i {{ border-color:var(--accent); box-shadow:0 0 0 3px var(--tint); }}
.week .d.t {{ color:var(--accent); font-weight:650; }}
.quiet {{ margin:0 20px; padding-top:22px; }}
.quiet .q {{ display:flex; align-items:center; height:50px; font-size:15.5px; font-weight:600; color:var(--accent); }}
.quiet .q + .q {{ border-top:1px solid var(--divider); }}
.quiet .q.off {{ color:var(--secondary); font-weight:500; }}
"""


def status():
    return f'<div class="status"><span>9:41</span><span class="r">{icon("signal", 14)}{icon("wifi", 14)}{icon("battery-full", 16)}</span></div>'


def row(title, sub=None, lead=None, val=None, preview=None):
    lead_html = icon(lead, 22, "lead", 1.8) if lead else ""
    sub_html = f'<span class="cap">{sub}</span>' if sub else ""
    end = f'<span class="val">{val}</span>' if val else (f'<span class="prev">{preview}</span>' if preview else "")
    return f'<div class="row">{lead_html}<div class="txt"><span class="t">{title}</span>{sub_html}</div>{end}{icon("chevron-right", 22, "chev", 1.8)}</div>'


SURAHS = [
    (1, "Al-Faatiha", "The Opening", "Meccan", 7, "الفاتحة"),
    (2, "Al-Baqara", "The Cow", "Medinan", 286, "البقرة"),
    (3, "Aal-i-Imraan", "The Family of Imraan", "Medinan", 200, "آل عمران"),
    (4, "An-Nisaa", "The Women", "Medinan", 176, "النساء"),
    (5, "Al-Maaida", "The Table", "Medinan", 120, "المائدة"),
    (6, "Al-An'aam", "The Cattle", "Meccan", 165, "الأنعام"),
    (7, "Al-A'raaf", "The Heights", "Meccan", 206, "الأعراف"),
    (8, "Al-Anfaal", "The Spoils of War", "Medinan", 75, "الأنفال"),
    (9, "At-Tawba", "The Repentance", "Medinan", 129, "التوبة"),
]


def surah_rows(n):
    return "".join(
        f'<div class="surah"><div class="n">{num}</div><div class="m"><span class="nm">{name}</span><span class="cap">{mean} · {place}</span></div>'
        f'<div class="e"><span class="ar">{ar}</span><span class="cap">{ayahs} ayat</span></div></div>'
        for num, name, mean, place, ayahs, ar in SURAHS[:n]
    )


def mini_player():
    return (f'<div class="mini"><div class="mark">MA</div><div class="txt"><span style="font-weight:600">Al-Baqara</span><span class="cap">Mishary Alafasy · ayah 255</span></div>'
            f'<div class="pp">{icon("pause", 22, "", 2)}</div><div class="pr"><i></i></div></div>')


# ---- The main menu ---------------------------------------------------------------------------------------------------------------------------------------------------------

def book_block(theme):
    """The Quran's place on top of the main menu: the card that continues the reading and, joined to it, the way to every surah. Nothing else is ever added to this block."""
    t = THEMES[theme]
    hero = (f'<div class="hero">{lattice(t["hero_gold"], 0.16)}<div class="in"><div><div class="ar">البقرة</div><div class="en">Al-Baqara</div>'
            f'<div class="meta">Continue reading · ayah 255 of 286</div></div><div class="go">{icon("arrow-right", 24, "", 2)}</div></div><div class="prog"><i></i></div></div>')
    return (f'<div class="book">{hero}<div class="all">{icon("book-open", 23, "lead", 1.6)}<div style="flex:1"><div class="n">All surahs</div><div class="cap">114 surahs, by juz, hizb or page</div></div>'
            f'{icon("chevron-right", 22, "chev", 1.8)}</div></div>')


def head_block():
    return f'<div class="head"><div><div class="title">Tatmain</div><div class="sub" style="margin-top:4px">Friday, 9 October</div></div><div class="gear">{icon("settings", 24, "", 1.7)}</div></div>'


def mrow(name, title, cap=None, value=None, live=False):
    cap_html = f'<div class="cap">{cap}</div>' if cap else ""
    value_html = (value if value and value.startswith("<") else f'<span class="v {"live" if live else ""}">{value}</span>') if value else ""
    return f'<div class="mrow">{icon(name, 23, "", 1.6)}<div class="x"><div class="n">{title}</div>{cap_html}</div>{value_html}</div>'


NOTCHES = '<span class="notches"><i class="f"></i><i class="f"></i><i class="f"></i><i></i><i></i></span>'


def home(theme, playing=False, grown=False):
    """The main menu as the contents page of a book: after the Quran's block every feature is a line on the paper, its name in the serif and what it has to say at the right.
    Nothing is boxed, so nothing presses on its neighbour, and one more feature is one more line."""
    today = mrow("sunrise", "Prayer times", "Maghrib in 2 h 31 min", "18:01", True) + mrow("calendar-days", "Calendar", "Rabi\' al-Thani 1448", "28")
    yours = mrow("star", "Saved ayat", None, "12") + mrow("notebook-pen", "Notes", None, "3") + mrow("folder", "Collections", None, "2") + mrow("target", "Reading goal", "3 of 5 ayahs today", NOTCHES)
    more = ""
    if grown:
        # A test of how the menu grows, not a promise: features that are not built are drawn to see that the page still reads.
        today += mrow("compass", "Qibla", "The way to the Kaaba from here", "118°")
        more = f'<div class="mlabel">Explore</div>{mrow("search", "Search", "In the Arabic and in translations")}{mrow("hand-heart", "Duas", "From the Quran, each opens at its ayah")}{mrow("repeat", "Memorize", "4 ayahs to repeat today")}'
    html = f'{head_block()}{book_block(theme)}<div class="menu"><div class="mlabel">Today</div>{today}<div class="mlabel">Yours</div>{yours}{more}</div><div style="height:24px"></div>'
    return html, mini_player() if playing else ""


def home_playing(theme):
    return home(theme, playing=True)


def home_grown(theme):
    return home(theme, grown=True)


# ---- Tried and not chosen: the features as tiles (kept so the picture in Tried/ can be drawn again; see findings_And_Options.md) -------------------------------------------------

def mini_arc():
    """The sun arc of the prayer page, small: where the day stands, without the names."""
    p0, c, p2 = (4, 40), (74, -22), (144, 40)
    marks = [0.0, 0.49, 0.72, 0.9, 1.0]
    now = 0.74
    dots = "".join(f'<circle cx="{point(m, p0, c, p2)[0]:.1f}" cy="{point(m, p0, c, p2)[1]:.1f}" r="{3.4 if m == 0.9 else 2.4}" fill="{"var(--accent)" if m == 0.9 else "var(--raised)"}" '
                   f'stroke="{"var(--accent)" if m == 0.9 else "var(--gold)"}" stroke-width="1.3"/>' for m in marks)
    sx, sy = point(now, p0, c, p2)
    d = f"M{p0[0]} {p0[1]} Q{c[0]} {c[1]} {p2[0]} {p2[1]}"
    return (f'<svg width="148" height="46" viewBox="0 0 148 46"><path d="{d}" fill="none" stroke="var(--gold)" stroke-opacity=".5" stroke-width="1.3" stroke-dasharray="1 4.5" stroke-linecap="round"/>'
            f'<path d="{d}" fill="none" stroke="var(--gold)" stroke-width="1.5" stroke-dasharray="{now * 168:.0f} 999"/>{dots}'
            f'<circle cx="{sx:.1f}" cy="{sy:.1f}" r="10" fill="var(--gold)" fill-opacity=".16"/><circle cx="{sx:.1f}" cy="{sy:.1f}" r="5" fill="var(--gold)"/></svg>')


def moon_glyph(cx, cy, r, phase):
    """One moon at a phase from 0 (new) over 0.5 (full) to 1 (new again): a ring, with the lit part filled."""
    ring = f'<circle cx="{cx:.1f}" cy="{cy}" r="{r}" fill="var(--moon)" stroke="var(--gold)" stroke-width="1.2"/>'
    if phase <= 0.02 or phase >= 0.98:
        return ring
    rx = r * abs(math.cos(2 * math.pi * phase))
    waxing = phase < 0.5
    gibbous = 0.25 < phase < 0.75
    # The lit part is the half disc on the lit side, plus or minus the half ellipse of the line between light and dark.
    limb = f"M{cx:.1f} {cy - r} A{r} {r} 0 0 {1 if waxing else 0} {cx:.1f} {cy + r}"
    edge = f"A{rx:.2f} {r} 0 0 {(1 if gibbous else 0) if waxing else (0 if gibbous else 1)} {cx:.1f} {cy - r}Z"
    return ring + f'<path d="{limb} {edge}" fill="var(--gold)"/>'


def moon_arc(day):
    """The month as the moon's way, the partner of the sun arc: the day is where the moon stands on it, and the moon shows the phase of that day."""
    p0, c, p2 = (4, 40), (74, -22), (144, 40)
    t = (day - 1) / 29
    phase = min(max(day / 29.53, 0.07), 0.93)
    d = f"M{p0[0]} {p0[1]} Q{c[0]} {c[1]} {p2[0]} {p2[1]}"
    ends = "".join(f'<circle cx="{point(m, p0, c, p2)[0]:.1f}" cy="{point(m, p0, c, p2)[1]:.1f}" r="2.4" fill="var(--raised)" stroke="var(--gold)" stroke-width="1.3"/>' for m in (0.0, 0.5, 1.0))
    mx, my = point(t, p0, c, p2)
    return (f'<svg width="148" height="50" viewBox="0 0 148 50"><path d="{d}" fill="none" stroke="var(--gold)" stroke-opacity=".5" stroke-width="1.3" stroke-dasharray="1 4.5" stroke-linecap="round"/>'
            f'<path d="{d}" fill="none" stroke="var(--gold)" stroke-width="1.5" stroke-dasharray="{t * 168:.0f} 999"/>{ends}{moon_glyph(mx, round(my, 1), 9, phase)}</svg>')


def tile(title, name, value=None, cap=None, cls="", middle=""):
    value_html = f'<span class="v">{value}</span>' if value else ""
    cap_html = f'<div class="cap">{cap}</div>' if cap else ""
    return f'<div class="tile {cls}"><div class="top">{icon(name, 22, "", 1.7)}{value_html}</div>{middle}<div><div class="t">{title}</div>{cap_html}</div></div>'


def tried_tiles(theme):
    today = (tile("Prayer times", "sunrise", "18:01", "Maghrib in 2 h 31 min", "live", f'<div style="margin:2px -2px 0">{mini_arc()}</div>')
             + tile("Calendar", "calendar-days", "28", "Rabi' al-Thani 1448", "live", f'<div style="margin:-2px -2px 0">{moon_arc(28)}</div>'))

    def cell(title, name, value):
        return f'<div class="cell"><div class="top">{icon(name, 20, "", 1.7)}<span class="v">{value}</span></div><div class="t">{title}</div></div>'
    yours = (f'<div class="yours"><div class="g">{icon("target", 22, "", 1.7)}<div style="flex:1"><div class="t">Reading goal</div><div class="cap">3 of 5 ayahs today</div></div>{NOTCHES}</div>'
             f'<div class="cells">{cell("Saved ayat", "star", "12")}{cell("Notes", "notebook-pen", "3")}{cell("Collections", "folder", "2")}</div></div>')
    return f'{head_block()}{book_block(theme)}<div class="sec">Today</div><div class="grid">{today}</div><div class="sec">Yours</div>{yours}', ""


# ---- The pages that open from it ---------------------------------------------------------------------------------------------------------------------------------------------

def bar(title, action=None):
    action_html = f'<div class="b">{icon(action, 23, "", 1.7)}</div>' if action else ""
    return f'<div class="bar"><div class="b">{icon("chevron-left", 27, "", 1.8)}</div><div class="title">{title}</div>{action_html}</div>'


def quran(theme):
    chips = "".join(f'<div class="chip {"on" if c == "Surah" else ""}">{c}</div>' for c in ["Surah", "Juz", "Hizb", "Page", "Ruku", "Manzil"])
    html = (f'{bar("Quran")}<div class="search" style="margin-top:8px">{icon("search", 20, "", 1.8)}<span>Go to a place, like 2:34 or baqara 34</span></div>'
            f'<div class="chips">{chips}</div><div style="padding-top:2px">{surah_rows(9)}</div>')
    return html, ""


def place_rows(items):
    return "".join(
        f'<div class="place"><div class="n">{num}</div><div class="m"><span class="nm">{name}</span><span class="cap">{cap}</span></div><div class="end">{icon("star", 22, "", 1.8).replace('fill="none"', 'fill="currentColor"', 1)}</div></div>'
        for num, name, cap in items
    )


def saved(theme):
    """Saved ayat: the places as the All surahs page's rows (the number in its ring, the name, the ayah) with the gold star at the end that takes a place out. Only references are shown, never the text."""
    rows = place_rows([(2, "Al-Baqara", "Ayah 255 · The Cow"), (36, "Ya-Sin", "Ayat 1 to 12"), (18, "Al-Kahf", "Ayah 10 · The Cave"), (55, "Ar-Rahman", "Ayah 13 · The Beneficent")])
    return f'{bar("Saved ayat")}<div style="padding-top:6px">{rows}</div><div class="cap hint">Hold an ayah while you read to save it.</div>', ""


def saved_empty(theme):
    body = (f'<div style="padding:56px 20px 0;display:flex;flex-direction:column;gap:14px;align-items:flex-start"><span style="color:var(--gold)">{icon("star", 40, "", 1.4)}</span>'
            f'<div class="title" style="font-size:26px">Nothing saved yet</div><div class="cap" style="font-size:15px;max-width:290px">Hold an ayah while you read to save it, and it waits for you here.</div></div>')
    return f'{bar("Saved ayat")}{body}', ""


def notes(theme):
    """Notes: the reader's own words in the serif, as in a journal, under the place in gold. One small trash at the end of the place line, which asks before it deletes."""
    items = [("Al-Baqara · ayah 255", "To read again on Friday, slowly, and to remember what my teacher said about it."),
             ("Aal-i-Imraan · ayah 8", "A dua for the day my father is well again."),
             ("Ya-Sin · ayah 12", "Start of the surah I read with my mother.")]
    body = "".join(f'<div class="note"><div class="top"><span class="pl">{pl}</span><span class="more">{icon("trash", 19, "", 1.7)}</span></div><div class="tx">{tx}</div></div>' for pl, tx in items)
    search = f'<div class="search" style="margin-top:8px">{icon("search", 20, "", 1.8)}<span>Search your notes</span></div>'
    return f'{bar("Notes")}{search}<div class="body" style="padding-top:2px">{body}</div>', ""


def collections(theme):
    """Collections: a list like the main menu, a folder, the name in the serif, how many places. Making a new one is the plus at the top, which opens one field."""
    rows = "".join(f'<div class="col">{icon("folder", 24, "lead", 1.6)}<div class="x"><div class="n">{n}</div><div class="cap">{c}</div></div>{icon("chevron-right", 22, "chev", 1.8)}</div>' for n, c in
                   [("Patience", "2 places"), ("Morning", "1 place"), ("For my mother", "Nothing in it yet")])
    return f'{bar("Collections", "plus")}<div class="body" style="padding-top:6px">{rows}</div>', ""


def collections_new(theme):
    field = (f'<div style="display:flex;gap:10px;margin:8px 20px 4px;align-items:center"><div class="search" style="margin:0;flex:1"><span>Name of the collection</span></div>'
             f'<div style="height:48px;padding:0 20px;border-radius:24px;background:var(--accent);color:var(--paper);font-weight:650;display:flex;align-items:center">Create</div></div>')
    rows = "".join(f'<div class="col">{icon("folder", 24, "lead", 1.6)}<div class="x"><div class="n">{n}</div><div class="cap">{c}</div></div>{icon("chevron-right", 22, "chev", 1.8)}</div>' for n, c in
                   [("Patience", "2 places"), ("Morning", "1 place")])
    return f'{bar("Collections", "plus")}{field}<div class="body" style="padding-top:6px">{rows}</div>', ""


def goal(theme):
    """Reading goal: today's portion is the one strong moment, in the language of the Continue card. Under it where the whole goal stands, the week as seven marks, and the quiet things you can do."""
    t = THEMES[theme]
    hero = (f'<div class="today">{lattice(t["hero_gold"], 0.16)}<div class="in"><div class="lab">Today\'s portion</div><div class="big">Al-Faatiha 1:4 to Al-Baqara 2:12</div>'
            f'<div class="meta">104 ayat</div><div class="acts"><div class="btn">I read this portion</div><div class="alt">Open in the reader</div></div></div></div>')
    days = [("M", "f"), ("T", "f"), ("W", "f"), ("T", "t"), ("F", ""), ("S", ""), ("S", "")]
    week = '<div class="week">' + "".join(f'<div class="d {c}"><i></i>{d}</div>' for d, c in days) + '</div>'
    seam = (f'<div class="seam"><div class="fig"><span class="v">312</span><span class="cap" style="font-size:15px">of 6,236 ayat · 5 percent</span></div><div class="bar2"><i style="width:5%"></i></div>'
            f'<div class="cap" style="margin-top:12px;font-size:15px">At this pace you inshallah finish on 12 March 2027.</div>{week}</div>')
    quiet = '<div class="quiet"><div class="q">Take today\'s marks back</div><div class="q">Change the goal</div><div class="q off">Stop this goal</div></div>'
    return f'{bar("Reading goal")}{hero}{seam}{quiet}', ""


def point(t, p0=(14, 118), c=(190, -38), p2=(366, 118)):
    x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * c[0] + t ** 2 * p2[0]
    y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * c[1] + t ** 2 * p2[1]
    return x, y


def sun_arc():
    """The day as an arc from Fajr to Isha: a dot at every prayer, the sun where the time is now, the next prayer in green."""
    mins = {"Fajr": 298, "Sunrise": 374, "Dhuhr": 728, "Asr": 930, "Maghrib": 1081, "Isha": 1171}
    now = 15 * 60 + 38
    frac = lambda m: (m - mins["Fajr"]) / (mins["Isha"] - mins["Fajr"])
    dots = ""
    for name, m in mins.items():
        if name == "Sunrise":
            continue
        x, y = point(frac(m))
        nxt = name == "Maghrib"
        dots += f'<circle cx="{x:.1f}" cy="{y:.1f}" r="{5 if nxt else 3.5}" fill="{"var(--accent)" if nxt else "var(--paper)"}" stroke="{"var(--accent)" if nxt else "var(--gold)"}" stroke-width="1.5"/>'
    sx, sy = point(frac(now))
    return (f'<svg class="arc" width="388" height="132" viewBox="0 0 380 132"><path d="M14 118 Q190 -38 366 118" fill="none" stroke="var(--gold)" stroke-opacity=".45" stroke-width="1.4" stroke-dasharray="1 5" stroke-linecap="round"/>'
            f'<path d="M14 118 Q190 -38 366 118" fill="none" stroke="var(--gold)" stroke-width="1.6" stroke-dasharray="{frac(now) * 410:.0f} 999"/>'
            f'<line x1="2" y1="118" x2="378" y2="118" stroke="var(--gold)" stroke-opacity=".35" stroke-width="1"/>{dots}'
            f'<circle cx="{sx:.1f}" cy="{sy:.1f}" r="15" fill="var(--gold)" fill-opacity=".16"/><circle cx="{sx:.1f}" cy="{sy:.1f}" r="7.5" fill="var(--gold)"/></svg>')


def prayer(theme):
    times = [("Fajr", "الفجر", "04:58"), ("Sunrise", "الشروق", "06:14"), ("Jumu'ah", "الجمعة", "12:08"), ("Asr", "العصر", "15:30"), ("Maghrib", "المغرب", "18:01"), ("Isha", "العشاء", "19:31")]
    trs = "".join(f'<div class="tr {"now" if n == "Maghrib" else ""}">{"<span class=dot></span>" if n == "Maghrib" else ""}<span class="e">{n}</span><span class="a">{a}</span><span class="h">{h}</span></div>' for n, a, h in times)
    html = (
        f'{bar("Prayer times", "sliders-horizontal")}'
        f'<div class="sub" style="padding:2px 20px 0;display:flex;align-items:center;gap:6px">{icon("map-pin", 15, "", 1.8)}Makkah, Saudi Arabia · Friday 9 October</div>'
        f'<div style="padding:12px 20px 4px;display:flex"><span class="link">{icon("calendar-days", 18, "", 1.8)}28 Rabi\' al-Thani 1448 {icon("chevron-right", 16, "", 1.8)}</span></div>'
        f'<div class="next" style="padding-top:14px"><div class="nm">Maghrib</div><div class="time">18:01</div><div class="in">in 2 h 31 min</div></div>'
        f'{sun_arc()}<div class="times">{trs}</div>'
    )
    return html, ""


def settings(theme):
    swatches = '<i class="sw" style="background:var(--paper)"></i><i class="sw" style="background:var(--ink)"></i><i class="sw" style="background:var(--accent)"></i>'
    aa = '<span class="aa" style="font-size:15px">A</span><span class="aa" style="font-size:22px">a</span>'
    face = '<span class="aa" style="font-size:22px;font-family:var(--serif)">Aa</span>'
    reciter = '<span class="mark">MA</span>'

    def group(title, rows):
        return f'<div class="label">{title}</div>' + "".join(row(*r[:4], preview=r[4] if len(r) > 4 else None) for r in rows)
    body = (
        group("Reading", [("Translation", "English · Saheeh International", "languages", None), ("View", "Stacked", "columns-2", None), ("Marks", "Prostration, Juz", "milestone", None)])
        + group("Look", [("Theme", theme.capitalize(), "palette", None, swatches), ("Background", "Plain", "image", None), ("Text size", "Arabic 32 · translation 17", "type", None, aa), ("Fonts", "Amiri Quran · Newsreader · Figtree", "a-large-small", None, face)])
        + group("Listening", [("Reciter", "Mishary Alafasy", "mic-vocal", None, reciter)])
        + group("Comfort", [("Reading aids", "None set", "chevrons-down", None), ("Touch and feedback", "Light vibration on · celebration off", "vibrate", None)])
        + group("On this phone", [("Downloads", "3 translations and recitations", "download", None), ("Back up and restore", "Keep what you saved and wrote, or bring it back", "archive", None)])
        + group("About", [("Sources and credits", "Where everything in the app comes from", "scroll-text", None), ("Check the text", "Proof that the Quran text was not changed", "file-check", None), ("Privacy", "What stays on your phone and what leaves it", "shield-check", None)])
        + '<div class="foot cap">Tatmain · version 0.1</div>'
    )
    return f'{bar("Settings")}<div class="body" style="margin-top:-14px">{body}</div>', ""


def settings_tall(theme):
    return settings(theme)


# ---- rendering -------------------------------------------------------------------------------------------------------------------------------------------------------------

SCREENS = {"home": home, "home_playing": home_playing, "home_grown": home_grown, "tried_tiles": tried_tiles, "quran": quran, "prayer": prayer, "settings": settings, "settings_tall": settings_tall, "saved": saved, "saved_empty": saved_empty, "notes": notes, "collections": collections, "collections_new": collections_new, "goal": goal}


def page(name, theme):
    height = TALL.get(name, H)
    inner, extra = SCREENS[name](theme)
    return (f'<!doctype html><meta charset="utf-8"><style>{css(theme)}</style><body style="height:{height}px">{status()}'
            f'<div class="screen"><div class="scroll">{inner}</div>{extra}<div style="height:18px"></div><div class="gesture"></div></div></body>'), height


def render(name, theme):
    html, height = page(name, theme)
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "m.html"
        path.write_text(html, encoding="utf-8")
        out = (HERE / "Tried" if name.startswith("tried_") else HERE) / f"{name}_{theme}.png"
        out.parent.mkdir(exist_ok=True)
        # Headless chromium lays the page out in a viewport at least 500 wide and 87 shorter than the window, so the window is made bigger and the picture cropped to the phone.
        subprocess.run(
            ["chromium", "--headless", "--disable-gpu", "--no-sandbox", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=2000",
             f"--window-size={max(W, 500)},{height + 100}", f"--screenshot={out}", f"file://{path}"],
            check=True, capture_output=True,
        )
        subprocess.run(["magick", str(out), "-crop", f"{W * 2}x{height * 2}+0+0", "+repage", str(out)], check=True)
    print("wrote", out.name)


if __name__ == "__main__":
    args = sys.argv[1:]
    themes = [a for a in args if a in THEMES] or list(THEMES)
    names = [a for a in args if a not in THEMES] or list(SCREENS)
    unknown = [n for n in names if n not in SCREENS]
    if unknown:
        sys.exit(f"Unknown screen(s) {unknown}; known: {list(SCREENS)}")
    for n in names:
        for theme in themes:
            render(n, theme)
