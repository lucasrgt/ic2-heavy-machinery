"""Conservative affected-boundary rules. Unknown executable changes select every proof."""
SUITES = {'formation', 'process', 'fluids', 'visual', 'buildcraft', 'legacy'}
CODE = {'.java', '.py', '.js', '.mjs', '.sh', '.ps1'}


def affected(path):
    name = path.rsplit('/', 1)[-1]
    if path.startswith(('tools/runtime/', 'tools/gate', 'scripts/', '.githooks/', 'tests/harness/')) or name == 'dependencies.lock.json':
        return SUITES, 'shared build or verification infrastructure'
    if path.startswith('tests/unit/'):
        return set(), 'focused process unit tests'
    if path.startswith('tests/runtime/'):
        groups = {'IC2HMVisualFixture.java': {'visual'}, 'IC2HMGeometryFixture.java': {'formation'},
                  'IC2HMLiquidVisualFixture.java': {'visual'},
                  'IC2HMFluidFixture.java': {'fluids'}, 'IC2HMTankProof.java': {'fluids'},
                  'IC2HMBuildcraftFixture.java': {'buildcraft'}, 'IC2HMLegacyFixture.java': {'legacy'},
                  'IC2HMNetworkFixture.java': {'formation', 'process', 'visual'}}
        return groups.get(name, SUITES), 'changed runtime proof and its consumers'
    if path.startswith('tests/worldline/') or path.startswith('worldline/'):
        return SUITES, 'Worldline contract boundary'
    if path.startswith('art/fractionator/'):
        return {'formation', 'visual'}, 'authored machine source'
    if path.startswith('src/ic2heavymachinery/assets/fractionator/'):
        if name in {'structure.bin', 'runtime.json'}:
            return SUITES - {'legacy'}, 'exported structure or runtime contract'
        return {'formation', 'visual'} if name.startswith(('cell-', 'geometry')) else {'visual'}, 'runtime visual asset'
    if path.startswith('src/ic2heavymachinery/fractionator/'):
        if name in {'FractionatorContainers.java', 'FractionatorTransfer.java'}:
            return {'process', 'fluids'}, 'fluid transfer and process backpressure'
        if name in {'FluidTank.java', 'FractionatorProcess.java', 'FractionatorRecipe.java', 'FractionatorPersistence.java'}:
            return {'process', 'fluids', 'visual'}, 'process state and its displayed/transfer observations'
        if name in {'FractionatorSignal.java', 'FractionatorEnergyTile.java'}:
            return {'process', 'visual'}, 'energy/redstone and displayed process state'
        return SUITES - {'legacy'}, 'shared fractionator lifecycle or configuration'
    if path.startswith('src/ic2heavymachinery/integration/'):
        return {'formation', 'visual', 'buildcraft'}, 'optional integration and absence compatibility'
    if 'Fractionator' in name and path.startswith('src/'):
        if '/render/' in path or '/gui/' in path or '/container/' in path:
            return {'visual'}, 'renderer or native GUI'
        return SUITES - {'legacy'}, 'machine interaction boundary'
    if '/api/' in path and path.startswith('src/'):
        return {'process', 'fluids', 'buildcraft'}, 'external fluid contract'
    if path.startswith('src/'):
        if '/registration/' in path or name.startswith('mod_') or name == 'IC2HM_IC2Ref.java':
            return SUITES, 'registration or required-dependency boundary'
        return {'legacy'}, 'existing machine/cable regression'
    if path.startswith('tools/'):
        return {'formation', 'visual', 'legacy'}, 'asset generator and its rendered consumers'
    if name.endswith(('.md', '.txt')) or name == '.gitignore':
        return set(), 'documentation or non-executable metadata'
    return SUITES, 'unclassified change: fail closed with complete coverage'


def plan(files, full=False):
    selected, reasons = set(), []
    for path in sorted(set(files)):
        groups, why = affected(path)
        selected.update(groups)
        reasons.append({'path': path, 'suites': sorted(groups), 'reason': why})
    if full:
        selected = set(SUITES)
    if {'visual', 'fluids'} <= selected:
        selected.add('process')  # Their shared fixture must reach output backpressure first.
    runs = []
    standalone = selected - {'buildcraft'}
    if standalone:
        runs.append({'buildcraft': False, 'suites': sorted(standalone)})
    if 'buildcraft' in selected:
        runs.append({'buildcraft': True, 'suites': sorted(SUITES if full else {'buildcraft'})})
    compile_needed = bool(selected) or any(p.startswith(('src/', 'tests/unit/', 'tools/runtime/')) for p in files)
    return {'schema': 'ic2hm.gate-plan.v1', 'full': full, 'files': sorted(set(files)), 'reasons': reasons,
            'compile': compile_needed or full, 'unit': compile_needed or full, 'runtime': runs,
            'dependencies': full or any(p.startswith(('tools/runtime/','tools/gate')) or p.endswith('IC2HM_IC2Ref.java') for p in files)}
