"""Pack the native Butter frame and scales; actual animated liquids come from the game atlas."""
import hashlib
import json
from PIL import Image
from paths import ROOT


def export_gui():
    art = ROOT / 'art/fractionator'
    out = ROOT / 'src/ic2heavymachinery/assets/fractionator'
    out.mkdir(parents=True, exist_ok=True)
    for level in [0, 100]:
        source = Image.open(art / f'gui-{level}.png').convert('RGBA')
        assert source.size == (176, 166)
        image = Image.new('RGBA', (256, 256))
        image.paste(source, (0,0))
        # Runtime draws the title with the native font centered, independent of localization width.
        image.paste((198,198,198,255), (5,5,171,16))
        image.save(out / f'gui-{level}.png')
    # Keep the exact authored graduation pixels over native runtime fluid tiles.
    empty = Image.open(art / 'gui-0.png').convert('RGBA')
    overlay = Image.new('RGBA', (256,256))
    for x0 in [51,77,138]:
        for y in range(22,64):
            for x in range(x0+1,x0+17):
                color = empty.getpixel((x,y))
                if color != (139,139,139,255):
                    overlay.putpixel((x,y),color)
    overlay.save(out / 'gui-tank-overlay.png')
    for phase in range(4):
        obsolete = out / f'gui-flow-{phase}.png'
        if obsolete.is_file():
            obsolete.unlink()
    receipt = {'source': 'BlockbenchButter.call preview, scale=1, native approved GUI',
               'captures': {str(level): hashlib.sha256((art/f'gui-{level}.png').read_bytes()).hexdigest() for level in [0,100]},
               'canvas': [176,166], 'texture': [256,256], 'sampling': 'nearest', 'title': 'native font, centered at y=6',
               'runtime': 'Water uses the live terrain sprite; oil/fuel use native water simulation in the Retronism grayscale range, tinted at draw time.'}
    (out / 'gui-receipt.json').write_text(json.dumps(receipt, indent=2)+'\n')
    print('Packed native Butter GUI captures and transparent tank graduations')


if __name__ == '__main__':
    export_gui()
