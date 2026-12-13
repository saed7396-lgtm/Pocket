#!/usr/bin/env python3
"""Export one exact, audited frame manifest for every built-in Pocket Familiar."""
from __future__ import annotations

import json
import shutil
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "art" / "manifests"
DRAWABLE = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
SPECIAL = ROOT / "app" / "src" / "main" / "assets" / "special_characters"

# Keep these values aligned with PetRegistry. Frame counts are independently
# checked against the actual sprite-sheet dimensions before a manifest is written.
REGULAR = {
    "pet": {
        "idle": (4, "pet_anim_idle.png", 320, True),
        "walk": (4, "pet_anim_walk.png", 150, True),
        "run": (4, "pet_anim_run.png", 105, True),
        "jump_land": (4, "pet_anim_jump_land.png", 130, False),
        "special": (4, "pet_anim_special.png", 160, False),
        "happy": (3, "pet_anim_happy.png", 230, False),
        "sleep": (2, "pet_anim_sleep.png", 900, True),
    },
    "pimon": {
        "idle": (4, "pimon_anim_idle.png", 320, True),
        "walk": (4, "pimon_anim_walk.png", 150, True),
        "run": (4, "pimon_anim_run.png", 105, True),
        "jump_land": (4, "pimon_anim_jump_land.png", 130, False),
        "special": (4, "pimon_anim_special.png", 160, False),
        "happy": (3, "pimon_anim_happy.png", 230, False),
        "sleep": (2, "pimon_anim_sleep.png", 900, True),
    },
    "hsin": {
        "idle": (4, "hsin_anim_idle.png", 320, True),
        "walk": (4, "hsin_anim_walk.png", 150, True),
        "run": (4, "hsin_anim_run.png", 105, True),
        "jump_land": (4, "hsin_anim_jump_land.png", 130, False),
        "special": (4, "hsin_anim_special.png", 160, False),
        "happy": (3, "hsin_anim_happy.png", 230, False),
        "sleep": (2, "hsin_anim_sleep.png", 900, True),
    },
}

MONO = {
    "idle": (11, "mono_test_idle.png", 260, True),
    "walk": (10, "mono_test_walk.png", 135, True),
    "run": (8, "mono_test_run.png", 105, True),
    "jump": (6, "mono_test_jump.png", 115, False),
    "fall": (4, "mono_test_fall.png", 145, True),
    "climb": (6, "mono_test_climb.png", 165, True),
    "sleep": (5, "mono_test_sleep.png", 650, True),
    "special": (11, "mono_test_special.png", 125, False),
    "dash": (5, "mono_test_dash.png", 90, False),
    "hurt": (3, "mono_test_hurt.png", 180, False),
}

SPECIAL_IDS = ("abby", "red_bouncer", "sonic", "forest_fairy", "chatgpt_cloud", "male_hero")


def png_size(path: Path) -> tuple[int, int]:
    with Image.open(path) as image:
        image.load()
        return image.size


def regular_manifest(character_id: str, animations: dict) -> dict:
    entries = {}
    total = 0
    for name, (count, filename, duration, loop) in animations.items():
        path = DRAWABLE / filename
        if not path.is_file():
            raise FileNotFoundError(f"{character_id}/{name}: missing generated strip {path}")
        width, height = png_size(path)
        if height != 200 or width != count * 200:
            raise ValueError(f"{character_id}/{name}: expected {count} frames of 200x200, got {width}x{height}")
        entries[name] = {
            "file": filename,
            "frame_count": count,
            "frame_width": 200,
            "frame_height": 200,
            "frame_duration_ms": duration,
            "fps": round(1000 / duration, 4),
            "loop": loop,
            "frame_order": "left_to_right",
        }
        total += count
    return {
        "schema_version": 1,
        "character_id": character_id,
        "manifest_type": "regular_sprite_strip",
        "frame_dimensions": {"width": 200, "height": 200},
        "animations": entries,
        "animation_count": len(entries),
        "total_frames": total,
        "avatar_source": {"type": "animation", "animation": "idle", "frame": 0},
    }


