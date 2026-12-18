#!/usr/bin/env -S uv run --script
# /// script
# requires-python = ">=3.10"
# dependencies = []
# ///
"""The thanks as a tree, drawn with the real palettes, fonts and Lucide icons of the navigation mockups (Project_Manag/Docs/Thanks/credits_Tree.md).

  uv run tree_layouts.py                 every layout, light and dark
  uv run tree_layouts.py H0 dark         one layout, one theme
Needs chromium and ImageMagick (magick) on the PATH. One believable state, drawn for the look: the numbers are not measured. No Quran text is drawn. The portraits are the ones the app
holds (the credits of each are on their own page); a reciter without one shows the mark of the app, which claims nothing about how anyone looks.
H0 the hub, L1 a list (the recitations), I1 one reciter with a photograph, I2 one reciter without, P1 the photographs, P2 the reciters that have photographs.
"""
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1] / "Design/Navigation/Reference"))
import mockups as m  # noqa: E402  (the shared frame: css, icon, bar, status, THEMES, W, H)

PICTURES = m.REPO.parent / "02_Quran_Resources/Images/Reciters"
PHOTO = {"husary": PICTURES / "Portraits/ar.husary.webp", "shuraim": PICTURES / "Portraits/ar.saoodshuraym.webp", "muaiqly": PICTURES / "Portraits/ar.mahermuaiqly.webp", "ajamy": PICTURES / "Portraits/ar.ahmedajamy.webp",
         "hudhaify": PICTURES / "Portraits/ar.hudhaify.webp", "ghamdi": PICTURES / "Gallery/ghamdi-portrait.webp", "budair": PICTURES / "Gallery/albudair-portrait.webp"}

EXTRA = """
.thx { margin:12px 20px 0; border-radius:18px; background:var(--hero); color:var(--hero-ink); padding:18px 20px; position:relative; overflow:hidden; }
.thx::after { content:''; position:absolute; inset:7px; border:1px solid var(--hero-gold); opacity:.38; border-radius:12px; pointer-events:none; }
.thx .nm { font-family:var(--serif); font-size:26px; line-height:1.1; position:relative; }
.thx .say { font-family:var(--serif); font-size:19px; line-height:1.3; margin-top:8px; opacity:.92; position:relative; }
.pt { width:48px; height:48px; border-radius:12px; object-fit:cover; background:var(--tint); display:flex; align-items:center; justify-content:center; color:var(--gold); flex:none; }
.pt.sm { width:44px; height:44px; }
.intro { font-size:15px; color:var(--secondary); line-height:1.4; padding:14px 0 0; }
.foot { font-size:13.5px; color:var(--secondary); line-height:1.4; padding:16px 0; border-top:1px solid var(--divider); }
.ihead { display:flex; align-items:center; gap:16px; padding:16px 0 6px; }
.ihead .pt { width:84px; height:84px; border-radius:18px; }
.ihead .n { font-family:var(--serif); font-size:28px; line-height:1.1; }
.blk { padding:20px 0 6px; border-top:1px solid var(--divider); margin-top:18px; display:flex; flex-direction:column; gap:8px; }
.blk .bl { font-size:14px; font-weight:500; color:var(--gold); }
.blk .who { font-family:var(--serif); font-size:22px; line-height:1.2; }
.blk .say { font-size:16px; line-height:1.4; }
.blk .more { color:var(--accent); font-weight:600; font-size:14.5px; min-height:44px; display:flex; align-items:center; }
.blk .where { display:flex; align-items:center; gap:8px; color:var(--accent); font-weight:600; font-size:15px; min-height:44px; }
.blk .where .ic { color:var(--accent); }
.blk .ph { display:flex; align-items:center; gap:14px; min-height:64px; }
.blk .ph .txt { flex:1; display:flex; flex-direction:column; gap:2px; min-width:0; }
.blk .ph .t { font-weight:600; font-size:16px; }
.blk .ph .chev { color:var(--gold); }
.none { font-size:15.5px; line-height:1.4; color:var(--secondary); }
"""

CATEGORIES = [  # icon, name, line
    ("book-open", "Quran text", "The Arabic text and 31 translations"),
    ("mic-vocal", "Recitations", "100 reciters and the sources that share them"),
    ("image", "Photographs", "7 reciters"),
    ("bell-ring", "Adhan voices", "7 voices"),
    ("type", "Fonts", "The fonts of the Quran text"),
    ("clock", "Prayer times", "How they are worked out, and the places"),
    ("code", "Software and icons", "The libraries, and the Lucide icons"),
]


def portrait(key=None, small=False):
    cls = "pt sm" if small else "pt"
    if key:
        return f'<img class="{cls}" src="file://{PHOTO[key]}">'
    return f'<span class="{cls}">{m.icon("moon", 24, "", 1.6)}</span>'


def lrow(preview, title, cap, end=""):
    return (f'<div class="row">{preview}<div class="txt"><span class="t">{title}</span><span class="cap">{cap}</span></div>{end}{m.icon("chevron-right", 22, "chev", 1.8)}</div>')


def search(hint):
    return f'<div class="search" style="margin:14px 0 6px">{m.icon("search", 22, "", 1.8)}<span>{hint}</span></div>'


