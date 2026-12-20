#!/usr/bin/env python3
# /// script
# requires-python = ">=3.11"
# dependencies = ["beautifulsoup4>=4.13,<5", "cmarkgfm>=2024.1.14"]
# ///
"""Render this checkout's README with embedded artwork for offline design review."""

from base64 import b64encode
from mimetypes import guess_type
from pathlib import Path
from urllib.parse import urlsplit

from bs4 import BeautifulSoup
from cmarkgfm import github_flavored_markdown_to_html
from cmarkgfm.cmark import Options

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[3]
OUTPUT = ROOT / "Scratch/Design/Doc_References/README/Tatmain.html"
# The README pictures are hosted on g12; Quran_Resources keeps the same bytes it uploaded (`just readme-publish` there).
PUBLIC = "https://assets.tatmain.javedab.com/readme/"
HOSTED = ROOT.parent / "02_Quran_Resources/Images/Readme/Hosted/readme"


def local_file(name: str) -> Path:
    path = (ROOT / name).resolve()
    if not path.is_relative_to(ROOT) or not path.is_file():
        raise ValueError(f"README local target must be a file in this checkout: {name}")
    return path


def image_url(name: str) -> str:
    if not name.startswith(PUBLIC):
        raise ValueError(f"Expected README artwork at {PUBLIC}, got {name}")
    path = HOSTED / name.removeprefix(PUBLIC)
    if not path.is_file():
        raise ValueError(f"{name} is not in {HOSTED}: run `just readme-publish` in Quran_Resources")
    mime, _ = guess_type(path)
    if not mime or not mime.startswith("image/"):
        raise ValueError(f"README artwork must be an image, got {name}")
    return f"data:{mime};base64,{b64encode(path.read_bytes()).decode('ascii')}"


def render_readme() -> str:
    # The reviewed source uses raw HTML for pictures, links and disclosures.
    markdown = (ROOT / "README.md").read_text(encoding="utf-8")
    html = github_flavored_markdown_to_html(markdown, options=Options.CMARK_OPT_UNSAFE)
    page = BeautifulSoup(html, "html.parser")
    for image in page.select("img"):
        if not image.has_attr("alt") or (image.find_parent("a") and not image["alt"]):
            raise ValueError(f"Missing alt text for README image: {image.get('src')}")
        image["src"] = image_url(str(image["src"]))

    # Each source in the README is a single theme variant.
    for source in page.select("picture source"):
        source["srcset"] = image_url(str(source["srcset"]))

    for link in page.select("a[href]"):
        target = str(link["href"])
        if target.startswith(PUBLIC):
            link["data-zoom"] = ""
            link["href"] = image_url(target)
        elif not target.startswith("https://"):
            url = urlsplit(target)
            link["href"] = local_file(url.path).as_uri() + (f"#{url.fragment}" if url.fragment else "")
    return str(page)


if __name__ == "__main__":
    template = (HERE / "preview.html").read_text(encoding="utf-8")
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(template.replace("<!-- README -->", render_readme()), encoding="utf-8")
    print(OUTPUT)
