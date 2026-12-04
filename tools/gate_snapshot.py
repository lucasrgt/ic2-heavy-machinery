"""Export an immutable Git tree; never mix staged and unstaged source bytes."""
import os
from pathlib import Path
import shutil
import subprocess
import zipfile
import uuid


def git(root, *args):
    return subprocess.check_output(['git', '-C', str(root), *args], text=True).strip()


def changed(root, base=None):
    args = ['diff', '--no-renames', '--name-only', '-z']
    args += [base, 'HEAD'] if base else ['--cached']
    return [p for p in git(root, *args).split('\0') if p]


def snapshot(root, tree):
    parent = root/'.local/staged'
    parent.mkdir(parents=True, exist_ok=True)
    target = parent/(tree+'-'+uuid.uuid4().hex[:8])
    archive = target.with_suffix('.zip')
    if not target.is_dir():
        subprocess.run(['git','-C',str(root),'archive','--format=zip','--output',str(archive),tree],check=True)
        with zipfile.ZipFile(archive) as source:
            for entry in source.infolist():
                destination = (target/entry.filename).resolve()
                if not destination.is_relative_to(target.resolve()):
                    raise RuntimeError(f'Unsafe Git archive path: {entry.filename}')
            source.extractall(target)
        archive.unlink()
    return target


def runtime_environment(root, target):
    env = dict(os.environ)
    workspace = Path(env.get('IC2HM_WORKSPACE',str(root.parents[2])))
    env['IC2HM_WORKSPACE'] = str(workspace)
    env.setdefault('IC2HM_WORLDLINE',str(workspace.parent/'Worldline'))
    env.setdefault('IC2HM_AEROMODELLIB',str(workspace/'libraries/modellib'))
    env.setdefault('IC2HM_MACHINE_API',str(workspace/'libraries/machineapi'))
    if root != target and (root/'.local/dependencies').is_dir():
        shutil.copytree(root/'.local/dependencies',target/'.local/dependencies',dirs_exist_ok=True)
    return env
