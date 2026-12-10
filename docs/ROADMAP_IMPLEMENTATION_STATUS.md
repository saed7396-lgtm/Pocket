# Roadmap implementation status

This document describes the current code on \`pocket-development\`. The latest published release remains **v0.4.3** (versionCode 4003). The development branch contains un-released stabilization changes; do not infer that those changes are part of the published APK.

## Built-in roster and categories

The actual built-in roster contains nine characters:

| Gallery category | Characters |
|---|---|
| Companions | Pet, Pimon, Hsin, Blue-haired Girl |
| Special Companions | Abby, Red Bouncer, Sonic |
| Experimental | MonoPixelArt Test Warrior, Male Hero |

Custom familiars remain supported and use Pet, Pimon, or Hsin as their base. Gallery category and special-runtime requirements are stored in profile metadata. This avoids maintaining separate ID lists in the gallery and service.

## Implementation status

| Area | Current implementation | Remaining verification / known gap |
|---|---|---|
| Shared behavior | One state machine handles idle, walk, run, climb, ceiling crawl, jump, fall, held, thrown, landing, recovery, sleep, music, charging, and low-battery states. | Add focused state-transition/fallback tests and verify touch/physics priority on-device. |
| Physics and touch | Shared physics handles gravity, screen/floor collision, bounce, drag, throw, catch, juggle, keyboard-aware movement, optional gyroscope steering, and autonomous high jumps. | Verify edge cases, screen sizes, sensor availability, and animation/physics hand-offs on physical devices. |
| Character profiles | Nine built-in profiles plus custom familiar support. Profiles contain gallery category and special-runtime metadata. | Verify every gallery card and profile page displays the correct character. |
| Regular animation assets | Pet, Pimon, Hsin, and Blue-haired Girl use horizontal sprite strips generated from preserved source ZIPs. | Full contact-sheet and per-frame baseline review for every regular pack remains outstanding. |
| Special animation assets | Abby, Red Bouncer, Sonic, and Male Hero use manifest-driven special-character animation loading. Missing special packs/strips log errors and do not substitute another character's artwork. Playback preserves manifest loop flags unless an event explicitly overrides them. | Verify every manifest, strip, animation category, frame pacing, directional flip, and fallback on a physical device. |
| Sonic pack | Original ZIP is retained as the build source. Manifest declares 30 categories and 240 frames. Runtime routing now covers weighted idle variation, wake-up, tap/boop/tickle/double-tap reactions, eating/drinking, wall-turn push, recovery confusion, swing, climb idle, ceiling crawl, interaction, and special ability. Optional reaction candidates fall back to interact/idle when unavailable. | Exact-commit CI passed ZIP/strip importer validation and compiled the Sonic manifest coverage test on 2026-12-10. On 2026-12-10, the original source ZIP was verified byte-for-byte against the branch Git blob; all 30 strips (1600x200 each, eight 200x200 frames) decoded into a complete 240-frame contact sheet and were visually reviewed. No visibly empty or obviously clipped frames were found; the portrait is recognizable and matches the pack. A separate alpha-channel bounds scan confirmed all 240 frames are non-empty, with a minimum 4-pixel clearance from every frame edge. Exact playback pacing, loop/transition behavior, interaction priority, packaged-runtime rendering, and physical-device behavior remain outstanding. |
| Abby conversion | Importer now uses a shared uniform scale and animation-relative baseline, stages all output, and calculates the final total after the replacement walk animation. | The revised converter has not yet been run against the full external source set. Regenerate, compare contact sheets, and verify the manifest totals before accepting its output. |
| Gallery and portraits | Gallery previews use PetView. Profile metadata controls category membership and special-runtime loading. Portraits are sourced from the pack's own configured idle frame or supplied UI card. | Confirm portrait crop/position and preview lifecycle for every character. |
| Overlay lifecycle | Foreground service and overlay manager own the floating window, listeners, and simulation lifecycle. Startup has an in-progress/running guard. | Explicitly test repeated start commands, receiver/listener registration counts, stop/restart, process death, permission revocation, and cleanup. |
| Progression | Bond/Play rewards update persisted XP. Levels derive from the XP thresholds; old stored XP remains usable. Charms are added from rewards. | New unit tests cover thresholds and reward accumulation. Verify repository migration and UI refresh after CI passes. |
| Achievements and memories | Local repositories persist achievement state, discovery entries, and timestamps per familiar. | Add focused persistence/migration tests and verify ordering, search/filter, and timestamps after restart/restore. |
| Custom familiar | Name, base character, personality, tint, and accessory are stored locally. | Verify repeated creation/edit/restart and backup/restore without overwriting retained data. |
| Backup/restore | Manual JSON export/import and optional scheduled backup use a user-selected Storage Access Framework folder. | Test malformed/outdated JSON, missing permissions, provider failures, partial-write recovery, and preservation of existing data. |
| Settings | Five swipeable categories: Access, Movement, Display, Behavior, Visitors. Permission shortcuts open Android settings. | Test tab/swipe synchronization, normalization, migration, revoked permissions, and return-to-app state. |
| Music | Optional active-media-session detection with AudioManager fallback; per-character phrase choreography and anti-repeat behavior. | Verify multiple media apps, background playback, notification-access revocation, screen-off, and interaction priority. |
| Battery and screen state | Battery/charging reactions and adaptive overlay pacing; simulation pauses with the display off and gyroscope listeners are disabled while non-interactive. | Measure battery/thermal impact and test resume behavior on-device. |
| Wallpaper glass UI | Translucent activity displays the actual system wallpaper; Android 12+ background blur is used when available. | Verify contrast, blur fallback, clipping, scrolling, and performance on device. |

## Build and CI

- Gradle \`preBuild\` invokes the regular and special sprite importers before Android resources are compiled.
- Python 3 and Pillow are required for those importers. Missing dependencies produce an explicit setup error.
- Importers validate complete source packs before swapping staged output. Generated sprite PNGs are ignored by Git; source archives remain preserved.
- Python unit tests cover malformed/empty strips, dimension mismatch, transparency, archive path traversal, and special-pack rollback when an avatar backup move fails.
- Android CI includes importer tests, Android Lint, Kotlin unit tests, debug APK assembly, release APK assembly, Android instrumentation-test compilation, and signing checks when signing secrets are present.
- The signed release workflow requires all four signing secrets, only accepts source commits reachable from \`pocket-development\`, and pins the published certificate fingerprint.
- The v0.4.2 and v0.4.3 APKs have matching signer-certificate SHA-256 fingerprints: \`8A10810EE57E065FF6D82B70665F5B1AA171FB3F023F3C25888D899D90A8A649\`.
- **Verified on 2026-12-10, commit `bbaa999328dac8d9094a3d9e09ef9a583750a875`:** Android validation run [#609](https://github.com/saed7396-lgtm/Pocket/actions/runs/48537778211) completed successfully. Python importer tests, Kotlin unit tests, Android Lint, debug/release APK assembly, Android instrumentation-test compilation, release signing/certificate continuity, and artifact upload all passed. Artifact `16402741898` contains the debug and release APKs. This is CI evidence only, not physical-device verification.

## Data migration and retention

- Retained-character progress and custom familiar data must survive migrations.
- Retired character selections normalize to Pet.
- Existing custom familiar foundations that refer to retired IDs normalize to Pet.
- Do not clear retained progress, achievements, memories, settings, or custom familiar data as part of cleanup.
- Backup restore must validate the complete input before mutating stored data and must not silently discard existing data after a partial failure.

## Retired content

The removed character/story systems remain retired on this branch. Do not reintroduce them during stabilization. Shared behavior, physics, progression, memory, achievements, and persistence remain independent of the retired character artwork.

## Release and device verification

- Published stable release: [v0.4.3](https://github.com/saed7396-lgtm/Pocket/releases/tag/v0.4.3).
- The v0.4.3 tag points to its original commit and must remain unchanged.
- The last recorded physical-device test is a limited v0.3.3 smoke test on Xiaomi 13T Pro / Android 16. It confirms install, launch, and a visible Red Bouncer overlay only.
- v0.4.3 and the current stabilization candidate still require the full checklist in \`docs/FINAL_DEVICE_TEST_CHECKLIST.md\`.
- No new release should be published until automated checks, signature identity, and required physical-device tests are reviewed.
