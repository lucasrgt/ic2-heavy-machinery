"""Export approved cubes AND meshes to AeroModelLib OBJ cells, plus clipped collision boxes."""
import hashlib
import itertools
import json
import struct
from paths import ROOT
from model_faces import faces, in_cell, area, transform


def export_model():
    source = ROOT / 'art/fractionator/active.bbmodel'
    model = json.loads(source.read_text(encoding='utf-8-sig'))
    out = ROOT / 'src/ic2heavymachinery/assets/fractionator'
    out.mkdir(parents=True, exist_ok=True)
    cells = [(x, y, z) for y in range(4) for z in range(3) for x in range(5)]
    groups = [[[] for _ in model['textures']] for _ in cells]
    boxes = [[] for _ in cells]
    original_area, clipped_area, face_count = 0, 0, 0
    for element in model['elements']:
        geometry = list(faces(element))
        if not geometry:
            continue
        bounds = []
        if element.get('type') == 'mesh':
            # Meshes describe hollow sheet metal; collide with individual face bounds, not the whole hollow hull.
            bounds = [[p[:3] for p in polygon] for _, polygon in geometry]
        else:
            bounds = [[transform(p, element) for p in itertools.product(*zip(element['from'], element['to']))]]
        for points in bounds:
            lo = [min(p[i] for p in points) for i in range(3)]
            hi = [max(p[i] for p in points) for i in range(3)]
            for axis in range(3):
                if hi[axis]-lo[axis] < 1/64:
                    lo[axis] -= 1/128
                    hi[axis] += 1/128
            for index, cell in enumerate(cells):
                a = [max(0, lo[i]-cell[i]) for i in range(3)]
                b = [min(1, hi[i]-cell[i]) for i in range(3)]
                if all(b[i]-a[i] > 1e-7 for i in range(3)):
                    value = tuple(round(v, 7) for v in a+b)
                    if value not in boxes[index]:
                        boxes[index].append(value)
        for texture, polygon in geometry:
            original_area += area(polygon)
            face_count += 1
            for index, cell in enumerate(cells):
                clipped = in_cell(polygon, cell)
                if len(clipped) >= 3 and area(clipped) > 1e-10:
                    clipped_area += area(clipped)
                    groups[index][texture].append(clipped)
    assert abs(original_area-clipped_area) < 1e-5, (original_area, clipped_area)
    present = []
    for index, cell in enumerate(cells):
        mask = 0
        for texture, polygons in enumerate(groups[index]):
            if not polygons:
                continue
            mask |= 1 << texture
            lines = ['# Native model, clipped to local cell; 16px = one block.']
            vertex = 1
            tex = model['textures'][texture]
            for polygon in polygons:
                for x,y,z,u,v in polygon:
                    lines += [f'v {x-cell[0]:.9g} {y-cell[1]:.9g} {z-cell[2]:.9g}', f'vt {u/tex["width"]:.9g} {1-v/tex["height"]:.9g}']
                lines.append('f ' + ' '.join(f'{i}/{i}' for i in range(vertex, vertex+len(polygon))))
                vertex += len(polygon)
            (out / f'cell-{index}-{texture}.obj').write_text('\n'.join(lines)+'\n')
        present.append(mask)
    with (out / 'geometry.bin').open('wb') as stream:
        stream.write(struct.pack('>I', 0x49463247))
        for mask, cell_boxes in zip(present, boxes):
            stream.write(struct.pack('>ii', mask, len(cell_boxes)))
            for box in cell_boxes:
                stream.write(struct.pack('>6f', *box))
    receipt = {'modelSha256': hashlib.sha256(source.read_bytes()).hexdigest(), 'faces': face_count,
               'originalArea': original_area, 'clippedArea': clipped_area, 'cells': len(cells),
               'models': sum(v.bit_count() for v in present), 'collisionBoxes': sum(map(len, boxes)),
               'collisionPolicy': 'Cuboid AABBs; per-face sheet bounds for native meshes, clipped to cells.'}
    (out / 'geometry-receipt.json').write_text(json.dumps(receipt, indent=2)+'\n')
    print(json.dumps(receipt))


if __name__ == '__main__':
    export_model()
