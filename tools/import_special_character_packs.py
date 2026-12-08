#!/usr/bin/env python3
"""Validate and import manifest-driven SpecialCharacter sprite packs.

The legacy seven-animation importer remains separate and unchanged. Special packs
are expanded into app assets at build time, with a preview cropped from a frame
of the character's own idle animation.
"""
from __future__ import annotations

import json
from io import BytesIO
from pathlib import Path, PurePosixPath
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ARCHIVE = ROOT / "docs" / "art" / "source-packs" / "special" / "ReincarnatedWolf.zip"
ASSET_ROOT = ROOT / "app" / "src" / "main" / "assets" / "special_characters"
DRAWABLE_ROOT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
EXPECTED_ID = "ReincarnatedWolf"
EXPECTED_CATEGORY = "SpecialCharacter"


def safe_member(prefix: str, filename: str) -> str:
    candidate = PurePosixPath(filename)
    if candidate.is_absolute() or ".." in candidate.parts:
        raise ValueError(f"Unsafe archive path: {filename}")
    return f"{prefix}/{candidate.as_posix()}"


def main() -> None:
    if not ARCHIVE.is_file():
        raise FileNotFoundError(f"Missing special character archive: {ARCHIVE}")

    with ZipFile(ARCHIVE) as archive:
        corrupt = archive.testzip()
        if corrupt:
            raise ValueError(f"ZIP CRC failure in {corrupt}")

        manifests = [
            name for name in archive.namelist()
            if name.rstrip("/").endswith("/manifest.json")
        ]
        if len(manifests) != 1:
            raise ValueError(f"Expected exactly one manifest.json, found {len(manifests)}")

        manifest_path = manifests[0]
        prefix = manifest_path.rsplit("/", 1)[0]
        manifest = json.loads(archive.read(manifest_path).decode("utf-8"))

        character_id = manifest.get("character_name")
        if character_id != EXPECTED_ID:
            raise ValueError(f"Expected character_name={EXPECTED_ID}, got {character_id!r}")
        if manifest.get("category") != EXPECTED_CATEGORY:
            raise ValueError(f"Expected category={EXPECTED_CATEGORY}")

        frame_width = int(manifest.get("frame_width", 0))
        frame_height = int(manifest.get("frame_height", 0))
        if (frame_width, frame_height) != (200, 200):
            raise ValueError(f"Expected 200x200 frames, got {frame_width}x{frame_height}")

        animations = manifest.get("animations")
        supported = manifest.get("supported_categories")
        if not isinstance(animations, dict) or not animations:
            raise ValueError("Manifest animations must be a non-empty object")
        if not isinstance(supported, list) or set(supported) != set(animations):
            raise ValueError("supported_categories must exactly match the animation keys")

        output_dir = ASSET_ROOT / character_id.lower()
        output_dir.mkdir(parents=True, exist_ok=True)
        imported = 0
        avatar_image = None

        avatar_spec = manifest.get("avatar_source", {})
        avatar_category = avatar_spec.get("animation", "idle")
        avatar_frame = int(avatar_spec.get("frame", 0))
        if avatar_category not in animations:
            avatar_category = "idle"
            avatar_frame = 0

        for category, spec in animations.items():
            if not isinstance(spec, dict):
                raise ValueError(f"{category}: animation entry must be an object")
            filename = str(spec.get("file", ""))
            if not filename.lower().endswith(".png"):
                raise ValueError(f"{category}: expected a PNG filename")
            member = safe_member(prefix, filename)
            if member not in archive.namelist():
                raise FileNotFoundError(f"{category}: missing {member}")

            count = int(spec.get("frame_count", 0))
            width = int(spec.get("frame_width", frame_width))
            height = int(spec.get("frame_height", frame_height))
            fps = float(spec.get("fps", 0))
            loop = spec.get("loop")
            if count <= 0 or width != 200 or height != 200 or fps <= 0 or not isinstance(loop, bool):
                raise ValueError(f"{category}: invalid frame_count/frame size/FPS/loop metadata")

            data = archive.read(member)
            with Image.open(BytesIO(data)) as image:
                if image.format != "PNG":
                    raise ValueError(f"{member}: not a PNG")
                if image.mode != "RGBA":
                    raise ValueError(f"{member}: expected RGBA, got {image.mode}")
                expected_size = (count * width, height)
                if image.size != expected_size:
                    raise ValueError(f"{member}: expected {expected_size}, got {image.size}")
                image.load()
                if category == avatar_category:
                    if not 0 <= avatar_frame < count:
                        raise ValueError(f"Avatar frame {avatar_frame} is outside {category}")
                    left = avatar_frame * width
                    avatar_image = image.crop((left, 0, left + width, height)).copy()

            destination = output_dir / filename
            destination.parent.mkdir(parents=True, exist_ok=True)
            destination.write_bytes(data)
            print(f"IMPORTED {category}: {count} frames at {fps:g} FPS, loop={loop}")
            imported += 1

        if imported != len(supported):
            raise ValueError(f"Imported {imported} of {len(supported)} declared animations")

        manifest["avatar_source"] = {"animation": avatar_category, "frame": avatar_frame}
        manifest["animations_count"] = imported
        (output_dir / "manifest.json").write_text(
            json.dumps(manifest, indent=2, ensure_ascii=False) + "\n",
            encoding="utf-8",
        )

        if avatar_image is None:
            raise ValueError("Could not derive avatar from the selected animation frame")
        DRAWABLE_ROOT.mkdir(parents=True, exist_ok=True)
        avatar_path = DRAWABLE_ROOT / "special_reincarnatedwolf_avatar.png"
        avatar_image.save(avatar_path, format="PNG", optimize=True)
        print(f"AVATAR {avatar_path.relative_to(ROOT)} derived from {avatar_category}[{avatar_frame}]")
        print(f"SUCCESS: imported {imported} special animation categories for {character_id}")


if __name__ == "__main__":
    main()
