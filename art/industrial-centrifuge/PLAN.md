# Industrial centrifuge — reference-first plan

New Blockbench project. Existing fractionator, review snapshot and open tabs stay untouched.

- Machine: industrial centrifuge, 3×3×3 blocks (48×48×48 px)
- Style: `detailed` (faceted drum/motor, fitted chamfers, hollow ports)
- Function: EU in + mineral pulp in → clarified water out + solid concentrate out
- Operator front: south (+Z)
- Energy tier: 512 EU packet (glass fibre inside, triple-insulated iron stub outside)

## Mechanism

Vertical bowl centrifuge on Y, center `(22, 20)` in XZ, apothem 10.

1. Open iron skid with corner feet and a gap under the bowl.
2. Lower bowl + upper bowl as octagonal rings; open cage band between them so the pulp throat enters a real chamber.
3. Motor on the bowl axis, shaft readable through the cage.
4. South cabinet: controls on the actual south face.
5. East tank: native water behind a 10×17 cell window; overflow from the upper bowl.
6. West recessed pulp port, east recessed water port, south solids chute, north HV stub.

## Ports (cell, outward face)

| ID | Type | Dir | Cell | Face |
| --- | --- | --- | --- | --- |
| eu_in | energy | input | [1,0,0] | north |
| pulp_in | fluid | input | [0,1,1] | west |
| water_out | fluid | output | [2,0,1] | east |
| solids_out | item | output | [1,0,2] | south |

Master/trigger: `[1,0,2]` (operator cabinet). Construction is a proposed blueprint, not a runtime former.

## Materials

Master atlas `ic2-master-v1.png` (source sheets preserved):

- `casing_side` / `casing_top` / `casing_bottom` for quiet metal roles
- `cell_window` 10×17 on the tank east face
- `electrolysis_controls` 14×8 on the cabinet south face
- `service_latch` 6×8 beside the controls
- `cable_iron_insulated_3_color_00` on the 12 px stub
- `cable_glass_fibre_color_00` on the 4 px internal run

Detail atlas (purpose-sized, no framed-tile repeats):

- shell / panel / foundation substrates sampled from casing interiors
- 4-tone pipe wrap from the same casing ramp
- recessed port blues `#76b9dd #5094c1 #376d98 #2a5274`
- native water still (terrain / water.png), grayscale+brown tint only for pulp

Fractionator treatments reused as principles, not layout: open skid, recessed blue port, HV stub, cabinet latch + dial, continuous pipe wrap.
