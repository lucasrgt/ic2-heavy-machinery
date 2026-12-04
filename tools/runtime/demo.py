"""Launch an isolated interactive client with exact release bytes and an opt-in demo fixture."""
import argparse
import json
import subprocess
import uuid
from paths import *
from proof_runtime import prepare_proof
from package import archive, entries
from dependencies import sha


def launch(runtime, home, bundle, demo=True):
    home.mkdir(parents=True,exist_ok=True)
    archive(home/'game/mods/ic2hm-demo.jar',bundle)
    cp=[runtime/'minecraft.jar',*[p for p in (runtime/'libraries').rglob('*.jar') if not p.name.endswith('-sources.jar')]]
    command=[str(JAVA8/'bin/java.exe'),'-Xms128M','-Xmx512M',f'-Duser.home={home}',
             f'-Djava.library.path={runtime}/libraries/natives','-cp',classpath(cp),'org.mcphackers.launchwrapper.Launch',
             '--username','Lucas','--uuid','-','--session','-','--version','b1.7.3',
             '--gameDir',str(home/'game'),'--assetsDir',str(home/'assets'),'--assetIndex','b1.7',
             '--accessToken','-','--userProperties','{}','--userType','legacy','--versionType','release',
             '--skinProxy','pre-b1.9-pre4']
    env=dict(os.environ,APPDATA=str(home))
    env.pop('IC2HM_PROOF_ROOT',None)
    env.pop('IC2HM_DEMO',None)
    if demo:
        env['IC2HM_DEMO']=str(home)
    with (home/'client.log').open('w') as log:
        process=subprocess.Popen(command,cwd=runtime,env=env,stdout=log,stderr=subprocess.STDOUT,
                                 creationflags=subprocess.CREATE_NO_WINDOW if os.name=='nt' else 0)
    return process


def bundle_for_demo(runtime):
    bundle=entries(runtime/'ic2hm-proof.jar')
    bundle.pop('mod_WorldlineTestKitProbe.class')
    bundle.pop('mod_IC2HMProof.class')
    return bundle


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--buildcraft',action='store_true')
    args=parser.parse_args()
    receipt=json.loads((ROOT/'dist/package-receipt.json').read_text())
    for name,digest in receipt['sha256'].items():
        if sha(ROOT/'dist'/name)!=digest:
            raise RuntimeError('Release changed after packaging: '+name)
    runtime=prepare_proof(args.buildcraft)
    home=LOCAL/'demo'/uuid.uuid4().hex
    process=launch(runtime,home,bundle_for_demo(runtime))
    result={'pid':process.pid,'home':str(home),'buildcraft':args.buildcraft,'release':receipt}
    (LOCAL/'demo-latest.json').write_text(json.dumps(result,indent=2)+'\n')
    print(json.dumps(result))


if __name__=='__main__':
    main()
