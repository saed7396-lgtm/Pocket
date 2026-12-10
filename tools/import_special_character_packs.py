#!/usr/bin/env python3
"""Validate and import every manifest-driven SpecialCharacter sprite pack.

Archives live in docs/art/source-packs/special/*.zip. Each archive must contain
one manifest.json and its referenced PNG strips. The importer validates the
whole pack, expands strips into Android assets, and derives a UI portrait from
the configured frame of the pack's own idle animation.
"""
from __future__ import annotations

import json
from io import BytesIO
from pathlib import Path, PurePosixPath
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ROOT = ROOT / "docs" / "art" / "source-packs" / "special"
ASSET_ROOT = ROOT / "app" / "src" / "main" / "assets" / "special_characters"
DRAWABLE_ROOT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
EXPECTED_CATEGORY = "SpecialCharacter"


def safe_member(prefix: str, filename: str) -> str:
    candidate = PurePosixPath(filename)
    if candidate.is_absolute() or ".." in candidate.parts:
        raise ValueError(f"Unsafe archive path: {filename}")
    return f"{prefix}/{candidate.as_posix()}" if prefix else candidate.as_posix()


def import_archive(archive_path: Path, seen_ids: set[str]) -> int:
    with ZipFile(archive_path) as archive:
        corrupt = archive.testzip()
        if corrupt:
            raise ValueError(f"{archive_path.name}: ZIP CRC failure in {corrupt}")

        manifests = [
            name for name in archive.namelist()
            if name.rstrip("/").endswith("/manifest.json") or name == "manifest.json"
        ]
        if not manifests:
            print(f"SKIPPED source-only archive (no manifest): {archive_path.name}")
            return 0
        if len(manifests) != 1:
            raise ValueError(f"{archive_path.name}: expected at most one manifest.json, found {len(manifests)}")

        manifest_path = manifests[0]
        prefix = manifest_path.rsplit("/", 1)[0] if "/" in manifest_path else ""
        manifest = json.loads(archive.read(manifest_path).decode("utf-8"))
        character_id = str(manifest.get("character_name", "")).strip()
        if not character_id or not character_id.replace("_", "").isalnum():
            raise ValueError(f"{archive_path.name}: invalid character_name {character_id!r}")
        if character_id.lower() in seen_ids:
            raise ValueError(f"Duplicate special character ID: {character_id}")
        seen_ids.add(character_id.lower())
        if manifest.get("category") != EXPECTED_CATEGORY:
            raise ValueError(f"{character_id}: category must be {EXPECTED_CATEGORY}")

        frame_width = int(manifest.get("frame_width", 0))
        frame_height = int(manifest.get("frame_height", 0))
        if (frame_width, frame_height) != (200, 200):
            raise ValueError(f"{character_id}: expected 200x200 frames, got {frame_width}x{frame_height}")

        animations = manifest.get("animations")
        supported = manifest.get("supported_categories")
        if not isinstance(animations, dict) or not animations:
            raise ValueError(f"{character_id}: animations must be a non-empty object")
        if not isinstance(supported, list) or set(supported) != set(animations):
            raise ValueError(f"{character_id}: supported_categories must exactly match animation keys")
        if "idle" not in animations:
            raise ValueError(f"{character_id}: an idle animation is required")

        avatar_spec = manifest.get("avatar_source") or {}
        if not isinstance(avatar_spec, dict):
            raise ValueError(f"{character_id}: avatar_source must be an object")
        avatar_category = str(avatar_spec.get("animation", "idle"))
        avatar_frame = int(avatar_spec.get("frame", 0))
        if avatar_category not in animations:
            raise ValueError(f"{character_id}: avatar animation {avatar_category!r} does not exist")

        output_dir = ASSET_ROOT / character_id.lower()
        output_dir.mkdir(parents=True, exist_ok=True)
        avatar_image = None
        for category, spec in animations.items():
            if not isinstance(spec, dict):
                raise ValueError(f"{character_id}/{category}: animation entry must be an object")
            filename = str(spec.get("file", ""))
            if not filename.lower().endswith(".png"):
                raise ValueError(f"{character_id}/{category}: expected a PNG filename")
            member = safe_member(prefix, filename)
            if member not in archive.namelist():
                raise FileNotFoundError(f"{character_id}/{category}: missing {member}")

            count = int(spec.get("frame_count", 0))
            width = int(spec.get("frame_width", frame_width))
            height = int(spec.get("frame_height", frame_height))
            fps = float(spec.get("fps", 0))
            loop = spec.get("loop")
            if count <= 0 or width != 200 or height != 200 or fps <= 0 or not isinstance(loop, bool):
                raise ValueError(f"{character_id}/{category}: invalid frame_count/frame size/FPS/loop metadata")

            data = archive.read(member)
            with Image.open(BytesIO(data)) as image:
                if image.format != "PNG":
                    raise ValueError(f"{member}: expected a PNG")
                expected_size = (count * width, height)
                if image.size != expected_size:
                    raise ValueError(f"{member}: expected {expected_size}, got {image.size}")
                image.load()
                # Some optimized source packs use indexed-color PNGs with a
                # transparency table. Normalize them to RGBA at import time so
                # Android receives the same transparent artwork in a consistent
                # format without requiring larger source archives.
                rgba_image = image.convert("RGBA")
                if rgba_image.getchannel("A").getextrema()[0] != 0:
                    raise ValueError(f"{member}: expected transparent sprite pixels")
                normalized = BytesIO()
                rgba_image.save(normalized, format="PNG", optimize=True)
                data = normalized.getvalue()
                if category == avatar_category:
                    if not 0 <= avatar_frame < count:
                        raise ValueError(f"{character_id}: avatar frame {avatar_frame} is outside {category}")
                    left = avatar_frame * width
                    avatar_image = rgba_image.crop((left, 0, left + width, height)).copy()

            destination = output_dir / filename
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(data)
            print(f"IMPORTED {character_id}/{category}: {count} frames at {fps:g} FPS, loop={loop}")

        if avatar_image is None:
            raise ValueError(f"{character_id}: could not derive portrait from {avatar_category}[{avatar_frame}]")
        manifest["avatar_source"] = {"animation": avatar_category, "frame": avatar_frame}
        manifest["animations_count"] = len(animations)
        manifest["total_frames"] = sum(int(spec["frame_count"]) for spec in animations.values())
        (output_dir / "manifest.json").write_text(
            json.dumps(manifest, indent=2, ensure_ascii=False) + "\n",
            encoding="utf-8",
        )
        drawable_name = f"special_{character_id.lower()}_avatar.png"
        avatar_path = DRAWABLE_ROOT / drawable_name
        DRAWABLE_ROOT.mkdir(parents=True, exist_ok=True)
        avatar_image.save(avatar_path, format="PNG", optimize=True)
        print(f"AVATAR {avatar_path.relative_to(ROOT)} derived from {avatar_category}[{avatar_frame}]")
        print(f"SUCCESS: imported {len(animations)} animation categories for {character_id}")
        return 1


def main() -> None:
    archives = sorted(SOURCE_ROOT.glob("*.zip"))
    if not archives:
        raise FileNotFoundError(f"No special character source packs found in {SOURCE_ROOT}")
    seen_ids: set[str] = set()
    imported = 0
    for archive_path in archives:
        imported += import_archive(archive_path, seen_ids)
    print(f"SUCCESS: imported {imported} special character pack(s)")


if __name__ == "__main__":
    main()
