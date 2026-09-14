"""Deterministic release packaging with an explicit ownership allowlist and no game/test classes."""
import json
import shutil
import subprocess
import zipfile
from paths import *
from dependencies import sha


def archive(path, entries):
    path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED) as target:
        for name, content in sorted(entries.items()):
            if name.startswith('/') or '..' in name.split('/'):
                raise RuntimeError(f'Unsafe archive entry: {name}')
            info = zipfile.ZipInfo(name, (2026,9,9,0,0,0))
            info.compress_type = zipfile.ZIP_DEFLATED
            target.writestr(info, content)


def entries(path):
    with zipfile.ZipFile(path) as source:
        return {name: source.read(name) for name in source.namelist()
                if not name.endswith('/') and not name.upper().startswith('META-INF/')}


def mapped_name(name):
    prefix = 'net/minecraft/src/'
    return name[len(prefix):] if name.startswith(prefix) else name


def package():
    product = BUILD / 'classes'
    owned = json.loads((BUILD / 'product-classes.json').read_text())
    aero = sorted(p.relative_to(BUILD/'aero-classes').as_posix() for p in (BUILD/'aero-classes').rglob('*.class'))
    api = sorted(p.relative_to(BUILD/'api-classes').as_posix() for p in (BUILD/'api-classes').rglob('*.class'))
    if not owned or not aero or not api:
        raise RuntimeError('Missing compiled product/dependency inventory')
    remapped = BUILD / 'release-mapped.jar'
    subprocess.run(['java','-cp',str(RETROMCP),str(ROOT/'tools/runtime/Remap.java'),str(MAPPINGS),
                    'named','client',str(remapped),str(LOCAL/'dependencies/named-all.jar'),
                    str(BUILD/'aero-classes'),str(BUILD/'api-classes'),str(product)],check=True)
    all_classes = entries(remapped)
    mod = {}
    for name in owned + api:
        if name not in api and not (name.startswith('ic2heavymachinery/') or name == 'net/minecraft/src/mod_IC2HeavyMachinery.class'):
            raise RuntimeError(f'Unowned product class: {name}')
        output = mapped_name(name)
        mod[output] = all_classes[output]
    for path in product.rglob('*'):
        if path.is_file() and path.suffix != '.class':
            mod[path.relative_to(product).as_posix()] = path.read_bytes()
    mod['IC2HM-CREDITS.md'] = (ROOT/'CREDITS.md').read_bytes()
    model_lib = {name: all_classes[name] for name in aero}
    model_lib['AEROMODELLIB-LICENSE.md'] = (AERO/'LICENSE.md').read_bytes()
    dist = ROOT / 'dist'
    archive(dist/'ic2-heavy-machinery-0.2.0-b1.7.3.jar',mod)
    archive(dist/'aeromodellib-3.0.0-b1.7.3.jar',model_lib)
    receipt = {'product': 'ic2-heavy-machinery-0.2.0-b1.7.3.jar', 'minecraftClassesIncluded': False,
               'fixtureClassesIncluded': False, 'required': ['IndustrialCraft2 v1.00','AeroModelLib 3.0.0'],
               'optional': ['BuildCraft 2.1.1 (oil transport only)'], 'productClasses': len(owned),
               'bundledMachineApiClasses': len(api), 'aeroClasses': len(aero),
               'sha256': {p.name: sha(p) for p in dist.glob('*.jar')}}
    (dist/'package-receipt.json').write_text(json.dumps(receipt,indent=2)+'\n')
    print(json.dumps(receipt))
    return dist


if __name__ == '__main__':
    package()
