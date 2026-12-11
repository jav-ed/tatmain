"""Put the preview pictures of one or more poses side by side: python3 sheet.py OUT.png DIR pose1 pose2 ... (views: front side three)"""
import sys

from PIL import Image

out, folder, names = sys.argv[1], sys.argv[2], sys.argv[3:]
views = ("front", "side", "three")
tiles = [[Image.open(f"{folder}/{n}_{v}.png").convert("RGB") for v in views] for n in names]
w, h = tiles[0][0].size
sheet = Image.new("RGB", (w * len(views), h * len(names)), (255, 255, 255))
for r, row in enumerate(tiles):
    for c, im in enumerate(row):
        sheet.paste(im, (c * w, r * h))
sheet.save(out)
print(out, sheet.size)
