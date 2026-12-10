from __future__ import annotations

import sys
import unittest
from tempfile import TemporaryDirectory
from unittest.mock import patch
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
import import_character_sprite_packs as regular
import import_special_character_packs as special


def make_strip(width, height, frames, *, transparent=True, empty_frame=None):
    image = Image.new("RGBA", (width, height), (0, 0, 0, 0) if transparent else (20, 20, 20, 255))
    draw = ImageDraw.Draw(image)
    cell = width // frames
    for index in range(frames):
        if index != empty_frame:
            draw.rectangle((index * cell + 8, 8, index * cell + cell - 9, height - 9), fill=(220, 40, 80, 255))
    output = BytesIO()
    image.save(output, format="PNG")
    return output.getvalue()


class SpriteImporterValidationTest(unittest.TestCase):
    def test_regular_strip_accepts_valid_frames(self):
        self.assertGreaterEqual(regular.validate_strip(make_strip(400, 200, 2), "valid.png", 2, 400, 200), 8)


    def test_blue_haired_cycles_are_rebuilt_from_original_directional_sheets(self):
        from zipfile import ZipFile
        with BytesIO() as archive_bytes:
            with ZipFile(archive_bytes, "w") as archive:
                for name, frames in (
                    ("source-originals/64X128_Idle_Free.png", 8),
                    ("source-originals/64X128_Walking_Free.png", 10),
                    ("source-originals/64X128_Runing_Free.png", 8),
                ):
                    sheet = Image.new("RGBA", (frames * 64, 512), (0, 0, 0, 0))
                    draw = ImageDraw.Draw(sheet)
                    for index in range(frames):
                        draw.rectangle((index * 64 + 8, 12, index * 64 + 52, 112), fill=(40, 80, 220, 255))
                    output = BytesIO()
                    sheet.save(output, format="PNG")
                    archive.writestr(name, output.getvalue())
            archive_bytes.seek(0)
            with ZipFile(archive_bytes) as source:
                cycles = regular.build_blue_haired_cycles(source)
        self.assertEqual({"idle", "walk", "run"}, set(cycles))
        for action, (data, count) in cycles.items():
            self.assertEqual({"idle": 8, "walk": 10, "run": 8}[action], count)
            self.assertGreaterEqual(regular.validate_strip(data, action, count, count * 200, 200), 8)

    def test_regular_strip_rejects_empty_frame(self):
        with self.assertRaisesRegex(ValueError, "frame 1 is empty"):
            regular.validate_strip(make_strip(400, 200, 2, empty_frame=1), "empty.png", 2, 400, 200)

    def test_special_strip_rejects_wrong_dimensions(self):
        with self.assertRaisesRegex(ValueError, "expected"):
            special.validate_strip(make_strip(400, 200, 2), "wrong.png", 3, 200, 200)

    def test_special_strip_rejects_opaque_background(self):
        with self.assertRaisesRegex(ValueError, "transparent background"):
            special.validate_strip(make_strip(400, 200, 2, transparent=False), "opaque.png", 2, 200, 200)

    def test_special_strip_rejects_empty_frame(self):
        with self.assertRaisesRegex(ValueError, "frame 0 is empty"):
            special.validate_strip(make_strip(400, 200, 2, empty_frame=0), "empty.png", 2, 200, 200)


    def test_special_install_restores_assets_when_second_backup_move_fails(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            asset_root = root / "assets"
            drawable_root = root / "drawables"
            backup_root = root / "backup"
            staged_dir = root / "stage" / "red_bouncer"
            staged_avatar = root / "stage" / "special_red_bouncer_avatar.png"
            destination = asset_root / "red_bouncer"
            avatar = drawable_root / "special_red_bouncer_avatar.png"
            for folder in (asset_root, drawable_root, backup_root, staged_dir.parent):
                folder.mkdir(parents=True, exist_ok=True)
            destination.mkdir()
            (destination / "original.txt").write_text("original pack")
            avatar.write_text("original avatar")
            staged_dir.mkdir()
            (staged_dir / "new.txt").write_text("new pack")
            staged_avatar.write_text("new avatar")

            real_replace = special.os.replace
            calls = 0

            def fail_second_backup(source, target):
                nonlocal calls
                calls += 1
                if calls == 2:
                    raise OSError("simulated avatar backup failure")
                return real_replace(source, target)

            pack = {
                "id": "red_bouncer",
                "staged_dir": staged_dir,
                "staged_avatar": staged_avatar,
                "avatar_name": avatar.name,
            }
            with (
                patch.object(special, "ASSET_ROOT", asset_root),
                patch.object(special, "DRAWABLE_ROOT", drawable_root),
                patch.object(special.os, "replace", side_effect=fail_second_backup),
            ):
                with self.assertRaisesRegex(OSError, "simulated avatar backup failure"):
                    special.install_packs([pack], backup_root)

            self.assertEqual("original pack", (destination / "original.txt").read_text())
            self.assertEqual("original avatar", avatar.read_text())

    def test_sonic_manifest_maps_actual_climb_and_surprise_art(self):
        from zipfile import ZipFile
        import json
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            archive_path = root / "sonic.zip"
            stage_root = root / "stage"
            stage_root.mkdir()
            manifest = {
                "character_name": "sonic",
                "display_name": "Sonic",
                "category": "SpecialCharacter",
                "frame_width": 200,
                "frame_height": 200,
                "supported_categories": ["idle", "climb", "surprise"],
                "animations": {
                    "idle": {"file": "idle.png", "frame_count": 2, "fps": 4, "loop": True},
                    "climb": {"file": "climb.png", "frame_count": 2, "fps": 4, "loop": True},
                    "surprise": {"file": "surprise.png", "frame_count": 2, "fps": 4, "loop": False},
                },
                "avatar_source": {"type": "animation", "animation": "idle", "frame": 0},
            }
            with ZipFile(archive_path, "w") as archive:
                archive.writestr("manifest.json", json.dumps(manifest))
                for name in ("idle.png", "climb.png", "surprise.png", "angry.png"):
                    archive.writestr(name, make_strip(400, 200, 2))
            pack = special.build_pack(archive_path, stage_root, set())
            generated = json.loads((pack["staged_dir"] / "manifest.json").read_text())
            self.assertEqual("angry.png", generated["animations"]["climb"]["file"])
            self.assertEqual("climb.png", generated["animations"]["surprise"]["file"])
            self.assertEqual(6, generated["animations"]["surprise"]["fps"])
            self.assertTrue(generated["behaviors"]["autonomous_high_jump"])
            self.assertEqual(4, manifest["animations"]["surprise"]["fps"])
            self.assertEqual("climb.png", manifest["animations"]["climb"]["file"])

    def test_red_bouncer_manifest_receives_autonomous_high_jump_behavior(self):
        from zipfile import ZipFile
        import json
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            archive_path = root / "red_bouncer.zip"
            stage_root = root / "stage"
            stage_root.mkdir()
            manifest = {
                "character_name": "red_bouncer",
                "display_name": "Red Bouncer",
                "category": "SpecialCharacter",
                "frame_width": 200,
                "frame_height": 200,
                "supported_categories": ["idle"],
                "animations": {
                    "idle": {"file": "idle.png", "frame_count": 2, "fps": 4, "loop": True},
                },
                "avatar_source": {"type": "animation", "animation": "idle", "frame": 0},
            }
            with ZipFile(archive_path, "w") as archive:
                archive.writestr("manifest.json", json.dumps(manifest))
                archive.writestr("idle.png", make_strip(400, 200, 2))
            pack = special.build_pack(archive_path, stage_root, set())
            generated = json.loads((pack["staged_dir"] / "manifest.json").read_text())
            self.assertEqual({"autonomous_high_jump": True}, generated["behaviors"])
            self.assertNotIn("high_jump", generated["animations"])

    def test_special_manifest_rejects_non_boolean_behavior_metadata(self):
        from zipfile import ZipFile
        import json
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            archive_path = root / "invalid_behavior.zip"
            stage_root = root / "stage"
            stage_root.mkdir()
            manifest = {
                "character_name": "test_character",
                "display_name": "Test Character",
                "category": "SpecialCharacter",
                "frame_width": 200,
                "frame_height": 200,
                "supported_categories": ["idle"],
                "animations": {
                    "idle": {"file": "idle.png", "frame_count": 2, "fps": 4, "loop": True},
                },
                "behaviors": {"autonomous_high_jump": "true"},
                "avatar_source": {"type": "animation", "animation": "idle", "frame": 0},
            }
            with ZipFile(archive_path, "w") as archive:
                archive.writestr("manifest.json", json.dumps(manifest))
            with self.assertRaisesRegex(ValueError, "autonomous_high_jump must be a boolean"):
                special.build_pack(archive_path, stage_root, set())

    def test_archive_path_rejects_traversal(self):
        with self.assertRaises(ValueError):
            special.safe_member("pack", "../escape.png")
        with self.assertRaises(ValueError):
            special.safe_member("pack", r"..\escape.png")


if __name__ == "__main__":
    unittest.main()
