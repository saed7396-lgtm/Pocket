# Roadmap implementation status

This document describes the current development state on `pocket-development` after the Blue-haired Girl removal and throw-physics update. Latest published release: **v5.1.0** (Android versionCode 5001000, published 2026-12-11). Next release target: **v5.3.0** (Android versionCode 5003000), pending release validation and publication.

## Built-in roster and categories

The current development registry contains **11 selectable built-in characters**. The published v5.1.0 APK had 10; Blue-haired Girl has now been completely removed from the development branch:

| Gallery category | Characters |
|---|---|
| Companions | Pet, Pimon, Hsin |
| Special Companions | Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud |
| Experimental | MonoPixelArt Test Warrior, Male Hero, Split Golem |

Custom familiars remain supported and use Pet, Pimon, or Hsin as their base. Gallery category and special-runtime requirements are stored in profile metadata.

**Complete removal on development:** The character profile factory, source ZIP, source-pack README, importer configuration/conversion code, importer-specific test, and generated-resource ignore entries have been removed. Unknown/retired character IDs continue to resolve through the normal default-Pet fallback. This removal does not intentionally delete unrelated saved progress, achievements, memories, settings, or custom familiar data.

## Implementation status

| Area | Current implementation | Remaining verification / known gap |
|---|---|---|
| Shared behavior | One state machine handles idle, walk, run, climb, ceiling crawl, jump, fall, held, thrown, landing, recovery, sleep, music, charging, and low-battery states. | Verify touch/physics priority and state transitions on physical devices. |
| Physics and touch | Shared physics handles gravity, screen/floor/ceiling collision, bounce, drag, throw, catch, juggle, keyboard-aware movement, optional gyroscope steering, and autonomous high jumps. Default collision restitution is 0.52; upward throws rebound downward from the ceiling, and inverted gravity rebounds from the opposite lower edge. | Ceiling collision and inverted-gravity opposite-edge behavior have unit coverage; physical-device feel, edge cases, screen sizes, sensor availability, and animation/physics hand-offs remain unverified. |
| Character profiles | Eleven selectable built-in profiles plus custom familiar support. Split Golem is a standard-runtime profile placed in the Experimental gallery category. Profiles contain gallery category and special-runtime metadata. The removed character has no remaining profile or source-pack entry. | Verify unknown-ID fallback and confirm retained progress/custom familiar data remain untouched. |
| Regular animation assets | Pet, Pimon, Hsin, and Split Golem use horizontal sprite strips. Split Golem's seven strips are generated from the retained 200×200 source sheets: 100 frames total (16 idle, 16 walk, 12 run, 12 jump/land, 20 special, 12 happy, 12 sleep), plus its supplied 200×200 portrait. The frame-by-frame source-cell and runtime-strip mapping is documented in `docs/art/source-packs/special/SPLIT_GOLEM_100_FRAME_MANIFEST.json`. The detachable-arm action remains baked into the special frames, with no extra physics object. | Review frame order, animation transitions, portrait crop, scale, and baseline on device. |
| Special animation assets | Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud, and Male Hero use manifest-driven special-character loading. Red Bouncer now uses the 256×256 HD sprite pack: 12 atlas-backed actions and all 462 authored frames, including idle, bounce, throw, hit, hit+bounce, fall, fall+hit+bounce, roll, sleep, happy, surprised, and interaction. The 512×512 avatar is generated from the supplied character art. Red Bouncer's touch routing, rolling movement, bounce idle variety, thrown fall-chain, and sleep loop are mapped to the new art. | Verify every state/gesture transition, frame pacing, alpha edges, visible scale/baseline, and full fall/impact/rebound choreography on device. |
| Forest Fairy pack | Registered as a Special Companion. Source ZIP is retained at `docs/art/source-packs/special/ForestFairy.zip`. Runtime pack contains 30 categories, 194 verified frames, 200×200 frame cells, and a generated UI portrait. Its stale 197-frame target is normalized to the verified 194; no missing frames are invented. | Importer warned of zero edge clearance in jump, happy, and play. Inspect those frames and compare visible character scale/baseline across all animations. Add/retain manifest-load assertions in instrumentation tests and run them on a device. |
| ChatGPT Cloud pack | Registered as a Special Companion. Its checked-in generator creates a 30-category, 194-frame pack with 200×200 transparent cells and an idle-derived portrait before import. | Verify expression quality, animation pacing, scale/baseline, and touch/state routing on a physical device. |
| Sonic pack | Original ZIP is retained as the build source. Manifest declares 30 categories and 240 frames. Runtime routing covers idle variation, wake-up, touch reactions, eating/drinking, wall-turn push, recovery confusion, swing, climb idle, ceiling crawl, interaction, and special ability. | Exact playback pacing, loop/transition behavior, interaction priority, packaged-runtime rendering, and physical-device behavior remain outstanding. |
| Abby conversion | Checked-in converted runtime pack is bundled. The converter uses a shared uniform scale and animation-relative baseline, stages output, and calculates totals after the final walk strip is installed. | Re-run the full external-source conversion when source parts are available; compare contact sheets and verify manifest totals before accepting regenerated output. |
| Gallery and portraits | Gallery cards are grouped into Companions, Special Companions, Experimental, and My Creation. Cards use animated PetView previews and open a character-specific profile. The profile keeps **Make active companion** separate from **Start**. Start passes the opened profile's own ID to `vm.startPet(characterId)`, so it starts that character even when another character is selected. | Verify each card's portrait/preview crop, character-specific Start behavior, active-selection state, and preview lifecycle on device. |
| Overlay lifecycle | Foreground service and overlay manager own the floating window, listeners, and simulation lifecycle. Startup has an in-progress/running guard. | Test repeated start commands, receiver/listener registration counts, stop/restart, process death, permission revocation, and cleanup. |
| Progression | Bond/Play rewards update persisted XP. Levels derive from XP thresholds; old stored XP remains usable. Charms are added from rewards. | Verify repository migration and UI refresh after gameplay changes. |
| Achievements and memories | Local repositories persist achievement state, discovery entries, and timestamps per familiar. | Add/complete focused persistence/migration tests and verify ordering, search/filter, and timestamps after restart/restore. |
| Custom familiar | Name, base character, personality, tint, and accessory are stored locally. | Verify repeated creation/edit/restart and backup/restore without overwriting retained data. |
| Backup/restore | Manual JSON export/import and optional scheduled backup use a user-selected Storage Access Framework folder. | Test malformed/outdated JSON, missing permissions, provider failures, partial-write recovery, and preservation of existing data. |
| Settings | Five swipeable categories: Access, Movement, Display, Behavior, Visitors. Permission shortcuts open Android settings. | Test tab/swipe synchronization, normalization, migration, revoked permissions, and return-to-app state. |
| Music | Optional active-media-session detection with AudioManager fallback; per-character phrase choreography and anti-repeat behavior. | Verify multiple media apps, background playback, notification-access revocation, screen-off, and interaction priority. |
| Battery and screen state | Battery/charging reactions and adaptive overlay pacing; simulation pauses with the display off and gyroscope listeners are disabled while non-interactive. | Measure battery/thermal impact and test resume behavior on-device. |
| Wallpaper glass UI | The activity displays the actual system wallpaper behind a transparent Compose root. Android 12+ wallpaper blur is requested at 68 dp. Haze-backed glass surfaces use 26 dp blur, very low-alpha fills/tints, and a translucent fallback when cross-window blur is unavailable. The latest transparency pass reduced surface opacity across the backdrop, cards, and fallback tint. | Verify real-device wallpaper visibility, blur/fallback behavior, contrast, clipping, scrolling, and performance. The final visual result is device-dependent and is not claimed as physically verified. |

