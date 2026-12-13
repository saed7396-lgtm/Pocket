#!/usr/bin/env python3
"""Validate and atomically import manifest-driven SpecialCharacter sprite packs."""
from __future__ import annotations

import json
import math
import os
import re
import shutil
import sys
import tempfile
from io import BytesIO
from pathlib import Path, PurePosixPath
from zipfile import ZipFile

try:
    from PIL import Image
except ImportError as exc:
    raise SystemExit("Python 3 with Pillow is required. Install it with: python -m pip install Pillow") from exc

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ROOT = ROOT / "docs" / "art" / "source-packs" / "special"
ASSET_ROOT = ROOT / "app" / "src" / "main" / "assets" / "special_characters"
DRAWABLE_ROOT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
ID_PATTERN = re.compile(r"^[a-z0-9_]+$")
sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_chatgpt_cloud_pack import generate_pack as generate_chatgpt_cloud_pack


def safe_member(prefix: str, filename: str) -> str:
    normalized = filename.replace("\\", "/")
    candidate = PurePosixPath(normalized)
    if candidate.is_absolute() or any(part in ("", ".", "..") for part in candidate.parts):
        raise ValueError(f"Unsafe archive path: {filename}")
    return f"{prefix}/{candidate.as_posix()}" if prefix else candidate.as_posix()


def validate_strip(data: bytes, label: str, count: int, width: int, height: int) -> bytes:
    if count <= 0 or width <= 0 or height <= 0:
        raise ValueError(f"{label}: frame count and dimensions must be positive")
    with Image.open(BytesIO(data)) as image:
        if image.format != "PNG":
            raise ValueError(f"{label}: expected PNG, got {image.format}")
        image.load()
        expected = (count * width, height)
        if image.size != expected:
            raise ValueError(f"{label}: expected {expected}, got {image.size}")
        rgba = image.convert("RGBA")
        alpha = rgba.getchannel("A")
        minimum, maximum = alpha.getextrema()
        if minimum != 0 or maximum == 0:
            raise ValueError(f"{label}: transparent background and visible character pixels are required")
        clearance = min(width, height)
        for index in range(count):
            bounds = alpha.crop((index * width, 0, (index + 1) * width, height)).getbbox()
            if bounds is None:
                raise ValueError(f"{label}: frame {index} is empty")
            clearance = min(clearance, bounds[0], bounds[1], width - bounds[2], height - bounds[3])
        if clearance <= 1:
            print(f"WARNING {label}: {clearance}px edge clearance")
        output = BytesIO()
        rgba.save(output, format="PNG", optimize=True)
        return output.getvalue()


def read_manifest(archive: ZipFile, archive_name: str) -> tuple[str, dict]:
    manifests = [name for name in archive.namelist()
                 if name == "manifest.json" or name.rstrip("/").endswith("/manifest.json")]
    if not manifests:
        raise LookupError(f"{archive_name}: no manifest")
    if len(manifests) != 1:
        raise ValueError(f"{archive_name}: expected one manifest.json, found {len(manifests)}")
    path = manifests[0]
    return (path.rsplit("/", 1)[0] if "/" in path else "", json.loads(archive.read(path)))


