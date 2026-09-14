"""Fetch only public BuildCraft archives, verify all dependency hashes, and install local hooks."""
import json
import subprocess
import urllib.request
from paths import *
from dependencies import sha, prepare


def setup():
    lock = json.loads((ROOT/'dependencies.lock.json').read_text())
    for path in BC:
        if path.is_file() and sha(path) == lock['archives'][path.name]:
            continue
        path.parent.mkdir(parents=True,exist_ok=True)
        temporary = path.with_suffix('.download')
        urllib.request.urlretrieve('https://mod-buildcraft.com/releases/BuildCraft/2.1.1/'+path.name,temporary)
        if sha(temporary) != lock['archives'][path.name]:
            temporary.unlink()
            raise RuntimeError(f'BuildCraft hash mismatch: {path.name}')
        temporary.replace(path)
    prepare()
    subprocess.run(['git','-C',str(ROOT),'config','core.hooksPath','.githooks'],check=True)
    print('SETUP PASS: dependency archives verified; staged and pre-push hooks installed')


if __name__ == '__main__':
    setup()
