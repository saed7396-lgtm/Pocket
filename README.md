# Pocket Familiar

A free, ad-free Android companion app where animated characters live in a floating overlay above other apps.

- **Package:** `com.mikazuki.pocketfamiliar`
- **Platform:** Kotlin, Android, Jetpack Compose
- **Minimum Android:** 8.0 (API 26)
- **Target Android:** 15 (API 35)
- **Latest published release:** [v5.1.0](https://github.com/saed7396-lgtm/Pocket/releases/tag/v5.1.0)
- **Next release target:** v5.3.0 (Android versionCode 5003000), pending release validation and publication.
- **Release date:** 2026-12-11
- **Development branch:** `pocket-development`
- **Interface guide:** [docs/INTERFACE_GUIDE.md](docs/INTERFACE_GUIDE.md)

## Built-in character roster

**Companions**
- Pet
- Pimon
- Hsin

**Special Companions**
- Abby
- Red Bouncer
- Sonic
- Forest Fairy
- ChatGPT Cloud

**Experimental**
- MonoPixelArt Test Warrior
- Male Hero
- Split Golem

The current development branch has **11 selectable built-in characters**. Split Golem is classified as a Standard Companion at runtime and appears in the Experimental gallery section. Its detachable-arm sequence is baked into ordinary sprite frames, so it does not add a second physics object or alter shared collision behavior. Blue-haired Girl has been completely removed from the development code, sprite-import pipeline, generated-resource configuration, and source archive. Unknown or retired character IDs resolve to the default Pet profile. Existing unrelated progress and custom familiar data are not intentionally cleared. Custom familiars are also supported; they can use Pet, Pimon, or Hsin as their foundation and store an individual name, personality, tint, and accessory.

## App navigation

The app has four main destinations:

- **Home:** active companion preview, steps, best juggle, battery state, and overlay controls.
- **Characters:** categorized gallery with live animation previews and individual character profiles.
- **Collection:** achievements, per-character progress, and discovery/memory history. Custom familiar creation and backup/restore controls are available from the collection/workshop area.
- **Settings:** swipeable Access, Movement, Display, Behavior, and Visitors categories with Android permission shortcuts.

The old visible Developer Tools, Gifts, and Theme Rewards sections are not part of the current navigation. Their removal from the UI does not authorize deleting shared persistence or retained-character data.

## Current interface behavior (v5.3.0 candidate)

The current development UI uses the Android system wallpaper as the activity backdrop, with a translucent full-screen Compose surface, Android wallpaper blur where supported, and Haze-backed glass cards/navigation. The latest glass pass lowers surface opacity so the wallpaper remains visible instead of being covered by opaque panels. The activity requests a 68 dp wallpaper blur on Android 12+; glass surfaces use a 26 dp Haze blur with a translucent fallback when blur support is unavailable.

- **Home:** active familiar preview, overlay start/stop, permission status, lifetime steps, best juggle, and battery/charging state.
- **Characters:** horizontally browsable character cards grouped into Companions, Special Companions, Experimental, and My Creation. Each card has its own animated preview and opens that character's profile.
- **Character profile:** preview, description, separate **Make active companion** and **Start** actions, plus **Stop**. Start passes the profile's own character ID directly to the overlay service. Selecting a character and starting a character are separate actions.
- **Collection:** achievement progress with all-character or per-character filtering, followed by the custom familiar workshop and backup/sync controls.
- **Settings:** swipeable Access, Movement, Display, Behavior, and Visitors categories.

See the [interface guide](docs/INTERFACE_GUIDE.md) for the screen map and interaction rules. The current UI implementation is in `app/src/main/kotlin/com/mikazuki/pocketfamiliar/ui/`.

## Gameplay and shared systems

- Throw physics uses stronger default collision restitution (`0.52`) and now rebounds from the ceiling; inverted gravity treats the bottom edge as the opposite surface.

- Floating overlay with walking, running, climbing, ceiling crawling, jumping, falling, grabbing, throwing, bouncing, landing, and recovery.
- Touch interactions including petting, booping, tickling, catching, and juggling.
- Shared behavior state machine and physics engine with per-character preferences and physical profiles.
- Bond/Play XP, levels, steps, Charms, achievements, and discovery journal.
- Music playback reactions, battery/charging reactions, keyboard-aware behavior, and optional gyroscope steering.
- Clean mode, size/speed controls, surprise visitors, and resting places.
- Manual JSON backup/restore and optional scheduled backup to a user-selected folder.

Bond and Play levels are derived from persisted XP. Existing XP values are retained and continue to count; reward calculations update XP instead of silently discarding it.

## Character assets

- A complete, frame-accurate manifest set is generated at `docs/art/manifests/` for all 11 built-in characters. It includes every animation's exact frame count, frame dimensions, playback timing, loop flag, and source/runtime image mapping. The exporter checks the PNG dimensions against the declared frame counts before writing; Red Bouncer and Sonic manifests are exported from their actual imported source-pack manifests.

- Pet, Pimon, Hsin, and Split Golem use the standard sprite-strip runtime. Split Golem's seven runtime strips are generated from the retained 200×200 source sheets by `tools/generate_split_golem_pack.py`: 100 frames total (16 idle, 16 walk, 12 run, 12 jump/land, 20 special, 12 happy, 12 sleep), plus the supplied 200×200 portrait. The frame-by-frame source-cell and runtime-strip mapping is recorded in [the 100-frame manifest](docs/art/source-packs/special/SPLIT_GOLEM_100_FRAME_MANIFEST.json).
- Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud, and Male Hero use the manifest-driven special-character runtime.
- Forest Fairy and ChatGPT Cloud each include **30 animation categories and 194 frames**, with 200×200 frame cells and portraits generated from their own packs. Forest Fairy's stale 197-frame target is normalized to the verified 194-frame total; the three absent frames are not fabricated.
- ChatGPT Cloud's source pack is generated reproducibly by `tools/generate_chatgpt_cloud_pack.py` before the special-character importer runs.
- Forest Fairy's original source archive is retained at `docs/art/source-packs/special/ForestFairy.zip`.
- Red Bouncer and Sonic source ZIPs are retained in `docs/art/source-packs/special/`; Abby's converted runtime pack and Male Hero's licensed runtime assets are bundled in the repository.
- Gallery portraits are generated from a character's own idle frame where the pack specifies an animation portrait. Abby and Male Hero retain their supplied UI portraits.

A missing special-character manifest or strip is logged and does not silently substitute another character's artwork.

## Build from a fresh checkout

Requirements:
- JDK 17
- Android SDK for API 35
- Python 3
- Pillow for PNG validation and sprite import

Install Pillow:

```bash
python3 -m pip install Pillow
```

On Windows:

```powershell
py -3 -m pip install Pillow
```

Build and validate:

```bash
./gradlew lint testDebugUnitTest assembleDebug assembleRelease
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

The Android `preBuild` task generates Split Golem's standard-runtime sprite strips and runs the regular and special-character sprite importers before resources are compiled. Android validation also exports and verifies the 11 canonical character manifests, then commits any refreshed manifest files to `pocket-development`. The importers validate complete source packs, stage outputs, and replace generated files only after validation. Generated sprite PNGs are excluded from Git where they are build outputs; active source archives remain preserved in `docs/art/source-packs/`.

If Python is not on PATH or a different interpreter is required, set the Gradle property:

```bash
./gradlew -PpocketPython=/absolute/path/to/python lint testDebugUnitTest assembleDebug
```

The Abby conversion workflow is an explicit maintenance action because its source parts are fetched separately. It is not required for an ordinary build of the checked-in Abby runtime pack.

A local release build is unsigned unless all four `POCKET_RELEASE_*` signing values are configured. The signed release workflow requires all four values. See [release signing certificate](docs/RELEASE_SIGNING_CERTIFICATE.md).

## v5.3.0 release candidate

- Release target: **v5.3.0**, Android versionCode **5003000**.
- Source branch: `pocket-development`; the signed release workflow must run tests and verify continuity with the existing signing certificate before publication.
- Android validation run [#955](https://github.com/saed7396-lgtm/Pocket/actions/runs/49036046930) passed on commit `efd339e6e53b5a2e04176878ed7574d5ebfbcf21`, including tests, lint, APK assembly, and release signature continuity. This is CI validation, not physical-device verification.
- The release is not published yet. v5.1.0 remains the latest public release until a signed release workflow completes.
- Physical-device checks remain outstanding. See [the device verification checklist](docs/FINAL_DEVICE_TEST_CHECKLIST.md); CI success alone does not close those checks.

## v5.1.0 release and verification

- Published release: **v5.1.0**, Android versionCode **5001000**.
- Release source: `pocket-development` commit `c9b6a718e534b5064d8e99b0f65160f69b93e4d2`. That published build predates the complete Blue-haired Girl removal now applied on `pocket-development`.
- APK: [app-release.apk](https://github.com/saed7396-lgtm/Pocket/releases/download/v5.1.0/app-release.apk).
- APK SHA-256: `0ffa5653ac6930e6eda3330d87a0b946487713dca0296e3bf406a5e4be471e89`.
- Android validation run [#842](https://github.com/saed7396-lgtm/Pocket/actions/runs/48809688398) passed on the release source commit. It ran workflow syntax validation, Python importer tests, Forest Fairy import/validation, Android Lint, Kotlin unit tests, debug/release APK assembly, and Android instrumentation-test compilation.
- Signed release run [#211](https://github.com/saed7396-lgtm/Pocket/actions/runs/48812615607) passed. It used the workflow definition on `main`, checked out the development branch at the same source commit, built the signed APK, and verified the APK signature. The newer release guard on `pocket-development` was not the workflow definition used for this release.
- Forest Fairy importer output reported 30 categories / 194 frames. It emitted zero-edge-clearance warnings for `jump.png`, `happy.png`, and `play.png`. These warnings require visual review; they are not proof of clipping.
- **Physical-device verification for v5.1.0 is not recorded.** CI success and APK assembly do not prove on-device animation scale, baseline consistency, overlay lifecycle, touch behavior, battery use, or backup/restore.

See [the device verification checklist](docs/FINAL_DEVICE_TEST_CHECKLIST.md) and [implementation status](docs/ROADMAP_IMPLEMENTATION_STATUS.md) for outstanding work.

## Development safety

- Keep active work on `pocket-development`.
- Do not rewrite published release tags.
- Preserve active character artwork, source archives, licenses, and retained user data.
- Do not describe CI compilation as a completed physical-device test.
- Keep changes small and reversible.
