# Changelog

All notable Pocket Familiar changes are recorded here. The Unreleased section tracks development-branch changes not yet included in a release. Roadmap status and known gaps remain in `docs/ROADMAP_IMPLEMENTATION_STATUS.md`.

## [0.4.2] - In development

### Changed
- Reorganized Settings into five swipeable categories: Access, Movement, Display, Behavior, and Visitors.
- Added a scrollable category tab strip. Tapping a tab jumps to its page; swiping left or right updates the selected tab.

### Verification
- CI validates compilation and tests. Verify tab selection, horizontal swipes, vertical scrolling within each category, and Android permission return flows on-device.

## [0.4.1] - Development history

### Fixed
- Removed the opaque root Material surface and safe-content background that were covering the wallpaper behind most of the activity. The Compose content now leaves the full activity window transparent so Android's wallpaper blur can extend below the status bar.

### Verification
- Full-screen wallpaper visibility and blur still require physical-device confirmation after installing the next build.

## [0.4.0] - Published

### Changed
- Bumped the development app version to 0.4.1 (versionCode 4001). This is a development build, not a published release.

### Wallpaper glass correction
- Added a translucent Android activity window that displays the actual system wallpaper behind Pocket Familiar.
- Enabled Android 12+ system background blur behind the window, with a translucent fallback when cross-window blur is unavailable.
- Reduced glass-surface opacity so the wallpaper can show through; retained theme-aware text colours.
- No wallpaper image access or storage permission is required.

### Verification
- CI validation for this development version is pending. Wallpaper visibility, blur quality, contrast, scrolling smoothness, and battery/thermal impact require physical-device validation.

## [0.3.5] - Published

### Added
- Added optional active-media-session playback detection with AudioManager fallback and stable start/stop debounce.
- Added ordered per-character music animation playlists with independent performance state. Manifest-driven special characters load their music data generically from the selected character ID, without music-specific ID registration. Music-owned animations yield to touch, drag, and physics-driven movement.
- Added phrase-based music performances with groove/accent roles, per-character styles, anti-repeat selection, varied timing, and idle-pose rests. Future character packs can configure the system in their manifests without Kotlin registration.
- Added occasional autonomous high jumps from grounded idle/walking/running states. High jumps reuse each character's existing jump, fall, and landing animations and shared physics.
- Added the first shared glass UI styling across Home, Characters, Collection, workshop, Settings, and bottom navigation. The initial implementation did not expose the actual system wallpaper behind the app; this is corrected in the follow-up wallpaper-glass work below.
- Added explicit theme-aware glass-card text colours: primary/secondary glass surfaces use their matching on-container colours, while neutral glass uses on-surface colours. Text automatically switches between light and dark palettes with the system theme.

### Changed
- Bumped the development app version to 0.3.5 (versionCode 3005). This remains a development build, not a published release.
- Added adaptive overlay update pacing: active movement retains a fast cadence, ambient states use fewer updates, Android Battery Saver reduces the cadence further, and the animation/physics loop sleeps while the display is off. Gyroscope listeners are disabled while the display is non-interactive.
- No microphone permission, audio capture, or recording is used. Beat/BPM synchronization remains future work.
- Added Haze 1.6.10 with Kotlin 2.1.0 and Compose BOM 2025.05.00 to provide real backdrop blur without migrating the project to the newer Android 17/Compose 1.12 toolchain.

### Fixed
- Corrected the future-character music playlist test to match the documented default category order.
- Prevented a character with groove-only music animations from replaying the same action as a fake accent before its rest.
- Cleared stale pre-music state when touch or physics interrupts a music performance, preventing a previously sleeping character from unexpectedly returning to sleep later.

### Wallpaper glass correction
- Changed the activity window to translucent and enabled Android's wallpaper-behind-window rendering.
- Added Android 12+ system background blur, with a translucent wallpaper fallback when cross-window blur is unavailable.
- Removed the opaque generated gradient as the primary app backdrop and reduced glass-card fill opacity so the real wallpaper can show through.
- No wallpaper image access or storage permission is required by this approach.

### Verification
- Automated CI validation for the current music, high-jump, and glass UI changes is tracked by the development workflow. Light/dark text contrast and all glass surfaces still require physical-device validation. Physical-device detection, choreography, autonomous jump pacing, glass rendering quality, scrolling smoothness, and battery/thermal impact checks remain open; see `docs/FINAL_DEVICE_TEST_CHECKLIST.md`.

## [0.3.3] - 2026-12-09

### Added
- Reworked the main Compose navigation into four destinations: Home, Characters, Collection, and Settings.
- Added a categorized character gallery: Core Companions, Special Companions, Experimental, and My Creations.
- Added live gallery previews using the same PetView renderer as the companion runtime, cycling through idle, walking, happy, jumping, and sleeping states.
- Added individual character profile pages with live previews, progress summaries, achievements, and memory/discovery history.
- Added an achievement-focused collection screen with icons, descriptions, locked/completed states, overall progress, and per-character filtering.
- Added Settings shortcuts to Android overlay permission, activity-recognition permission on supported versions, and app system permissions.

### Changed
- Bumped the app version to 0.3.3 (versionCode 3003).
- Removed the visible Developer Tools, Gifts, and Theme Rewards sections from the redesigned UI.
- Kept the custom familiar creator and backup/restore controls available from the Collection/workshop area.
- Kept shared progression, reward calculations, and persistence separate from the removed reward UI; this interface cleanup does not intentionally erase legacy stored reward data.
- Updated README, implementation roadmap, and device checklist to describe the new navigation and device-validation status.

### Fixed
- Character profile progress, achievement counts, and memories now refresh every 1.5 seconds while the profile page remains open, instead of remaining stale after gameplay updates.
- Corrected first-time gallery preview initialization so a PetView using the default profile still loads its first animation.
- Corrected character profile padding/navigation and refreshed the collection's character registry when a custom familiar is created.
- Added the missing Compose `remember` import required by the Collection screen.

### Verification
- Android validation run #421 passed after the release-workflow safeguards were updated.
- Signed v0.3.3 release workflow run #199 completed successfully and published the v0.3.3 APK.
- Physical-device smoke test completed on Xiaomi 13T Pro (Android 16): v0.3.3 downloaded, installed after a fresh redownload, launched, and displayed the animated Red Bouncer floating overlay.
- The device test confirms basic installation, app launch, and visible overlay animation. It does **not** yet confirm all touch actions, character gallery/profile screens, achievements, permission shortcuts, migration, persistence, or backup/restore. See `docs/FINAL_DEVICE_TEST_CHECKLIST.md` for remaining checks.
- The first APK download was rejected by Android; downloading the release APK again allowed installation. The successful second installation is the tested result.
- Development work remains on `pocket-development`; `main` was not changed.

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
