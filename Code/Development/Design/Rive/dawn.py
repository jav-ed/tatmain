"""Original vector artwork and timeline. All geometry and keyframes are generated locally."""
from math import sin, cos, tau
from pathlib import Path
from random import Random
from .writer import Scene


def draw(s):
    rng = Random(23)
    horizon = 303
    sun_x = 520
    X, Y, SCALE_X, OPACITY = 13, 14, 16, 18


    def wave(target: int, prop: int, middle: float, amplitude: float, phase: float = 0, cycles: int = 1):
        frames = [(f, middle + amplitude * cos(tau * (f / 180 * cycles + phase))) for f in range(0, 181, 5)]
        s.animate(target, prop, frames)


    def pine(x: float, base: float, height: float, color: int):
        pts = [(x, base - height)]
        for side in [1, -1]:
            leaves = []
            for i in range(9):
                y = base - height * (0.78 - i * 0.087)
                w = height * (0.04 + i * 0.011) * rng.uniform(0.82, 1.15)
                leaves.extend([(x + side * w, y), (x + side * w * 0.46, y - 0.017 * height)])
            trunk = x + side * height * 0.014
            leaves.extend([(trunk, base - height * 0.09), (trunk, base)])
            pts.extend(leaves if side == 1 else reversed(leaves))
        s.polygon("Fir", pts, color)


    def shore(points: list[tuple[int, int]], color: int, trees: list[tuple[int, int, int]]):
        s.polygon("Bank", [*points, (min(900, points[-1][0]), 517), (points[0][0], 517)], color)
        for x, y, h in trees:
            pine(x, y, h, color)


    def ridge(points: list[tuple[int, int]], color: int, roughness: float):
        peaks = []
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            segments = max(1, round((x1 - x0) / 4))
            for index in range(segments):
                t = index / segments
                peaks.append((x0 + (x1 - x0) * t, y0 + (y1 - y0) * t + rng.uniform(-roughness, roughness)))
        s.polygon("Ridge", [*peaks, points[-1], (901, 305), (-1, 305)], color)


    # Siblings draw from front to back. Trees, water and reflections precede the distant mountains.
    shore([(-1,361),(58,384),(106,395),(143,426),(205,442),(257,474),(346,492),(380,505)],0xff102433,
          [(10,380,191),(39,393,135),(65,399,113),(84,410,142),(111,419,68),(125,432,86),(145,440,44),(165,450,61),(202,467,49),(218,472,31)])
    shore([(600,509),(691,477),(743,471),(795,433),(860,399),(901,384)],0xff122738,
          [(722,490,49),(744,481,74),(771,464,48),(810,450,111),(841,421,93),(854,430,168),(892,408,226)])
    shore([(-1,341),(68,355),(136,379),(190,383),(238,427),(290,436),(408,505)],0xff1a3849,
          [(48,366,93),(111,384,100),(154,390,56),(182,394,82),(207,403,49),(246,437,65),(265,436,29)])
    shore([(678,506),(720,468),(748,445),(810,388),(901,348)],0xff244051,
          [(815,395,73),(836,391,91),(866,380,67),(884,392,124)])

    for i in range(25):
        depth = (i + 1) / 26
        x = sun_x + rng.uniform(-30, 30) * depth
        y = horizon + 3 + depth**1.45 * 184
        w = (1 - depth * 0.65) * rng.uniform(39, 155)
        strip = s.solid("Reflection", x, y, w, 1.8 + 2.6 * depth, 0xffffdfa1)
        phase = rng.random()
        wave(strip, SCALE_X, 0.82, 0.29, phase, 2)
        wave(strip, X, x, 11 * depth + 2, phase)
        wave(strip, OPACITY, 0.90 - depth * 0.62, 0.19, phase, 2)

    for i in range(62):
        x = rng.uniform(40, 901)
        y = horizon + rng.uniform(6, 191)
        strip = s.solid("Ripple", x, y, rng.uniform(10, 95), rng.uniform(0.5, 1.6), 0x38ffdebe)
        wave(strip, X, x, 6 + rng.random() * 10, rng.random())

    s.solid("Water",450,404,904,204,(-102,102,[(0,0xfffbc3a1),(0.14,0xffbe9893),(0.45,0xff597182),(1,0xff173953)]),True)

    ridge([(-1,200),(130,248),(174,247),(221,269),(331,287),(382,294),(421,303),(590,303),(686,274),(750,237),(782,249),(842,204),(901,198)],0xff355163,2)
    ridge([(-1,156),(94,213),(139,197),(188,230),(238,221),(285,247),(325,254),(382,279),(420,281),(484,303),(568,303),(680,235),(716,244),(774,184),(794,192),(840,151),(901,128)],0xff68677a,2.4)
    ridge([(-1,201),(41,132),(126,178),(154,169),(263,243),(332,212),(362,236),(394,232),(474,282),(508,295),(556,280),(628,225),(650,218),(684,185),(722,207),(803,123),(901,161)],0xffa07982,2.9)
    ridge([(-1,155),(88,180),(179,109),(197,127),(214,117),(331,215),(364,175),(407,201),(431,190),(501,254),(626,197),(674,145),(704,160),(763,108),(823,158),(901,143)],0xffcd9088,2.7)

    # One animated parent carries the disc, fine halo and rays together.
    sun = s.node("Sun", sun_x, 159)
    wave(sun, Y, 159, 40)
    wave(sun, X, sun_x, -14)


    def disc(radius: float, color: int):
        s.solid("Light", 0, 0, radius*2, radius*2, color, parent=sun)


    disc(48, 0xffffecb6)
    for i in range(80):
        theta = tau * i / 80
        s.solid("Sunray", cos(theta)*65, sin(theta)*65, 20 if i%4 == 0 else 10, 0.95,
                0x89ffe6ae, rectangle=True, parent=sun, rotation=theta)
    for i in range(25):
        disc(51 + i * 4, 0x05ffd77b)
    for i in range(38):
        x, y = rng.uniform(5, 895), rng.uniform(5, 128)
        radius = rng.uniform(1, 3)
        star = s.solid("Star", x, y, radius, radius, 0xffffe7ba)
        wave(star, OPACITY, 0.53, 0.4, rng.random(), rng.choice([1, 2]))

    s.solid("Sky",450,252,902,506,(-252,252,[(0,0xff193352),(0.18,0xff725e79),(0.35,0xffe98f81),(0.52,0xffffd09a),(1,0xffffe9ba)]),True)


if __name__ == "__main__":
    s = Scene("Dawn", 900, 504)
    draw(s)
    output = Path(__file__).resolve().parents[4] / "Scratch/Investigation/Rive_Independent/dawn.riv"
    output.parent.mkdir(parents=True, exist_ok=True)
    print(output, output.write_bytes(s.encode()), "bytes")
