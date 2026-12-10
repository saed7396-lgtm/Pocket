# Pocket Familiar

A free, ad-free Android companion app where animated characters live in a floating overlay above other apps.

- **Package:** \`com.mikazuki.pocketfamiliar\`
- **Platform:** Kotlin, Android, Jetpack Compose
- **Minimum Android:** 8.0 (API 26)
- **Target Android:** 15 (API 35)
- **Latest published release:** [v0.4.3](https://github.com/saed7396-lgtm/Pocket/releases/tag/v0.4.3)
- **Active development:** \`pocket-development\`

The v0.4.3 release is preserved. Stabilization changes currently on \`pocket-development\` are development work and have not been published as another release.

## Built-in character roster

There are exactly nine built-in characters, grouped by their actual gallery categories:

**Companions**
- Pet
- Pimon
- Hsin
- Blue-haired Girl

**Special Companions**
- Abby
- Red Bouncer
- Sonic

**Experimental**
- MonoPixelArt Test Warrior
- Male Hero

**Custom familiars** remain supported. A custom familiar can use Pet, Pimon, or Hsin as its foundation and stores its own name, personality, tint, and procedural accessory.

The gallery category and special-runtime requirement are stored as character metadata rather than repeated ID lists in the UI and service.

## App navigation

The app has four main destinations:

- **Home:** active companion preview, steps, best juggle, battery state, and overlay controls.
- **Characters:** categorized gallery with live animation previews and individual character profiles.
- **Collection:** achievements, per-character progress, and discovery/memory history. Custom familiar creation and backup/restore controls are available from the collection/workshop area.
- **Settings:** swipeable Access, Movement, Display, Behavior, and Visitors categories with Android permission shortcuts.

The old visible Developer Tools, Gifts, and Theme Rewards sections are not part of the current navigation. Their removal from the UI does not authorize deleting shared persistence or retained-character data.

## Gameplay and shared systems

- Floating overlay with walking, running, climbing, ceiling crawling, jumping, falling, grabbing, throwing, bouncing, landing, and recovery.
- Touch interactions including petting, booping, tickling, catching, and juggling.
- Shared behavior state machine and physics engine with per-character preferences and physical profiles.
- Bond/Play XP, levels, steps, Charms, achievements, and discovery journal.
- Music playback reactions, battery/charging reactions, keyboard-aware behavior, and optional gyroscope steering.
- Clean mode, size/speed controls, surprise visitors, and resting places.
- Manual JSON backup/restore and optional scheduled backup to a user-selected folder.

Bond and Play levels are derived from persisted XP. Existing XP values are retained and continue to count; reward calculations update XP instead of silently discarding it.

## Character assets

- Pet, Pimon, Hsin, and Blue-haired Girl use bundled horizontal sprite strips.
- Abby, Red Bouncer, Sonic, and Male Hero use the manifest-driven special-character runtime.
- Red Bouncer and Sonic source ZIPs are retained in \`docs/art/source-packs/special/\` and imported during the Android build.
- Abby's converted runtime pack and Male Hero's licensed runtime assets are bundled in the repository.
- Gallery portraits are generated from a character's own idle frame where the pack specifies an animation portrait. Abby and Male Hero retain their supplied UI portraits.

A missing special-character manifest or strip is logged and does not silently substitute another character's artwork.

## Build from a fresh checkout

Requirements:
- JDK 17
- Android SDK for API 35
- Python 3
- Pillow for PNG validation and sprite import

Install Pillow:

\`\`\`bash
python3 -m pip install Pillow
\`\`\`

On Windows, use:

\`\`\`powershell
py -3 -m pip install Pillow
\`\`\`

Build and validate:

\`\`\`bash
./gradlew lint testDebugUnitTest assembleDebug assembleRelease
\`\`\`

On Windows, use \`gradlew.bat\` instead of \`./gradlew\`.

The Android \`preBuild\` task runs both regular and special-character sprite importers before resources are compiled. The importers validate complete source packs, stage outputs, and replace generated files only after validation. Generated sprite PNGs are excluded from Git; the original source archives remain preserved in \`docs/art/source-packs/\`.

If Python is not on PATH or a different interpreter is required, set the Gradle property:

\`\`\`bash
./gradlew -PpocketPython=/absolute/path/to/python lint testDebugUnitTest assembleDebug
\`\`\`

The Abby conversion workflow is an explicit maintenance action because its source parts are fetched separately. It is not required for an ordinary build of the checked-in Abby runtime pack.

A local release build is unsigned unless the four \`POCKET_RELEASE_*\` signing values are configured. The signed release workflow requires all four values and verifies the APK certificate against the published v0.4.3 signer fingerprint. See [release signing certificate](docs/RELEASE_SIGNING_CERTIFICATE.md).

## Current verification status

- Published release: v0.4.3, versionCode 4003.
- The v0.4.3 release tag points to the original release commit and remains unchanged.
- The published v0.4.2 and v0.4.3 APKs have matching signer-certificate SHA-256 fingerprints.
- Android validation run #571 passed on the original v0.4.3 commit. That historical workflow did not include the new Lint and importer unit-test steps.
- A Xiaomi 13T Pro running Android 16 previously completed a limited v0.3.3 install/launch/overlay smoke test. This is not evidence that v0.4.3 or the current stabilization build has passed device testing.
- Current stabilization CI and full physical-device verification remain pending. See \`docs/ROADMAP_IMPLEMENTATION_STATUS.md\` and \`docs/FINAL_DEVICE_TEST_CHECKLIST.md\`.

## Development safety

- All active work stays on \`pocket-development\`.
- Do not modify \`main\` or rewrite the published v0.4.3 release/tag.
- Do not publish another release until the candidate build, signature, automated checks, and required device tests have been reviewed.
- Keep changes small and reversible. Preserve original artwork, source archives, licenses, and retained user data.
