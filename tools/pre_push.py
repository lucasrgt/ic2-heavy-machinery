"""Check the exact committed tree about to be pushed, against the destination revision."""
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def git(*args):
    return subprocess.check_output(['git','-C',str(ROOT),*args],text=True).strip()


def main():
    head = git('rev-parse','HEAD')
    bases = set()
    for line in sys.stdin:
        local_ref, local_sha, remote_ref, remote_sha = line.split()
        if set(local_sha) == {'0'}:
            continue
        if local_sha != head:
            raise RuntimeError(f'Checkout {local_ref} before pushing it; the gate verifies HEAD.')
        bases.add(git('merge-base','HEAD','origin/main') if set(remote_sha)=={'0'} else remote_sha)
    for base in sorted(bases):
        subprocess.run([sys.executable,str(ROOT/'tools/gate.py'),'--base',base],check=True,cwd=ROOT)


if __name__ == '__main__':
    main()
