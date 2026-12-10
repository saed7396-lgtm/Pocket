#!/usr/bin/env python3
"""Build the Pocket Familiar Sonic pack from the two preserved source archives.

The supplied sheets contain eight horizontal poses per image. This script
segments those columns, normalizes each pose into a transparent 200x200 frame,
and creates a manifest-driven import archive. Original archives are untouched.
"""
from __future__ import annotations

import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/art/source-packs/special"
OUTPUT = SOURCE / "sonic.zip"
FRAME = 200
FRAME_COUNT = 8
CATEGORIES = [
    "idle", "idle_variation", "walk", "run", "jump", "fall", "land",
    "climb", "climb_idle", "ceiling_crawl", "happy", "sad", "angry",
    "surprise", "curious", "shy", "sleep", "wake_up", "wave", "dance",
    "laugh", "confused", "sit", "swing", "play", "eat", "drink", "push",
    "interact", "special_ability",
]
FPS = {
    "idle": 4, "idle_variation": 4, "walk": 6, "run": 8,
    "jump": 6, "fall": 5, "land": 5, "climb": 5, "climb_idle": 4,
    "ceiling_crawl": 5, "happy": 5, "sad": 4, "angry": 5,
    "surprise": 5, "curious": 4, "shy": 4, "sleep": 3, "wake_up": 5,
    "wave": 5, "dance": 6, "laugh": 5, "confused": 4, "sit": 4,
    "swing": 6, "play": 6, "eat": 5, "drink": 5, "push": 5,
    "interact": 5, "special_ability": 7,
}
NON_LOOPING = {"jump", "land", "wake_up", "special_ability"}


def read_sources() -> dict[str, Image.Image]:
    found: dict[str, Image.Image] = {}
    for archive_name in ("red_hedgehog.zip", "red_hedgehog2.zip"):
        path = SOURCE / archive_name
        with ZipFile(path) as archive:
            bad = archive.testzip()
            if bad:
                raise ValueError(f"{archive_name}: CRC failure in {bad}")
            for member in archive.namelist():
                if not member.lower().endswith(".png"):
                    continue
                base = Path(member).stem.lower()
                if base == "portrait":
                    continue
                category = base[3:] if len(base) > 3 and base[:2].isdigit() and base[2] == "_" else base
                if category not in CATEGORIES:
                    raise ValueError(f"Unexpected animation image: {member}")
                if category in found:
                    raise ValueError(f"Duplicate source animation: {category}")
                found[category] = Image.open(BytesIO(archive.read(member))).convert("RGBA")
    missing = set(CATEGORIES) - set(found)
    extra = set(found) - set(CATEGORIES)
    if missing or extra:
        raise ValueError(f"Source category mismatch; missing={sorted(missing)}, extra={sorted(extra)}")
    return found


def normalize_sheet(image: Image.Image, category: str) -> Image.Image:
    # Trim only the shared transparent border around the entire sheet. Never
    # trim individual frames: doing so would recenter each pose and erase
    # authored vertical/horizontal motion (especially jump and fall).
    bbox = image.getbbox()
    if bbox is None:
        raise ValueError(f"{category}: source sheet is fully transparent")
    sheet = image.crop((0, bbox[1], image.width, bbox[3]))
    if sheet.width < FRAME_COUNT or sheet.height < 1:
        raise ValueError(f"{category}: invalid source dimensions {image.size}")

    cells = []
    for i in range(FRAME_COUNT):
        left = round(i * sheet.width / FRAME_COUNT)
        right = round((i + 1) * sheet.width / FRAME_COUNT)
        cell = sheet.crop((left, 0, right, sheet.height))
        if cell.getbbox() is None:
            raise ValueError(f"{category}: frame {i} is fully transparent")
        cells.append(cell)

    # Use one scale and one placement for all eight equal source cells.
    # Keeping the complete cell preserves the original pose position.
    max_w = max(cell.width for cell in cells)
    max_h = max(cell.height for cell in cells)
    scale = min(176 / max_w, 176 / max_h)
    frames = []
    for cell in cells:
        w = max(1, round(cell.width * scale))
        h = max(1, round(cell.height * scale))
        resized = cell.resize((w, h), Image.Resampling.LANCZOS)
        canvas = Image.new("RGBA", (FRAME, FRAME), (0, 0, 0, 0))
        canvas.alpha_composite(resized, ((FRAME - w) // 2, (FRAME - h) // 2))
        frames.append(canvas)

    strip = Image.new("RGBA", (FRAME_COUNT * FRAME, FRAME), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.alpha_composite(frame, (i * FRAME, 0))
    return strip


def main() -> None:
    sources = read_sources()
    manifest = {
        "character_name": "sonic",
        "display_name": "Sonic",
        "description": "Red hedgehog character with 30 animation categories.",
        "category": "SpecialCharacter",
        "frame_width": FRAME,
        "frame_height": FRAME,
        "supported_categories": CATEGORIES,
        "avatar_source": {"animation": "idle", "frame": 0},
        "animations": {},
    }
    generated: dict[str, bytes] = {}
    for category in CATEGORIES:
        strip = normalize_sheet(sources[category], category)
        buffer = BytesIO()
        strip.save(buffer, format="PNG", optimize=True)
        filename = f"{category}.png"
        generated[filename] = buffer.getvalue()
        manifest["animations"][category] = {
            "file": filename,
            "frame_count": FRAME_COUNT,
            "frame_width": FRAME,
            "frame_height": FRAME,
            "fps": FPS[category],
            "loop": category not in NON_LOOPING,
        }
        print(f"Prepared {category}: {sources[category].size} -> {strip.size}, 8 frames")

    with ZipFile(OUTPUT, "w", ZIP_DEFLATED, compresslevel=9) as archive:
        archive.writestr("manifest.json", json.dumps(manifest, indent=2) + "\n")
        for filename, data in generated.items():
            archive.writestr(filename, data)
    with ZipFile(OUTPUT) as archive:
        bad = archive.testzip()
        if bad:
            raise ValueError(f"Generated ZIP CRC failure in {bad}")
        if len([n for n in archive.namelist() if n.endswith(".png")]) != 30:
            raise ValueError("Generated pack does not contain exactly 30 animation strips")
    print(f"Created {OUTPUT} ({OUTPUT.stat().st_size:,} bytes); 30 categories, 240 frames.")


if __name__ == "__main__":
    main()
