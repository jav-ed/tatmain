#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""Three layouts of the Downloads center, drawn with the real palettes, fonts and Lucide icons of ../mockups.py (see Project_Manag/Docs/Design/Navigation/downloads_Center.md).

  uv run layouts.py                 every layout, light and dark
  uv run layouts.py A dark          one layout, one theme
Needs chromium and ImageMagick (magick) on the PATH. The numbers below are one believable state, drawn for the look: they are not measured sizes. No Quran text is drawn.
A: numbers first (the storage figure, then one list of every kind). B: a deep-green hero with tiles for the kinds. C: what the app noticed first, numbers kept small.
D: the mix chosen from A and C, in three states (D, D_empty, D_offline).
"""
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import mockups as m  # noqa: E402  (the shared frame: css, icon, bar, status, THEMES, W, H)

# One state for all three layouts: sizes in MB, the same facts in every picture.
SEGMENTS = [("Recitations", 312, "var(--accent)"), ("Listening cache", 96, "var(--gold)"), ("Everything else", 5, "var(--secondary)")]
KINDS = [  # icon, name, line, end (a size, or the word "Get")
    ("languages", "Translations", "4 included · 2 downloaded", "3.1 MB"),
    ("mic-vocal", "Recitations", "2 reciters · 14 surahs", "312 MB"),
    ("type", "Fonts", "1 of 4 on this phone", "0.9 MB"),
    ("bell-ring", "Adhan voices", "1 of 4 on this phone", "1.2 MB"),
    ("image", "Photographs", "3 reciters · 218 KB", "Get"),
    ("audio-lines", "Listening cache", "Temporary, up to 256 MB", "96 MB"),
]

EXTRA = """
.big { font-family:var(--serif); font-size:52px; font-weight:420; letter-spacing:-0.02em; line-height:1; font-variant-numeric:lining-nums; }
.store { padding:14px 0 4px; }
.seg { display:flex; gap:3px; height:10px; margin-top:16px; border-radius:5px; overflow:hidden; }
.seg.thin { height:6px; margin-top:10px; }
.seg i { display:block; height:100%; min-width:4px; }
.legend { display:flex; flex-wrap:wrap; gap:6px 16px; margin-top:12px; font-size:13px; color:var(--secondary); }
.legend .lg { display:flex; align-items:center; gap:6px; }
.legend .lg i { width:9px; height:9px; border-radius:5px; display:block; }
.legend b { color:var(--ink); font-weight:600; }
.act { font-weight:650; color:var(--accent); font-size:15px; min-height:44px; display:flex; align-items:center; }
.prog2 { height:3px; background:var(--divider); border-radius:2px; margin-top:8px; overflow:hidden; }
.prog2 i { display:block; height:3px; background:var(--gold); }
.switch { width:52px; height:30px; border-radius:15px; background:var(--accent); position:relative; flex:none; }
.switch::after { content:''; position:absolute; right:3px; top:3px; width:24px; height:24px; border-radius:12px; background:var(--paper); }
.krow .size { font-family:var(--serif); font-size:19px; font-variant-numeric:lining-nums; color:var(--ink); }
.hero.store-hero { min-height:0; padding:18px 20px 16px; margin-top:10px; }
.store-hero .big { color:var(--hero-ink); font-size:60px; margin-top:6px; }
.store-hero .meta { font-size:14px; opacity:.78; margin-top:8px; }
.store-hero .seg { margin-top:16px; background:rgba(255,255,255,.10); }
.store-hero .legend { color:var(--hero-ink); opacity:.82; }
.store-hero .legend b { color:var(--hero-ink); }
.store-hero .in { display:block; position:relative; }
.tiles { display:grid; grid-template-columns:1fr 1fr; gap:12px; padding:14px 20px 0; }
.ktile { height:112px; border-radius:18px; background:var(--raised); border:1px solid var(--divider); padding:14px 14px 12px; display:flex; flex-direction:column; justify-content:space-between; }
.ktile .top { display:flex; justify-content:space-between; align-items:center; color:var(--accent); }
.ktile .top .size { font-size:13.5px; color:var(--secondary); font-weight:500; }
.ktile .top .get { font-size:14px; color:var(--accent); font-weight:700; }
.ktile .nm { font-family:var(--serif); font-size:21px; line-height:1.1; }
.ktile .cap { margin-top:2px; }
.card { display:flex; align-items:center; gap:12px; padding:14px; border-radius:16px; background:var(--raised); border:1px solid var(--divider); margin-top:10px; }
.card .bub { width:40px; height:40px; border-radius:20px; background:var(--tint); color:var(--accent); display:flex; align-items:center; justify-content:center; flex:none; }
.card .txt { flex:1; min-width:0; display:flex; flex-direction:column; gap:2px; }
.card .t { font-weight:600; font-size:16px; }
.btn { height:44px; padding:0 18px; border-radius:20px; background:var(--accent); color:var(--paper); font-weight:650; font-size:15px; display:flex; align-items:center; flex:none; }
.btn.out { background:transparent; color:var(--accent); border:1px solid var(--accent); }
.compact { display:flex; justify-content:space-between; align-items:baseline; padding-top:12px; }
.compact .n { font-family:var(--serif); font-size:30px; font-variant-numeric:lining-nums; }
.row.short { min-height:54px; padding:9px 0; }
.store .cap { margin-bottom:4px; }
.run { padding:12px 0 16px; }
.run .rr { display:flex; align-items:center; gap:16px; }
.run .txt { flex:1; display:flex; flex-direction:column; gap:2px; min-width:0; }
.run .t { font-weight:600; font-size:16.5px; }
.hello { font-family:var(--serif); font-size:40px; font-weight:430; letter-spacing:-0.02em; line-height:1.08; padding:16px 0 4px; }
.seg i:last-child { min-width:8px; }
.act.off { color:var(--secondary); font-weight:500; }
.btn.off { background:transparent; color:var(--secondary); border:1px solid var(--divider); font-weight:500; }
.note { display:flex; gap:12px; align-items:flex-start; padding:14px; border-radius:16px; background:var(--tint); margin-top:12px; }
.note .ic { color:var(--accent); margin-top:2px; }
.note .txt { flex:1; display:flex; flex-direction:column; gap:2px; }
.note .t { font-weight:600; font-size:16px; }
.hact { font-weight:650; color:var(--accent); font-size:16px; min-height:44px; display:flex; align-items:center; padding:0 16px 0 8px; }
.ring { width:24px; height:24px; border-radius:7px; border:1.5px solid var(--secondary); flex:none; display:flex; align-items:center; justify-content:center; color:var(--paper); box-sizing:border-box; opacity:.85; }
.ring.on { background:var(--accent); border-color:var(--accent); opacity:1; }
.prow { display:flex; align-items:center; gap:16px; padding:13px 0; min-height:64px; }
.prow + .prow { border-top:1px solid var(--divider); }
.prow .txt { flex:1; display:flex; flex-direction:column; gap:2px; }
.prow .t { font-weight:600; font-size:16.5px; }
.prow.all { border-bottom:1px solid var(--divider); }
.pickbar { position:absolute; left:0; right:0; bottom:26px; background:var(--raised); border-top:1px solid var(--divider); padding:12px 20px 14px; display:flex; align-items:center; gap:16px; }
.pickbar .txt { flex:1; display:flex; flex-direction:column; gap:1px; }
.pickbar .t { font-weight:600; font-size:16.5px; }
.pickbar .btn { height:48px; padding:0 26px; border-radius:24px; font-size:16px; }
.pickbar .btn.off { background:var(--divider); color:var(--secondary); }
.pickwide { position:absolute; left:0; right:0; bottom:26px; padding:12px 20px 14px; background:linear-gradient(to top, var(--paper) 70%, rgba(0,0,0,0)); }
.pickwide .btn { height:54px; border-radius:27px; justify-content:center; font-size:17px; }
.pickwide .btn.off { background:var(--divider); color:var(--secondary); }
.dim { position:absolute; inset:0; background:rgba(20,18,14,.45); }
.sheet { position:absolute; left:0; right:0; bottom:0; background:var(--raised); border-radius:26px 26px 0 0; padding:12px 24px 44px; display:flex; flex-direction:column; gap:14px; }
.sheet .grip { width:40px; height:4px; border-radius:2px; background:var(--divider); align-self:center; }
.sheet .head { display:flex; align-items:flex-start; gap:8px; }
.sheet .head .t { font-family:var(--serif); font-size:26px; flex:1; line-height:1.1; }
.sheet .x { color:var(--secondary); padding:4px; }
.sheet p { margin:0; font-size:16px; line-height:1.4; }
.sheet .field { height:52px; border-radius:14px; border:1px solid var(--secondary); background:var(--paper); display:flex; align-items:center; padding:0 16px; gap:12px; font-size:16px; }
.sheet .field .dots { flex:1; letter-spacing:3px; }
.sheet .field .ph { flex:1; color:var(--secondary); }
.sheet .lab { font-size:13px; color:var(--secondary); margin-bottom:-8px; }
.sheet .btn { height:50px; justify-content:center; font-size:16px; border-radius:25px; }
.sheet .btn.off { background:var(--divider); color:var(--secondary); }
.sheet .quiet { text-align:center; color:var(--accent); font-weight:650; font-size:16px; padding:8px 0 0; }
.sheet .status { display:flex; align-items:center; gap:10px; color:var(--accent); font-weight:600; font-size:15px; }
"""


def seg_bar(thin=False):
    total = sum(size for _, size, _ in SEGMENTS)
    cells = "".join(f'<i style="flex:{size / total:.4f};background:{color}"></i>' for _, size, color in SEGMENTS)
    return f'<div class="seg{" thin" if thin else ""}">{cells}</div>'


def legend(sizes=True):
    return '<div class="legend">' + "".join(
        f'<span class="lg"><i style="background:{color}"></i>{name}{f" <b>{size} MB</b>" if sizes else ""}</span>' for name, size, color in SEGMENTS) + "</div>"


def kind_row(icon, name, line, end, short=False):
    acts = ("Get", "Browse", "Clear")
    tail = f'<span class="act">{end}</span>' if end in acts else '<span class="act off">Not yet</span>' if end == "Not yet" else f'<span class="size">{end}</span>'
    chev = "" if end in acts or end == "Not yet" else m.icon("chevron-right", 22, "chev", 1.8)
    return (f'<div class="row krow{" short" if short else ""}">{m.icon(icon, 22, "lead", 1.8)}<div class="txt"><span class="t">{name}</span><span class="cap">{line}</span></div>'
            f'{tail}{chev}</div>')


def running_row(paused=False):
    word = paused if isinstance(paused, str) else "Continue" if paused else "Pause"
    line = "Raad Al-Kurdi · 52 of 137 MB" + (" · waiting for a connection" if word == "Waiting" else " · paused" if paused else "")
    return (f'<div class="run"><div class="rr"><div class="txt"><span class="t">Al-Baqara</span><span class="cap">{line}</span></div>'
            f'{"" if word == "Waiting" else f"<span class=act>{word}</span>"}</div><div class="prog2"><i style="width:38%"></i></div></div>')


def wifi_row():
    return (f'<div class="row"><div class="txt"><span class="t">Download on Wi-Fi only</span><span class="cap">Downloads wait for a Wi-Fi connection.</span></div><span class="switch"></span></div>')


def layout_a(theme):
    """Numbers first: the storage figure and its split, what is on its way, then one list in which every kind looks the same."""
    html = (f'{m.bar("Downloads")}<div class="body"><div class="store"><div class="cap">On this phone</div><div class="big">317 MB</div>'
            f'<div class="sub" style="margin-top:8px">used by your downloads · 18.3 GB free</div>{seg_bar()}{legend()}</div>'
            f'<div class="label">On its way</div>{running_row()}'
            f'<div class="label">What you can add</div>{"".join(kind_row(*k) for k in KINDS)}'
            f'<div class="label">How it downloads</div>{wifi_row()}</div>')
    return html, ""


def layout_b(theme):
    """A deep-green hero holds the storage figure, the kinds are tiles, and a running download sits at the bottom like the player."""
    tiles = ""
    for icon, name, line, end in KINDS:
        top_end = '<span class="get">Get</span>' if end == "Get" else f'<span class="size">{end}</span>'
        tiles += (f'<div class="ktile"><div class="top">{m.icon(icon, 24, "", 1.8)}{top_end}</div>'
                  f'<div><div class="nm">{name}</div><div class="cap">{line}</div></div></div>')
    hero_seg = seg_bar().replace("var(--accent)", "var(--hero-gold)").replace("var(--gold)", "rgba(255,255,255,.62)").replace("var(--secondary)", "rgba(255,255,255,.34)")
    html = (f'{m.bar("Downloads")}<div class="hero store-hero">{m.lattice("#F8F2E4", 0.07)}<div class="in"><div class="lab">On this phone</div><div class="big">317 MB</div>'
            f'<div class="meta">used by your downloads · 18.3 GB free</div>{hero_seg}{legend()}</div></div>'
            f'<div class="tiles">{tiles}</div>')
    mini = (f'<div class="mini"><div class="mark">{m.icon("download", 18, "", 2)}</div><div class="txt"><span style="font-weight:600">Al-Baqara · 38%</span>'
            f'<span class="cap">Raad Al-Kurdi · 52 of 137 MB</span></div><div class="pp">{m.icon("pause", 22, "", 2)}</div><div class="pr"><i style="width:38%"></i></div></div>')
    return html, mini


def layout_c(theme):
    """What the app noticed comes first, in plain cards with one action each; the storage figures stay small above them."""
    cards = (f'<div class="card"><div class="bub">{m.icon("image", 20, "", 1.8)}</div><div class="txt"><span class="t">Photographs of 3 reciters</span>'
             f'<span class="cap">Not on this phone yet · 218 KB</span></div><span class="btn">Get</span></div>'
             f'<div class="card"><div class="bub">{m.icon("mic-vocal", 20, "", 1.8)}</div><div class="txt"><span class="t">Al-Baqara</span>'
             f'<span class="cap">Raad Al-Kurdi · 52 of 137 MB · paused</span></div><span class="btn out">Continue</span></div>')
    html = (f'{m.bar("Downloads")}<div class="body"><div class="compact"><span class="n">317 MB <span class="cap" style="font-family:var(--sans);font-size:14px">used</span></span>'
            f'<span class="cap">18.3 GB free</span></div>{seg_bar(thin=True)}'
            f'<div class="label">For you</div>{cards}'
            f'<div class="label">Everything</div>{"".join(kind_row(*k, short=True) for k in KINDS)}'
            f'<div class="label">How it downloads</div>{wifi_row()}</div>')
    return html, ""


def suggestion(icon, title, line, button, off=False):
    return (f'<div class="card"><div class="bub">{m.icon(icon, 20, "", 1.8)}</div><div class="txt"><span class="t">{title}</span><span class="cap">{line}</span></div>'
            f'<span class="btn{" off" if off else ""}">{button}</span></div>')


def layout_d(theme, state="normal"):
    """The mix: A's numbers and uniform list, C's "For you" block (only when the app noticed something), the cache apart as a temporary file.
    The legend names the colors and the rows carry the sizes, so the storage block stays short and the list starts high."""
    empty, offline = state == "empty", state == "offline"
    if empty:
        # Nothing downloaded: the hub's own line leads, not a zero (a zero reads like a failure).
        store = ('<div class="store"><div class="hello">Read. Listen.<br>Even offline.</div>'
                 '<div class="sub" style="margin-top:10px">Nothing downloaded yet · 18.3 GB free on this phone</div></div>')
        kinds = [("languages", "Translations", "4 included with Tatmain", "Browse"), ("mic-vocal", "Recitations", "Hear a voice you connect with", "Browse"),
                 ("type", "Fonts", "4 faces to choose from", "Browse"), ("bell-ring", "Adhan voices", "4 voices", "Browse"), ("image", "Photographs", "3 reciters · 218 KB", "Get")]
        cache = ("audio-lines", "Listening cache", "Temporary, up to 256 MB", "0 MB")
    else:
        store = (f'<div class="store"><div class="cap">On this phone</div><div class="big">317 MB</div>'
                 f'<div class="sub" style="margin-top:6px">used by your downloads · 18.3 GB free</div>{seg_bar()}{legend(sizes=False)}</div>')
        kinds = [k for k in KINDS if k[1] != "Listening cache"]
        cache = KINDS[-1][:3] + ("Clear",)
    notice = (f'<div class="note">{m.icon("wifi-off", 22, "", 1.8)}<div class="txt"><span class="t">No connection right now</span>'
              f'<span class="cap">Everything on this phone still works. Downloads carry on when you are online.</span></div></div>') if offline else ""
    way = "" if empty else f'<div class="label">On its way</div>{running_row(paused="Waiting" if offline else False)}'
    # "For you" holds only what the app noticed on a screen the reader used; a first run has nothing to say there.
    noticed = "" if empty else f'<div class="label">For you</div>{suggestion("image", "Photographs of 3 reciters", "Not on this phone yet · 218 KB", "Get", off=offline)}'
    html = (f'{m.bar("Downloads")}<div class="body">{notice}{store}{way}{noticed}'
            f'<div class="label">What you can add</div>{"".join(kind_row(*k) for k in kinds)}'
            f'{"" if empty else f"<div class=label>Temporary</div>{kind_row(*cache)}"}'
            f'<div class="label">How it downloads</div>{wifi_row()}</div>')
    return html, ""


PHOTOS = [("Saad Al-Ghamdi", "93 KB", "1 photograph"), ("Salah Albudair", "50 KB", "1 photograph"), ("Maher Al-Muaiqly", "76 KB", "3 photographs")]


def layout_pick(theme, step="P0", bar_style="two"):
    """The list of photographs (the real rows) before and during picking several. P0: the word Select in the header. P1/P2: the same list with a ring in front of every row
    and the bar at the bottom in two styles (count and size beside a button, or one wide button). `step` P0 is the list as it is; the others pick the first two rows."""
    picking = step != "P0"
    chosen = {"P1": 2, "P1_empty": 0, "P2": 2}.get(step, 0)
    header = m.bar("Photographs").replace("</div></div>", f'</div><div class="hact">{"Cancel" if picking else "Select"}</div></div>', 1) if False else \
        m.bar("Photographs")[:-6] + f'<div class="hact">{"Cancel" if picking else "Select"}</div></div>'
    rows, last_group = "", None
    if picking:
        rows += (f'<div class="prow all"><span class="ring{" on" if chosen == 3 else ""}"></span><div class="txt"><span class="t">Select all</span>'
                 f'<span class="cap">3 photographs · 219 KB</span></div></div>')
    for index, (name, size, group) in enumerate(PHOTOS):
        if group != last_group:
            rows += f'<div class="label" style="padding-top:{18 if index else 16}px">{group}</div>'
            last_group = group
        lead = f'<span class="ring{" on" if index < chosen else ""}">{m.icon("check", 16, "", 3) if index < chosen else ""}</span>' if picking else ""
        end = "" if picking else '<span class="act">Get</span>'
        rows += f'<div class="prow">{lead}<div class="txt"><span class="t">{name}</span><span class="cap">{size}</span></div>{end}</div>'
    body = (f'{header}<div class="search" style="margin:10px 0 6px">{m.icon("search", 20, "", 1.8)}<span>Name or reciter</span></div>'
            f'<div class="cap" style="padding:6px 0 0">0 of 3 on this phone</div>{rows}')
    if not picking:
        return f'<div class="body">{body}</div>', ""
    if bar_style == "two":
        bottom = (f'<div class="pickbar"><div class="txt"><span class="t">{chosen} chosen</span><span class="cap">{"143 KB in total" if chosen else "Tap the ones you want"}</span></div>'
                  f'<span class="btn{"" if chosen else " off"}">Get {chosen if chosen else ""}</span></div>').replace("Get </span>", "Get</span>")
    else:
        bottom = f'<div class="pickwide"><span class="btn{"" if chosen else " off"}">{f"Get {chosen} · 143 KB" if chosen else "Tap the ones you want"}</span></div>'
    return f'<div class="body">{body}</div>', bottom


def layout_test(theme, step="T0"):
    """Test access, test builds only. T0: the end of the hub with its own small section. T1: the sheet where the password is typed. T2: the same sheet when one is saved already."""
    tail = (f'<div class="label">How it downloads</div>{wifi_row()}'
            f'<div class="label">Clean up</div>{kind_row("trash", "Remove downloads", "Extra files and unfinished downloads", "Clear").replace("Clear", "")}'
            f'<div class="label">For testers</div>')
    saved = step == "T2"
    row = kind_row("key-round", "Test access", "Password saved on this phone" if saved else "Needed to download from the test server", "Change" if saved else "Add")
    row = row.replace('<span class="size">Change</span>', '<span class="act">Change</span>').replace('<span class="size">Add</span>', '<span class="act">Add</span>')
    row = row.replace(m.icon("chevron-right", 22, "chev", 1.8), "")
    body = f'{m.bar("Downloads")}<div class="body">{tail}{row}<div class="cap" style="padding:14px 0">Tatmain, a test build. This row is not in the app people install.</div></div>'
    if step == "T0":
        return body, ""
    field = ('<div class="lab">Password</div><div class="field"><span class="ph">The password you were given</span>' + m.icon("eye", 22, "", 1.8) + '</div>' if not saved else
             '<div class="lab">New password</div><div class="field"><span class="ph">Only to replace it</span>' + m.icon("eye", 22, "", 1.8) + '</div>')
    sheet = (f'<div class="dim"></div><div class="sheet"><div class="grip"></div><div class="head"><span class="t">Test access</span><span class="x">{m.icon("x", 26, "", 1.8)}</span></div>'
             f'<p>This test build downloads from a server that asks for a password. Type it once. It stays on this phone and goes only to that server.</p>'
             f'{"<div class=status>" + m.icon("check", 20, "", 2.4) + "Saved on this phone</div>" if saved else ""}{field}'
             f'<span class="btn off">Save</span><div class="quiet">{"Forget it" if saved else "Not now"}</div></div>')
    return body, sheet


LAYOUTS = {"A": layout_a, "B": layout_b, "C": layout_c, "D": layout_d,
           "D_empty": lambda theme: layout_d(theme, "empty"), "D_offline": lambda theme: layout_d(theme, "offline"),
           "P0": lambda theme: layout_pick(theme, "P0"), "P1": lambda theme: layout_pick(theme, "P1", "two"), "P1_empty": lambda theme: layout_pick(theme, "P1_empty", "two"),
           "P2": lambda theme: layout_pick(theme, "P2", "wide"),
           "T0": lambda theme: layout_test(theme, "T0"), "T1": lambda theme: layout_test(theme, "T1"), "T2": lambda theme: layout_test(theme, "T2")}


def render(name, theme):
    inner, extra = LAYOUTS[name](theme)
    html = (f'<!doctype html><meta charset="utf-8"><style>{m.css(theme)}{EXTRA}</style><body style="height:{m.H}px">{m.status()}'
            f'<div class="screen"><div class="scroll">{inner}</div>{extra}<div style="height:18px"></div><div class="gesture"></div></div></body>')
    out = HERE / f"layout_{name}_{theme}.png"
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "m.html"
        path.write_text(html, encoding="utf-8")
        # Headless chromium lays out at least 500 wide and 87 shorter than the window: ask for more, then crop to the phone (as ../mockups.py does).
        subprocess.run(["chromium", "--headless", "--disable-gpu", "--no-sandbox", "--hide-scrollbars", "--force-device-scale-factor=2", "--virtual-time-budget=2000",
                        f"--window-size={max(m.W, 500)},{m.H + 100}", f"--screenshot={out}", f"file://{path}"], check=True, capture_output=True)
        subprocess.run(["magick", str(out), "-crop", f"{m.W * 2}x{m.H * 2}+0+0", "+repage", str(out)], check=True)
    print("wrote", out.name)


if __name__ == "__main__":
    args = sys.argv[1:]
    themes = [a for a in args if a in m.THEMES] or list(m.THEMES)
    names = [a for a in args if a in LAYOUTS] or list(LAYOUTS)
    unknown = [a for a in args if a not in m.THEMES and a not in LAYOUTS]
    if unknown:
        sys.exit(f"Unknown argument(s) {unknown}; layouts {list(LAYOUTS)}, themes {list(m.THEMES)}")
    for n in names:
        for t in themes:
            render(n, t)