## Latest UI corrections on the current branch

The current branch includes the gallery start-target correction and a second transparency pass for the glass UI:

- The character profile's **Start** action calls the start handler with that profile's own ID. It no longer depends on the currently selected familiar.
- **Make active companion** remains a separate action that changes the selected familiar without conflating selection with starting the overlay.
- Glass backdrop veil, card fills, Haze tint, and no-blur fallback opacity were reduced so the system wallpaper remains substantially more visible.
- The four main destinations remain Home, Characters, Collection, and Settings. The gallery includes a conditional My Creation category when a custom familiar exists.

Relevant implementation: `CharacterGalleryScreen.kt`, `HomeScreen.kt`, `GlassSurface.kt`, and `MainActivity.kt`. See [the interface guide](INTERFACE_GUIDE.md) for the current screen map and behavior.

## Build and CI

- `docs/art/manifests/` is the canonical exported frame-manifest set for all 11 built-in characters. Export validates declared frame counts against actual PNG dimensions, records timing/loop behavior and avatar source, and preserves Split Golem's per-frame source-cell map. Red Bouncer and Sonic manifests are exported from the validated imported packs, not reconstructed from guessed totals.
- Android validation refreshes and commits canonical manifests on `pocket-development` when the exported files change.

- Gradle `preBuild` generates Split Golem's standard sprite strips and invokes the regular and special sprite importers before Android resources are compiled.
- Python 3 and Pillow are required for those importers. Missing dependencies produce an explicit setup error.
- Importers validate complete active source packs before swapping staged output. The regular importer now builds only Pet, Pimon, and Hsin. Generated sprite PNGs are build outputs; active source archives remain preserved.
- Android validation run [#955](https://github.com/saed7396-lgtm/Pocket/actions/runs/49036046930) passed on commit `efd339e6e53b5a2e04176878ed7574d5ebfbcf21`. It validated the Compose import correction, Python importer tests, manifests, Split Golem resources, Kotlin unit tests, Android Lint, debug/release APK assembly, release signature continuity, and APK artifact uploads.
- Earlier Android validation run [#934](https://github.com/saed7396-lgtm/Pocket/actions/runs/49029007298) passed on commit `703e95d539d850e326f72b48c239fd8f446f77b5` after the manifest/exporter fixes. It passed Python importer tests, all 11 manifest exports, Split Golem's 100-frame manifest completion, Kotlin unit tests, Android Lint, debug/release APK assembly, and Android instrumentation-test compilation. The release APK signature and continuity with the published certificate were verified; debug, release, and instrumentation-test APKs were uploaded as a workflow artifact. Instrumentation tests were compiled, not run on a physical device. The device checklist was then synchronized with the current 11-character roster and Split Golem's verification requirements; that documentation-only commit does not change application code.
- Signed release run [#211](https://github.com/saed7396-lgtm/Pocket/actions/runs/48812615607) passed. Its workflow definition came from `main`, but the job checked out `pocket-development` at the same source commit, built the release APK, and verified the APK signature. The newer development-branch release guard was not exercised by this release run.
- Published APK: [v5.1.0 app-release.apk](https://github.com/saed7396-lgtm/Pocket/releases/download/v5.1.0/app-release.apk). SHA-256: `0ffa5653ac6930e6eda3330d87a0b946487713dca0296e3bf406a5e4be471e89`.
- Instrumentation tests were compiled, not executed on a physical device. Do not describe compile success as a device test.
- Forest Fairy import reported 30 categories / 194 frames. `jump.png`, `happy.png`, and `play.png` produced zero-edge-clearance warnings and need visual review.

## Data migration and retention

- Retained-character progress and custom familiar data must survive migrations.
- Unknown or retired character selections resolve safely to the default Pet profile; removal must not clear retained progress, achievements, memories, settings, or custom familiar data.
- Existing custom familiar foundations that refer to retired IDs must normalize safely.
- Backup restore must validate the complete input before mutating stored data and must not silently discard existing data after a partial failure.

## Release and device verification

- Next release target: **v5.3.0**, Android versionCode **5003000**, from `pocket-development`. The development Gradle fallback version is set to 5.3.0; the signed release workflow derives the same version from tag `v5.3.0`.
- v5.3.0 is a release candidate, not a published release. Keep v5.1.0 as the latest public release until the signed release workflow succeeds.
- Physical-device verification remains incomplete. The current device checklist must be reviewed before publication; automated CI does not replace those checks.

- Published release: [v5.1.0](https://github.com/saed7396-lgtm/Pocket/releases/tag/v5.1.0).
- The v5.1.0 tag points to the release source commit and must remain unchanged. The published v5.1.0 APK is unchanged and still contains the older roster.
- No v5.1.0 physical-device test is recorded in this repository. The previously recorded Xiaomi 13T Pro / Android 16 result was a limited v0.3.3 smoke test only.
- The next device pass must cover Forest Fairy scale/baseline across all animations, the zero-edge-clearance frames, gallery portrait, touch/physics transitions, overlay lifecycle, backup/restore, and battery/thermal behavior.
- Do not publish another release until automated checks, signing identity, and required physical-device tests have been reviewed.
