## Unreleased

- Upgraded Red Bouncer to the supplied HD 12-animation sprite pack (462 frames), with grid-atlas playback, WebP assets, sleep loop-start support, character-specific touch routing, and chained throw/fall/impact/rebound playback.

# Changelog

All notable Pocket Familiar changes are recorded here. See `docs/ROADMAP_IMPLEMENTATION_STATUS.md` for current status and open verification work.

## [Unreleased] - pocket-development

### Interface and glass UI
- Corrected character-profile **Start** so it starts the character whose profile is open, independently of the currently selected companion. **Make active companion** remains a separate selection action.
- Reduced glass backdrop, card-fill, Haze tint, and fallback opacity to make the actual system wallpaper more visible. Android 12+ wallpaper blur remains enabled where supported; the glass layer uses a 26 dp Haze blur and a translucent fallback.
- Added a current interface guide and synchronized the README and roadmap with the implemented navigation, gallery categories, profile actions, collection/workshop, settings, and glass behavior.

- Added Split Golem as an Experimental-gallery Standard Companion, then replaced its first-pass geometric artwork with an illustrated ancient rune-bound guardian: layered stone armor, crowned helm, glowing eyes and chest sigil, engraved trim, and a magical detached-arm signature action. Seven deterministic sprite strips and the idle-derived portrait remain on the existing standard animation and physics runtime. Physical-device visual review remains pending.
- Added ChatGPT Cloud as a manifest-driven Special Companion with 30 authored animation categories, 194 transparent frames, an idle-derived portrait, and a reproducible source-pack generator.

- Updated README, roadmap, and device checklist to reflect the v5.1.0 source and verification evidence.
- Added Forest Fairy manifest-load coverage to the Android instrumentation test.
- Completely removed Blue-haired Girl from the development code, source archive, sprite importer, importer tests, and generated-resource configuration. Unknown legacy IDs continue to fall back to Pet.
- Added ceiling collision rebound for thrown familiars, raised default collision restitution from 0.34 to 0.52, and added normal/inverted-gravity regression tests.
- Tightened the development release workflow to restrict manual release dispatch to `pocket-development` and validate source ancestry.

## [5.1.0] - Published 2026-12-11

### Added
- Added Forest Fairy as a manifest-driven Special Companion with 30 animation categories and 194 frames. Its portrait is generated from its own pack, and the original archive is retained at `docs/art/source-packs/special/ForestFairy.zip`.

### Fixed
- Centralized gallery category and special-character runtime metadata in each character profile, removing duplicated character-ID membership lists from gallery routing.
- Special-character manifest loading now reports diagnostic errors. Missing special-character packs or strips no longer fall back to unrelated character artwork.
- Restored Bond/Play XP accumulation and level calculation from persisted XP. Existing XP values remain valid; rewards no longer calculate XP that the progress repository discards.
- Added regression tests for the 10-character built-in roster, gallery categories, special-runtime membership, and progression thresholds.

### Changed
- Regular and manifest-driven sprite importers validate complete packs before replacing generated output. PNGs are fully decoded, frame cells must contain visible pixels, and transparency/dimensions are checked.
- Abby conversion uses a shared uniform scale and animation-relative baseline instead of independently resizing every frame. The manifest total is calculated after the final walk strip is installed.
- Android Gradle `preBuild` runs regular and special sprite imports before resource compilation. Python/Pillow requirements now produce a direct error message.
- Generated sprite outputs are excluded from source control while original source archives and retained bundled assets remain intact.
- Android CI now includes importer unit tests and Android Lint. Signed APK verification is configured to fail on a certificate fingerprint mismatch.

