"""Regression tests for the imported 100-frame Split Golem source pack."""
from __future__ import annotations

import importlib.util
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
