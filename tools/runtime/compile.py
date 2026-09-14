"""Compile plain Java packages against the real mapped game and pinned dependencies."""
import json
import shutil
import subprocess
from paths import *
from dependencies import prepare

def javac(sources, output, cp):
    sources = sorted(sources)
    if not sources:
        raise RuntimeError(f'No sources for {output}')
    output = output.resolve()
    if not output.is_relative_to(BUILD.resolve()):
        raise RuntimeError(f'Compilation output outside build directory: {output}')
    if output.exists():
        shutil.rmtree(output)
    output.mkdir(parents=True, exist_ok=True)
    arguments = ['--release', '8', '-encoding', 'UTF-8', '-Xlint:-options', '-cp', classpath(cp), '-d', str(output), *map(str, sources)]
    argfile = BUILD / (output.name + '-javac.args')
    argfile.write_text('\n'.join('"' + a.replace('\\', '/') + '"' for a in arguments), encoding='utf-8')
    subprocess.run(['javac', '@' + str(argfile)], check=True)

def compile_mod():
    prepare()
    lock = json.loads((ROOT / 'dependencies.lock.json').read_text())
    for repo, key in [(AERO, 'aeromodellib'), (MACHINE_API, 'aero_machine_api'), (WORLDLINE, 'worldline')]:
        revision = subprocess.check_output(['git', '-C', str(repo), 'rev-parse', 'HEAD'], text=True).strip()
        if revision != lock[key]:
            raise RuntimeError(f'Unpinned {key}: {revision}')
        subprocess.run(['git', '-C', str(repo), 'diff', '--exit-code', 'HEAD', '--', '*.java'], check=True, stdout=subprocess.DEVNULL)
    BUILD.mkdir(exist_ok=True)
    cp = [RUNTIME / 'minecraft/bin', RUNTIME / 'minecraft/jars/deobfuscated.jar', LOCAL / 'dependencies/named-mods.jar', *libraries()]
    aero_classes = BUILD / 'aero-classes'
    javac([*(AERO / 'core').rglob('*.java'), *(AERO / 'modloader/aero').rglob('*.java')], aero_classes, cp)
    api_classes = BUILD / 'api-classes'
    javac(MACHINE_API.glob('*.java'), api_classes, cp)
    product = BUILD / 'classes'
    javac((ROOT / 'src').rglob('*.java'), product, [aero_classes, api_classes, *cp])
    assets = ROOT / 'src/ic2heavymachinery/assets'
    for source in assets.rglob('*'):
        if not source.is_file() or source.relative_to(assets).as_posix().startswith('gui/fractionator/'):
            continue
        if source.suffix not in ['.png', '.obj', '.json', '.bin', '.wav', '.ogg']:
            continue
        target = product / source.relative_to(assets)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
    # Only first-party class inventory defines the product packaging boundary.
    inventory = sorted(str(p.relative_to(product)).replace('\\', '/') for p in product.rglob('*.class'))
    (BUILD / 'product-classes.json').write_text(json.dumps(inventory, indent=2) + '\n')
    print(f'Compiled {len(inventory)} product classes against real IC2 and AeroModelLib')
    return product

if __name__ == '__main__':
    compile_mod()
