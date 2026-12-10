#!/usr/bin/env python3
"""Import the three verified horizontal sprite packs as Android drawable resources.

The source ZIPs stay checked into docs/art/source-packs. This script extracts only
the seven known animation strips for each character immediately before Gradle
builds, so generated PNGs do not need to be duplicated in Git.
"""
from __future__ import annotations

from io import BytesIO
from pathlib import Path
from struct import unpack
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACKS = ROOT / "docs" / "art" / "source-packs"
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

CHARACTERS = {
    "pimon": ("paimon_pocket_familiar_sprite_pack.zip", {
        "01_idle.png": ("idle", 4, 800, 200),
        "02_walk.png": ("walk", 4, 800, 200),
        "03_run.png": ("run", 4, 800, 200),
        "04_jump_and_land.png": ("jump_land", 4, 800, 200),
        "05_special_ability.png": ("special", 4, 800, 200),
        "06_happy_reaction.png": ("happy", 3, 600, 200),
        "07_sleep.png": ("sleep", 2, 400, 200),
    }),
    "hsin": ("hsin_pocket_familiar_sprite_pack.zip", {
        "01_idle.png": ("idle", 4, 800, 200),
        "02_walk.png": ("walk", 4, 800, 200),
        "03_run.png": ("run", 4, 800, 200),
        "04_jump_and_land.png": ("jump_land", 4, 800, 200),
        "05_special_ability.png": ("special", 4, 800, 200),
        "06_happy_reaction.png": ("happy", 3, 600, 200),
        "07_sleep.png": ("sleep", 2, 400, 200),
    }),
    "blue_haired_girl": ("blue_haired_girl.zip", {
        "idle.png": ("idle", 8, 1600, 200),
        "walk.png": ("walk", 10, 2000, 200),
        "run.png": ("run", 8, 1600, 200),
        "jump.png": ("jump", 6, 1200, 200),
        "fall.png": ("fall", 4, 800, 200),
        "land.png": ("land", 4, 800, 200),
        "dance.png": ("dance", 8, 1600, 200),
    }),
    "pet": ("pocket_familiar_sprite_pack.zip", {
        "idle.png": ("idle", 4, 800, 200),
        "walk.png": ("walk", 4, 800, 200),
        "run.png": ("run", 4, 800, 200),
        "jump_and_land.png": ("jump_land", 4, 800, 200),
        "special_ability.png": ("special", 4, 800, 200),
        "happy_reaction.png": ("happy", 3, 600, 200),
        "sleep.png": ("sleep", 2, 400, 200),
    }),
}

PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def inspect_png(data: bytes, label: str, width: int, height: int) -> None:
    if len(data) < 33 or data[:8] != PNG_SIGNATURE or data[12:16] != b"IHDR":
        raise ValueError(f"{label}: not a valid PNG")
    actual_width, actual_height = unpack(">II", data[16:24])
    color_type = data[25]
    if (actual_width, actual_height) != (width, height):
        raise ValueError(
            f"{label}: expected {width}x{height}, got {actual_width}x{actual_height}"
        )
    if color_type != 6:
        raise ValueError(f"{label}: expected RGBA PNG (color type 6), got {color_type}")


def main() -> None:
    DEST.mkdir(parents=True, exist_ok=True)
    imported = 0
    for character, (archive_name, entries) in CHARACTERS.items():
        archive = PACKS / archive_name
        if not archive.is_file():
            raise FileNotFoundError(f"Missing source archive: {archive}")
        with ZipFile(archive) as source:
            corrupt = source.testzip()
            if corrupt:
                raise ValueError(f"{archive_name}: CRC failure in {corrupt}")
            available = set(source.namelist())
            for source_name, (action, frames, width, height) in entries.items():
                if source_name not in available:
                    raise FileNotFoundError(f"{archive_name}: missing {source_name}")
                data = source.read(source_name)
                inspect_png(data, f"{archive_name}:{source_name}", width, height)
                if width // frames != 200:
                    raise ValueError(f"{source_name}: frame cells are not 200x200")
                destination = DEST / f"{character}_anim_{action}.png"
                destination.write_bytes(data)
                print(f"Imported {destination.relative_to(ROOT)} ({frames} frames)")
                imported += 1
            if character == "blue_haired_girl":
                with Image.open(BytesIO(source.read("idle.png"))) as idle_strip:
                    idle_strip.crop((0, 0, 200, 200)).save(
                        DEST / "blue_haired_girl_preview.png", format="PNG", optimize=True
                    )
                print("Generated blue_haired_girl_preview.png from idle frame 0")
    if imported != 28:
        raise ValueError(f"Expected 28 animation strips, imported {imported}")
    print(f"Successfully imported {imported} animation strips for 4 characters.")


if __name__ == "__main__":
    main()
