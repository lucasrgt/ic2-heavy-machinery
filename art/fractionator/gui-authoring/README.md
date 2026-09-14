> Historical authoring snapshot. Current runtime and centered layout are documented in
> the repository README and `../gui.buttergui.json`; gameplay is implemented.

# Fractionator GUI — IC2 layout v2

Editable Butter authoring layout, paired with the approved V19 machine geometry.
The GUI pins `ic2-classic@1.4.0`, the primary IC2 pack. Earlier pack versions and
the combined GUI v1 model remain preserved.

- Native IC2 generator glass replaces the thin green energy gauge.
- Original `progress-extractor` horizontal droplet shows processing progress.
- Three equal 18×44 tanks use the native animated liquid renderer: water, brown
  feed and amber fuel. Their unlabeled `plain` variants do not cover the liquid
  with an opaque fill. The corrected Butter tint retains animation contrast.
- Tank graduations use three short marks, one centered full-width separator and
  three short marks, with equal spacing. Scales with up to four marks omit the
  separator; taller scales use complete equal groups of four short marks.
- Visible EU/Water/Feed/Fuel labels, status lamp and green toggle were removed.
  Stable energy/fluid/progress semantic IDs, labels and bindings remain.
- Tanks align at y=24, energy at (17,24), and extraction at y=38. Their vertical
  centers align. Player inventory stays at (7,83).
  The approved model geometry, UVs and textures were preserved.

The generator-glass component also offers thin horizontal (32×9), vertical
(17×32) and thin vertical (9×32) variants alongside the original 32×17 version.
The fractionator uses the thick vertical variant resized to 18×44, matching the fluid fields, filled from bottom to top.
Width and height can now be changed independently through the component's
`Width (px)` and `Height (px)` properties. The frame stays fixed and the glass
tiles at native pixel size. Energy and tanks share the same top, bottom, width and height.

`fractionator.gui.json` is the editable source. Sibling files contain Butter
source, specs, bundle and 1×/4× previews. The combined model is saved as
`C:/Users/lucas/Pictures/ic2-multiblocks/fractionation-plant/fractionation-plant-active-v32.bbmodel`.

Native validation has no warnings. Two live frame samples changed in all three
fluid interiors; a static PNG alone does not prove animation. The original IC2
sprites and all four glass variants pass independent pixel comparisons.

Crude oil is the selected feedstock. Extraction, recipes, capacities and Java backing remain unimplemented. These
authoring exports do not establish a working Minecraft machine or fluid renderer.

The V26 model aligns both crude-oil inlets and water on the east bottom row,
beneath the condenser. Fuel exits to the west, beneath the tank. Both oil ports
resolve to the shared `feed` GUI buffer. See `v29-redstone-layout.md` in the model folder.

Lower fluid connections now use seated housings, continuous hollow bends and metal union sleeves. Recessed seals identify water (blue), crude oil (brown) and fuel (amber). Mini Ender IO-shaped arrows mark intake green and outlet orange. Lower pipe crowns have continuous stepped shading. The upper vapor pipe is unchanged.

The V28 model adds a visual redstone enable input below the raised controller, centered on south cell [2,0,2]. Its intended on/off logic still requires gameplay implementation.

V30 preserves the active green panel indicator and changes its idle state to red. All other visible model pixels and geometry are preserved. See v30-indicator-proof.json in the model folder.

V31 adds a native running-effect preview: light-gray vanilla furnace smoke and spatial refinery audio. See v31-running-preview.md in the model folder. Runtime integration remains separate.

V32 matches furnace smoke size, sprite animation, lifetime and nearby randomized emission, retaining the light gray/white tint. See v32-running-preview.md and v32-furnace-smoke-proof.json in the model folder.
