# Changelog

All notable Pocket Familiar changes are recorded here. Entries under release headings describe changes present in the corresponding tagged release; the Unreleased section tracks documentation and development-branch changes not yet included in a release. Roadmap status and known gaps remain in `docs/ROADMAP_IMPLEMENTATION_STATUS.md`.

## [Unreleased]

### Documentation
- Removed the duplicate MonoPixelArt roadmap entry so each tracked feature appears once.
- Aligned the README and implementation roadmap to list both Red Bouncer and The Wolf under the manifest-driven SpecialCharacter runtime.
- Expanded the special-character device-verification gap to cover Red Bouncer, The Wolf, and Abby.

## [0.3.2] - 2026-12-09

### Added
- Registered Red Bouncer and The Wolf as selectable familiars using the manifest-driven SpecialCharacter animation runtime.
- Retained the Red Bouncer and Reincarnated Wolf source packs under `docs/art/source-packs/special/`.
- Added the manifest-driven SpecialCharacter loader and state-to-animation category routing, including safe idle and movement fallbacks.
- Included the latest movement and animation overhaul for ceiling crawling, stable frame pacing, crawl transitions, and boundary handling.
- Added/retained the separate MonoPixelArt test warrior profile and Abby character pack integration in the development branch.

### Changed
- Generalized special-character pack importing and applied directional flipping to special characters.
- Bumped Android version to `versionCode 3002` and `versionName 0.3.2`.

### Fixed
- Protected ceiling crawling from gyroscope and ambient-state overrides.
- Corrected ceiling crawl fallback selection and procedural motion routing.
- Kept ceiling jump-off movement within the visible display.
- Corrected the signed release workflow's version-tag handling and GitHub Release publishing permissions.

### Verification notes
- The v0.3.2 signed APK was published as `app-release.apk` and its signature verification step passed.
- CI build success does not replace physical-device checks. See `docs/FINAL_DEVICE_TEST_CHECKLIST.md`.
- Dedicated EMK night-form sprite atlases and production Seraphi artwork remain outstanding. See `docs/EMK_RUNTIME_ASSETS.md` and `docs/ROADMAP_IMPLEMENTATION_STATUS.md`.

## Earlier releases

For earlier tagged releases and their original release notes, see the [GitHub Releases page](https://github.com/saed7396-lgtm/Pocket/releases).
