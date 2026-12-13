# Changelog

All notable Pocket Familiar changes are recorded here. See `docs/ROADMAP_IMPLEMENTATION_STATUS.md` for current status and open verification work.

## [Unreleased] - pocket-development

### v5.5.0 release preparation
- Bumped the Android version to **5.5.0**, versionCode **5005000**.
- Added a measured top safe area using system-bar and display-cutout insets, including manual-drag and visitor positioning.
- Added distinct favorite top-edge perches for all eleven built-in characters while preserving Pet-left, Pimon-center, and Hsin-right.
- Limited swing behavior to characters with authored looping swing strips (Abby, Forest Fairy, and Sonic), with character-specific seat geometry and synchronized motion.
- Added a persisted Haptic feedback setting, enabled by default, gating collision and throw vibrations; included it in portable backup and restore.
- Added regression coverage for top-inset physics, per-character perch uniqueness, and the haptic default.

### v5.4.0 release preparation
- Corrected the intended release version to **v5.4.0**. Android versionCode is **5004000**.
- The earlier v5.3.0 candidate artifact is not the v5.4.0 release APK. A fresh v5.4.0 build and signature verification are required.

### Red Bouncer and physics
- Increased Red Bouncer's collision restitution from 0.58 to **0.90**, making rebounds substantially stronger.
- Reduced Red Bouncer gravity scale to **0.82** and air drag to **0.68** so it retains more momentum and stays airborne longer.
- Increased Red Bouncer's maximum throw-speed cap to **2,800 px/s**. Throw launch strength remains based on the user's release velocity, not a fixed-strength value.
- Retained the character's HD 12-animation sprite pack: 462 frames, 256×256 cells, 24 FPS, with chained throw/fall/impact/rebound playback.

### Verification
- Android validation run [#985](https://github.com/saed7396-lgtm/Pocket/actions/runs/49135201065) passed on commit [`07b9e678`](https://github.com/saed7396-lgtm/Pocket/commit/07b9e6782a3ff0db09c932e094ec957dc641f25f).
- Unit tests, Android Lint, debug and release APK assembly, release APK signature/certificate continuity verification, and artifact upload all succeeded.
- Artifact: [debug, release, and instrumentation-test APKs](https://github.com/saed7396-lgtm/Pocket/actions/runs/49135201065).
- This CI run did not install the APK on a physical device or complete the physical-device checklist.

## [5.1.0] - Published 2026-12-11

### Added
- Added Forest Fairy as a manifest-driven Special Companion with 30 animation categories and 194 frames. Its portrait is generated from its own pack, and the original archive is retained at `docs/art/source-packs/special/ForestFairy.zip`.

### Fixed
- Centralized gallery category and special-character runtime metadata in each character profile, removing duplicated character-ID membership lists from gallery routing.
- Special-character manifest loading now reports diagnostic errors. Missing special-character packs or strips no longer fall back to unrelated character artwork.
- Restored Bond/Play XP accumulation and level calculation from persisted XP. Existing XP values remain valid; rewards no longer calculate XP that the progress repository discards.
- Added regression tests for the 10-character built-in roster, gallery categories, special-runtime membership, and progression thresholds.

### Changed
- Regular and manifest-driven sprite importers validate complete packs before replacing generated output.
- Android Gradle `preBuild` runs regular and special sprite imports before resource compilation.
- Signed release verification checks continuity with the established signing certificate.

### Verification
- Android validation run [#842](https://github.com/saed7396-lgtm/Pocket/actions/runs/48809688398) passed on the release source commit.
- Signed release run [#211](https://github.com/saed7396-lgtm/Pocket/actions/runs/48812615607) passed and published the v5.1.0 APK.
- Physical-device verification for v5.1.0 is not recorded.

## [0.4.3] - Published 2026-12-10

### Release
- Published Android version 0.4.3 (versionCode 4003).
- Preserved the existing v0.4.3 Git tag and GitHub Release.

### Verification
- Android validation run #571 passed on commit `c004c74b52c01c715712c64033c43f41bcb03bf2`.
- The v0.4.2 and v0.4.3 APK signer certificate SHA-256 fingerprints match. See `docs/RELEASE_SIGNING_CERTIFICATE.md`.
- Full v0.4.3 physical-device verification was not recorded. The earlier Xiaomi 13T Pro smoke test was for v0.3.3 only.

## Earlier releases

For earlier tagged releases and their original release notes, see the [GitHub Releases page](https://github.com/saed7396-lgtm/Pocket/releases).
