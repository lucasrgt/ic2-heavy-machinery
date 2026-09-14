"""Boot exact release classes with each required dependency absent; require a clear failure."""
import json
import subprocess
import time
import uuid
from paths import *
from package import entries
from demo import launch, bundle_for_demo


def prove_dependencies():
    runtime=LOCAL/'ic2-runtime'
    bundle=bundle_for_demo(runtime)
    expected='IC2 Heavy Machinery requires IC2 v1.00 and AeroModelLib 3.0.0'
    results=[]
    for name,removed in [('ic2',entries(IC2)),('aeromodellib',entries(ROOT/'dist/aeromodellib-3.0.0-b1.7.3.jar'))]:
        home=BUILD/'proofs'/('missing-'+name+'-'+uuid.uuid4().hex)
        product={key:value for key,value in bundle.items() if key not in removed and key!='mod_IC2HMDemo.class'}
        process=launch(runtime,home,product,False)
        try:
            deadline=time.monotonic()+40
            while time.monotonic()<deadline:
                output=(home/'client.log').read_text(errors='replace')
                if expected in output:
                    if 'IC2 Heavy Machinery v0.2.0 loaded!' in output:
                        raise RuntimeError('Mod registered despite a missing required dependency')
                    results.append({'missing':name,'status':'PASS','log':str(home/'client.log')})
                    break
                if process.poll() is not None:
                    raise RuntimeError(f'Missing {name}: client exited without the required diagnostic; {home}')
                time.sleep(.2)
            else:
                raise RuntimeError(f'Missing {name}: no clear failure before deadline; {home}')
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=5)
        print('REQUIRED DEPENDENCY PASS: '+name,flush=True)
    (BUILD/'dependency-proof.json').write_text(json.dumps(results,indent=2)+'\n')
    return results


if __name__=='__main__':
    prove_dependencies()