def mono_manifest() -> dict:
    entries = {}
    total = 0
    for name, (count, filename, duration, loop) in MONO.items():
        path = DRAWABLE / filename
        if not path.is_file():
            raise FileNotFoundError(f"mono_pixel_test/{name}: missing {path}")
        width, height = png_size(path)
        if width % count:
            raise ValueError(f"mono_pixel_test/{name}: strip width {width} is not divisible by {count}")
        frame_width = width // count
        if frame_width <= 0 or height <= 0:
            raise ValueError(f"mono_pixel_test/{name}: invalid frame dimensions {frame_width}x{height}")
        entries[name] = {
            "file": filename,
            "frame_count": count,
            "frame_width": frame_width,
            "frame_height": height,
            "frame_duration_ms": duration,
            "fps": round(1000 / duration, 4),
            "loop": loop,
            "frame_order": "left_to_right",
        }
        total += count
    return {
        "schema_version": 1,
        "character_id": "mono_pixel_test",
        "display_name": "MonoPixelArt · Test Warrior",
        "manifest_type": "regular_sprite_strip",
        "frame_dimensions": {"width": entries["idle"]["frame_width"], "height": entries["idle"]["frame_height"]},
        "animations": entries,
        "animation_count": len(entries),
        "total_frames": total,
        "avatar_source": {"type": "drawable", "file": "mono_test_preview.png"},
    }


def validate_special_manifest(character_id: str, manifest: dict) -> None:
    animations = manifest.get("animations", {})
    total = 0
    for name, spec in animations.items():
        path = SPECIAL / character_id / spec["file"]
        if not path.is_file():
            raise FileNotFoundError(f"{character_id}/{name}: missing runtime strip {path}")
        width, height = png_size(path)
        fw = int(spec.get("frame_width", manifest.get("frame_width", 200)))
        fh = int(spec.get("frame_height", manifest.get("frame_height", 200)))
        count = int(spec["frame_count"])
        columns = int(spec.get("columns", count))
        rows = int(spec.get("rows", 1))
        if columns <= 0 or rows <= 0 or count <= 0 or count > columns * rows:
            raise ValueError(f"{character_id}/{name}: invalid {count}-frame {columns}x{rows} atlas grid")
        if (width, height) != (columns * fw, rows * fh):
            raise ValueError(f"{character_id}/{name}: manifest says {columns}x{rows} cells of {fw}x{fh}, image is {width}x{height}")
        total += count
    if manifest.get("animations_count", len(animations)) != len(animations):
        raise ValueError(f"{character_id}: animation count does not match entries")
    if manifest.get("total_frames", total) != total:
        raise ValueError(f"{character_id}: total_frames {manifest.get('total_frames')} does not match exact sum {total}")


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    expected = set(REGULAR) | {"mono_pixel_test"} | set(SPECIAL_IDS) | {"split_golem"}
    written = set()

    for character_id, animations in REGULAR.items():
        data = regular_manifest(character_id, animations)
        (OUT / f"{character_id}.json").write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        written.add(character_id)

    data = mono_manifest()
    (OUT / "mono_pixel_test.json").write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    written.add("mono_pixel_test")

    for character_id in SPECIAL_IDS:
        source = SPECIAL / character_id / "manifest.json"
        if not source.is_file():
            raise FileNotFoundError(f"{character_id}: runtime manifest missing after special-pack import")
        data = json.loads(source.read_text(encoding="utf-8"))
        if character_id == "forest_fairy":
            verified_total = sum(int(spec["frame_count"]) for spec in data.get("animations", {}).values())
            if verified_total != 194:
                raise ValueError(f"Forest Fairy source should validate to 194 frames, got {verified_total}")
            data["requested_total_frames"] = verified_total
            data["frame_count_discrepancy_note"] = (
                "The source package's earlier 197-frame target was not met: its 30 validated "
                "animation strips contain 194 frames. This manifest records the verified 194 "
                "frames and does not invent the three missing frames."
            )
        validate_special_manifest(character_id, data)
        (OUT / f"{character_id}.json").write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        written.add(character_id)

    golem_source = ROOT / "docs" / "art" / "source-packs" / "special" / "SPLIT_GOLEM_100_FRAME_MANIFEST.json"
    golem = json.loads(golem_source.read_text(encoding="utf-8"))
    if golem.get("total_frames") != 100 or sum(int(a["frame_count"]) for a in golem["animations"]) != 100:
        raise ValueError("Split Golem manifest must map exactly 100 frames")
    shutil.copyfile(golem_source, OUT / "split_golem.json")
    written.add("split_golem")

    if written != expected or len(list(OUT.glob("*.json"))) != 11:
        raise ValueError(f"Expected manifests for 11 built-ins; wrote {sorted(written)}")
    print("SUCCESS: exported and validated exact frame manifests for all 11 built-in characters.")
    

if __name__ == "__main__":
    main()
