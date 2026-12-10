# Sonic source pack

This folder preserves the two original source archives supplied for Sonic and a reproducibly generated, app-ready pack.

## Source archives

- `red_hedgehog.zip`: core movement and expression artwork.
- `red_hedgehog2.zip`: additional expressions, interactions and special actions.

Both originals passed ZIP CRC validation. All inspected PNGs are RGBA with transparency. The original archives are retained unchanged.

## Generated app-ready pack

- `sonic.zip`: validated manifest-driven pack used by Pocket Familiar's special-character importer.
- The imported Sonic manifest, all 30 runtime animation strips, and `special_sonic_avatar.png` are committed in the Android source tree, not generated only during CI.
- Character ID: `sonic`
- Display name: `Sonic`
- Category: `SpecialCharacter`
- Animation categories: 30
- Frames: 8 per category, 240 total
- Frame canvas: 200x200 RGBA
- UI avatar: derived from the first frame of Sonic's own idle animation.

All 30 source sheets were visually inspected using the generated contact sheets. Each sheet contains eight horizontally ordered poses. The build script splits those poses, preserves alpha, applies a consistent per-animation scale, and centers them on transparent 200x200 canvases. It does not redraw the character or modify the two original archives.

## Reproducible conversion

Run:

```bash
python3 -m pip install Pillow
python3 tools/build_sonic_pack.py
python3 tools/import_special_character_packs.py
```

The script writes `sonic.zip` in this folder. The GitHub Actions workflow `.github/workflows/build-sonic-pack.yml` runs the same conversion and importer validation, then commits the generated pack to `pocket-development`.

## Import behavior

The importer skips source-only ZIPs that do not contain a manifest, while continuing to validate manifest-driven packs. This allows the original artwork archives and the generated app-ready pack to coexist in this folder without breaking Android validation.

## Verification status

- [x] Original archive CRC checks
- [x] Visual contact sheets generated and inspected
- [x] 30 animation categories converted to eight 200x200 frames each
- [x] Manifest generated and pack CRC validated
- [x] Special-character importer accepted Sonic and generated the UI avatar
- [ ] Full Android build and app runtime verification
