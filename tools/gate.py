"""One gate: exact staged/committed snapshots, inspectable selection, explicit full release audit."""
import argparse
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
from gate_snapshot import changed, git, runtime_environment, snapshot
from gate_state import exclusive, fingerprint

ROOT = Path(__file__).resolve().parents[1]


def run_gate():
    parser = argparse.ArgumentParser(description=__doc__)
    scope = parser.add_mutually_exclusive_group()
    scope.add_argument('--staged',action='store_true',help='default: verify exactly the Git index')
    scope.add_argument('--base',help='verify committed changes from this revision to HEAD')
    scope.add_argument('--full',action='store_true',help='complete working-tree release audit')
    parser.add_argument('--plan',action='store_true',help='print selection without compiling or launching Minecraft')
    args = parser.parse_args()
    before = fingerprint(ROOT) if args.full else None
    files = (git(ROOT,'ls-files','--cached','--others','--exclude-standard','-z').split('\0') if args.full else changed(ROOT,args.base))
    files = [p for p in files if p]
    if not files:
        print('NO_CHANGES: nothing staged' if not args.base else 'NO_CHANGES: no committed changes in scope')
        return
    tree = git(ROOT,'rev-parse','HEAD^{tree}') if args.base else (None if args.full else git(ROOT,'write-tree'))
    target = ROOT if args.full else snapshot(ROOT,tree)
    rules = target/'tools/gate_rules.py'
    if not rules.is_file():
        raise RuntimeError('The selected Git tree has no gate rules. Stage the gate implementation with this change.')
    spec = importlib.util.spec_from_file_location('selected_gate_rules',rules)
    module = importlib.util.module_from_spec(spec); spec.loader.exec_module(module)
    selection = module.plan(files,args.full)
    selection.update(tree=tree,source=str(target),scope='full' if args.full else 'base' if args.base else 'staged')
    if args.plan:
        print(json.dumps(selection,indent=2)); return
    if not args.full:
        subprocess.run(['git','-C',str(ROOT),'diff','--check',*([args.base,'HEAD'] if args.base else ['--cached'])],check=True)
    build = target/'build'; build.mkdir(exist_ok=True)
    plan_file = build/'gate-plan.json'; plan_file.write_text(json.dumps(selection,indent=2)+'\n')
    print(f'GATE {selection["scope"]}: {len(files)} files; '+', '.join(str(r) for r in selection['runtime']),flush=True)
    subprocess.run([sys.executable,str(target/'tools/gate_verify.py'),str(plan_file)],cwd=target,
                   env=runtime_environment(ROOT,target),check=True)
    if args.staged or not args.base and not args.full:
        if git(ROOT,'write-tree') != tree:
            raise RuntimeError('The Git index changed during verification; rerun for the new staged tree.')
    if before is not None and fingerprint(ROOT) != before:
        raise RuntimeError('Working-tree source changed during the full gate; rerun for the final source.')
    if args.base and git(ROOT,'rev-parse','HEAD^{tree}') != tree:
        raise RuntimeError('HEAD changed during verification; rerun for the new committed tree.')
    receipt = ROOT/'.local/gate'; receipt.mkdir(parents=True,exist_ok=True)
    (receipt/'latest.json').write_text((build/'gate-result.json').read_text())
    print('GATE PASS: '+str(receipt/'latest.json'))


if __name__ == '__main__':
    with exclusive(ROOT):
        run_gate()
