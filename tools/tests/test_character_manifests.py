from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("export_character_manifests", ROOT / "tools" / "export_character_manifests.py")
manifests = importlib.util.module_from_spec(SPEC)
assert SPEC.loader is not None
SPEC.loader.exec_module(manifests)


class CompleteCharacterManifestCoverageTest(unittest.TestCase):
    def test_manifest_roster_matches_all_eleven_built_ins(self):
        roster = set(manifests.REGULAR) | {"mono_pixel_test", "split_golem"} | set(manifests.SPECIAL_IDS)
        self.assertEqual(11, len(roster))
        self.assertEqual({
            "pet", "pimon", "hsin", "mono_pixel_test", "male_hero", "split_golem",
            "abby", "red_bouncer", "sonic", "forest_fairy", "chatgpt_cloud",
        }, roster)

    def test_regular_character_frame_counts_are_exact(self):
        for character_id, animations in manifests.REGULAR.items():
            with self.subTest(character=character_id):
                self.assertEqual(7, len(animations))
                self.assertEqual(25, sum(spec[0] for spec in animations.values()))
                self.assertTrue(all(spec[1].endswith(".png") for spec in animations.values()))

    def test_mono_pixel_test_manifest_matches_registry_frame_counts(self):
        self.assertEqual(10, len(manifests.MONO))
        self.assertEqual(69, sum(spec[0] for spec in manifests.MONO.values()))
        self.assertEqual(11, manifests.MONO["idle"][0])
        self.assertEqual(11, manifests.MONO["special"][0])


    def test_mono_pixel_test_accepts_actual_rectangular_96x64_frames(self):
        with TemporaryDirectory() as temporary:
            destination = Path(temporary)
            for name, (count, filename, _duration, _loop) in manifests.MONO.items():
                image = Image.new("RGBA", (count * 96, 64), (0, 0, 0, 0))
                for index in range(count):
                    for x in range(index * 96 + 8, index * 96 + 88):
                        for y in range(8, 56):
                            image.putpixel((x, y), (220, 40, 80, 255))
                image.save(destination / filename)
            with patch.object(manifests, "DRAWABLE", destination):
                result = manifests.mono_manifest()
        self.assertEqual({"width": 96, "height": 64}, result["frame_dimensions"])
        self.assertEqual(69, result["total_frames"])
        self.assertEqual(10, result["animation_count"])

    def test_special_character_manifest_accepts_grid_atlases_and_webp(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            character = root / "red_bouncer"
            character.mkdir()
            Image.new("RGBA", (8 * 256, 3 * 256), (0, 0, 0, 0)).save(character / "hit.webp", format="WEBP", quality=95)
            manifest = {
                "frame_width": 256,
                "frame_height": 256,
                "animations_count": 1,
                "total_frames": 20,
                "animations": {
                    "hit": {
                        "file": "hit.webp",
                        "frame_count": 20,
                        "frame_width": 256,
                        "frame_height": 256,
                        "columns": 8,
                        "rows": 3,
                        "fps": 24,
                        "loop": False,
                    }
                },
            }
            with patch.object(manifests, "SPECIAL", root):
                manifests.validate_special_manifest("red_bouncer", manifest)

    def test_all_exported_special_characters_have_runtime_manifest_sources(self):
        self.assertEqual(6, len(manifests.SPECIAL_IDS))
        self.assertIn("red_bouncer", manifests.SPECIAL_IDS)
        self.assertIn("sonic", manifests.SPECIAL_IDS)


if __name__ == "__main__":
    unittest.main()
