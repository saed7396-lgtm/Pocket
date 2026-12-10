#!/usr/bin/env python3
"""Validate and import regular character sprite strips before Android resources are compiled."""
from __future__ import annotations

import os
import tempfile
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

try:
    from PIL import Image
except ImportError as exc:
    raise SystemExit("Python 3 with Pillow is required. Install it with: python -m pip install Pillow") from exc

ROOT = Path(__file__).resolve().parents[1]
PACKS = ROOT / "docs" / "art" / "source-packs"
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

CHARACTERS = {
    "pimon": ("paimon_pocket_familiar_sprite_pack.zip", {
        "01_idle.png": ("idle", 4, 800, 200), "02_walk.png": ("walk", 4, 800, 200),
        "03_run.png": ("run", 4, 800, 200), "04_jump_and_land.png": ("jump_land", 4, 800, 200),
        "05_special_ability.png": ("special", 4, 800, 200), "06_happy_reaction.png": ("happy", 3, 600, 200),
        "07_sleep.png": ("sleep", 2, 400, 200),
    }),
    "hsin": ("hsin_pocket_familiar_sprite_pack.zip", {
        "01_idle.png": ("idle", 4, 800, 200), "02_walk.png": ("walk", 4, 800, 200),
        "03_run.png": ("run", 4, 800, 200), "04_jump_and_land.png": ("jump_land", 4, 800, 200),
        "05_special_ability.png": ("special", 4, 800, 200), "06_happy_reaction.png": ("happy", 3, 600, 200),
        "07_sleep.png": ("sleep", 2, 400, 200),
    }),
    "blue_haired_girl": ("blue_haired_girl.zip", {
        "idle.png": ("idle", 8, 1600, 200), "walk.png": ("walk", 10, 2000, 200),
        "run.png": ("run", 8, 1600, 200), "jump.png": ("jump", 6, 1200, 200),
        "fall.png": ("fall", 4, 800, 200), "land.png": ("land", 4, 800, 200),
        "dance.png": ("dance", 8, 1600, 200),
    }),
    "pet": ("pocket_familiar_sprite_pack.zip", {
        "idle.png": ("idle", 4, 800, 200), "walk.png": ("walk", 4, 800, 200),
        "run.png": ("run", 4, 800, 200), "jump_and_land.png": ("jump_land", 4, 800, 200),
        "special_ability.png": ("special", 4, 800, 200), "happy_reaction.png": ("happy", 3, 600, 200),
        "sleep.png": ("sleep", 2, 400, 200),
    }),
}


def validate_strip(data: bytes, label: str, frames: int, width: int, height: int) -> int:
    if frames <= 0 or width % frames:
        raise ValueError(f"{label}: invalid frame count or strip width")
    with Image.open(BytesIO(data)) as image:
        if image.format != "PNG":
            raise ValueError(f"{label}: expected PNG, got {image.format}")
        image.load()
        if image.size != (width, height):
            raise ValueError(f"{label}: expected {width}x{height}, got {image.width}x{image.height}")
        alpha = image.convert("RGBA").getchannel("A")
        if alpha.getextrema()[0] != 0:
            raise ValueError(f"{label}: transparent sprite pixels are required")
        cell_width = width // frames
        clearance = min(cell_width, height)
        for index in range(frames):
            bounds = alpha.crop((index * cell_width, 0, (index + 1) * cell_width, height)).getbbox()
            if bounds is None:
                raise ValueError(f"{label}: frame {index} is empty")
            clearance = min(clearance, bounds[0], bounds[1], cell_width - bounds[2], height - bounds[3])
        return clearance


def generated_files() -> list[Path]:
    files = [path for character in CHARACTERS for path in DEST.glob(f"{character}_anim_*.png")]
    preview = DEST / "blue_haired_girl_preview.png"
    return files + ([preview] if preview.exists() else [])


def main() -> None:
    DEST.parent.mkdir(parents=True, exist_ok=True)
    DEST.mkdir(parents=True, exist_ok=True)
    staged_outputs: dict[Path, Path] = {}
    imported = 0
    with tempfile.TemporaryDirectory(prefix="pocket-regular-sprites-", dir=DEST.parent) as temporary:
        stage = Path(temporary) / "stage"
        backup = Path(temporary) / "backup"
        stage.mkdir()
        backup.mkdir()
        for character, (archive_name, entries) in CHARACTERS.items():
            archive_path = PACKS / archive_name
            if not archive_path.is_file():
                raise FileNotFoundError(f"Missing source archive: {archive_path}")
            with ZipFile(archive_path) as source:
                corrupt = source.testzip()
                if corrupt:
                    raise ValueError(f"{archive_name}: ZIP CRC failure in {corrupt}")
                available = set(source.namelist())
                for source_name, (action, frames, width, height) in entries.items():
                    if source_name not in available:
                        raise FileNotFoundError(f"{archive_name}: missing {source_name}")
                    data = source.read(source_name)
                    clearance = validate_strip(data, f"{archive_name}:{source_name}", frames, width, height)
                    if clearance <= 1:
                        print(f"WARNING {archive_name}:{source_name}: {clearance}px edge clearance")
                    name = f"{character}_anim_{action}.png"
                    staged = stage / name
                    staged.write_bytes(data)
                    staged_outputs[DEST / name] = staged
                    imported += 1
                if character == "blue_haired_girl":
                    with Image.open(BytesIO(source.read("idle.png"))) as image:
                        image.load()
                        preview = image.convert("RGBA").crop((0, 0, 200, 200))
                        staged = stage / "blue_haired_girl_preview.png"
                        preview.save(staged, format="PNG", optimize=True)
                        staged_outputs[DEST / staged.name] = staged

        if imported != 28:
            raise ValueError(f"Expected 28 animation strips, validated {imported}")
        old_files = generated_files()
        try:
            for old in old_files:
                os.replace(old, backup / old.name)
            for destination, staged in staged_outputs.items():
                os.replace(staged, destination)
        except Exception:
            for destination in staged_outputs:
                if destination.exists():
                    destination.unlink()
            for old in backup.iterdir():
                os.replace(old, DEST / old.name)
            raise
    print(f"SUCCESS: validated and imported {imported} animation strips for 4 characters.")


if __name__ == "__main__":
    main()
