"""Run the mod-owned Worldline contract using the real obfuscated Beta client."""
import argparse
import json
import subprocess
import uuid
from paths import *
from proof_runtime import prepare_proof


def prove(with_buildcraft=False, suites='all'):
    runtime = prepare_proof(with_buildcraft)
    cp = [p for p in (WORLDLINE/'.worldline/build/classes').iterdir() if p.is_dir()]
    cp.append(WORLDLINE/'.worldline/build/adapter-classes/modloader-forge-testkit')
    output = BUILD/'worldline-tests'
    output.mkdir(parents=True,exist_ok=True)
    sources = sorted((ROOT/'tests/worldline/java').rglob('*.java'))
    subprocess.run(['javac','--release','21','-encoding','UTF-8','-cp',classpath(cp),'-d',str(output),*map(str,sources)],check=True)
    run = BUILD/'proofs'/uuid.uuid4().hex
    run.mkdir(parents=True)
    env = dict(os.environ,IC2HM_PROOF_ROOT=str(run),IC2HM_PROOF_BUILDCRAFT=str(with_buildcraft).lower(),IC2HM_PROOF_SUITES=suites)
    command = ['java',f'-Dworldline.legacy.forge.workspace={runtime}',f'-Dworldline.legacy.java8Home={JAVA8}',
               '-cp',classpath([*cp,output]),'ic2hm.proof.RunProof']
    with (run/'runner.log').open('w') as log:
        result = subprocess.run(command,cwd=ROOT,env=env,stdout=log,stderr=subprocess.STDOUT)
    print((run/'runner.log').read_text())
    (BUILD/'latest-proof.txt').write_text(str(run))
    if result.returncode:
        raise RuntimeError(f'Worldline proof failed; evidence: {run}')
    (run/'release.json').write_text((ROOT/'dist/package-receipt.json').read_text())
    return run


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--buildcraft',action='store_true')
    parser.add_argument('--suites',default='all')
    args = parser.parse_args()
    prove(args.buildcraft,args.suites)
