# IC2 Heavy Machinery 0.2.0

Minecraft **Beta 1.7.3**, single-player, with **IndustrialCraft² v1.00** and
**AeroModelLib 3.0.0**. BuildCraft **2.1.1** is optional. The existing alloy blender,
heavy crusher, ores, materials and item cables remain available.

## Install

Use a Beta 1.7.3 client with ModLoader, ModLoaderMP and Forge 1.0.6. Put both
`dist/ic2-heavy-machinery-0.2.0-b1.7.3.jar` and
`dist/aeromodellib-3.0.0-b1.7.3.jar` in `mods` alongside IC2 v1.00.
The release jars contain no Minecraft, IC2, BuildCraft or test-fixture classes.

The fractionator uses block ID **191** and item IDs **620–624**. Its block ID and
recipe are configurable in `config/IC2HeavyMachinery.properties`; occupied IDs
fail at startup with an explanation. The legacy construction editor's `blockId`
is an authoring identifier; this runtime uses the validated configuration instead.

## Fractionator

Construction: 5 × 4 × 3 blocks, **53 iron blocks, one gold controller and six
required air cells**. Exact cells and ports are in `art/fractionator/construction.json`
and `machine.contract.json`. For a south-facing controller, rows go west → east,
and each group lists north → south:

```text
y=0       y=1       y=2       y=3
IIIII     IIIII     IIIII     III..
IIIII     IIIII     IIIII     IIII.
IIIII     IIGII     IIIII     II...
```

Craft the Heavy Assembly Wrench from an IC2 wrench above two refined iron ingots.
Right-click the outward gold controller face to form the machine. Sneak-right-click
any formed part with the wrench to dismantle it. Stored fluids return once in
canisters; breaking a component restores the other construction cells.

| Port, local cell `(x,y,z)` | Outward face | Behavior |
| --- | --- | --- |
| Energy `(2,1,0)` | North | IC2 EU input, maximum 512 EU per packet |
| Oil A `(4,0,0)` / Oil B `(4,0,1)` | East | Shared crude-oil tank |
| Water `(4,0,2)` | East | Water input |
| Fuel `(0,0,1)` | West | Fuel output |
| Redstone `(2,0,2)` | South | Powered enables; unpowered pauses |

Ports rotate with the machine. Connect an IC2 power source and cable to the energy
port and a lever to the redstone contact. Right-click the controller with an empty
hand for live tanks, EU, recipe progress and the player's 36 inventory slots.

Default recipe: **1000 mB crude oil + 100 mB water → 1000 mB fuel**, over **200
running ticks at 64 EU/t**. Tanks hold 16,000 mB each; the EU buffer holds 64,000 EU.
Missing input, full output, insufficient EU and redstone-off pause without losing
progress. Fluids commit together at completion; EU is spent each running tick.
The current batch retains its recipe across saves and configuration changes.

An empty process canister costs four iron ingots in a diamond pattern. An empty
canister plus an IC2 coal cell crafts 1000 mB of crude oil without BuildCraft.
Use a water bucket on the water port and an empty canister on the fuel output.
Partial transfers preserve the exact remaining mB.

BuildCraft 2.1.1's liquid API transports **oil only**: calls contain no fluid
identifier. Real oil pipes feed either oil port. Pipes physically connect to
water/fuel ports, but those ports reject legacy oil. Water and fuel use containers
or the typed `IC2HM_FluidPort` API. Output transfers accept only empty or same-fluid
receivers and commit only the amount actually accepted.

AeroModelLib renders clipped cell geometry. Fuel has 11 visible levels, water has
four. Reservoir flow uses 16 ticks per frame (a 3.2-second cycle), and running state controls heater emission, controller LED, native
furnace smoke and spatial sound. The GUI tiles the live Minecraft water sprite; oil and fuel use the native water simulation with Retronism grayscale/tint rendering. Collision preserves empty spaces above short sections.

## Build and verify

Prerequisites: Python 3.12+, Java/Javac 21, Java 8 for the client, Node and Tokei.
Asset regeneration also uses Python Pillow. A qualified Worldline Forge runtime
and exact revisions/archives in `dependencies.lock.json` are required.
`tools/runtime/paths.py` defines workspace defaults; override `IC2HM_WORKSPACE`,
`IC2HM_WORLDLINE`, `IC2HM_AEROMODELLIB`, `IC2HM_MACHINE_API`, `IC2HM_ARCHIVES`
and `IC2HM_JAVA8` for another checkout.

```sh
python tools/runtime/setup.py       # verify archives, fetch public BC, install hooks
python tools/runtime/compile.py     # compile against real mapped dependency classes
python tools/runtime/package.py     # deterministic jars and SHA-256 receipt
python tools/gate.py --staged --plan # inspect affected checks without Minecraft
python tools/gate.py --staged       # exact index snapshot; default scope
python tools/gate.py --base origin/main # affected committed changes
python tools/gate.py --full         # complete working-tree release audit
python tools/runtime/demo.py        # open the interactive demonstration
```

`scripts/check.ps1` and `scripts/test.sh` forward to the gate. Setup and unit shell
scripts are thin wrappers. Packages compile directly and remap for release; there
is no source flattening or fake IC2 API. Dependency binaries stay ignored locally.

Pre-commit checks **staged bytes only**. Pre-push checks committed changes against
the destination. GUI-only changes select visuals; process changes select state,
transfer and visual consumers; optional integration checks absence and presence.
Documentation-only changes do not launch Minecraft. Shared infrastructure and
unknown executable boundaries select complete affected coverage. `--full` runs
every suite in both dependency variants. One gate runs at a time; source/index
changes during verification invalidate the result.

Worldline tests the **exact obfuscated release bytes** in isolated real clients:
four rotations, formation failures, all port faces, native EnergyNet and pipes,
conservation, backpressure, redstone, actual save/close/reload, teardown, geometry
ray hits, OpenGL output, levels, smoke, sound, GUI inventory, and legacy regressions.
Evidence lives in `build/proofs/` or the ignored staged snapshot; the latest gate
receipt is `.local/gate/latest.json`.

## Authoring

`art/fractionator/active.bbmodel` contains the approved model, current Butter GUI
and validated Machine Creator contract. `idle.bbmodel` is the approved inactive
atlas reference. `gui-authoring/` preserves earlier GUI integration exports.
Static contract validation does not claim runtime verification; Worldline supplies
that evidence independently. Neither editor is a gameplay dependency.

Regenerate using `tools/runtime/contracts.py`, `model_export.py`,
`model_textures.py`, `gui_export.py` and `sound_export.py`. The GUI exporter leaves
the title to the centered native game font. The gate detects stale model,
construction and machine-contract exports. Asset provenance is in `CREDITS.md`.
