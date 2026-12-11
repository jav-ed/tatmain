"""
From a Cycles render (transparent PNG) to the pictures the app holds: crop to the figure, a soft contact shadow under the feet, and a smaller size in WebP.
    python3 finish.py RENDER.png OUT_PREFIX [--bust] [--height 264] [--shadow 0.22]
Writes OUT_PREFIX.webp (and OUT_PREFIX_preview.png on paper colour to look at). `--bust` keeps the upper body only (head, raised hands and the chest with the crescent).
Pillow only; it runs outside Blender.
"""
import argparse

from PIL import Image, ImageChops, ImageFilter

PAPER = (251, 247, 238)         # the light theme's paper, only for the preview picture


def crop_to_figure(im, margin):
    box = im.getchannel("A").point(lambda a: 255 if a > 8 else 0).getbbox()
    if box is None:
        raise ValueError("the render is empty: no pixel of the figure is visible")
    l, t, r, b = box
    return im.crop((max(l - margin, 0), max(t - margin, 0), min(r + margin, im.width), min(b + margin, im.height)))


def with_shadow(im, strength, feet_y):
    """A soft elliptical shadow centred under the feet, painted under the figure (black at `strength` opacity, very blurred)."""
    w, h = im.size
    pad = int(h * 0.04)
    canvas = Image.new("RGBA", (w, h + pad), (0, 0, 0, 0))
    shade = Image.new("L", canvas.size, 0)
    ellipse = Image.new("L", canvas.size, 0)
    from PIL import ImageDraw
    ImageDraw.Draw(ellipse).ellipse((w * 0.14, feet_y - pad * 0.7, w * 0.86, feet_y + pad * 1.2), fill=int(255 * strength))
    shade = ellipse.filter(ImageFilter.GaussianBlur(h * 0.012))
    canvas.putalpha(shade)
    canvas.alpha_composite(im, (0, 0))
    return canvas


def main():
    p = argparse.ArgumentParser()
    p.add_argument("render")
    p.add_argument("out")
    p.add_argument("--bust", action="store_true")
    p.add_argument("--height", type=int, default=264)
    p.add_argument("--shadow", type=float, default=0.22)
    a = p.parse_args()
    im = Image.open(a.render).convert("RGBA")
    figure = crop_to_figure(im, 6)
    if a.bust:
        figure = figure.crop((0, 0, figure.width, int(figure.height * 0.40)))
    else:
        figure = with_shadow(figure, a.shadow, figure.height)
    figure = figure.resize((round(figure.width * a.height / figure.height), a.height), Image.LANCZOS)
    figure.save(f"{a.out}.webp", "WEBP", quality=92, method=6)
    paper = Image.new("RGBA", figure.size, PAPER + (255,))
    paper.alpha_composite(figure)
    paper.convert("RGB").save(f"{a.out}_preview.png")
    print(f"{a.out}.webp", figure.size)


if __name__ == "__main__":
    main()
