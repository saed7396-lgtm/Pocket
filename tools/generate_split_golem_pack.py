#!/usr/bin/env python3
"""Build Split Golem's runtime strips from the retained 200x200 source sheets."""
from __future__ import annotations

from pathlib import Path
from zipfile import ZipFile
from io import BytesIO

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs" / "art" / "source-packs" / "special" / "split_golem_sheets_200x200.zip"
DEST = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
CELL = 200
SHEETS = {
    "idle": ("idle_sheet.png", 16),
    "walk": ("walk_sheet.png", 16),
    "run": ("run_sheet.png", 12),
    "jump_land": ("jump_sheet.png", 12),
    "special": ("special_sheet.png", 20),
    "happy": ("happy_sheet.png", 12),
    "sleep": ("sleep_sheet.png", 12),
}


def _load_frames(archive: ZipFile, filename: str, expected_count: int) -> list[Image.Image]:
    try:
        raw = archive.read(filename)
    except KeyError as exc:
        raise ValueError(f"Missing Split Golem sheet: {filename}") from exc
    with Image.open(BytesIO(raw)) as source:
        source.load()
        if source.mode != "RGBA":
            raise ValueError(f"{filename} must be RGBA, got {source.mode}")
        if source.width % CELL or source.height % CELL:
            raise ValueError(f"{filename} dimensions must be multiples of {CELL}: {source.size}")
        columns, rows = source.width // CELL, source.height // CELL
        count = columns * rows
        if count != expected_count:
            raise ValueError(f"{filename}: expected {expected_count} frames, found {count} ({columns}x{rows})")
        frames = []
        for index in range(count):
            x, y = (index % columns) * CELL, (index // columns) * CELL
            frame = source.crop((x, y, x + CELL, y + CELL))
            if frame.getchannel("A").getbbox() is None:
                raise ValueError(f"{filename}: frame {index} is fully transparent")
            frames.append(frame.copy())
        return frames


def generate(destination: Path = DEST, source: Path = SOURCE) -> None:
    if not source.is_file():
        raise FileNotFoundError(f"Split Golem source archive is missing: {source}")
    destination.mkdir(parents=True, exist_ok=True)
    with ZipFile(source) as archive:
        bad = archive.testzip()
        if bad:
            raise ValueError(f"Split Golem source ZIP failed CRC validation: {bad}")
        for action, (filename, count) in SHEETS.items():
            frames = _load_frames(archive, filename, count)
            strip = Image.new("RGBA", (CELL * count, CELL), (0, 0, 0, 0))
            for index, frame in enumerate(frames):
                strip.alpha_composite(frame, (index * CELL, 0))
            strip.save(destination / f"split_golem_anim_{action}.png", optimize=True)

        try:
            portrait_bytes = archive.read("portrait.png")
        except KeyError as exc:
            raise ValueError("Missing Split Golem portrait.png") from exc
        with Image.open(BytesIO(portrait_bytes)) as portrait:
            portrait.load()
            if portrait.size != (CELL, CELL) or portrait.mode != "RGBA":
                raise ValueError(f"portrait.png must be 200x200 RGBA, got {portrait.size} {portrait.mode}")
            portrait.save(destination / "split_golem_preview.png", optimize=True)

    total = sum(count for _, count in SHEETS.values())
    if total != 100:
        raise AssertionError(f"Expected exactly 100 frames across seven animations, got {total}")
    print("SUCCESS: generated 100 source-art frames across 7 Split Golem animations and the supplied portrait.")


if __name__ == "__main__":
    generate()
