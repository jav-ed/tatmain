"""The look of the figure in Cycles: materials (white cotton with a green crescent, skin), the studio lights, the camera and the render settings. Blender only."""
import math

import bpy
import mathutils

SKIN = (0.58, 0.31, 0.17, 1)               # linear colour of a warm medium skin
WHITE = (0.80, 0.79, 0.76, 1)              # cotton: a warm white, a little under full so it never burns out
GREEN = (0.004, 0.13, 0.075, 1)            # the crescent, the app's own deep green a little lifted so it reads on white
# the crescent on the left breast of the kameez, in the rest shape's own coordinates (the cloth moves, the mark stays on the cloth)
MOON = dict(centre=(0.085, 1.000), outer=0.056, cut=0.046, shift=(0.022, 0.009))


def _node(nodes, kind, **kw):
    n = nodes.new(kind)
    for k, v in kw.items():
        setattr(n, k, v)
    return n


def skin_material():
    m = bpy.data.materials.new("Skin")
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = SKIN
    b.inputs["Roughness"].default_value = 0.55
    b.inputs["Subsurface Weight"].default_value = 0.35
    b.inputs["Subsurface Radius"].default_value = (1.0, 0.4, 0.25)
    b.inputs["Subsurface Scale"].default_value = 0.02
    return m


def cotton(name, moon=None):
    """White cotton: matte with a soft sheen. With `moon` the green crescent is painted on by the rest position stored in the mesh."""
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    b = nt.nodes["Principled BSDF"]
    b.inputs["Roughness"].default_value = 0.82
    b.inputs["Sheen Weight"].default_value = 0.5
    b.inputs["Sheen Roughness"].default_value = 0.5
    b.inputs["Subsurface Weight"].default_value = 0.06
    b.inputs["Subsurface Radius"].default_value = (0.4, 0.35, 0.3)
    b.inputs["Subsurface Scale"].default_value = 0.01
    b.inputs["Base Color"].default_value = WHITE
    if moon is None:
        return m
    n = nt.nodes
    rest = _node(n, "ShaderNodeAttribute", attribute_name="rest", attribute_type="GEOMETRY")
    sep = _node(n, "ShaderNodeSeparateXYZ")
    nt.links.new(rest.outputs["Vector"], sep.inputs["Vector"])

    def dist(cy, cz):                                       # distance in the (side, height) plane from a centre
        dy = _node(n, "ShaderNodeMath", operation="SUBTRACT")
        dz = _node(n, "ShaderNodeMath", operation="SUBTRACT")
        dy.inputs[1].default_value, dz.inputs[1].default_value = cy, cz
        nt.links.new(sep.outputs["Y"], dy.inputs[0])
        nt.links.new(sep.outputs["Z"], dz.inputs[0])
        vec = _node(n, "ShaderNodeCombineXYZ")
        nt.links.new(dy.outputs[0], vec.inputs["X"])
        nt.links.new(dz.outputs[0], vec.inputs["Y"])
        ln = _node(n, "ShaderNodeVectorMath", operation="LENGTH")
        nt.links.new(vec.outputs[0], ln.inputs[0])
        return ln.outputs["Value"]

    def edge(value_out, radius, inside):                     # 1 inside (or outside) the circle, with a soft edge about a millimetre wide
        sub = _node(n, "ShaderNodeMath", operation="SUBTRACT")
        if inside:
            sub.inputs[0].default_value = radius
            nt.links.new(value_out, sub.inputs[1])
        else:
            nt.links.new(value_out, sub.inputs[0])
            sub.inputs[1].default_value = radius
        mul = _node(n, "ShaderNodeMath", operation="MULTIPLY")
        mul.inputs[1].default_value = 900.0
        nt.links.new(sub.outputs[0], mul.inputs[0])
        add = _node(n, "ShaderNodeMath", operation="ADD", use_clamp=True)
        add.inputs[1].default_value = 0.5
        nt.links.new(mul.outputs[0], add.inputs[0])
        return add.outputs[0]

    cy, cz = moon["centre"]
    inside_outer = edge(dist(cy, cz), moon["outer"], True)
    outside_cut = edge(dist(cy + moon["shift"][0], cz + moon["shift"][1]), moon["cut"], False)
    front = _node(n, "ShaderNodeMath", operation="GREATER_THAN")
    front.inputs[1].default_value = 0.05
    nt.links.new(sep.outputs["X"], front.inputs[0])
    both = _node(n, "ShaderNodeMath", operation="MULTIPLY")
    nt.links.new(inside_outer, both.inputs[0])
    nt.links.new(outside_cut, both.inputs[1])
    mask = _node(n, "ShaderNodeMath", operation="MULTIPLY")
    nt.links.new(both.outputs[0], mask.inputs[0])
    nt.links.new(front.outputs[0], mask.inputs[1])
    mix = _node(n, "ShaderNodeMix", data_type="RGBA")
    mix.inputs["A"].default_value = WHITE
    mix.inputs["B"].default_value = GREEN
    nt.links.new(mask.outputs[0], mix.inputs["Factor"])
    nt.links.new(mix.outputs["Result"], b.inputs["Base Color"])
    return m


