"""Prepare named compile dependencies from locally owned, hash-locked archives."""
import hashlib
import json
import subprocess
import zipfile
from paths import *

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()

def prepare():
    lock = json.loads((ROOT / 'dependencies.lock.json').read_text())
    archives = [RUNTIME / 'jars/minecraft.jar', MP, IC2, *BC]
    for path in archives:
        if not path.is_file() or sha(path) != lock['archives'].get(path.name):
            raise RuntimeError(f'Missing or changed dependency archive: {path}')
    output = LOCAL / 'dependencies/named-all.jar'
    tool = ROOT / 'tools/runtime/Remap.java'
    fingerprint = sha(tool) + sha(MAPPINGS) + sha(RETROMCP) + ''.join(sha(p) for p in archives)
    receipt = output.with_suffix('.inputs')
    if output.is_file() and receipt.is_file() and receipt.read_text() == fingerprint:
        return output
    subprocess.run(['java', '-cp', str(RETROMCP), str(tool), str(MAPPINGS), 'client', 'named', str(output), *map(str, archives)], check=True)
    # Keep a small API archive for compilation. Full remapped game bytes remain local only.
    with zipfile.ZipFile(output) as source, zipfile.ZipFile(output.with_name('named-mods.jar'), 'w', zipfile.ZIP_DEFLATED) as target:
        game_names = set(zipfile.ZipFile(RUNTIME / 'minecraft/jars/deobfuscated.jar').namelist())
        for name in source.namelist():
            if name not in game_names:
                target.writestr(name, source.read(name))
    receipt.write_text(fingerprint)
    return output

if __name__ == '__main__':
    print(prepare())
