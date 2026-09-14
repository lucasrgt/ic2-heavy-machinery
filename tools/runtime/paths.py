"""Explicit local toolchain locations; override with environment variables on other machines."""
import os
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
WORKSPACE = Path(os.environ.get('IC2HM_WORKSPACE', str(ROOT.parents[2])))
WORLDLINE = Path(os.environ.get('IC2HM_WORLDLINE', str(WORKSPACE.parent / 'Worldline')))
AERO = Path(os.environ.get('IC2HM_AEROMODELLIB', str(WORKSPACE / 'libraries/modellib')))
MACHINE_API = Path(os.environ.get('IC2HM_MACHINE_API', str(WORKSPACE / 'libraries/machineapi')))
ARCHIVES = Path(os.environ.get('IC2HM_ARCHIVES', str(WORKSPACE / 'deps')))
REFERENCE = ARCHIVES / 'reference-mods/mangopack'
RUNTIME = WORLDLINE / '.worldline/runtime/legacy-testkit/workspaces/forge'
RETROMCP = WORLDLINE / 'local/toolchains/retromcp-java/build/libs/RetroMCP-CLI-all.jar'
MAPPINGS = RUNTIME / 'conf/mappings.tiny'
JAVA8 = Path(os.environ.get('IC2HM_JAVA8', str(WORKSPACE.parent / 'mc-b173-h01-retromcp-world/tools/zulu8.96.0.19-ca-jdk8.0.502-win_x64')))
BUILD = ROOT / 'build'
LOCAL = ROOT / '.local'
IC2 = REFERENCE / 'IndustrialCraft2 v1.00.zip'
MP = ARCHIVES / 'ModLoaderMp 1.7.3 Unofficial v2.zip'
BC = [LOCAL / f'dependencies/buildcraft/buildcraft-client-{part}-2.1.1.zip' for part in ['A-core', 'B-transport', 'B-factory', 'B-energy']]

def libraries():
    return [p for p in sorted((RUNTIME / 'libraries').rglob('*.jar')) if not p.name.endswith('-sources.jar')]

def classpath(paths):
    return os.pathsep.join(str(p) for p in paths)
