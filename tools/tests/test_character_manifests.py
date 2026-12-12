from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path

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

    def test_all_exported_special_characters_have_runtime_manifest_sources(self):
        self.assertEqual(6, len(manifests.SPECIAL_IDS))
        self.assertIn("red_bouncer", manifests.SPECIAL_IDS)
        self.assertIn("sonic", manifests.SPECIAL_IDS)


if __name__ == "__main__":
    unittest.main()
