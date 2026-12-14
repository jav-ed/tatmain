"""The same paths, paint, parent transforms and keyframes for Canvas, Lottie and Rive."""
import json
import math
from pathlib import Path
import sys
import zipfile

LAB = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(LAB.parent))
from Rive.dawn import draw
from Rive.writer import Scene

OUT = LAB / "build/art"


class Drawing:
    def __init__(self):
        self.items = []

    def node(self, name, x, y, parent=0, rotation=0):
        self.items.append(dict(name=name, x=x, y=y, parent=parent, angle=math.degrees(rotation), keys={}))
        return len(self.items)

    def solid(self, name, x, y, w, h, color, rectangle=False, parent=0, rotation=0):
        index = self.node(name, x, y, parent, rotation)
        self.items[-1].update(size=[w,h], paint=color, kind="rc" if rectangle else "el")
        return index

    def polygon(self, name, points, color):
        index = self.node(name, 0, 0)
        self.items[-1].update(points=points, paint=color, kind="sh")
        return index

    def animate(self, target, key, frames):
        if [f for f,v in frames] != list(range(0,181,5)):
            raise ValueError(f"{target}: the common timeline expects one sample every five frames")
        self.items[target-1]["keys"][key] = [v for f,v in frames]


def fixed(value):
    return dict(a=0,k=value)


def track(item, props, *defaults):
    keys = item["keys"]
    if not any(key in keys for key in props):
        return fixed(list(defaults) if len(defaults)>1 else defaults[0])
    def sample(i):
        return [keys[key][i]*(100 if key in (16,18) else 1) if key in keys else default
                for key,default in zip(props,defaults)]
    linear = dict(o=dict(x=0.33,y=0.33), i=dict(x=0.67,y=0.67))
    return dict(a=1,k=[dict(t=i*5,s=sample(i),e=sample(i+1),**linear) for i in range(36)]
                       +[dict(t=180,s=sample(36))])


def rgb(argb):
    return [(argb>>shift & 255)/255 for shift in (16,8,0)]


def shapes(item):
    kind = item['kind']
    if kind == 'sh':
        points = item['points']
        zero = [[0,0]]*len(points)
        shape = dict(ty=kind,ks=fixed(dict(c=True,v=points,i=zero,o=zero)))
    else:
        shape = dict(ty=kind,p=fixed([0,0]),s=fixed(item['size']),r=fixed(0),d=1)
    paint=item['paint']
    if isinstance(paint,int):
        fill=dict(ty='fl',c=fixed(rgb(paint)+[1]),o=fixed((paint>>24)*100/255),r=1)
    else:
        top,bottom,stops=paint
        colors=[v for t,c in stops for v in (t,*rgb(c))]
        fill=dict(ty='gf',t=1,s=fixed([0,top]),e=fixed([0,bottom]),o=fixed(100),r=1,
                  g=dict(p=len(stops),k=fixed(colors)))
    return [shape,fill]


def layer(i,item):
    transform = dict(a=fixed([0,0,0]),r=fixed(item['angle']),o=track(item,[18],100),
                     p=track(item,[13,14,0],item['x'],item['y'],0),s=track(item,[16,0,0],100,100,100))
    entry = dict(ind=i,nm=item['name'],ks=transform,ip=0,op=181,st=0,sr=1,ddd=0,ao=0,bm=0)
    if item['parent']:
        entry['parent']=item['parent']
    if 'kind' in item:
        return dict(**entry,ty=4,shapes=shapes(item))
    return dict(**entry,ty=3)


def encode(data):
    return json.dumps(data,separators=(',',':'),allow_nan=False).encode()


if __name__ == '__main__':
    OUT.mkdir(exist_ok=True,parents=True)
    rive = Scene("Dawn",900,504)
    draw(rive)
    (OUT/'dawn.riv').write_bytes(rive.encode())
    canvas=Drawing()
    draw(canvas)
    (OUT/'canvas.json').write_bytes(encode(canvas.items))
    animation=dict(v='5.12.2',ip=0,op=180,fr=30,w=900,h=504,assets=[],nm='Dawn',
                   layers=[layer(i,item) for i,item in enumerate(canvas.items,1)])
    with zipfile.ZipFile(OUT/'dawn.lottie','w') as archive:
        for path, data in [('manifest.json',dict(version="2",animations=[dict(id="dawn")])),
                           ('a/dawn.json',animation)]:
            archive.writestr(zipfile.ZipInfo(path),encode(data),compress_type=zipfile.ZIP_DEFLATED)