def hub(theme):
    rows = "".join(m.row(name, line, lead=icon) for icon, name, line in CATEGORIES)
    thanks = f'<div class="thx"><div class="nm">Thank you</div><div class="say">To everyone whose work is in this app.</div></div>'
    return f'{m.bar("Sources and credits")}{thanks}<div class="body"><div class="label">What is in the app</div>{rows}</div>', ""


def recitations(theme):
    items = [("ghamdi", "Saad Al-Ghamdi", "MP3Quran.net · Rewayat Hafs A'n Assem"), ("muaiqly", "Maher Al-Muaiqly", "Islamic Network · four ayat from EveryAyah"),
             (None, "Abdul Rahman Al-Sudais", "Islamic Network"), (None, "Mishary Alafasy", "Islamic Network"), ("husary", "Mahmoud Khalil Al-Husary", "Islamic Network"),
             (None, "Ahmad Al Nufais", "MP3Quran.net · Rewayat Hafs A'n Assem"), ("budair", "Salah Albudair", "MP3Quran.net · Rewayat Hafs A'n Assem"), (None, "Hani Arrifai", "MP3Quran.net")]
    rows = "".join(lrow(portrait(k), name, cap) for k, name, cap in items)
    intro = '<div class="intro">Thank you to the reciters, and to the sources that share the recordings.</div>'
    return f'{m.bar("Recitations")}<div class="body">{intro}{search("Search reciters")}{rows}</div>', ""


def item(theme, photo):
    head = (f'<div class="ihead">{portrait("ghamdi" if photo else None)}<div><div class="n">{"Saad Al-Ghamdi" if photo else "Ahmad Al Nufais"}</div>'
            f'<div class="cap">Rewayat Hafs A\'n Assem · Murattal</div></div></div>')
    name = "Saad Al-Ghamdi" if photo else "Ahmad Al Nufais"
    voice = (f'<div class="blk"><div class="bl">The voice</div><div class="who">MP3Quran.net</div>'
             f'<div class="say">JazakAllahu khairan, MP3Quran.net and {name}. May Ar-Rahman accept from them and reward them in this life and the next.</div>'
             f'<div class="cap">The recordings come from MP3Quran.net.</div>'
             f'<div class="cap">This site states no terms for its recordings.</div>'
             f'<div class="where">{m.icon("external-link", 18, "", 1.8)}mp3quran.net</div></div>')
    if photo:
        pic = (f'<div class="blk"><div class="bl">The photograph</div><div class="ph">{portrait("ghamdi", True)}<div class="txt"><span class="t">Photograph by الشيخ هيثم الدخين</span>'
               f'<span class="cap">CC BY-SA 4.0 · from Wikimedia Commons</span></div>{m.icon("chevron-right", 22, "chev", 1.8)}</div></div>')
    else:
        pic = '<div class="blk"><div class="bl">The photograph</div><div class="none">No photograph of him in the app yet. His mark is drawn by us and says nothing about how he looks.</div></div>'
    return f'{m.bar("Credits")}<div class="body">{head}{voice}{pic}</div>', ""


def photographs(theme):
    rows = m.row("Reciters", "10 photographs of 7 reciters", lead="mic-vocal")
    intro = '<div class="intro">Each photograph keeps its own photographer, source and licence. Thank you to everyone who shared theirs.</div>'
    return f'{m.bar("Photographs")}<div class="body">{intro}{rows}</div>', ""


def photo_reciters(theme):
    items = [("muaiqly", "Maher Al-Muaiqly", "4 photographs"), ("ghamdi", "Saad Al-Ghamdi", "1 photograph"), ("budair", "Salah Albudair", "1 photograph"),
             ("husary", "Mahmoud Khalil Al-Husary", "1 photograph"), ("shuraim", "Saud Al-Shuraim", "1 photograph"), ("ajamy", "Ahmed Al-Ajamy", "1 photograph"),
             ("hudhaify", "Ali Al-Hudhaify", "1 photograph")]
    rows = "".join(lrow(portrait(k), name, cap) for k, name, cap in items)
    foot = '<div class="foot">93 more reciters show a mark instead of a photograph.</div>'
    return f'{m.bar("Reciters")}<div class="body"><div class="intro">The reciters that have photographs, and each photograph\'s credit.</div>{rows}{foot}</div>', ""


LAYOUTS = {"H0": hub, "L1": recitations, "I1": lambda t: item(t, True), "I2": lambda t: item(t, False), "P1": photographs, "P2": photo_reciters}


def render(name, theme):
    inner, extra = LAYOUTS[name](theme)
    html = (f'<!doctype html><meta charset="utf-8"><style>{m.css(theme)}{EXTRA}</style><body style="height:{m.H}px">{m.status()}'
            f'<div class="screen"><div class="scroll">{inner}</div>{extra}<div style="height:18px"></div><div class="gesture"></div></div></body>')
    out = HERE / f"layout_{name}_{theme}.png"
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "m.html"
        path.write_text(html, encoding="utf-8")
        # Headless chromium lays out at least 500 wide and 87 shorter than the window: ask for more, then crop to the phone (as the navigation mockups do).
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
