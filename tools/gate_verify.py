"""Execute a selected plan inside its source snapshot."""
import ast
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/'tools/runtime'))
from compile import compile_mod
from package import package
from prove import prove
from prove_dependencies import prove_dependencies


def run(*command):
    subprocess.run(command,cwd=ROOT,check=True)


def budget(selection):
    suffixes = {'.java','.js','.mjs','.py','.sh','.ps1'}
    paths = ([ROOT/'src',ROOT/'tools',ROOT/'scripts'] if selection['full'] else
             [ROOT/p for p in selection['files'] if not p.startswith('tests/') and (ROOT/p).suffix in suffixes and (ROOT/p).is_file()])
    if not paths:
        return
    stats = json.loads(subprocess.check_output(['tokei',*map(str,paths),'-o','json'],text=True))
    violations = [r for language in stats.values() if isinstance(language,dict) for r in language.get('reports',[])
                  if Path(r['name']).suffix in suffixes and r['stats']['code']>200]
    if violations:
        raise RuntimeError('200 code-line budget: '+', '.join(f'{r["name"]} ({r["stats"]["code"]})' for r in violations))


def syntax(selection):
    for relative in selection['files']:
        path = ROOT/relative
        if not path.is_file():
            continue
        if path.suffix == '.py':
            ast.parse(path.read_text(encoding='utf-8-sig'),filename=str(path))
        if path.suffix in {'.js','.mjs'}:
            run('node','--check',str(path))


def assets():
    assets = ROOT/'src/ic2heavymachinery/assets/fractionator'
    contract = json.loads((assets/'runtime.json').read_text())
    geometry = json.loads((assets/'geometry-receipt.json').read_text())
    digest = lambda p: hashlib.sha256(p.read_bytes()).hexdigest()
    model = digest(ROOT/'art/fractionator/active.bbmodel')
    if contract['modelSha256'] != model or geometry['modelSha256'] != model:
        raise RuntimeError('Model export is stale; regenerate fractionator assets before staging.')
    if contract['constructionSha256'] != digest(ROOT/'art/fractionator/construction.json'):
        raise RuntimeError('Construction export is stale.')
    if contract['machineContractSha256'] != digest(ROOT/'art/fractionator/machine.contract.json'):
        raise RuntimeError('Machine Creator export is stale.')
    if len(list(assets.glob('cell-*.obj'))) != geometry['models'] or abs(geometry['originalArea']-geometry['clippedArea'])>1e-5:
        raise RuntimeError('Model cells do not cover the authored geometry.')
    for path in assets.glob('*.png'):
        if path.read_bytes()[:8] != b'\x89PNG\r\n\x1a\n':
            raise RuntimeError(f'Invalid PNG: {path}')


def main():
    plan = json.loads(Path(sys.argv[1]).read_text())
    started = time.monotonic(); budget(plan); syntax(plan)
    if plan['full'] or any(p.startswith(('tools/gate','tests/harness/')) for p in plan['files']):
        tests = list((ROOT/'tests/harness').glob('test_*.py'))
        if not tests:
            raise RuntimeError('Gate tests missing')
        run(sys.executable,'-m','unittest','discover','-s','tests/harness')
    proofs = []
    if plan['compile']:
        assets(); compile_mod()
    if plan['unit']:
        run(sys.executable,'tools/runtime/unit.py')
    if plan['runtime']:
        package()
        for scenario in plan['runtime']:
            proofs.append(str(prove(scenario['buildcraft'],','.join(scenario['suites']))))
    dependencies = prove_dependencies() if plan.get('dependencies') else []
    result = dict(plan,status='PASS',elapsedSeconds=round(time.monotonic()-started,2),proofs=proofs,dependencyProofs=dependencies)
    (ROOT/'build/gate-result.json').write_text(json.dumps(result,indent=2)+'\n')


if __name__ == '__main__':
    main()
