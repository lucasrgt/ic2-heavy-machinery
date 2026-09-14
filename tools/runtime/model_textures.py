"""Compile level/flow frames from the approved atlas palettes; preserve metal, UVs and wire pixels."""
import base64
import io
import json
from PIL import Image
from paths import ROOT

OUT = ROOT / 'src/ic2heavymachinery/assets/fractionator'
WIRE = {(118,126,129), (93,93,97)}


def atlas(model, index):
    raw = base64.b64decode(model['textures'][index]['source'].split(',', 1)[1])
    return Image.open(io.BytesIO(raw)).convert('RGBA')


def opaque(source):
    image = source.copy()
    image.putdata([(r,g,b,255 if a else 0) for r,g,b,a in source.getdata()])
    return image


def emission(source):
    image = source.copy()
    image.putdata([(r,g,b,255-a if a else 0) for r,g,b,a in source.getdata()])
    return image


def water_frame(source, level, phase):
    image = source.copy()
    for x0 in [323, 375]:
        for y in range(29, 32):
            for x in range(x0, x0+24):
                if source.getpixel((x,y))[:3] in WIRE:
                    continue
                color = (36,36,36)
                if y >= 32-level:
                    palette = [(66,121,255), (75,131,255), (93,153,254)] if y == 32-level else [(32,63,140), (52,94,168), (26,54,132)]
                    color = palette[((x-x0)//3+phase)%len(palette)]
                image.putpixel((x,y), (*color,255))
    return image


def fuel_frame(source, level, phase):
    image = source.copy()
    height = round(level * 25 / 10)
    for local_y in range(2, 27):
        if local_y in [14,15]:
            continue
        light, dark = (199,222,225), (89,112,116)
        if local_y >= 27-height:
            light, dark = ((255,240,177),(230,189,104)) if local_y < 14 else ((255,209,122),(201,130,53))
            if (local_y+phase)%5 == 0:
                dark = (255,230,154) if local_y < 14 else (243,173,80)
        image.putpixel((2,256+local_y), (*light,255))
        image.putpixel((3,256+local_y), (*dark,255))
    return image


def export_textures():
    OUT.mkdir(parents=True, exist_ok=True)
    models = [json.loads((ROOT / f'art/fractionator/{state}.bbmodel').read_text()) for state in ['idle','active']]
    for index in range(len(models[0]['textures'])):
        if index not in [0,2]:
            opaque(atlas(models[0], index)).save(OUT / f'texture-{index}.png')
    for state, model in enumerate(models):
        for index in [0,2]:
            original = atlas(model, index)
            emission(original).save(OUT / f'emission-{index}-{state}.png')
            for level in range(4 if index == 0 else 11):
                for phase in range(4):
                    image = (water_frame if index == 0 else fuel_frame)(opaque(original), level, phase)
                    image.save(OUT / f'texture-{index}-{state}-{level}-{phase}.png')
    print('Exported 120 water/fuel frames, five static atlases and four emission masks')


if __name__ == '__main__':
    export_textures()
