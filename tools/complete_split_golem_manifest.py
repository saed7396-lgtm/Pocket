#!/usr/bin/env python3
"""Complete Split Golem's canonical manifest with exact runtime playback metadata."""
from __future__ import annotations
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "docs" / "art" / "manifests" / "split_golem.json"
RUNTIME = {
    "idle": (110, True), "walk": (90, True), "run": (75, True),
    "jump_land": (90, False), "special": (85, False),
    "happy": (110, False), "sleep": (180, True),
}

def complete_manifest(path: Path = MANIFEST) -> dict:
    data = json.loads(path.read_text(encoding="utf-8"))
    source_animations = data.get("animations")
    if not isinstance(source_animations, list) or len(source_animations) != 7:
        raise ValueError("Split Golem source manifest must contain exactly seven animation maps")
    animations = {}
    total = 0
    expected_global_start = 1
    for source in source_animations:
        name = source["id"]
        if name not in RUNTIME:
            raise ValueError(f"Unknown Split Golem animation: {name}")
        duration, loop = RUNTIME[name]
        count = int(source["frame_count"])
        if int(source["global_frame_start"]) != expected_global_start:
            raise ValueError(f"{name}: non-contiguous global frame range")
        if int(source["global_frame_end"]) - int(source["global_frame_start"]) + 1 != count:
            raise ValueError(f"{name}: global frame range does not match frame_count")
        if len(source.get("frame_sequence", [])) != count:
            raise ValueError(f"{name}: source-cell map does not contain exactly {count} frames")
        animations[name] = {
            "file": source["runtime_strip"], "source_sheet": source["source_sheet"],
            "frame_count": count, "frame_width": 200, "frame_height": 200,
            "frame_duration_ms": duration, "fps": round(1000 / duration, 4),
            "loop": loop, "frame_order": "source_grid_row_major",
            "global_frame_start": source["global_frame_start"],
            "global_frame_end": source["global_frame_end"],
            "source_grid": source["source_grid"], "frame_sequence": source["frame_sequence"],
        }
        total += count
        expected_global_start += count
    if total != 100 or set(animations) != set(RUNTIME):
        raise ValueError(f"Split Golem must map exactly 100 frames in seven animations, got {total}")
    data["source_animations"] = source_animations
    data["animations"] = animations
    data["animation_count"] = len(animations)
    data["total_frames"] = total
    data["frame_dimensions"] = {"width": 200, "height": 200}
    data["avatar_source"] = {
        "type": "supplied_portrait", "source_file": data["portrait"]["source_file"],
        "file": data["portrait"]["runtime_file"], "width": 200, "height": 200,
    }
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    return data

if __name__ == "__main__":
    result = complete_manifest()
    print(f"SUCCESS: Split Golem manifest has {result['total_frames']} mapped frames, exact runtime timing, and loop flags.")
