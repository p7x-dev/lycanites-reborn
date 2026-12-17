"""Convert Blender OBJ parts to the subset of Blockbench used by WildMesh."""
import json
from collections import defaultdict


def convert(folder, name):
    parts = json.loads((folder / (name + '_parts.json')).read_text())
    points, uv, faces = [None], [None], defaultdict(list)
    for line in (folder / (name + '.obj')).read_text().splitlines():
        words = line.split()
        if not words:
            continue
        if words[0] == 'o':
            group = words[1].lower()
        elif words[0] == 'v':
            x, y, z = map(float, words[1:4])
            points.append((-x, y, -z))
        elif words[0] == 'vt':
            uv.append([float(words[1]), 1-float(words[2])])
        elif words[0] == 'f':
            polygon = [tuple(map(int, pair.split('/')[:2])) for pair in words[1:]]
            if len(polygon) <= 4:
                faces[group].append(polygon)
            else:
                for j in range(1, len(polygon)-1):
                    faces[group].append([polygon[0], polygon[j], polygon[j+1]])

    floor = min(v[1] for v in points[1:])
    scale = 32 / (max(v[1] for v in points[1:]) - floor)

    def coordinates(x, y, z):
        return [round(v*scale, 5) for v in (x, y-floor, z)]

    root = dict(name='root', uuid='root', origin=[0,0,0], children=[])
    bones = {}
    for part in parts:
        key = part['name'].lower()
        x, y, z = [float(part['center'+k]) for k in 'XYZ']
        bones[key] = dict(name=key, uuid=key, origin=coordinates(-x,y,-z), children=[])
    for part in parts:
        parent = bones.get(part['parent'].lower(), root)
        parent['children'].append(bones[part['name'].lower()])

    elements = []
    for key, polygons in faces.items():
        bone = bones.get(key, root)
        bone['children'].append(key)
        vertices, baked = {}, {}
        for j, polygon in enumerate(polygons):
            ids = [str(i) for i, _ in polygon]
            if len(set(ids)) != len(ids):
                continue
            for i, _ in polygon:
                vertices[str(i)] = coordinates(*points[i])
            baked[str(j)] = dict(vertices=ids, uv={str(i):uv[t] for i,t in polygon}, texture=0)
        elements.append(dict(name=key, uuid=key, vertices=vertices, faces=baked, origin=[0,0,0]))
    assert elements, name
    return dict(resolution=dict(width=1,height=1), elements=elements, outliner=[root], animations=[])
