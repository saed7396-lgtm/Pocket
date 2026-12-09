# Changelog

All notable Pocket Familiar changes are recorded here. Entries under release headings describe changes present in the corresponding tagged release; the Unreleased section tracks documentation and development-branch changes not yet included in a release. Roadmap status and known gaps remain in `docs/ROADMAP_IMPLEMENTATION_STATUS.md`.

## [Unreleased]

### Changed
- Removed 17 retired character forms/profiles: Emi, Kaelani, Mira and their night forms; all Seraphi forms; The Wolf; Owl, Rabbit, and Frog Spirits; Familiar; Moonwing; Shinobu Kocho; and Shinobu Oshino.
- Removed the associated character artwork, story content, unlock logic, and day/night form switching. The shared play engine, animation primitives, physics, overlay rendering, progression, and backup systems remain in place.
- Rebased the custom familiar creator on the retained Pet, Pimon, and Hsin animation packs.
- Migrated retired saved character selections to Pet and cleared only retired-character progress. Progress for retained characters and saved custom familiars is preserved.
- Updated the app icon and project documentation for the reduced roster.


### Fixed
- Packaged Kaelani's and Mira's existing four-frame jump/land strips and connected them to their animation manifests, removing the idle-frame fallback for those actions.
- Reduced Abby's autonomous idle rotation to seven calmer loopable actions while keeping all 30 animation categories available for gameplay states and explicit actions.
- Corrected Abby's declared frame total to 197 and updated the special-pack importer to calculate frame totals from validated animation strips.
- Added controller tests covering every gameplay-state-to-animation mapping.

### Verification
- Static inspection of the v0.3.2 APK confirmed all three special-character packs contain 30 categories: Red Bouncer (197 frames), The Wolf (194), and Abby (197). All referenced strips passed frame-dimension and RGBA checks.
- Static visual review found repeated hold frames in several Red Bouncer loops and wall/platform scenery in The Wolf's climb strips. Physical-device pacing and appearance checks remain required.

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
- The v0.3.2 notes describe the historical roster at release time. The development branch now uses a reduced roster; see the current README and roadmap.

## Earlier releases

For earlier tagged releases and their original release notes, see the [GitHub Releases page](https://github.com/saed7396-lgtm/Pocket/releases).
