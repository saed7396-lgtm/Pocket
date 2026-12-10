#!/usr/bin/env python3
"""Convert Abby's panels with a pack-wide scale and stage the complete output before replacement."""
from __future__ import annotations

import json
import os
import shutil
import tempfile
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

try:
    import numpy as np
    from PIL import Image
except ImportError as exc:
    raise SystemExit("Python 3 with Pillow and NumPy are required. Install them with: python -m pip install Pillow numpy") from exc

ROOT = Path(__file__).resolve().parents[1]
SOURCE = Path("/tmp/abby-source")
OUT = ROOT / "app/src/main/assets/special_characters/abby"
DRAWABLE = ROOT / "app/src/main/res/drawable-nodpi"
SIZE = 200
PADDING = 8


def find_member(archives: list[ZipFile], filename: str) -> bytes:
    target = Path(filename).name.lower()
    matches = [(archive, name) for archive in archives for name in archive.namelist()
               if not name.endswith("/") and Path(name).name.lower() == target]
    if len(matches) != 1:
        raise ValueError(f"Expected one source file named {filename}, found {len(matches)}")
    return matches[0][0].read(matches[0][1])


def frame_boxes(image: Image.Image) -> list[tuple[int, int, int, int]]:
    alpha = np.asarray(image.convert("RGBA").getchannel("A"))
    active = (alpha > 20).sum(axis=0) > 0
    segments, start = [], None
    for x, value in enumerate(active):
        if value and start is None:
            start = x
        elif not value and start is not None:
            segments.append((start, x))
            start = None
    if start is not None:
        segments.append((start, len(active)))
    if not segments:
        raise ValueError("No visible sprite pixels found")
    widths = [right - left for left, right in segments]
    typical = float(np.median(widths))
    boxes = []
    for left, right in segments:
        width = right - left
        pieces = max(1, round(width / typical)) if width > typical * 1.45 else 1
        for part in range(pieces):
            x0 = round(left + part * width / pieces)
            x1 = round(left + (part + 1) * width / pieces)
            ys, xs = np.where(alpha[:, x0:x1] > 10)
            if len(xs):
                boxes.append((x0 + int(xs.min()), int(ys.min()), x0 + int(xs.max()) + 1, int(ys.max()) + 1))
    return boxes


