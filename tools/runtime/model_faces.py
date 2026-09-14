"""Native Blockbench face conversion; positions and UVs remain paired through cell clipping."""
import math


def transform(point, element, relative=False):
    origin = element.get('origin', [0, 0, 0])
    x, y, z = point if relative else [point[i] - origin[i] for i in range(3)]
    for axis, degrees in enumerate(element.get('rotation', [0, 0, 0])):
        c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
        if axis == 0:
            y, z = y*c-z*s, y*s+z*c
        elif axis == 1:
            x, z = x*c+z*s, -x*s+z*c
        else:
            x, y = x*c-y*s, x*s+y*c
    return [(v + origin[i])/16 for i, v in enumerate((x, y, z))]


def cube_faces(element):
    a, b, c = element['from']
    d, e, f = element['to']
    corners = {
        'north': [(d,e,c),(a,e,c),(a,b,c),(d,b,c)],
        'south': [(a,e,f),(d,e,f),(d,b,f),(a,b,f)],
        'east': [(d,e,f),(d,e,c),(d,b,c),(d,b,f)],
        'west': [(a,e,c),(a,e,f),(a,b,f),(a,b,c)],
        'up': [(a,e,c),(d,e,c),(d,e,f),(a,e,f)],
        'down': [(a,b,f),(d,b,f),(d,b,c),(a,b,c)],
    }
    for name, face in element['faces'].items():
        if face.get('texture') is None:
            continue
        u, v, u2, v2 = face['uv']
        uv = [(u,v),(u2,v),(u2,v2),(u,v2)]
        shift = face.get('rotation', 0)//90 % 4
        if shift:
            uv = uv[-shift:] + uv[:-shift]
        yield face['texture'], [transform(p, element) + list(t) for p, t in zip(corners[name], uv)][::-1]


def faces(element):
    if element.get('export') is False or element.get('type') == 'locator':
        return
    if element.get('type') != 'mesh':
        yield from cube_faces(element)
        return
    for face in element['faces'].values():
        if face.get('texture') is None:
            continue
        yield face['texture'], [transform(element['vertices'][v], element, True) + face['uv'][v] for v in face['vertices']]


def clip(polygon, axis, boundary, keep_above):
    output = []
    if not polygon:
        return output
    previous = polygon[-1]
    old_inside = (previous[axis] >= boundary) if keep_above else (previous[axis] <= boundary)
    for current in polygon:
        inside = (current[axis] >= boundary) if keep_above else (current[axis] <= boundary)
        if inside != old_inside:
            ratio = (boundary - previous[axis]) / (current[axis] - previous[axis])
            output.append([a+(b-a)*ratio for a,b in zip(previous, current)])
        if inside:
            output.append(current)
        previous, old_inside = current, inside
    return output


def in_cell(polygon, cell):
    # A coplanar face on a boundary belongs to the preceding cell, except the outer zero face.
    for axis in range(3):
        low = min(p[axis] for p in polygon)
        high = max(p[axis] for p in polygon)
        if abs(high-low) < 1e-8 and abs(low-round(low)) < 1e-8:
            if cell[axis] != max(0, round(low)-1):
                return []
    for axis in range(3):
        polygon = clip(polygon, axis, cell[axis], True)
        polygon = clip(polygon, axis, cell[axis]+1, False)
        if len(polygon) < 3:
            return []
    return polygon


def area(polygon):
    total = 0
    for i in range(1, len(polygon)-1):
        a = [polygon[i][j]-polygon[0][j] for j in range(3)]
        b = [polygon[i+1][j]-polygon[0][j] for j in range(3)]
        cross = [a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0]]
        total += sum(v*v for v in cross)**.5/2
    return total
