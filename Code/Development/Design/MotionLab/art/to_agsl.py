"""Turns the fragment shader of a Tatmain_Web painting scene into AGSL for option A of the prototype.

AGSL is GLSL-like but has no varyings, no textures (an image is a `shader` read with `.eval` in pixels), no
preprocessor and a `main` that returns the colour. Everything above the web's own `main` is kept as written;
only these differences are rewritten, and anything this script does not know stops it.
"""
import json
import re
from pathlib import Path

# The website's main for painting scenes (Landscapes/painting.ts). If the website changes it, this must be redone.
WEB_MAIN = "gl_FragColor=vec4(overlay?radiance:base+(1.-base)*radiance,1.);"

HEAD = """uniform shader painting;
uniform float2 paintingSize;
uniform float4 frame;
// A Three.js texture puts v = 0 at the bottom row (flipY); eval counts pixels from the top.
half4 paintingAt(float2 uv){return painting.eval(float2(uv.x,1.-uv.y)*paintingSize);}
"""

# The web's main with overlay off, which equals its canvas screened over the <img>. frame is the
# painting's object-fit: cover rectangle on the screen, so p runs 0..1 down the painting as on the web.
MAIN = """
half4 main(float2 fragCoord){
  vec2 p=(fragCoord-frame.xy)/frame.zw;
  vec3 radiance=paint(p)*strength;
  vec3 base=pigment(p);
  return half4(base+(1.-base)*radiance,1.);
}
"""


def to_agsl(scene_json: Path, out: Path) -> None:
    fragment = json.loads(scene_json.read_text())["passes"][0]["meshes"][0]["fragment"]
    cut = fragment.find("uniform bool overlay;")
    if cut < 0 or WEB_MAIN not in fragment[cut:]:
        raise SystemExit(f"to_agsl: the main of {scene_json.name} is no longer the one this script knows: {WEB_MAIN}")
    body = fragment[:cut]
    if "uniform sampler2D painting;" not in body or "varying vec2 coord;" not in body:
        raise SystemExit(f"to_agsl: {scene_json.name} no longer declares the painting and coord as expected")
    body = body.replace("uniform sampler2D painting;", HEAD).replace("varying vec2 coord;", "")
    body = body.replace("texture2D(painting,", "paintingAt(")
    body = re.sub(r"^#define (\w+) ([0-9.]+)$", r"const float \1=\2;", body, flags=re.M)
    for unknown in ("texture2D", "varying", "gl_FragColor", "#"):
        if unknown in body:
            raise SystemExit(f"to_agsl: {scene_json.name} still holds `{unknown}`, which AGSL does not have")
    out.write_text(body + MAIN)
