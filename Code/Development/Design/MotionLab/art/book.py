"""Generate an original, unlettered journal. One rigid cover pivots on the binding."""
from pathlib import Path
import math
import sys
import bpy

LAB = Path(__file__).resolve().parents[1]
TOOLS = LAB.parents[3]/'.agents/skills/blender/Code'
sys.path.insert(0,str(TOOLS))
import gltf_export

gltf_export.use_profiles(TOOLS/'example_profiles.json')
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.fps = 30
scene.frame_start,scene.frame_end = 1,181


def material(name, color, metal=0, rough=.62):
    m=bpy.data.materials.new(name)
    shader=m.node_tree.nodes.get('Principled BSDF')
    shader.inputs['Base Color'].default_value=(*color,1)
    shader.inputs['Metallic'].default_value=metal
    shader.inputs['Roughness'].default_value=rough
    return m


jade=material("Jade leather",(.012,.155,.145))
forest=material("Binding",(.006,.055,.061))
gold=material("Antique gold",(.95,.56,.132),.28,.32)
paper=material("Vellum",(.96,.82,.59))
edge=material("Gilt edges",(.55,.28,.064),.17)
silk=material("Silk",(.56,.08,.04))
objects=[]


def box(x,y,z,w,h,d,m,r=.006):
    bpy.ops.mesh.primitive_cube_add(size=1,location=(x,y,z))
    obj=bpy.context.object
    obj.dimensions=(w,h,d)
    bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    obj.data.materials.append(m)
    mod=obj.modifiers.new('Soft edge','BEVEL')
    mod.width=r
    mod.segments=4
    bpy.ops.object.modifier_apply(modifier=mod.name)
    objects.append(obj)


def line(points,z,m,r=.005):
    curve=bpy.data.curves.new("Inlay",'CURVE')
    curve.dimensions='3D'
    curve.bevel_depth=r
    curve.bevel_resolution=1
    spline=curve.splines.new("POLY")
    spline.points.add(len(points)-1)
    for p,(x,y) in zip(spline.points,points):
        p.co=(x,y,z,1)
    spline.use_cyclic_u=True
    obj=bpy.data.objects.new("Inlay",curve)
    bpy.context.collection.objects.link(obj)
    bpy.ops.object.select_all(action='DESELECT')
    obj.select_set(True)
    bpy.context.view_layer.objects.active=obj
    bpy.ops.object.convert(target='MESH')
    obj.data.materials.append(m)
    objects.append(obj)


def frame(cx,w,h,z,m,r):
    line([(cx-w,-h),(cx-w,h),(cx+w,h),(cx+w,-h)],z,m,r)


def medallion(z,m,scale):
    for radius,amp,phase,width in [(.42,0,0,.007),(.39,0,0,.003),(.245,.115,0,.006),
                                   (.245,.115,math.pi,.006),(.10,0,0,.005),(.065,.022,0,.006)]:
        path=[]
        for i in range(240):
            t=math.tau*i/240
            dist=(radius+amp*math.cos(12*t+phase))*scale
            path.append((-.72+dist*math.cos(t),dist*math.sin(t)*1.24))
        line(path,z,m,width)


def join(name,pivot):
    bpy.ops.object.select_all(action='DESELECT')
    bpy.context.view_layer.objects.active=objects[0]
    for obj in objects:
        obj.select_set(True)
    bpy.ops.object.join()
    obj=bpy.context.object
    obj.name=name
    scene.cursor.location=pivot
    bpy.ops.object.origin_set(type='ORIGIN_CURSOR')
    objects.clear()
    return obj


box(-.70,0,-.116,1.44,2.02,.067,jade,.03)
box(-.68,0,0,1.34,1.94,.18,paper,.012)
for i in range(10):
    box(-.686,0,-.081+i*.017,1.337,1.946,.0035,edge,.001)
box(-.675,0,.094,1.34,1.944,.012,paper)
frame(-.68,.595,.889,.101,edge,.003)
medallion(.101,edge,.55)
box(-.002,0,-.01,.102,2.02,.28,forest,.048)
for y in (-.88,-.79,.79,.88):
    box(0,y,-.01,.108,.023,.287,gold,.009)
box(-1.11,-.72,.083,.087,.83,.008,silk,.003)
body=join("Journal",(0,0,0))

box(-.71,0,.149,1.42,2.02,.068,jade,.031)
box(-.72,0,.115,1.34,1.94,.007,forest,.003)
frame(-.72,.6,.895,.111,gold,.004)
medallion(.111,gold,.59)
frame(-.72,.611,.927,.183,gold,.008)
frame(-.72,.573,.885,.183,gold,.0035)
medallion(.184,gold,1)
for sign in (-1,1):
    for side in (-1,1):
        cx=-.72+side*.573
        cy=sign*.885
        line([(cx,cy)]+[(cx-side*.206*math.sin(t*math.pi/48),cy-sign*.206*math.cos(t*math.pi/48))
                         for t in range(25)],.184,gold,.005)
    line([(-.72,sign*y) for y in (.525,.775)]+[(-.666,sign*.644),(-.72,sign*.586),
         (-.774,sign*.644),(-.72,sign*.775)],.184,gold,.005)
lid=join("Cover",(0,0,.149))
for f in range(181):
    lid.rotation_euler.y=math.radians(149)*(.5-.5*math.cos(math.tau*f/180))
    lid.keyframe_insert(data_path='rotation_euler',frame=f+1)
lid.animation_data.action.name='Open'
scene.frame_set(1)
out=LAB/'build/art'
out.mkdir(parents=True,exist_ok=True)
gltf_export.export(out/'journal.glb',[body,lid],'rigid_clip','clip',clip='Open')
