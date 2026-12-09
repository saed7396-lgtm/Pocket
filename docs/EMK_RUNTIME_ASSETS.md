# EMK runtime asset status

## Day attendant forms

Emi, Kaelani, and Mira are selectable runtime characters. Each has a packaged transparent 4×7 Runtime V2 idle-strip fallback:

- `emi_runtime_v2_atlas.png`
- `kaelani_runtime_v2_atlas.png`
- `mira_runtime_v2_atlas.webp`

The original character-specific horizontal action strips from `docs/art/character-bibles/` are now also packaged in `app/src/main/res/drawable-nodpi/` and preferred by the runtime:

| Character | Packaged action strips | idle-strip fallback |
|---|---|---|
| Emi | idle, walk, run, jump/land, special, recover, sleep | All actions |
| Kaelani | idle, walk, run, special, happy, sleep | jump/land and any missing strip |
| Mira | idle, walk, run, special, happy, sleep | jump/land and any missing strip |

The strips retain transparent backgrounds and use horizontal equal-width frames. Runtime slices each strip into the known frame count and uses nearest-neighbor drawing. If an action strip is unavailable, the character's idle strip is used as a safe fallback. Kaelani's and Mira's clean jump/land strips are not yet packaged, so those actions currently reuse idle frames.

The JSON manifests under `app/src/main/assets/characters/` document the strip resource names, frame counts, timing and idle-strip fallback indices.

## Night spirit-animal forms

Each attendant has a night-form illustration:

- `emi_night.webp`
- `kaelani_night.webp`
- `mira_night.webp`

These are single-image prototypes. The overlay reuses each image across states and applies state-aware motion plus a character-specific animated aura and orbiting motes (electric-yellow for Emi, bloom-green for Kaelani, dream-blue for Mira). They are **not production multi-frame night sprite packs**. Dedicated night idle, locomotion, reaction, signature, and sleep animation frames still need to be created and wired into the runtime.

## Seraphi

Seraphi Astrea is registered as the Base Spirit runtime familiar using the existing launcher foreground artwork, with a procedural pulsing celestial halo and orbiting particles. Ascended Spirit is a progression-unlocked selectable profile with a gold tint and halo accent. Restored Human is unlocked after the final story chapter and uses a pale celestial tint. These are runtime progression states, not finished production character sprite packs. Distinct animation artwork for Base Spirit, Ascended Spirit, and Restored Human remains outstanding.

## Additional CC0 companions and online sources

Owl Spirit, Rabbit Spirit, and Frog Spirit are bundled locally from Kenney's Animal Pack Remastered. The assets are CC0 and the license/source are recorded in `docs/art/third-party/kenney-animal-pack-remastered-LICENSE.txt`. They remain available offline after installation.

Additional free CC0 sources reviewed for future generic companions and effects:

- Benchmoth's 16-character CC0 pixel pack: https://benchmoth.itch.io/free-pixel-art-characters-cc0
- SpriteCanvas CC0 character and effects packs: https://spritecanvas.itch.io/
- OpenGameArt's CC0 animated character example: https://opengameart.org/content/simple-animated-character

These are source options, not claimed as packaged app assets. Their generic character designs are not substituted for the locked EMK canon. Check the included license and attribution file for each pack before importing it.

## Asset integrity

Showcase/reference artwork remains separate from runtime resources. Runtime animation resources must use the strip layouts documented by the code, with stable anchors and transparent backgrounds. Missing art must continue to fall back safely rather than crash the overlay.

## Original sprite-pack companions

Pimon, Hsin, and Pet are selectable built-in characters. Their source ZIPs remain
in `docs/art/source-packs/` and are imported by
`tools/import_character_sprite_packs.py` before both validation and release
builds. The importer verifies archive CRCs, expected PNG dimensions, RGBA
encoding, and 200x200 frame cells before copying the seven strips into Android
drawable resources.

| Character | Idle | Walk | Run | Jump/land | Special | Happy | Sleep |
|---|---:|---:|---:|---:|---:|---:|---:|
| Pimon | 4 | 4 | 4 | 4 | 4 | 3 | 2 |
| Hsin | 4 | 4 | 4 | 4 | 4 | 3 | 2 |
| Pet | 4 | 4 | 4 | 4 | 4 | 3 | 2 |

All strips are transparent RGBA PNGs with 200x200 cells. The runtime uses the
real multi-frame strips for locomotion and reactions, with no procedural
bobbing layered over the authored animation. Sleep loops; jump/land and
character reactions play as one-shots. The supplied source archives are kept
unchanged for reproducible builds.


## Manifest-driven special characters

The independent `SpecialCharacter` runtime loads a character manifest and its named animation strips from app assets. `SpecialCharacterAnimationController` maps gameplay states to available categories and falls back to idle (or climb/walk for ceiling crawling) when a category is absent.

- **Red Bouncer**: selectable profile; source pack `docs/art/source-packs/special/RedBouncer.zip`. Its UI portrait is generated from the configured idle frame during the import workflow.
- **The Wolf**: selectable profile; source pack `docs/art/source-packs/special/ReincarnatedWolf.zip`. Its UI portrait is generated from the configured idle frame during the import workflow.
- **Abby**: bundled manifest and animation frames under `app/src/main/assets/special_characters/abby/`, with `special_abby_avatar.png` used for the UI portrait.

The import workflow validates archive CRCs, manifest/category consistency, 200×200 RGBA PNG frame strips, frame counts, FPS/loop metadata, and the configured portrait frame before importing. A successful import/build confirms packaging and structure, not the visual quality or correct timing of every animation on a physical device.
