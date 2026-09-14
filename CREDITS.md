# Credits and provenance

- Fractionator: locally authored IC2-style model developed in Blockbench/Pixel
  Harness. Approved V32 source is preserved in `art/fractionator`; prior material
  and GUI reference provenance remains in `gui-authoring/`.
- Retronism: native terrain tiling and grayscale/tint convention for GUI liquids.
  The fractionator calls Minecraft TextureWaterFX for the simulation.
- Butter: GUI authoring/composition; no Butter code is bundled at runtime.
- AeroModelLib: required renderer pinned in `dependencies.lock.json`. Its separate
  library jar includes upstream `LICENSE.md` unchanged.
- AeroMachineAPI: ten interfaces/helpers from the workspace's pinned
  `libraries/machineapi`. That checkout has no standalone license file; this
  document does not assign it a new license.
- IndustrialCraft² v1.00: required mod and existing IC2-style material references.
  Original IC2 classes and archives are not included in our release.
- Minecraft Beta 1.7.3: native GUI font, inventory and furnace particle sprite.
  Original game classes, archives and particle sheet are not redistributed.
- BuildCraft 2.1.1: optional oil transport. Setup downloads official client
  Core/Transport/Factory/Energy archives and checks pinned hashes.
- Machine loop: IC2 Dev Team's original v1.00 Extractor recording,
  `sound/machineExtractorLoop.ogg` from the [official IC2 sound pack](https://wiki.industrial-craft.net/Downloadfiles/IndustrialCraft%C2%B2/IndustrialCraft%C2%B2_v1.00_Sound-Files.zip).
  `tools/runtime/sound_export.py` verifies its source hashes and converts it to mono
  for positional playback, preserving its pitch and speed. It replaces the synthetic loop.
- Worldline: real-client verification host; fixtures stay in `tests/` and are
  excluded from the product jar. Editors/test tools are not gameplay dependencies.
