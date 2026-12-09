# Sonic source pack

This folder preserves the two original source archives supplied for the Sonic character.

## Source archives

- `red_hedgehog.zip`: core movement and expression artwork.
- `red_hedgehog2.zip`: additional expressions, interactions and special actions.

Both archives passed ZIP CRC validation. All inspected PNG files are RGBA with transparency.

## Inspection findings

See [SONIC_INSPECTION.md](SONIC_INSPECTION.md) for the complete file inventory and measured image dimensions.

The current Pocket Familiar importer requires each animation to be a horizontal strip of equally sized 200x200 RGBA frames. The source material is mixed:

- `idle.png`, `idle_variation.png`, `run.png`, and `walk.png` are 1600x200 strips, eight 200x200 frames each.
- `portrait.png` is already 200x200 RGBA and can be used as the UI portrait source.
- The remaining 26 animation images have larger, irregular dimensions and are not yet in the importer's 200x200 strip format.

## Import status

The original ZIPs are intentionally preserved unchanged. They are source artwork, not yet a ready-to-import character pack. Do not assign guessed frame counts or blindly resize these sheets: their frame layout and boundaries must be verified first.

The app importer now skips source-only ZIPs that do not contain a manifest, while continuing to validate any manifest-driven pack normally. This allows the original archives to remain in this folder without breaking Android validation.

## Next conversion requirements

1. Verify the frame layout of each larger source sheet.
2. Split each animation into individual frames, preserving order and transparency.
3. Normalize frames to the app's 200x200 canvas without cropping the character.
4. Create a single Sonic pack archive with a manifest covering the supported animation categories.
5. Derive the UI avatar from the supplied portrait or a verified idle frame, then run the importer and Android validation.

No manifest is included yet because the majority of the source animation sheets do not match the importer's required strip dimensions.
