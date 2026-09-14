# IC2 Heavy Machinery — working agreement

- Plain Java packages in `src/` are the implementation. Keep behavior readable
  without the harness. Do not edit generated classes or Worldline's prepared game.
- Production Java and build tools have a maximum of **200 code lines per file**,
  measured by Tokei. Split by responsibility; do not compress formatting to pass.
- Preserve existing machines, production recipes and IDs. Debug recipes belong
  in fixtures. Optional BuildCraft classes stay behind the integration seam.
- IC2 and AeroModelLib are required; BuildCraft 2.1.1 is optional and oil-only.
  Compile against pinned real archives, never API stubs.
- Construction data is authored through Machine Maker / Pixel public tools.
  Consume exports; never hand-author a second structure array.
- `art/fractionator/active.bbmodel` and `machine.contract.json` own the machine
  contract. Synchronize portable exports and runtime receipts after edits.
- Run focused checks while implementing. Before committing, stage exact paths
  and run `python tools/gate.py --staged` (also run by the hook). Preview with
  `--plan`. Never mix unstaged/untracked source into staged verification.
- Pre-push uses `tools/pre_push.py` and the destination revision. The explicit
  release boundary is `python tools/gate.py --full`. Static checks and units do
  not replace real-game acceptance.
- After a failure, diagnose the first failing scenario and run a focused proof
  before retrying. Never overlap gates/clients or weaken an assertion for green.
- Test artifacts stay ignored in `build/`, `dist/`, `.local/`. Never package
  fixtures, Minecraft, IC2 or BuildCraft classes in the product jar.
- Stage exact paths; no blanket add, force push or history rewrites. Stop only
  processes launched for this task, never all Java processes.
- Communicate with the user in Brazilian Portuguese.