### Verification
- Android validation run [#842](https://github.com/saed7396-lgtm/Pocket/actions/runs/48809688398) passed on release source commit `c9b6a718e534b5064d8e99b0f65160f69b93e4d2`. It completed workflow syntax validation, Python importer tests, Forest Fairy import/validation, Android Lint, Kotlin unit tests, debug/release APK assembly, and Android instrumentation-test compilation.
- Signed Android release run [#211](https://github.com/saed7396-lgtm/Pocket/actions/runs/48812615607) passed and published the v5.1.0 APK after APK signature verification. The run used the workflow definition on `main` but checked out the exact `pocket-development` source commit; the newer development-branch release guard was not the workflow used for this release.
- Forest Fairy import validated 30 categories / 194 frames. The importer warned that jump, happy, and play contain frames with zero edge clearance; visual review remains required.
- Android instrumentation tests were compiled by CI, not executed on a physical device. No v5.1.0 physical-device verification is recorded.
- The registry still contains Blue-haired Girl. Hiding it from the selectable roster remains a follow-up and is not included in v5.1.0.

## [0.4.3] - Published 2026-12-10

### Release
- Published Android version 0.4.3 (versionCode 4003).
- Preserved the existing v0.4.3 Git tag and GitHub Release.

### Verification
- Android validation run #571 passed on commit `c004c74b52c01c715712c64033c43f41bcb03bf2`.
- The v0.4.2 and v0.4.3 APK signer certificate SHA-256 fingerprints match. See `docs/RELEASE_SIGNING_CERTIFICATE.md`.
- Full v0.4.3 physical-device verification was not recorded. The earlier Xiaomi 13T Pro smoke test was for v0.3.3 only.

## [0.4.2] - Development history

### Changed
- Reorganized Settings into five swipeable categories: Access, Movement, Display, Behavior, and Visitors.
- Added a scrollable category tab strip. Tapping a tab jumps to its page; swiping left or right updates the selected tab.

### Verification
- The settings interaction still requires physical-device verification. See `docs/FINAL_DEVICE_TEST_CHECKLIST.md`.

## [0.4.1] - Development history

### Fixed
- Removed the opaque root Material surface and safe-content background that were covering the wallpaper behind most of the activity. The Compose content now leaves the full activity window transparent so Android's wallpaper blur can extend below the status bar.

### Verification
- Full-screen wallpaper visibility and blur require physical-device confirmation.

## [0.4.0] - Published

### Changed
- Bumped the development app version to 0.4.1 (versionCode 4001). This is a development build, not a published release.

### Wallpaper glass correction
- Added a translucent Android activity window that displays the actual system wallpaper behind Pocket Familiar.
- Enabled Android 12+ system background blur behind the window, with a translucent fallback when cross-window blur is unavailable.
- Reduced glass-surface opacity so the wallpaper can show through; retained theme-aware text colours.
- No wallpaper image access or storage permission is required.

### Verification
- Wallpaper visibility, blur quality, contrast, scrolling smoothness, and battery/thermal impact require physical-device validation.

## [0.3.5] - Published

### Added
- Added optional active-media-session playback detection with AudioManager fallback and stable start/stop debounce.
- Added ordered per-character music animation playlists with independent performance state. Manifest-driven special characters load their music data generically from the selected character ID, without music-specific ID registration. Music-owned animations yield to touch, drag, and physics-driven movement.
- Added phrase-based music performances with groove/accent roles, per-character styles, anti-repeat selection, varied timing, and idle-pose rests.
- Added occasional autonomous high jumps from grounded idle/walking/running states. High jumps reuse each character's existing jump, fall, and landing animations and shared physics.
- Added the first shared glass UI styling across Home, Characters, Collection, workshop, Settings, and bottom navigation.

### Changed
- Added adaptive overlay update pacing: active movement retains a fast cadence, ambient states use fewer updates, Android Battery Saver reduces the cadence further, and the animation/physics loop sleeps while the display is off.
- No microphone permission, audio capture, or recording is used. Beat/BPM synchronization remains future work.

### Fixed
- Corrected music playlist selection and prevented repeated fake accents for groove-only characters.
- Cleared stale pre-music state when touch or physics interrupts a music performance.

### Verification
- Physical-device detection, choreography, autonomous jump pacing, glass rendering quality, scrolling smoothness, and battery/thermal impact remain device checks.

## [0.3.3] - 2026-12-09

### Added
- Reworked the main Compose navigation into four destinations: Home, Characters, Collection, and Settings.
- Added a categorized character gallery with live previews using the PetView renderer.
- Added individual character profile pages with progress summaries, achievements, and memory/discovery history.
- Added an achievement-focused collection screen and Settings shortcuts to Android permission pages.

### Changed
- Removed visible Developer Tools, Gifts, and Theme Rewards sections from the redesigned UI.
- Kept custom familiar creation and backup/restore controls available from the Collection/workshop area.

### Verification
- Android validation run #421 passed after release-workflow safeguards were updated.
- The v0.3.3 signed release workflow completed successfully and published the v0.3.3 APK.
- Xiaomi 13T Pro (Android 16) smoke test confirmed installation, launch, and visible Red Bouncer overlay animation. It did not verify the broader checklist.

## Earlier releases

For earlier tagged releases and their original release notes, see the [GitHub Releases page](https://github.com/saed7396-lgtm/Pocket/releases).
