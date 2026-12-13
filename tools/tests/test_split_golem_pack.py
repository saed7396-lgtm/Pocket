"""Regression tests for the imported 100-frame Split Golem source pack."""
from __future__ import annotations

import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
MODULE_PATH = ROOT / "tools" / "generate_split_golem_pack.py"
SPEC = importlib.util.spec_from_file_location("generate_split_golem_pack", MODULE_PATH)
assert SPEC and SPEC.loader
GENERATOR = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(GENERATOR)


class SplitGolemPackTests(unittest.TestCase):
    def test_manifest_accounts_for_exactly_100_contiguous_frames(self):
        manifest_path = ROOT / "docs" / "art" / "source-packs" / "special" / "SPLIT_GOLEM_100_FRAME_MANIFEST.json"
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        self.assertEqual("split_golem", manifest["character_id"])
        self.assertEqual(100, manifest["total_frames"])
        self.assertEqual(200, manifest["frame_size"]["width"])
        self.assertEqual(200, manifest["frame_size"]["height"])
        animations = manifest["animations"]
        self.assertEqual(7, len(animations))
        self.assertEqual(100, sum(item["frame_count"] for item in animations))
        expected_start = 1
        for item in animations:
            self.assertEqual(expected_start, item["global_frame_start"])
            self.assertEqual(expected_start + item["frame_count"] - 1, item["global_frame_end"])
            self.assertEqual(item["frame_count"], len(item["frame_sequence"]))
            for local_index, frame in enumerate(item["frame_sequence"]):
                self.assertEqual(local_index, frame["local_index"])
                self.assertEqual(expected_start + local_index, frame["global_index"])
                self.assertEqual(local_index % item["source_grid"]["columns"], frame["source_cell"]["column"])
                self.assertEqual(local_index // item["source_grid"]["columns"], frame["source_cell"]["row"])
            expected_start += item["frame_count"]
        self.assertEqual(101, expected_start)

    def test_generates_all_100_source_frames_and_portrait(self):
        expected = {
            "idle": 16, "walk": 16, "run": 12, "jump_land": 12,
            "special": 20, "happy": 12, "sleep": 12,
        }
        self.assertEqual(100, sum(expected.values()))
        with tempfile.TemporaryDirectory() as temporary:
            output = Path(temporary)
            GENERATOR.generate(output)

            for action, frame_count in expected.items():
                path = output / f"split_golem_anim_{action}.png"
                self.assertTrue(path.is_file(), path.name)
                with Image.open(path) as source:
                    source.load()
                    self.assertEqual((200 * frame_count, 200), source.size)
                    self.assertEqual("RGBA", source.mode)
                    alpha = source.getchannel("A")
                    self.assertEqual(0, alpha.getextrema()[0])
                    for index in range(frame_count):
                        cell = alpha.crop((index * 200, 0, (index + 1) * 200, 200))
                        self.assertIsNotNone(cell.getbbox(), f"{action} frame {index} is empty")

            portrait = output / "split_golem_preview.png"
            self.assertTrue(portrait.is_file())
            with Image.open(portrait) as source:
                source.load()
                self.assertEqual((200, 200), source.size)
                self.assertEqual("RGBA", source.mode)

            idle = Image.open(output / "split_golem_anim_idle.png").convert("RGBA")
            special = Image.open(output / "split_golem_anim_special.png").convert("RGBA")
            self.assertNotEqual(idle.tobytes(), special.tobytes(), "Detachment action must differ from idle art")


if __name__ == "__main__":
    unittest.main()
