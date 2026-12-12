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
    def test_exact_runtime_metadata_and_all_source_cells_are_preserved(self):
        source = json.loads((ROOT / "docs/art/source-packs/special/SPLIT_GOLEM_100_FRAME_MANIFEST.json").read_text())
        with TemporaryDirectory() as temporary:
            path = Path(temporary) / "split_golem.json"
            path.write_text(json.dumps(source), encoding="utf-8")
            result = complete_manifest(path)

        self.assertEqual(100, result["total_frames"])
        self.assertEqual(7, result["animation_count"])
        self.assertEqual(100, sum(len(a["frame_sequence"]) for a in result["animations"].values()))
        self.assertEqual(source["animations"], result["source_animations"])
        self.assertEqual("split_golem_preview.png", result["avatar_source"]["file"])

        expected = {
            "idle": (16, 110, True), "walk": (16, 90, True),
            "run": (12, 75, True), "jump_land": (12, 90, False),
            "special": (20, 85, False), "happy": (12, 110, False),
            "sleep": (12, 180, True),
        }
        for name, (count, duration, loop) in expected.items():
            animation = result["animations"][name]
            self.assertEqual(count, animation["frame_count"], name)
            self.assertEqual(duration, animation["frame_duration_ms"], name)
            self.assertEqual(loop, animation["loop"], name)
            self.assertEqual(count, len(animation["frame_sequence"]), name)


if __name__ == "__main__":
    unittest.main()
