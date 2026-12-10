# Blue-haired Girl sprite pack

Source archive: `BlueHairedGirl.zip`

## Included runtime animations
- idle: 8 frames
- walk: 10 frames
- run: 8 frames
- jump: 6 frames
- fall: 4 frames
- land: 4 frames
- dance: 8 frames

All runtime strips use transparent RGBA 200x200 cells, matching the special-character pack importer. The original 64x128 sheets are preserved inside the archive under `source-originals/`.

## Source and limitations
The user supplied the original sheets and confirmed they are free to use. The archive preserves all four directional rows from the original sheets. The initial runtime strips use the front-facing row; directional playback is not added by this pack.

Jump, fall, land and dance are conservative motion placeholders assembled from original idle frames using position offsets only. They do not add new limb poses or redraw the character. No non-proportional stretching or body deformation is used. Replace these placeholders with artist-authored poses when a matching source animation becomes available.

Please add the original creator/license credit if a formal attribution source is identified before public distribution.
