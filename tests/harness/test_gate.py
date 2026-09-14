import importlib.util
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'tools'))
from gate_rules import plan, SUITES
from gate_snapshot import changed, git, snapshot


class GateSelectionTest(unittest.TestCase):
    def test_documentation_has_no_game_run(self):
        selection=plan(['README.md'])
        self.assertFalse(selection['compile'])
        self.assertEqual([],selection['runtime'])

    def test_gui_only_selects_visual(self):
        selection=plan(['src/ic2heavymachinery/gui/FractionatorGui.java'])
        self.assertEqual([{'buildcraft':False,'suites':['visual']}],selection['runtime'])

    def test_process_fans_out_to_its_consumers(self):
        selection=plan(['src/ic2heavymachinery/fractionator/FractionatorProcess.java'])
        self.assertEqual(['fluids','process','visual'],selection['runtime'][0]['suites'])

    def test_optional_integration_checks_absence_and_presence(self):
        selection=plan(['src/ic2heavymachinery/integration/buildcraft/FractionatorOilTile.java'])
        self.assertEqual([False,True],[r['buildcraft'] for r in selection['runtime']])
        self.assertEqual(['buildcraft'],selection['runtime'][1]['suites'])

    def test_full_covers_both_dependency_variants(self):
        selection=plan(['README.md'],True)
        self.assertEqual(SUITES,set(selection['runtime'][1]['suites']))
        self.assertEqual(SUITES-{'buildcraft'},set(selection['runtime'][0]['suites']))

    def test_unknown_file_cannot_skip_proof(self):
        self.assertTrue(plan(['new-feature.xyz'])['runtime'])
        self.assertTrue(plan(['new-behavior.json'])['runtime'])

    def test_combined_visual_fluids_reaches_shared_backpressure_fixture(self):
        selected=plan(['tests/runtime/IC2HMFluidFixture.java','src/ic2heavymachinery/gui/FractionatorGui.java'])
        self.assertEqual(['fluids','process','visual'],selected['runtime'][0]['suites'])

    def test_staged_snapshot_excludes_unstaged_and_untracked_bytes(self):
        with tempfile.TemporaryDirectory() as directory:
            root=Path(directory)
            subprocess.run(['git','init','-q',str(root)],check=True)
            (root/'feature.txt').write_text('staged version')
            subprocess.run(['git','-C',str(root),'add','--','feature.txt'],check=True)
            (root/'feature.txt').write_text('unstaged version')
            (root/'untracked.txt').write_text('not part of the index')
            tree=git(root,'write-tree')
            exported=snapshot(root,tree)
            self.assertEqual('staged version',(exported/'feature.txt').read_text())
            self.assertFalse((exported/'untracked.txt').exists())
            self.assertEqual(['feature.txt'],changed(root))
            (exported/'feature.txt').write_text('tampered old snapshot')
            fresh=snapshot(root,tree)
            self.assertEqual('staged version',(fresh/'feature.txt').read_text())


if __name__=='__main__':
    unittest.main()
