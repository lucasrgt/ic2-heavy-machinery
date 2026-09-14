"""Compile the MCP-authored construction and Pixel port contract into bounded runtime data."""
import hashlib
import json
import struct
from paths import ROOT

FACES = ['down', 'up', 'north', 'south', 'west', 'east']


def export_contract():
    source = ROOT / 'art/fractionator/construction.json'
    model_path = ROOT / 'art/fractionator/active.bbmodel'
    construction = json.loads(source.read_text(encoding='utf-8-sig'))
    model = json.loads(model_path.read_text(encoding='utf-8-sig'))
    pixel = model['pixel_harness']
    machine_path = ROOT / 'art/fractionator/machine.contract.json'
    machine = json.loads(machine_path.read_text())
    assert machine == pixel['machine'], 'Export the current native Machine Creator contract'
    dimensions = construction['dimensions']
    assert dimensions == pixel['size'] == [5, 4, 3]
    master = list(map(int, construction['controllerPos'].split(',')))
    assert master == pixel['multiblock']['master']
    registry = {r['id']: r['mcId'] for r in construction['registry'] if 'mcId' in r}
    registry.update(air=0, iron_block=42)
    cells = []
    for layer in construction['structure']:
        y = layer['layer']
        for z, row in enumerate(layer['pattern']):
            for x, symbol in enumerate(row):
                block = construction['legend'][symbol]
                authored = pixel['multiblock']['layers'][y][z][x]
                expected = pixel['multiblock']['palette'].get(authored, {'block': 'minecraft:air'})['block'].split(':')[1]
                assert block == expected, (x, y, z, block, expected)
                cells.append(registry[block])
    ports = pixel['ports']
    output = ROOT / 'src/ic2heavymachinery/assets/fractionator'
    output.mkdir(parents=True, exist_ok=True)
    with (output / 'structure.bin').open('wb') as stream:
        stream.write(struct.pack('>7i', 0x49463231, *dimensions, *master))
        stream.write(struct.pack('>' + 'i' * len(cells), *cells))
        stream.write(struct.pack('>i', len(ports)))
        for port in ports:
            name = port['id'].encode('ascii')
            stream.write(struct.pack('>H', len(name)) + name)
            stream.write(struct.pack('>4i', *port['cell'], FACES.index(port['face'])))
    contract = {
        'schema': 'ic2hm.fractionator.runtime.v1', 'dimensions': dimensions, 'master': master,
        'constructionSha256': hashlib.sha256(source.read_bytes()).hexdigest(),
        'modelSha256': hashlib.sha256(model_path.read_bytes()).hexdigest(),
        'machineContractSha256': hashlib.sha256(machine_path.read_bytes()).hexdigest(),
        'ports': [{k: p[k] for k in ['id', 'cell', 'face', 'direction']} for p in ports],
        'recipeDefaults': {'oilMb': 1000, 'waterMb': 100, 'fuelMb': 1000, 'ticks': 200, 'euPerTick': 64},
        'tanksMb': 16000, 'energyEu': 64000, 'maxPacketEu': 512,
        'states': ['unformed', 'redstone_off', 'input_missing', 'output_full', 'no_energy', 'running'],
    }
    (output / 'runtime.json').write_text(json.dumps(contract, indent=2) + '\n')
    print(f'Compiled MCP construction: {len(cells)} cells, {len(ports)} authored ports')


if __name__ == '__main__':
    export_contract()
