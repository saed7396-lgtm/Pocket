from __future__ import annotations
import json
import sys
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
from complete_split_golem_manifest import complete_manifest

class SplitGolemManifestTest(unittest.TestCase):
    def test_exact_runtime_metadata_and_source_cells_are_preserved(self):
        source = json.loads((ROOT / "docs/art/source-packs/special/SPLIT_GOLEM_100_FRAME_MANIFEST.json").read_text())
        with TemporaryDirectory() as temporary:
            path = Path(temporary) / "split_golem.json"
            path.write_text(json.dumps(source), encoding="utf-8")
            result = complete_manifest(path)
        self.assertEqual(100, result["total_frames"])
        self.assertEqual(7, result["animation_count"])
        self.assertEqual(110, result["animations"]["idle"]["frame_duration_ms"])
        self.assertTrue(result["animations"]["idle"]["loop"])
        self.assertEqual(85, result["animations"]["special"]["frame_duration_ms"])
        self.assertFalse(result["animations"]["special"]["loop"])
        self.assertEqual(100, sum(len(a["frame_sequence"]) for a in result["animations"].values()))
        self.assertEqual(source["animations"], result["source_animations"])

if __name__ == "__main__":
    unittest.main()
