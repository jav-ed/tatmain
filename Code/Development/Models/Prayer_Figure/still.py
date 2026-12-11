"""
One picture of the figure in a pose with the cloth settled over it, drawn by Cycles (white cotton, the green crescent, soft studio light, transparent background).
    blender -b --factory-startup --python-exit-code 1 -P still.py -- OUT_DIR NAME [key=value ...]
Keys: pose=takbeer  frames=72  size=768x1024  samples=96  views=three,front,side  scale=2.0  centre_z=0.9  friction=12,6 (body, shalwar)  even=0 (even thickness: it makes long spikes where the cloth folds sharply)  smooth=1 (subdivision)  and cloth.<setting>=value for a solver setting of the cloth (cloth.mass=0.2).
Progress goes to OUT_DIR/NAME.log (Blender's own output is buffered when it is redirected).
"""
import sys

import bpy

sys.path.insert(0, __file__.rsplit("/", 1)[0])
import look
import poses
import preview
import scene
import timeline


def main():
    args = sys.argv[sys.argv.index("--") + 1:]
    out_dir, name = args[0], args[1]
    knobs = dict(a.split("=", 1) for a in args[2:])
    cloth = {k[len("cloth."):]: float(v) if v.replace(".", "", 1).replace("-", "", 1).isdigit() else v == "1" for k, v in knobs.items() if k.startswith("cloth.")}
    pose = knobs.get("pose", "takbeer")
    frames = int(knobs.get("frames", 72))
    width, height = (int(x) for x in knobs.get("size", "768x1024").split("x"))
    log = f"{out_dir}/{name}.log"
    open(log, "w").close()

    def say(text):
        with open(log, "a") as f:
            f.write(text + "\n")

    friction = tuple(float(x) for x in knobs.get("friction", "12,6").split(","))
    sc, fig = scene.build(cloth, friction)
    say(f"built: kameez {len(fig.kameez.data.vertices)} vertices, shalwar {len(fig.shalwar.data.vertices)}, cloth {cloth}, friction {friction}")
    scene.dress_up(fig, even=knobs.get("even", "0") == "1", smooth=knobs.get("smooth", "1") == "1")
    for o in fig.body:
        o.hide_render = True
    goal = getattr(poses, pose)()
    tl = timeline.Timeline([(0.0, poses.rest()), (0.9, poses.stand()), (1.4, poses.stand()), (2.4, goal), (3.0, goal)])
    scene.play(sc, fig, tl, frames, say)

    look.lights()
    look.render_settings(sc, (width, height), int(knobs.get("samples", 96)))
    cam = look.camera(sc, (0, 0, float(knobs.get("centre_z", 0.9))), float(knobs.get("scale", 2.0)), 35, 8)
    for view in knobs.get("views", "three").split(","):
        preview.aim(cam, (0, 0, float(knobs.get("centre_z", 0.9))), preview.VIEWS[view])
        sc.render.filepath = f"{out_dir}/{name}_{view}.png"
        bpy.ops.render.render(write_still=True)
        say(f"rendered {sc.render.filepath}")
    say("DONE")


if __name__ == "__main__":
    main()
