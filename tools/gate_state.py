"""One verification owner per repository, and source identity for working-tree release runs."""
from contextlib import contextmanager
import hashlib
import json
import os
from pathlib import Path
from gate_snapshot import git


def fingerprint(root):
    paths = git(root,'ls-files','--cached','--others','--exclude-standard','-z').split('\0')
    result = {}
    for relative in sorted(set(paths)):
        if not relative:
            continue
        path = root/relative
        result[relative] = hashlib.sha256(path.read_bytes()).hexdigest() if path.is_file() else 'deleted'
    return result


@contextmanager
def exclusive(root):
    path = root/'.local/gate.lock'
    path.parent.mkdir(exist_ok=True)
    try:
        handle = path.open('x')
    except FileExistsError:
        raise RuntimeError(f'Another gate owns {path}. Inspect its PID before removing a stale lock.') from None
    try:
        with handle:
            json.dump({'pid':os.getpid()},handle)
        yield
    finally:
        path.unlink()
