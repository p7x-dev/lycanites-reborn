"""Add small silhouette details to selected legacy rigs."""
from uuid import uuid4

def decorate(model, species):
    groups={}
    def walk(b):
        groups[b['name']]=b
        for child in b['children']:
            if isinstance(child,dict): walk(child)
    walk(model['outliner'][0])
    serial=0
    def spike(bone, name, start, end, radius, sides=5):
        nonlocal serial
        parent=groups[bone]; origin=parent['origin']
        axis=[end[i]-start[i] for i in range(3)]
        length=sum(v*v for v in axis)**.5
        if length<1e-5:return
        axis=[v/length for v in axis]
        ref=[0,1,0] if abs(axis[1])<.9 else [1,0,0]
        u=[axis[1]*ref[2]-axis[2]*ref[1],axis[2]*ref[0]-axis[0]*ref[2],axis[0]*ref[1]-axis[1]*ref[0]]
        mag=sum(v*v for v in u)**.5;u=[v/mag for v in u]
        v=[axis[1]*u[2]-axis[2]*u[1],axis[2]*u[0]-axis[0]*u[2],axis[0]*u[1]-axis[1]*u[0]]
        verts={}; faces={}; ring=[]
        for row,(center,r) in enumerate(((start,radius),(end,radius*.035))):
            keys=[]
            for k in range(sides):
                import math
                a=k*2*math.pi/sides
                key=f'v{row}_{k}';keys.append(key)
                point=[center[i]+r*(u[i]*math.cos(a)+v[i]*math.sin(a))-origin[i] for i in range(3)]
                verts[key]=[round(q,5) for q in point]
            ring.append(keys)
        for k in range(sides):
            a,b=ring[0][k],ring[0][(k+1)%sides];c,d=ring[1][(k+1)%sides],ring[1][k]
            faces[str(k)]={'vertices':[a,b,c,d],'uv':{a:[0,0],b:[1,0],c:[1,1],d:[0,1]},'texture':0}
        faces['cap']={'vertices':ring[1],'uv':{key:[.5,.5] for key in ring[1]},'texture':0}
        serial+=1;uid=f'{species}_detail_{serial}'
        elem={'name':name,'uuid':uid,'origin':origin,'vertices':verts,'faces':faces}
        model['elements'].append(elem);parent['children'].append(uid)
    if species=='maka':
        # Layered cheek ruff, forehead crest, shoulder wedges and tail tuft.
        for side in (-1,1):
            for i in range(4):
                spike('head',f'Ruff {side} {i}',[side*(2.5+i*.15),24-i*.85,14-i*.4],[side*(5.8+i*.2),25-i*1.1,13-i*.5],1.25-i*.12)
                spike('body',f'Mane {side} {i}',[side*3,20-i*1.3,1-i*.4],[side*(6+i*.25),22-i*1.5,0],1.2)
                spike('tail',f'Tail plume {side} {i}',[side*.35,19-i*.4,-8-i],[side*(2+i*.2),21-i*.4,-11-i],.8)
            spike('head',f'Crest {side}',[side*.7,26,13],[side*1.5,30,12],.8)
    elif species=='roc':
        for side in (-1,1):
            for i in range(7):
                spike('wing'+('left' if side<0 else 'right'),f'Primary feather {side} {i}',[side*(2+i*.45),18-i*.55,4],[side*(4+i*.9),17-i*.95,7+i*.5],.65)
            for i in range(5):
                spike('tail0'+str(i+1) if 'tail0'+str(i+1) in groups else 'body',f'Tail streamer {side} {i}',[side*.5,13,-5-i*.45],[side*(1.3+i*.18),9-i*.5,-9-i],.42)
            spike('head',f'Crest plume {side}',[side*.3,23,11],[side*1.4,28,12],.55)
    elif species=='morock':
        for i in range(9):
            z=13-i*2.15
            spike('body',f'Dorsal blade {i}',[0,21-i*.42,z],[0,26-i*.6,z-1],1.05-i*.045)
        for side in (-1,1):
            for i in range(3):
                spike('arm'+('left' if side>0 else 'right')+'01',f'Arm hook {side} {i}',[side*(5+i),19-i,13-i*1.5],[side*(8+i),23-i,11-i*1.5],.8)
            for i in range(3):
                spike('tail02',f'Tail blade {side} {i}',[side*.5,17,-17-i*2],[side*(1.8+i*.25),19,-19-i*2],.72)
    return model
