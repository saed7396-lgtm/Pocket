# Changelog

All notable Pocket Familiar changes are recorded here. Entries under release headings describe changes present in the corresponding tagged release; the Unreleased section tracks documentation and development-branch changes not yet included in a release. Roadmap status and known gaps remain in `docs/ROADMAP_IMPLEMENTATION_STATUS.md`.

## [Unreleased]

### Added
- Reworked the main Compose navigation into four destinations: Home, Characters, Collection, and Settings.
- Added a categorized character gallery: Core Companions, Special Companions, Experimental, and My Creations.
- Added live gallery previews using the same PetView renderer as the companion runtime, cycling through idle, walking, happy, jumping, and sleeping states.
- Added individual character profile pages with live previews, progress summaries, achievements, and memory/discovery history.
- Added an achievement-focused collection screen with icons, descriptions, locked/completed states, overall progress, and per-character filtering.
- Added Settings shortcuts to Android overlay permission, activity-recognition permission on supported versions, and the app's system permission settings.

### Changed
- Bumped the development app version to 0.3.3 (versionCode 3003). This is a development-branch build number, not a public release.
- Removed the visible Developer Tools, Gifts, and Theme Rewards sections from the redesigned UI.
- Kept the custom familiar creator and backup/restore controls available from the Collection/workshop area.
- Kept shared progression, reward calculations, and persistence separate from the removed reward UI; this interface cleanup does not intentionally erase legacy stored reward data.
- Updated README, implementation roadmap, and device checklist to describe the new navigation and remaining device-validation work.

### Fixed
- Character profile progress, achievement counts, and memories now refresh every 1.5 seconds while the profile page remains open, instead of remaining stale after gameplay updates.
- Corrected first-time gallery preview initialization so a PetView using the default profile still loads its first animation.
- Corrected character profile padding/navigation and refreshed the collection's character registry when a custom familiar is created.
- Added the missing Compose `remember` import required by the Collection screen.

### Verification
- Android validation run #417 passed on commit `6fc2c259e6068c2a460439f3659ebe0eda1a90c4` after a retry of a transient Maven Central HTTP 429 dependency-download failure.
- Run #417 validated the pre-bump source state. The 0.3.3 version bump itself will be validated by the next CI run.
- Configured unit tests and debug/release APK assembly completed successfully; the workflow uploaded both APKs as an Actions artifact. The workflow log explicitly reports the release APK is unsigned because the release-signing secrets are not configured. Use the debug APK for device testing; do not treat the unsigned release APK as an installable public release.
- CI success confirms the configured automated checks and APK assembly. It does not confirm physical-device preview smoothness, profile data accuracy, permission shortcut behavior, or navigation usability. Complete `docs/FINAL_DEVICE_TEST_CHECKLIST.md` before treating the redesign as device-verified.
- No public release was created. The development changes remain on `pocket-development`; `main` and the published v0.3.2 release remain untouched.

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
- The v0.3.2 notes describe the historical roster at release time. The development branch now uses a reduced roster; see the current README and roadmap.

## Earlier releases

For earlier tagged releases and their original release notes, see the [GitHub Releases page](https://github.com/saed7396-lgtm/Pocket/releases).
