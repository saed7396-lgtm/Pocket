# EMK runtime asset status

## Day attendant forms

Emi, Kaelani, and Mira are selectable runtime characters. Each has a packaged transparent 4×7 Runtime V2 atlas:

- `emi_runtime_v2_atlas.png`
- `kaelani_runtime_v2_atlas.png`
- `mira_runtime_v2_atlas.webp`

The Android runtime slices these atlases into idle, walk, run, jump/land, special, reaction, and sleep animations. The three JSON manifests in `app/src/main/assets/characters/` now describe the atlas resources and exact frame mapping that the runtime actually loads.

The older individual horizontal-strip contract remains a future art-export target. Those separate `*_anim_*.webp` strips are not present and are not referenced by the current runtime.

## Night spirit-animal forms

Each attendant has a night-form illustration:

- `emi_night.webp`
- `kaelani_night.webp`
- `mira_night.webp`

These are single-image prototypes. The overlay reuses each image across states and applies state-aware motion plus a character-specific animated aura and orbiting motes (electric-yellow for Emi, bloom-green for Kaelani, dream-blue for Mira). They are **not production multi-frame night sprite packs**. Dedicated night idle, locomotion, reaction, signature, and sleep animation frames still need to be created and wired into the runtime.

## Seraphi

Seraphi Astrea is registered as the Base Spirit runtime familiar using the existing launcher foreground artwork, with a procedural pulsing celestial halo and orbiting particles. Ascended Spirit is a progression-unlocked selectable profile with a gold tint and halo accent. This is runtime functionality, not finished production character sprite packs. Distinct animation artwork for the Base Spirit and Ascended Spirit, plus restored-human story illustrations, remains outstanding.

## Asset integrity

Showcase/reference artwork remains separate from runtime resources. Runtime animation resources must use the atlas or strip layouts documented by the code, with stable anchors and transparent backgrounds. Missing art must continue to fall back safely rather than crash the overlay.
