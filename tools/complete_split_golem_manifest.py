#!/usr/bin/env python3
"""Convert Split Golem's 100-frame source map into the canonical runtime manifest."""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "docs" / "art" / "manifests" / "split_golem.json"
SOURCE_ORDER = ("idle", "walk", "run", "jump_land", "special", "happy", "sleep")
# Exact values from PetRegistry.splitGolem(), in milliseconds per frame.
RUNTIME = {
    "idle": (110, True),
    "walk": (90, True),
    "run": (75, True),
    "jump_land": (90, False),
    "special": (85, False),
    "happy": (110, False),
    "sleep": (180, True),
}


def complete_manifest(path: Path = MANIFEST) -> dict:
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("character_id") != "split_golem":
        raise ValueError("Expected Split Golem source manifest")
    frame_size = data.get("frame_size", {})
    if (frame_size.get("width"), frame_size.get("height")) != (200, 200):
        raise ValueError("Split Golem source frames must be 200x200")
    source_animations = data.get("animations")
    if not isinstance(source_animations, list) or len(source_animations) != len(SOURCE_ORDER):
        raise ValueError("Split Golem source manifest must contain exactly seven animation maps")

    runtime_animations = {}
    total = 0
    expected_global_start = 1
    for source, expected_name in zip(source_animations, SOURCE_ORDER, strict=True):
        name = source.get("id")
        if name != expected_name:
            raise ValueError(f"Expected animation {expected_name}, got {name!r}")
        duration, loop = RUNTIME[name]
        count = int(source["frame_count"])
        start, end = int(source["global_frame_start"]), int(source["global_frame_end"])
        if start != expected_global_start or end - start + 1 != count:
            raise ValueError(f"{name}: invalid or non-contiguous global frame range")
        sequence = source.get("frame_sequence")
        if not isinstance(sequence, list) or len(sequence) != count:
            raise ValueError(f"{name}: frame_sequence must map all {count} frames")
        columns = int(source["source_grid"]["columns"])
        rows = int(source["source_grid"]["rows"])
        if columns * rows != count:
            raise ValueError(f"{name}: source grid does not contain exactly {count} cells")
        for index, frame in enumerate(sequence):
            cell = frame["source_cell"]
            expected_cell = {"column": index % columns, "row": index // columns}
            if frame.get("local_index") != index or frame.get("global_index") != start + index:
                raise ValueError(f"{name}: incorrect frame index at local frame {index}")
            if cell != expected_cell or frame.get("runtime_x") != index * 200:
                raise ValueError(f"{name}: incorrect source-cell/runtime mapping at frame {index}")

        runtime_animations[name] = {
            "file": source["runtime_strip"],
            "source_sheet": source["source_sheet"],
            "frame_count": count,
            "frame_width": 200,
            "frame_height": 200,
            "frame_duration_ms": duration,
            "fps": round(1000 / duration, 4),
            "loop": loop,
            "frame_order": "source_grid_row_major",
            "global_frame_start": start,
            "global_frame_end": end,
            "source_grid": source["source_grid"],
            "frame_sequence": sequence,
        }
        total += count
        expected_global_start = end + 1

    if total != 100 or set(runtime_animations) != set(RUNTIME):
        raise ValueError(f"Expected exactly 100 frames in seven animations, got {total}")

    # Keep the complete source audit trail while exposing a runtime-friendly map.
    data["source_animations"] = source_animations
    data["animations"] = runtime_animations
    data["animation_count"] = len(runtime_animations)
    data["total_frames"] = total
    data["frame_dimensions"] = {"width": 200, "height": 200}
    # Portrait is generated from the actual portrait.png in the source ZIP.
    data["avatar_source"] = {
        "type": "drawable",
        "file": "split_golem_preview.png",
    }
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return data


if __name__ == "__main__":
    result = complete_manifest()
    print(f"SUCCESS: Split Golem manifest maps {result['total_frames']} frames across {result['animation_count']} exact animations.")
