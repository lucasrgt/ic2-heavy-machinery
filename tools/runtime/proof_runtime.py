"""Isolated official client with exact release bytes and a separate opt-in fixture."""
import shutil
import subprocess
from paths import *
from compile import javac
from package import archive, entries, mapped_name


def prepare_proof(with_buildcraft=False):
    fixture = BUILD / 'runtime-tests'
    javac((ROOT/'tests/runtime/java').rglob('*.java'), fixture,
          [BUILD/'classes', BUILD/'api-classes', BUILD/'aero-classes', LOCAL/'dependencies/named-all.jar', *libraries()])
    game_bin = RUNTIME/'minecraft/bin'
    hooks = ['net/minecraft/client/Minecraft.class', 'net/minecraft/src/EntityRenderer.class',
             'net/minecraft/src/RenderGlobal.class', 'net/minecraft/src/WorldRenderer.class']
    selected = {name: (game_bin/name).read_bytes() for name in hooks}
    selected.update({p.relative_to(game_bin).as_posix(): p.read_bytes() for p in (game_bin/'worldline').rglob('*.class')})
    probe = 'net/minecraft/src/mod_WorldlineTestKitProbe.class'
    selected[probe] = (game_bin/probe).read_bytes()
    archive(BUILD/'proof-hooks.jar', selected)
    remapped = BUILD/'proof-mapped.jar'
    subprocess.run(['java','-cp',str(RETROMCP),str(ROOT/'tools/runtime/Remap.java'),str(MAPPINGS),
                    'named','client',str(remapped),str(LOCAL/'dependencies/named-all.jar'),
                    str(BUILD/'aero-classes'),str(BUILD/'api-classes'),str(BUILD/'classes'),
                    str(BUILD/'proof-hooks.jar'),str(fixture)], check=True)
    mapped = entries(remapped)
    runtime = LOCAL/('ic2-bc-runtime' if with_buildcraft else 'ic2-runtime')
    shutil.copytree(RUNTIME/'libraries',runtime/'libraries',dirs_exist_ok=True)
    base = entries(RUNTIME/'jars/minecraft.jar')
    base.update(entries(MP))
    obf_hooks = ['net/minecraft/client/Minecraft.class','px.class','n.class','dk.class']
    for name in obf_hooks:
        base[name] = mapped[name]
    base.update({name: data for name,data in mapped.items() if name.startswith('worldline/')})
    archive(runtime/'minecraft.jar',base)
    bundle = entries(IC2)
    if with_buildcraft:
        for source in BC:
            bundle.update(entries(source))
    for release in ['ic2-heavy-machinery-0.2.0-b1.7.3.jar','aeromodellib-3.0.0-b1.7.3.jar']:
        for name,data in entries(ROOT/'dist'/release).items():
            if name in bundle:
                raise RuntimeError(f'Release collides with dependency: {name}')
            bundle[name] = data
    for path in fixture.rglob('*.class'):
        name = mapped_name(path.relative_to(fixture).as_posix())
        if name in bundle:
            raise RuntimeError(f'Fixture collides with product: {name}')
        bundle[name] = mapped[name]
    bundle[mapped_name(probe)] = mapped[mapped_name(probe)]
    archive(runtime/'ic2hm-proof.jar',bundle)
    cp = ['minecraft.jar']+[p.relative_to(runtime).as_posix() for p in sorted((runtime/'libraries').rglob('*.jar')) if not p.name.endswith('-sources.jar')]
    manifest = ['schema=worldline.legacy-testkit-client.v1','loader=forge','natives=libraries/natives',
                'probe.source=ic2hm-proof.jar','probe.target=mods/ic2hm-proof.jar',f'classpath.count={len(cp)}']
    manifest += [f'classpath.{i+1}={p}' for i,p in enumerate(cp)]
    (runtime/'worldline-testkit.properties').write_text('\n'.join(manifest)+'\n')
    for release in (ROOT/'dist').glob('*.jar'):
        assert all(bundle[name] == data for name,data in entries(release).items()), 'Release bytes differ in proof'
    return runtime