def build_pack(archive_path: Path, stage_root: Path, seen_ids: set[str]) -> dict | None:
    with ZipFile(archive_path) as archive:
        corrupt = archive.testzip()
        if corrupt:
            raise ValueError(f"{archive_path.name}: ZIP CRC failure in {corrupt}")
        try:
            prefix, manifest = read_manifest(archive, archive_path.name)
        except LookupError:
            print(f"SKIPPED source-only archive: {archive_path.name}")
            return None
        character_id = str(manifest.get("character_name", "")).strip()
        if not ID_PATTERN.fullmatch(character_id):
            raise ValueError(f"{archive_path.name}: invalid character_name {character_id!r}")
        normalized_id = character_id.lower()
        if normalized_id in seen_ids:
            raise ValueError(f"Duplicate special character ID: {character_id}")
        if manifest.get("category") != "SpecialCharacter":
            raise ValueError(f"{character_id}: category must be SpecialCharacter")
        display_name = manifest.get("display_name", character_id)
        if not isinstance(display_name, str) or not display_name.strip():
            raise ValueError(f"{character_id}: display_name must be a non-empty string")
        frame_width = int(manifest.get("frame_width", 0))
        frame_height = int(manifest.get("frame_height", 0))
        if (frame_width, frame_height) != (200, 200):
            raise ValueError(f"{character_id}: expected 200x200 frames, got {frame_width}x{frame_height}")
        animations = manifest.get("animations")
        supported = manifest.get("supported_categories")
        if not isinstance(animations, dict) or not animations or not isinstance(supported, list):
            raise ValueError(f"{character_id}: animations and supported_categories must be valid")
        if not all(isinstance(category, str) and re.fullmatch(r"[a-z0-9_]+", category) for category in animations):
            raise ValueError(f"{character_id}: animation categories must use lowercase letters, digits, and underscores")
        if not all(isinstance(category, str) for category in supported):
            raise ValueError(f"{character_id}: supported_categories entries must be strings")
        if len(supported) != len(animations) or set(supported) != set(animations) or "idle" not in animations:
            raise ValueError(f"{character_id}: supported categories must match animations and include idle")

        personality = manifest.get("personality", {})
        if not isinstance(personality, dict):
            raise ValueError(f"{character_id}: personality must be an object")
        idle_weights = personality.get("idle_behavior_weights", {})
        if not isinstance(idle_weights, dict):
            raise ValueError(f"{character_id}: idle_behavior_weights must be an object")
        for category, weight in idle_weights.items():
            if isinstance(weight, bool) or not isinstance(weight, (int, float)) or not math.isfinite(weight) or weight <= 0:
                raise ValueError(f"{character_id}: invalid idle behavior weight for {category!r}")
            if category not in animations:
                print(f"WARNING {character_id}: ignoring idle weight for missing category {category!r}")

        music_style = manifest.get("music_performance_style", "playful")
        if not isinstance(music_style, str) or music_style.lower() not in {"calm", "playful", "energetic"}:
            raise ValueError(f"{character_id}: unsupported music_performance_style {music_style!r}")
        music_order = manifest.get("music_animation_order", [])
        if not isinstance(music_order, list) or any(not isinstance(item, str) or not item.strip() for item in music_order):
            raise ValueError(f"{character_id}: music_animation_order must contain non-empty strings")
        for item in music_order:
            if item not in animations:
                print(f"WARNING {character_id}: ignoring music order entry for missing category {item!r}")
        music_roles = manifest.get("music_animation_roles", {})
        if not isinstance(music_roles, dict):
            raise ValueError(f"{character_id}: music_animation_roles must be an object")
        for category, role in music_roles.items():
            if not isinstance(role, str) or role.upper() not in {"GROOVE", "ACCENT", "PLAYFUL"}:
                raise ValueError(f"{character_id}: invalid music animation role for {category!r}")
            if category not in animations:
                print(f"WARNING {character_id}: ignoring music role for missing category {category!r}")

        behaviors = manifest.get("behaviors", {})
        if not isinstance(behaviors, dict):
            raise ValueError(f"{character_id}: behaviors must be an object")
        if "autonomous_high_jump" in behaviors and not isinstance(behaviors["autonomous_high_jump"], bool):
            raise ValueError(f"{character_id}: autonomous_high_jump must be a boolean")

        # Sonic source pack has two mislabeled strips. Preserve the original ZIP,
        # but map the actual climbing sequence to climb and the startled sequence
        # to surprise in the generated runtime manifest.
        # These two packs have an authored autonomous high-jump behavior. It is
        # runtime behavior metadata, not an animation category or sprite strip.
        if normalized_id in {"sonic", "red_bouncer"}:
            behaviors["autonomous_high_jump"] = True
        if behaviors:
            manifest["behaviors"] = behaviors
        if normalized_id == "sonic":
            animations["climb"]["file"] = "angry.png"
            animations["surprise"]["file"] = "climb.png"
            # Eight surprise frames at 6 FPS give a brisk 1.33s reaction,
            # instead of the sluggish 2s produced by the source pack's 4 FPS.
            animations["surprise"]["fps"] = 6

        avatar_spec = manifest.get("avatar_source") or {}
        if not isinstance(avatar_spec, dict):
            raise ValueError(f"{character_id}: avatar_source must be an object")
        avatar_type = avatar_spec.get("type", "animation")
        avatar_category = str(avatar_spec.get("animation", "idle"))
        avatar_frame = int(avatar_spec.get("frame", 0))
        staged_dir = stage_root / normalized_id
        staged_dir.mkdir(parents=True, exist_ok=True)
        avatar_image = None
        total_frames = 0

        for category, spec in animations.items():
            if not isinstance(spec, dict):
                raise ValueError(f"{character_id}/{category}: animation entry must be an object")
            filename = str(spec.get("file", ""))
            if not filename.lower().endswith(".png") or filename != PurePosixPath(filename).name:
                raise ValueError(f"{character_id}/{category}: expected a plain PNG filename")
            member = safe_member(prefix, filename)
            if member not in archive.namelist():
                raise FileNotFoundError(f"{character_id}/{category}: missing {member}")
            count = int(spec.get("frame_count", 0))
            width = int(spec.get("frame_width", frame_width))
            height = int(spec.get("frame_height", frame_height))
            fps = float(spec.get("fps", 0))
            loop = spec.get("loop")
            if count <= 0 or width != frame_width or height != frame_height or not math.isfinite(fps) or fps <= 0 or not isinstance(loop, bool):
                raise ValueError(f"{character_id}/{category}: invalid frame count, size, FPS, or loop flag")
            normalized = validate_strip(archive.read(member), member, count, width, height)
            (staged_dir / filename).write_bytes(normalized)
            total_frames += count
            if category == avatar_category and avatar_type != "ui_card":
                if not 0 <= avatar_frame < count:
                    raise ValueError(f"{character_id}: avatar frame {avatar_frame} is outside {category}")
                with Image.open(BytesIO(normalized)) as image:
                    avatar_image = image.crop((avatar_frame * width, 0, (avatar_frame + 1) * width, height)).copy()
            print(f"VALIDATED {character_id}/{category}: {count} frames at {fps:g} FPS")

        if avatar_type == "ui_card":
            avatar_file = str(avatar_spec.get("file", ""))
            member = safe_member(prefix, avatar_file)
            if member not in archive.namelist():
                raise FileNotFoundError(f"{character_id}: missing UI card {member}")
            with Image.open(BytesIO(archive.read(member))) as image:
                image.load()
                avatar_image = image.convert("RGBA").copy()
        elif avatar_type != "animation":
            raise ValueError(f"{character_id}: unsupported avatar_source type {avatar_type!r}")
        if avatar_image is None or avatar_image.getchannel("A").getbbox() is None:
            raise ValueError(f"{character_id}: avatar contains no visible pixels")

        manifest["supported_categories"] = list(animations)
        manifest["animations_count"] = len(animations)
        manifest["total_frames"] = total_frames
        if normalized_id == "forest_fairy":
            # The source pack's old 197-frame target is not present in its 30
            # actual strips. Record the verified total instead of carrying a
            # misleading target that suggests three unprovided frames exist.
            manifest["requested_total_frames"] = total_frames
            manifest["frame_count_discrepancy_note"] = (
                f"The earlier 197-frame target was not met: the 30 validated "
                f"animation strips contain {total_frames} frames. The manifest "
                "records the verified total and does not invent missing frames."
            )
        manifest["avatar_source"] = (
            {"type": "ui_card", "file": str(avatar_spec["file"])}
            if avatar_type == "ui_card"
            else {"type": "animation", "animation": avatar_category, "frame": avatar_frame}
        )
        (staged_dir / "manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        avatar_name = f"special_{normalized_id}_avatar.png"
        staged_avatar = stage_root / avatar_name
        avatar_image.save(staged_avatar, format="PNG", optimize=True)
        seen_ids.add(normalized_id)
        print(f"VALIDATED {character_id}: {len(animations)} categories / {total_frames} frames")
        return {"id": normalized_id, "staged_dir": staged_dir, "staged_avatar": staged_avatar, "avatar_name": avatar_name}


def install_packs(packs: list[dict], backup_root: Path) -> None:
    installed = []
    try:
        for pack in packs:
            destination = ASSET_ROOT / pack["id"]
            avatar = DRAWABLE_ROOT / pack["avatar_name"]
            backup_dir = backup_root / f"{pack['id']}.assets"
            backup_avatar = backup_root / pack["avatar_name"]
            destination_installed = False
            avatar_installed = False
            try:
                # Keep backup and install operations in one transaction. Track
                # which paths contain new files so originals are never deleted
                # when a backup move itself fails.
                if destination.exists():
                    os.replace(destination, backup_dir)
                if avatar.exists():
                    os.replace(avatar, backup_avatar)
                os.replace(pack["staged_dir"], destination)
                destination_installed = True
                os.replace(pack["staged_avatar"], avatar)
                avatar_installed = True
            except Exception:
                if destination_installed and destination.exists():
                    shutil.rmtree(destination)
                if avatar_installed and avatar.exists():
                    avatar.unlink()
                if backup_dir.exists():
                    os.replace(backup_dir, destination)
                if backup_avatar.exists():
                    os.replace(backup_avatar, avatar)
                raise
            installed.append((destination, avatar, backup_dir, backup_avatar))
    except Exception:
        for destination, avatar, backup_dir, backup_avatar in reversed(installed):
            if destination.exists():
                shutil.rmtree(destination)
            if avatar.exists():
                avatar.unlink()
            if backup_dir.exists():
                os.replace(backup_dir, destination)
            if backup_avatar.exists():
                os.replace(backup_avatar, avatar)
        raise


def main() -> None:
    # The mascot source archive is reproducibly generated from its checked-in art script.
    generate_chatgpt_cloud_pack()
    archives = sorted(SOURCE_ROOT.glob("*.zip"))
    if not archives:
        raise FileNotFoundError(f"No special character source packs found in {SOURCE_ROOT}")
    ASSET_ROOT.parent.mkdir(parents=True, exist_ok=True)
    DRAWABLE_ROOT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="pocket-special-import-", dir=ASSET_ROOT.parent) as temporary:
        stage_root = Path(temporary) / "stage"
        backup_root = Path(temporary) / "backup"
        stage_root.mkdir()
        backup_root.mkdir()
        seen_ids: set[str] = set()
        packs = []
        for archive_path in archives:
            pack = build_pack(archive_path, stage_root, seen_ids)
            if pack is not None:
                packs.append(pack)
        if not packs:
            raise ValueError("No manifest-driven special-character packs were imported")
        install_packs(packs, backup_root)
    print(f"SUCCESS: imported {len(packs)} complete special-character pack(s)")


if __name__ == "__main__":
    main()
