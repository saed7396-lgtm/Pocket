# Roadmap implementation status

This document describes the current development state on `pocket-development`. Latest published release before the current candidate: **v5.1.0**. Current release candidate: **v5.5.0**, Android versionCode **5005000**.

## Built-in roster and categories

The current development registry contains **11 selectable built-in characters**:

| Gallery category | Characters |
|---|---|
| Companions | Pet, Pimon, Hsin |
| Special Companions | Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud |
| Experimental | MonoPixelArt Test Warrior, Male Hero, Split Golem |

Custom familiars remain supported and use Pet, Pimon, or Hsin as their base. Blue-haired Girl has been completely removed from the development branch's registry, source archive, importer, tests, and generated-resource configuration. Unknown/retired IDs resolve safely to Pet. This does not intentionally clear unrelated saved progress, achievements, memories, settings, or custom familiar data.

## Current implementation status

| Area | Current implementation | Remaining verification |
|---|---|---|
| Shared behavior | Shared state machine covers idle, walk, run, climb, ceiling crawl, jump, fall, held, thrown, landing, recovery, sleep, music, charging, and low-battery states. | Verify state priority and transitions on device. |
| Throw and collision physics | Shared velocity-based throw model, character mass, maximum throw-speed cap, gravity, drag, restitution, screen/floor/ceiling collision, and inverted-gravity opposite-edge handling. | Validate feel, wall/ceiling edge cases, and animation hand-offs on device. |
| Red Bouncer physics | Mass 0.62, gravity scale **0.82**, air drag **0.68**, restitution **0.90**, floor friction **0.90**, maximum throw speed **2,800 px/s**. The higher restitution produces stronger rebounds; lower drag retains more momentum. | Test bounce height, repeated rebounds, throw feel, and collision stability on device. |
| Red Bouncer art/runtime | HD atlas-backed runtime: 12 animation states, 462 frames, 256×256 cells, 24 FPS, 512×512 avatar. Includes chained fall/impact/rebound actions and sleep loop-start support. | Review every animation, crop, scale, baseline, and chained state on device. |
| Built-in roster | Eleven built-in characters across Companions, Special Companions, and Experimental, plus custom familiars. | Verify each gallery preview/profile and legacy-ID fallback. |
| Character assets | Canonical manifests under `docs/art/manifests/`; standard strips for Pet/Pimon/Hsin/Split Golem and manifest-driven packs for Abby/Red Bouncer/Sonic/Forest Fairy/ChatGPT Cloud/Male Hero. | Check visual consistency and all transitions on device. |
| Split Golem | Seven generated strips, 100 total frames, supplied portrait, detachable-arm action baked into special frames. | Inspect frame order, baseline, portrait, and animation playback. |
| Forest Fairy | 30 categories, 194 validated frames, original source archive retained. | Inspect zero-edge-clearance frames in jump, happy, and play; validate scale/baseline. |
| ChatGPT Cloud | 30 categories, 194 frames, generated reproducibly with an idle-derived portrait. | Check expressions, timing, scale, and touch routing. |
| Gallery and profile actions | Animated gallery previews; character profile separates **Make active companion** from **Start**. Start sends that profile's own character ID to the overlay service. | Confirm every character starts the correct overlay and preview lifecycle is clean. |
| Wallpaper glass UI | Transparent activity surface, Android 12+ wallpaper blur request, 26 dp Haze blur, translucent cards and fallback. | Verify wallpaper visibility, contrast, blur fallback, scrolling, and performance on device. |
| Progression and collection | Persisted Bond/Play XP, levels, achievements, per-character steps, Charms, discovery journal. | Verify persistence and refresh after gameplay/restart. |
| Custom familiar | Name, foundation, personality, tint, and accessory saved locally. | Verify repeated creation/edit/restart and migration. |
| Backup/restore | Manual JSON backup and optional scheduled backup to a user-selected folder. | Test invalid files, permissions, provider errors, and preservation after failed restore. |
| Settings | Swipeable Access, Movement, Display, Behavior, Visitors categories; persisted haptic-feedback toggle enabled by default. | Test tab/swipe synchronization, haptic ON/OFF behavior, persistence, and Android permission round-trips. |
| Camera-safe top boundary | Top movement, resting, manual dragging, and visitors respect the measured status-bar/display-cutout inset plus a 12 dp gap. | Verify punch-hole clearance across portrait/landscape, cutout/no-cutout devices, and display resizing. |
| Individual resting places | All eleven built-in characters have distinct stable favorite top-edge positions; Pet/Pimon/Hsin retain left/center/right. | Verify each character reaches its own perch and random alternatives remain intentional. |
| Character-aware swing | Only Abby, Forest Fairy, and Sonic, whose manifests contain looping swing strips, can use the swing; seat and character share a character-specific motion profile. Others use a natural resting pose. | Verify seat/body alignment, phase synchronization, scale changes, and fallback for characters without swing art. |
| Music and battery | Optional media-session detection with AudioManager fallback, character reactions, battery/charging reactions, adaptive overlay pacing. | Check media apps, screen-off behavior, battery, and thermals. |

## Throwing model

Throwing is based on release velocity. Faster finger movement produces a stronger launch; character mass modifies the resulting velocity and each character has a maximum throw-speed cap. The launch speed determines subsequent travel and impact energy. The throw-animation/reward threshold is a classification threshold, not a fixed launch force.

For Red Bouncer, the profile now raises the speed cap to 2,800 px/s and uses 0.90 restitution. This is intended to create stronger, more sustained superball-like rebounds without changing the shared throw input model.

## Build and CI status

- Previous candidate validation run [#985](https://github.com/saed7396-lgtm/Pocket/actions/runs/49135201065) passed on commit [`07b9e678`](https://github.com/saed7396-lgtm/Pocket/commit/07b9e6782a3ff0db09c932e094ec957dc641f25f).
- Passed steps: Python importer tests, regular/special sprite validation, character manifest export, Split Golem runtime generation, Kotlin unit tests, Android Lint, debug/release APK assembly, release APK signature and certificate continuity verification, and artifact upload.
- Artifact: [pocket-familiar-debug-and-release-apks](https://github.com/saed7396-lgtm/Pocket/actions/runs/49135201065).
- CI validates compilation, tests, and signing. It does not prove installation, animation quality, touch behavior, battery use, or backup/restore on a physical device.

## Release and device verification

- Current candidate: **v5.5.0**, Android versionCode **5005000**.
- Latest published baseline: **v5.1.0**. A fresh v5.5.0 build and signed release workflow must complete before v5.5.0 can be called published.
- Physical-device verification remains outstanding. See [FINAL_DEVICE_TEST_CHECKLIST.md](FINAL_DEVICE_TEST_CHECKLIST.md).
- Required device checks include install/upgrade, retained data, gallery/profile Start target, Red Bouncer bounce/throw feel, all character animation scale/baseline, overlay lifecycle, wallpaper glass, permissions, backup/restore, and battery/thermal behavior.
