"""A small writer for a subset of the documented Rive 7 object stream. No source file as input."""
from collections.abc import Sequence
from struct import pack

Property = tuple[int, bytes]
Color = int | tuple[float, float, Sequence[tuple[float, int]]]


def uint(value: int) -> bytes:
    if not isinstance(value, int) or value < 0:
        raise ValueError(f"Expected unsigned integer, got {value!r}")
    result = bytearray()
    while value >= 128:
        result.append((value & 127) | 128)
        value >>= 7
    result.append(value)
    return bytes(result)


def string(value: str) -> bytes:
    data = value.encode("utf-8")
    return uint(len(data)) + data


def number(value: float) -> bytes:
    return pack("<f", value)


def rgba(argb: int) -> bytes:
    return pack("<I", argb)


def obj(kind: int, *props: Property) -> bytes:
    return uint(kind) + b"".join(uint(k) + v for k, v in props) + uint(0)


# Only built-in properties are needed. Object IDs are ordered inside the artboard.
class Scene:
    def __init__(self, name: str, width: float, height: float):
        self.items = [obj(1, (4, string(name)), (7, number(width)), (8, number(height)),
                          (11, number(0)), (12, number(0)))]
        self.keys: dict[int, dict[int, list[tuple[int, float]]]] = {}

    def add(self, kind: int, parent: int, *props: Property) -> int:
        index = len(self.items)
        if not 0 <= parent < index:
            raise ValueError(f"Object {index} refers to missing parent {parent}")
        self.items.append(obj(kind, (5, uint(parent)), *props))
        return index

    def shape(self, name: str, x: float = 0, y: float = 0, parent: int = 0, rotation: float | None = None) -> int:
        props = [(4, string(name)), (13, number(x)), (14, number(y))]
        if rotation is not None:
            props.append((15, number(rotation)))
        return self.add(3, parent, *props)

    def paint(self, shape: int, color: Color) -> None:
        fill = self.add(20, shape)
        if isinstance(color, int):
            self.add(18, fill, (37, rgba(color)))
        else:
            top, bottom, stops = color
            gradient = self.add(22, fill, (42, number(0)), (33, number(top)), (34, number(0)), (35, number(bottom)))
            for t, argb in stops:
                self.add(19, gradient, (38, rgba(argb)), (39, number(t)))

    def node(self, name: str, x: float, y: float) -> int:
        return self.add(2, 0, (13, number(x)), (14, number(y)))

    def solid(self, name: str, x: float, y: float, w: float, h: float, color: Color, rectangle: bool = False,
              parent: int = 0, rotation: float | None = None) -> int:
        shape = self.shape(name, x, y, parent, rotation)
        self.add(7 if rectangle else 4, shape, (20, number(w)), (21, number(h)))
        self.paint(shape, color)
        return shape

    def polygon(self, name: str, points: Sequence[tuple[float, float]], color: Color) -> int:
        shape = self.shape(name)
        path = self.add(16, shape, (32, b"\x01"))
        for x, y in points:
            self.add(5, path, (24, number(x)), (25, number(y)))
        self.paint(shape, color)
        return shape

    def animate(self, target: int, key: int, frames: list[tuple[int, float]]) -> None:
        if not 0 <= target < len(self.items) or not frames:
            raise ValueError(f"Expected an existing target with keyframes, got {target} with {len(frames)} frames")
        properties = self.keys.setdefault(target, {})
        if key in properties:
            raise ValueError(f"Property {key} already animated on object {target}")
        properties[key] = frames

    def encode(self, duration: int = 180, fps: int = 30) -> bytearray:
        # Format 7.6, file identifier 0, empty optional field dictionary.
        stream = bytearray(b"RIVE" + uint(7) + uint(6) + uint(0) + uint(0))
        stream += obj(23)  # Backboard
        stream += b"".join(self.items)
        stream += obj(31, (55, string("Breathe")), (56, uint(fps)), (57, uint(duration)),
                      (58, number(1)), (59, uint(1)))
        for target, properties in self.keys.items():
            stream += obj(25, (51, uint(target)))
            for key, frames in properties.items():
                stream += obj(26, (53, uint(key)))
                prev = -1
                for frame, value in frames:
                    if not prev < frame <= duration:
                        raise ValueError(f"Frame {frame} must follow {prev} and fit duration {duration}")
                    stream += obj(30, (67, uint(frame)), (68, uint(1)), (70, number(value)))
                    prev = frame

        # A normal default state machine. Entry transitions directly to the looping animation.
        stream += obj(53, (55, string("Sky")))
        stream += obj(57, (138, string("Light")))
        stream += obj(63) + obj(65, (151, uint(3)))  # Entry to index 3
        stream += obj(62) + obj(64)                  # Any state and exit
        stream += obj(61, (149, uint(0)))
        return stream