def store_rest(obj):
    """Remember where every vertex of a garment is in the rest shape: the paint of the crescent stays on the cloth whatever the cloth does."""
    attr = obj.data.color_attributes.new("rest", "FLOAT_COLOR", "POINT")
    for v in obj.data.vertices:
        attr.data[v.index].color = (v.co.x, v.co.y, v.co.z, 1.0)


def finish_cloth(obj, even=False, smooth=True):
    """What the cloth gets for a picture only: a thickness (a sheet of cotton is about a millimetre and a half) and a smooth surface instead of the 2 cm facets of the simulation."""
    solid = obj.modifiers.new("Thickness", "SOLIDIFY")
    solid.thickness, solid.offset, solid.use_even_offset = 0.0014, -1.0, even
    solid.show_viewport = False                              # the simulation stays on the light mesh; the pictures get these
    if smooth:
        sub = obj.modifiers.new("Smooth", "SUBSURF")
        sub.levels, sub.render_levels, sub.boundary_smooth = 0, 2, "PRESERVE_CORNERS"
        sub.show_viewport = False


def lights(target=(0, 0, 0.9)):
    def area(name, loc, energy, size, color=(1, 1, 1)):
        data = bpy.data.lights.new(name, "AREA")
        data.energy, data.size, data.color = energy, size, color
        o = bpy.data.objects.new(name, data)
        bpy.context.scene.collection.objects.link(o)
        o.location = loc
        o.rotation_euler = (mathutils.Vector(target) - mathutils.Vector(loc)).to_track_quat("-Z", "Y").to_euler()
    # Watts of an area light: the picture is lit by about 2.2 from the key (E = W / (pi d^2) at 4.8 m) so white cotton stays under full white and keeps its shading
    area("key", (3.2, 2.4, 3.6), 200, 3.2, (1.0, 0.97, 0.92))
    area("fill", (3.0, -3.2, 1.8), 50, 4.0, (0.92, 0.96, 1.0))
    area("rim", (-3.0, 0.5, 2.8), 90, 2.0)
    world = bpy.data.worlds.new("studio")
    world.use_nodes = True
    bg = world.node_tree.nodes["Background"]
    bg.inputs["Color"].default_value = (0.93, 0.91, 0.87, 1)
    bg.inputs["Strength"].default_value = 0.25
    bpy.context.scene.world = world


def render_settings(sc, size, samples):
    sc.render.engine = "CYCLES"
    cy = sc.cycles
    cy.device, cy.samples, cy.use_denoising = "CPU", samples, True
    cy.denoiser = "OPENIMAGEDENOISE"
    sc.render.threads_mode = "AUTO"
    sc.render.resolution_x, sc.render.resolution_y, sc.render.resolution_percentage = size[0], size[1], 100
    sc.render.film_transparent = True
    sc.view_settings.view_transform = "Standard"
    sc.view_settings.exposure = 0.45                          # white cotton on cream paper must not read as grey
    sc.render.image_settings.file_format = "PNG"
    sc.render.image_settings.color_mode = "RGBA"


def camera(sc, centre, scale, yaw_deg, elev_deg):
    cam = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
    cam.data.type, cam.data.ortho_scale = "ORTHO", scale
    sc.collection.objects.link(cam)
    sc.camera = cam
    y, e = math.radians(yaw_deg), math.radians(elev_deg)
    direction = mathutils.Vector((math.cos(e) * math.cos(y), -math.cos(e) * math.sin(y), math.sin(e)))
    cam.location = mathutils.Vector(centre) + direction * 9
    cam.rotation_euler = (-direction).to_track_quat("-Z", "Y").to_euler()
    return cam
