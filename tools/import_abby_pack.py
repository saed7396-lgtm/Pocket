#!/usr/bin/env python3
"""Convert Abby's exported animation panels into Pocket's 200x200 strip format."""
# Frame geometry is detected from alpha occupancy rather than the source canvas size.
from __future__ import annotations
import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE = Path("/tmp/abby-source")
OUT = ROOT / "app/src/main/assets/special_characters/abby"
DRAWABLE = ROOT / "app/src/main/res/drawable-nodpi"
SIZE = 200

def find_member(archives: list[ZipFile], filename: str) -> bytes:
    target = Path(filename).name.lower()
    matches = []
    for archive in archives:
        for name in archive.namelist():
            if not name.endswith("/") and Path(name).name.lower() == target:
                matches.append((archive, name))
    if len(matches) != 1:
        raise ValueError(f"Expected one source file named {filename}, found {len(matches)}")
    return matches[0][0].read(matches[0][1])

def frame_boxes(image: Image.Image) -> list[tuple[int,int,int,int]]:
    rgba = image.convert("RGBA")
    alpha = np.asarray(rgba.getchannel("A"))
    active = (alpha > 20).sum(axis=0) > 0
    segments = []
    start = None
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
    widths = [right-left for left,right in segments]
    typical = float(np.median(widths))
    boxes = []
    for left, right in segments:
        width = right-left
        pieces = max(1, round(width/typical)) if width > typical*1.45 else 1
        for part in range(pieces):
            x0 = round(left + part*width/pieces)
            x1 = round(left + (part+1)*width/pieces)
            local = alpha[:, x0:x1]
            ys, xs = np.where(local > 10)
            if len(xs) == 0:
                continue
            boxes.append((x0+int(xs.min()), int(ys.min()), x0+int(xs.max())+1, int(ys.max())+1))
    return boxes

def make_frame(source: Image.Image, box: tuple[int,int,int,int]) -> Image.Image:
    frame = source.crop(box).convert("RGBA")
    frame.thumbnail((SIZE-16, SIZE-16), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (SIZE,SIZE), (0,0,0,0))
    canvas.alpha_composite(frame, ((SIZE-frame.width)//2, (SIZE-frame.height)//2))
    return canvas

def main() -> None:
    archives = [ZipFile(SOURCE/"abby 1.zip"), ZipFile(SOURCE/"abby 2.zip")]
    for archive in archives:
        bad = archive.testzip()
        if bad:
            raise ValueError(f"ZIP CRC error: {bad}")
    manifest_bytes = find_member(archives, "manifest.json")
    source_manifest = json.loads(manifest_bytes)
    if source_manifest.get("characterId") != "Abby":
        raise ValueError("Unexpected character manifest")
    OUT.mkdir(parents=True, exist_ok=True)
    DRAWABLE.mkdir(parents=True, exist_ok=True)
    animations = {}
    total = 0
    for category, spec in source_manifest["animations"].items():
        source = Image.open(BytesIO(find_member(archives, spec["file"]))).convert("RGBA")
        boxes = frame_boxes(source)
        if not boxes:
            raise ValueError(f"{category}: no frames detected")
        frames = [make_frame(source, box) for box in boxes]
        strip = Image.new("RGBA", (SIZE*len(frames), SIZE), (0,0,0,0))
        for index, frame in enumerate(frames):
            strip.alpha_composite(frame, (index*SIZE, 0))
        filename = category.lower() + ".png"
        strip.save(OUT/filename, format="PNG", optimize=True)
        animations[category] = {
            "file": filename,
            "frame_count": len(frames),
            "fps": float(spec.get("fps", 8)),
            "loop": bool(spec.get("loop", True)),
        }
        total += len(frames)
        print(f"CONVERTED {category}: {len(frames)} frames -> {strip.width}x{strip.height}")
    # Replace the original front-facing walk with the user-supplied side-view cycle.
    walk_source_path = SOURCE/"abby-walk.png"
    if not walk_source_path.exists():
        raise FileNotFoundError("Missing user-supplied Abby side-view walk: abby-walk.png")
    walk_source = Image.open(walk_source_path).convert("RGBA")
    walk_boxes = frame_boxes(walk_source)
    if len(walk_boxes) != 6:
        raise ValueError(f"Expected 6 frames in the new Abby walk strip, detected {len(walk_boxes)}")
    walk_frames = [make_frame(walk_source, box) for box in walk_boxes]
    walk_strip = Image.new("RGBA", (SIZE*len(walk_frames), SIZE), (0,0,0,0))
    for index, frame in enumerate(walk_frames):
        walk_strip.alpha_composite(frame, (index*SIZE, 0))
    walk_strip.save(OUT/"walk.png", format="PNG", optimize=True)
    animations["walk"] = {"file": "walk.png", "frame_count": len(walk_frames), "fps": 10, "loop": True}
    print(f"REPLACED WALK: {len(walk_frames)} side-view frames -> {walk_strip.width}x{walk_strip.height}")

    card = SOURCE/"AbbyCard2.webp"
    with Image.open(card) as image:
        image.convert("RGBA").save(DRAWABLE/"special_abby_avatar.png", format="PNG", optimize=True)
        print(f"UI CARD: {image.width}x{image.height} -> special_abby_avatar.png")
    result = {
        "character_name": "Abby",
        "display_name": "Abby",
        "category": "SpecialCharacter",
        "frame_width": SIZE,
        "frame_height": SIZE,
        "supported_categories": list(animations),
        "animations": animations,
        "personality": {"idle_behavior_weights": source_manifest.get("idleWeights", {})},
        "avatar_source": {"type": "ui_card", "file": "special_abby_avatar.png"},
        "animations_count": len(animations),
        "total_frames": total,
    }
    (OUT/"manifest.json").write_text(json.dumps(result, indent=2, ensure_ascii=False)+"\n", encoding="utf-8")
    if len(animations) != 30:
        raise ValueError(f"Expected 30 animations, converted {len(animations)}")
    if total < 190:
        raise ValueError(f"Unexpectedly low frame total: {total}")
    print(f"SUCCESS: Abby converted to {len(animations)} animations / {total} frames")

if __name__ == "__main__":
    main()
