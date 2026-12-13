# Red Bouncer HD runtime pack

Red Bouncer now uses the HD sprite pack supplied for Pocket Familiar.

- Character ID: `red_bouncer`
- Animation states: 12
- Authored frames: 462
- Frame cell: 256 × 256 px
- Playback: 24 FPS
- Atlas layout: 8 columns per sheet
- UI portrait: 512 × 512 px, derived from the supplied avatar

## Animation inventory

| State | Frames | Atlas |
|---|---:|---:|
| Idle | 48 | 8 × 6 |
| Bounce | 24 | 8 × 3 |
| Throw | 32 | 8 × 4 |
| Hit | 20 | 8 × 3 |
| Hit + bounce | 56 | 8 × 7 |
| Fall | 28 | 8 × 4 |
| Fall + hit + bounce | 72 | 8 × 9 |
| Roll | 36 | 8 × 5 |
| Sleep | 60 | 8 × 8 |
| Happy | 36 | 8 × 5 |
| Surprised | 20 | 8 × 3 |
| Interaction | 30 | 8 × 4 |

The runtime atlases and manifest are checked into `app/src/main/assets/special_characters/red_bouncer/`. They use alpha-preserving WebP encoding to reduce APK size while retaining the original 256 px cells. The original source ZIP remains on the user's desktop; the obsolete 200 px Red Bouncer archive has been removed from this source-pack directory so the special-character importer cannot overwrite the HD runtime pack with stale art.

The runtime manifest is mirrored to `docs/art/manifests/red_bouncer.json`. `tools/export_character_manifests.py` validates atlas dimensions, declared frame counts, and the total of 462 frames during Android validation.

Touch routing uses the dedicated hit, hit-bounce, surprised, happy, throw, and interaction sequences. Movement uses the looping bounce animation; roll is used for deliberate roll reactions. A physical throw plays the authored throw sequence, followed by the complete fall-hit-bounce chain. Ordinary falls and landings use the separate fall and hit-bounce animations. Sleep loops from frame 10 to preserve the authored settle-then-breathe cycle.