def make_frame(source: Image.Image, box: tuple[int, int, int, int], scale: float, baseline: float) -> Image.Image:
    frame = source.crop(box).convert("RGBA")
    size = (max(1, round(frame.width * scale)), max(1, round(frame.height * scale)))
    frame = frame.resize(size, Image.Resampling.LANCZOS)
    pose_offset = max(0.0, baseline - box[3] / source.height) * (SIZE - 2 * PADDING)
    bottom = SIZE - PADDING - round(pose_offset)
    top = max(PADDING, min(SIZE - PADDING - frame.height, bottom - frame.height))
    canvas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    canvas.alpha_composite(frame, ((SIZE - frame.width) // 2, top))
    if canvas.getchannel("A").getbbox() is None:
        raise ValueError(f"Empty normalized frame from {box}")
    return canvas


def main() -> None:
    OUT.parent.mkdir(parents=True, exist_ok=True)
    DRAWABLE.mkdir(parents=True, exist_ok=True)
    with ZipFile(SOURCE / "abby 1.zip") as first, ZipFile(SOURCE / "abby 2.zip") as second:
        archives = [first, second]
        for archive in archives:
            bad = archive.testzip()
            if bad:
                raise ValueError(f"ZIP CRC error in {archive.filename}: {bad}")
        source_manifest = json.loads(find_member(archives, "manifest.json"))
        if source_manifest.get("characterId") != "Abby":
            raise ValueError("Unexpected character manifest")
        prepared = {}
        for category, spec in source_manifest["animations"].items():
            source = Image.open(BytesIO(find_member(archives, spec["file"]))).convert("RGBA")
            boxes = frame_boxes(source)
            if not boxes:
                raise ValueError(f"{category}: no frames detected")
            prepared[category] = (source, boxes, float(spec.get("fps", 8)), bool(spec.get("loop", True)))

        walk_path = SOURCE / "abby-walk.png"
        if not walk_path.is_file():
            raise FileNotFoundError("Missing user-supplied Abby side-view walk: abby-walk.png")
        walk_source = Image.open(walk_path).convert("RGBA")
        walk_boxes = frame_boxes(walk_source)
        if len(walk_boxes) != 6:
            raise ValueError(f"Expected 6 frames in the new Abby walk strip, detected {len(walk_boxes)}")
        prepared["walk"] = (walk_source, walk_boxes, 10.0, True)

        max_dimension = max(max(box[2] - box[0], box[3] - box[1])
                            for source, boxes, _, _ in prepared.values() for box in boxes)
        if max_dimension <= 0:
            raise ValueError("Abby source contains no measurable character bounds")
        shared_scale = min(1.0, (SIZE - 2 * PADDING) / max_dimension)

        with tempfile.TemporaryDirectory(prefix="pocket-abby-stage-", dir=OUT.parent) as temporary:
            stage_root = Path(temporary)
            staged_dir = stage_root / "abby"
            staged_dir.mkdir()
            staged_avatar = stage_root / "special_abby_avatar.png"
            animations = {}
            for category, (source, boxes, fps, loop) in prepared.items():
                baseline = max(box[3] / source.height for box in boxes)
                frames = [make_frame(source, box, shared_scale, baseline) for box in boxes]
                strip = Image.new("RGBA", (SIZE * len(frames), SIZE), (0, 0, 0, 0))
                for index, frame in enumerate(frames):
                    strip.alpha_composite(frame, (index * SIZE, 0))
                filename = category.lower() + ".png"
                strip.save(staged_dir / filename, format="PNG", optimize=True)
                animations[category] = {"file": filename, "frame_count": len(frames), "fps": fps, "loop": loop}
                print(f"CONVERTED {category}: {len(frames)} frames -> {strip.width}x{strip.height}")

            if len(animations) != 30:
                raise ValueError(f"Expected 30 animations, converted {len(animations)}")
            total_frames = sum(spec["frame_count"] for spec in animations.values())
            if total_frames < 190:
                raise ValueError(f"Unexpectedly low frame total: {total_frames}")

            with Image.open(SOURCE / "AbbyCard2.webp") as card:
                card.load()
                card.convert("RGBA").save(staged_avatar, format="PNG", optimize=True)

            result = {
                "character_name": "Abby", "display_name": "Abby", "category": "SpecialCharacter",
                "frame_width": SIZE, "frame_height": SIZE, "supported_categories": list(animations),
                "animations": animations,
                "personality": {"idle_behavior_weights": source_manifest.get("idleWeights", {})},
                "avatar_source": {"type": "ui_card", "file": "special_abby_avatar.png"},
                "animations_count": len(animations), "total_frames": total_frames,
            }
            (staged_dir / "manifest.json").write_text(json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

            backup_dir = stage_root / "old_abby"
            backup_avatar = stage_root / "old_avatar.png"
            avatar_destination = DRAWABLE / "special_abby_avatar.png"
            if OUT.exists():
                os.replace(OUT, backup_dir)
            if avatar_destination.exists():
                os.replace(avatar_destination, backup_avatar)
            try:
                os.replace(staged_dir, OUT)
                os.replace(staged_avatar, avatar_destination)
            except Exception:
                if OUT.exists():
                    shutil.rmtree(OUT)
                if avatar_destination.exists():
                    avatar_destination.unlink()
                if backup_dir.exists():
                    os.replace(backup_dir, OUT)
                if backup_avatar.exists():
                    os.replace(backup_avatar, avatar_destination)
                raise
            print(f"SUCCESS: Abby converted to {len(animations)} animations / {total_frames} frames at shared scale {shared_scale:.4f}")


if __name__ == "__main__":
    main()
