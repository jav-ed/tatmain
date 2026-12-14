"""Express the existing Dawn samples in RML for a cross-compiler check."""
import math
from pathlib import Path
import xml.etree.ElementTree as ET

from MotionLab.art.dawn_formats import Drawing
from Rive.dawn import draw


def add(parent, tag, **props):
    return ET.SubElement(parent, tag, {key: str(value) for key, value in props.items()})


def shape(node, item):
    if item["kind"] == "sh":
        path = add(node, "PointsPath", isClosed="true")
        for x, y in item["points"]:
            add(path, "StraightVertex", x=x, y=y)
    else:
        width, height = item["size"]
        add(node, {"rc": "Rectangle", "el": "Ellipse"}[item["kind"]],
            width=width, height=height, originX=0.5, originY=0.5)
    fill = add(node, "Fill")
    color = item["paint"]
    if isinstance(color, int):
        add(fill, "SolidColor", colorValue=f"{color:08X}")
    else:
        top, bottom, stops = color
        gradient = add(fill, "LinearGradient", startX=0, startY=top, endX=0, endY=bottom)
        for position, value in stops:
            add(gradient, "GradientStop", position=position, colorValue=f"{value:08X}")


def write(target: Path):
    # Reuse Harbour's single entry transition and replace its artwork and timeline.
    template = ET.parse(Path(__file__).resolve().parents[1] / "CLI/Markup/scene.rml")
    board = template.getroot().find("Artboard")
    if board is None or [n.tag for n in board] != [
        "LayoutComponentStyle", "Fill", "Shape", "Shape", "StateMachine", "LinearAnimation"
    ]:
        raise ValueError("Expected the two-shape Harbour fixture and one looping state")
    board.attrib.update(width="900", height="504", name="Dawn")
    machine, animation = board[-2:]
    del board[1:]
    machine.set("name", "Sky")
    del animation[:]
    animation.attrib.update(name="Breathe", duration="180", fps="30")
    drawing = Drawing()
    draw(drawing)
    objects = {0: board}
    for index, item in enumerate(drawing.items, 1):
        parent = objects[item["parent"]]
        tag = "Shape" if "kind" in item else "Node"
        obj = add(parent, tag, id=f"0:{100+index}", x=item["x"], y=item["y"],
                  name=item["name"], rotation=math.radians(item["angle"]))
        objects[index] = obj
        if tag == "Shape":
            shape(obj, item)
        if item["keys"]:
            keyed = add(animation, "KeyedObject", objectId=obj.attrib["id"])
            for channel, values in item["keys"].items():
                prop = add(keyed, "KeyedProperty", propertyKey=channel)
                for j, value in enumerate(values):
                    add(prop, "KeyFrameDouble", value=value, frame=j*5, interpolationType="linear")
    board.extend([machine, animation])
    ET.indent(template)
    target.write_text("name: DawnStudy\n")
    template.write(target.with_name("scene.rml"))
