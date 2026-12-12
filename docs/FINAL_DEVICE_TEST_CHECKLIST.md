# Pocket Familiar device verification checklist

**Target build:** v5.3.0 release candidate (Android versionCode 5003000, source branch `pocket-development`).
**Latest published baseline:** v5.1.0 (source commit `c9b6a718e534b5064d8e99b0f65160f69b93e4d2`).  
**Primary device:** Xiaomi 13T Pro.  
**Secondary device:** one different Android manufacturer, screen size, or Android version where available.

## v5.3.0 release-candidate status

- [x] Android validation run [#955](https://github.com/saed7396-lgtm/Pocket/actions/runs/49036046930) passed on commit `efd339e6e53b5a2e04176878ed7574d5ebfbcf21` (CI validation only).
- [ ] Run Android validation on the exact v5.3.0 release source.
- [ ] Run the signed release workflow for tag `v5.3.0` and verify the APK signature/certificate continuity.
- [ ] Install the resulting v5.3.0 APK and complete the physical-device checks below.
- [ ] Publish only after required automated and physical-device verification has been reviewed.

## v5.1.0 release evidence

**Release source:** `c9b6a718e534b5064d8e99b0f65160f69b93e4d2` on `pocket-development`.  
**Android validation:** [run #842](https://github.com/saed7396-lgtm/Pocket/actions/runs/48809688398), completed successfully. It passed workflow syntax validation, Python importer tests, Forest Fairy import/validation, Android Lint, Kotlin unit tests, debug/release APK assembly, and Android instrumentation-test compilation.  
**Signed release:** [run #211](https://github.com/saed7396-lgtm/Pocket/actions/runs/48812615607), completed successfully. It checked out the development branch at the same source commit, built the release APK, and verified its signature.  
**Published APK:** [v5.1.0 app-release.apk](https://github.com/saed7396-lgtm/Pocket/releases/download/v5.1.0/app-release.apk). SHA-256: `0ffa5653ac6930e6eda3330d87a0b946487713dca0296e3bf406a5e4be471e89`.  
**Forest Fairy:** 30 categories / 194 frames validated by the release importer. The importer warned that `jump.png`, `happy.png`, and `play.png` contain frames with zero edge clearance. Review these visually; the warning alone does not establish clipping.  
**Device connection:** no v5.1.0 physical-device test is recorded here. Android instrumentation tests were compiled by CI, not run on a physical device.

All unchecked items are outstanding. Do not mark a device test complete from a successful build or emulator run.

## Previously recorded physical-device result

**2026-12-09, Xiaomi 13T Pro, Android 16, v0.3.3:**
- [x] APK installed and app launched after downloading a fresh copy.
- [x] Red Bouncer floating companion appeared and animated on-screen.

This was a limited smoke test. It does not verify v0.4.3, the current stabilization changes, all characters, touch behavior, permissions, persistence, or backup/restore.

## Installation, upgrade, and migration

- [ ] Install v5.3.0 from a fresh APK and confirm package/version details.
- [ ] Upgrade over the previous installed release (v5.1.0) without uninstalling. Confirm Android accepts the update and app data remains.
- [ ] Upgrade an installation with a retired character selected. Confirm the selection normalizes to Pet.
- [ ] Confirm progress for retained characters and saved custom familiars remains intact.
- [ ] Confirm settings, achievements, memories, and custom familiar appearance survive upgrade.
- [ ] Confirm the current gallery contains exactly 11 built-in characters plus custom familiars when created.
- [ ] Confirm the app launches offline after installation and core overlay/gameplay does not require a network connection.

## Overlay service and lifecycle

- [ ] Grant overlay permission and start the floating companion.
- [ ] Send repeated start commands while the overlay is already running. Confirm only one overlay, receiver, sensor listener, and callback registration exists.
- [ ] Stop the overlay and start it again several times. Confirm no duplicate windows, receivers, callbacks, or animations.
- [ ] Revoke overlay permission while stopped and while running. Confirm the service exits safely and explains the missing permission.
- [ ] Background the app while the overlay runs, then return. Confirm service state and UI controls agree.
- [ ] Test process recreation and service restart. Confirm the selected character and saved state restore safely.
- [ ] Confirm all windows, jobs, receivers, display listeners, battery observers, and sensors are cleaned up after stop/destroy.
- [ ] Confirm gallery previews never start, stop, or duplicate the real overlay service.

## Development roster update (after v5.1.0)

The published v5.1.0 APK is unchanged. The current `pocket-development` branch has 11 built-in characters; Blue-haired Girl is removed from the development roster and unknown legacy IDs fall back to Pet.

- [x] Remove Blue-haired Girl from `PetRegistry.builtInProfiles()`.
- [x] Preserve unrelated character assets and retained user progress.
- [x] Confirm legacy/unknown IDs safely resolve to Pet in registry tests.
- [ ] Confirm retained progress, achievements, memories, and custom familiar data survive upgrade on a physical device.
- [ ] Confirm the published v5.1.0 APK remains unchanged while v5.2.0 is prepared for release.

## Built-in roster, categories, and profiles

Confirm these exact categories and membership:

- [ ] **Companions:** Pet, Pimon, Hsin.
- [ ] **Special Companions:** Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud.
- [ ] **Experimental:** MonoPixelArt Test Warrior, Male Hero, Split Golem.
- [ ] **My Creation:** custom familiars only, when one exists.

For every built-in character:
- [ ] Confirm gallery portrait/avatar belongs to that character.
- [ ] Confirm live gallery preview renders the correct sprite pack.
- [ ] Open the character profile. Confirm name, preview, Bond/Play levels, steps, achievements, and memories belong to the selected character.
- [ ] Confirm the profile preview and gallery preview stop updating when their composable/view is disposed.
- [ ] Switch characters repeatedly. Confirm no stale sprite strip, portrait, animation, or profile data leaks from the previous character.

## Split Golem: 7 animations / 100 frames

The source ZIP contains seven 200×200 RGBA sheets plus its supplied 200×200 portrait. CI validates the source grids, generates seven horizontal runtime strips, and exports the exact source-cell/runtime-frame map.

- [x] Verify idle 16, walk 16, run 12, jump/land 12, special 20, happy 12, sleep 12: 100 frames total.
- [x] Verify contiguous global indexes 1–100 and row-major source-cell mapping.
- [x] Verify runtime frame counts, playback timings, and loop flags match `PetRegistry.splitGolem()`.
- [x] Verify the supplied portrait is generated as `split_golem_preview.png` and registered as the character preview.
- [ ] Inspect all 100 frames for clipping, scale/baseline drift, detached-arm continuity, and visual consistency.
- [ ] Confirm the detached-arm special sequence reads clearly at normal phone overlay size.
- [ ] Test idle, walk, run, jump/land, special, happy, and sleep playback on a physical device.
- [ ] Test touch, drag, throw, catch, wall/ceiling bounce, and screen-edge collision without breaking the shared physics runtime.
- [ ] Confirm the Experimental gallery card and profile preview use the supplied Split Golem portrait and correct sprite strips.

## Forest Fairy: 30 categories / 194 frames

Inspect the original source pack and the packaged Android runtime separately.

- [x] Confirm the source archive is retained at `docs/art/source-packs/special/ForestFairy.zip`.
- [x] Confirm the runtime manifest declares 30 categories and the importer validates all 30 strips / 194 frames on the v5.1.0 release build.
- [x] Confirm the character is registered as a Special Companion and its own portrait resource is bundled.
- [ ] Inspect all 194 frames, especially zero-edge-clearance frames in jump, happy, and play.
- [ ] Compare visible character scale and baseline across all 30 animation categories.
- [ ] Test idle, idle variation, walk, and run.
- [ ] Test jump, fall, land, climb, climb idle, and ceiling crawl.
- [ ] Test happy, sad, angry, surprise, curious, shy, laugh, confused, and wave.
- [ ] Test sleep, wake up, dance, sit, swing, play, eat, drink, push, interact, and special ability.
- [ ] Confirm loops, one-shot transitions, frame pacing, and return-to-idle behavior.
- [ ] Confirm touch and physics actions interrupt ambient/music animations with higher priority.
- [ ] Confirm gallery portrait and live preview use Forest Fairy artwork only.
- [ ] Confirm no animation frame is visibly clipped or changes apparent character size unexpectedly.

## Sonic: 30 categories / 240 frames

Inspect the original source pack and the packaged Android runtime separately.

- [x] Confirm all 30 manifest categories are present and map to the expected strip (source ZIP and exact-commit importer CI, 2026-12-10).
- [x] Confirm all 240 source frames decode and match the manifest: 30 strips, eight 200x200 frames each (1600x200 per strip); exact-commit importer/build CI passed.
- [x] Generate and visually inspect a contact sheet of all 240 source frames; no visibly empty or obviously clipped frame found. This is source-art review, not physical-device playback verification.
- [ ] Test idle and idle variations.
- [ ] Test walk and run.
- [ ] Test jump, fall, and land.
- [ ] Test climb, climb idle, ceiling crawl, and directional ceiling movement.
- [ ] Test happy, sad, angry, surprise, curious, shy, laugh, confused, wave, dance, sit, sleep, wake, and other interaction reactions.
- [ ] Test eat, drink, play, push, swing, interact, and special ability.
- [ ] Confirm each loop category loops and each one-shot ends and returns to the correct state.
- [ ] Confirm the manifest's FPS/frame pacing is respected and no animation stalls or skips unexpectedly.
- [ ] Confirm touch and physics actions interrupt ambient/music animations with higher priority.
- [ ] Confirm no missing category silently displays another character's art.

## Sprite quality and rendering

- [ ] Inspect contact sheets for every regular and special pack.
- [ ] Check every frame for complete visible content, alpha/transparency, clipping, and accidental cut-off limbs.
- [ ] Check per-frame alpha bounds and edge clearance.
- [ ] Compare character scale and baseline across frames and across animations.
- [ ] Confirm no frame is stretched, distorted, or arbitrarily cropped.
- [ ] Check that character proportions and original artwork identity remain unchanged.
- [ ] Confirm portraits use a recognizable frame from the same character pack or the documented supplied UI portrait.
- [ ] Test left/right directional flipping for every character that supports it.
- [ ] Align the character against all four screen edges. Confirm transparent padding does not cause the visible character to clip or drift off-screen.
- [ ] Check screen rotation, different display densities, gesture navigation, and display cutouts where available.
- [ ] Confirm invalid/missing special assets produce useful diagnostics and do not show unrelated artwork.

## Touch, physics, and state priority

- [ ] Test tap, double tap, pet, boop, tickle, drag, release, flick, throw, catch, and juggle.
- [ ] Test soft catch, hard landing, wall bounce, repeated bounce, and screen-edge collision.
- [ ] Test walking, running, climbing, ceiling crawl, jump, fall, land, recover, sleep, and wake.
- [ ] Confirm physics-driven movement and direct touch always take priority over ambient, idle, and music animations.
- [ ] Confirm no touch gesture is swallowed by an animation transition.
- [ ] Test keyboard-aware movement with the keyboard open and closed.
- [ ] Test optional gyroscope steering on a device with a supported sensor.
- [ ] Test surprise visitors and resting places if enabled.
- [ ] Check position, velocity, and animation after rapid repeated interactions.

## Music playback

- [ ] Test with Notification Access disabled and confirm AudioManager fallback behavior.
- [ ] Enable Notification Access and test active media-session detection.
- [ ] Test at least two music applications, including background playback.
- [ ] Pause, resume, switch tracks, stop playback, and revoke Notification Access.
- [ ] Turn the screen off and back on during playback.
- [ ] Confirm debounce prevents rapid start/stop flicker.
- [ ] Confirm touch, drag, jump, fall, throw, climb, and other physics actions interrupt music reactions.
- [ ] Confirm unavailable animation categories are skipped safely.
- [ ] Confirm the familiar returns to a calm idle pose between phrases.
- [ ] Confirm no microphone permission, recording, or beat/BPM claim is introduced.

## Battery, screen-off, and thermal behavior

- [ ] Observe idle overlay for at least 10 minutes.
- [ ] Compare active movement, ambient animation, and overlay-stopped battery use.
- [ ] Enable Android Battery Saver and confirm ambient update frequency reduces without breaking interaction.
- [ ] Turn the screen off for several minutes. Confirm animation/physics simulation pauses and resumes correctly.
- [ ] Confirm gyroscope/display listeners are unregistered while the display is non-interactive.
- [ ] Record device temperature and battery percentage before/after a repeatable test interval.
- [ ] Check for memory growth, frame drops, overheating, or battery drain during long-running overlay use.

## Settings and permission shortcuts

- [ ] Navigate Access, Movement, Display, Behavior, and Visitors by tapping tabs.
- [ ] Swipe horizontally between categories and confirm the selected tab follows the page.
- [ ] Scroll vertically within long categories and confirm horizontal navigation still works.
- [ ] Open overlay permission settings and return to the app.
- [ ] Open activity-recognition permission settings where supported and return.
- [ ] Open general app permission settings and return.
- [ ] Deny/revoke permissions and confirm the UI reflects actual Android permission state.
- [ ] Test Clean mode, size/speed settings, visitor controls, and resting-place controls.
- [ ] Test light/dark system theme and wallpaper glass readability. Confirm the real wallpaper remains visible when system blur is unavailable.

## Custom familiar, achievements, memories, and progression

- [ ] Create a custom familiar from Pet, Pimon, and Hsin foundations.
- [ ] Test name, personality, tint, and accessory choices.
- [ ] Restart the app and confirm custom familiar configuration persists.
- [ ] Earn Bond XP, Play XP, Charms, and steps. Confirm values increase.
- [ ] Cross a Bond level threshold and a Play level threshold. Confirm levels update from persisted XP.
- [ ] Earn and unlock an achievement. Restart and confirm it remains unlocked.
- [ ] Discover a memory. Confirm timestamp, category, description, search, and filters.
- [ ] Confirm profile and Collection values refresh after gameplay changes.
- [ ] Confirm all retained-character progress remains separate and correctly associated after switching characters.

## Backup and restore

- [ ] Export a manual JSON backup to a user-selected folder.
- [ ] Inspect the exported backup for expected settings, retained-character progress, achievements, memories, and custom familiar data.
- [ ] Restore a valid backup and confirm values are recovered.
- [ ] Test invalid JSON, unsupported schema versions, missing fields, and malformed nested values.
- [ ] Test restore when Storage Access Framework permission is missing or revoked.
- [ ] Test a provider that fails during read/write and confirm errors are visible.
- [ ] Test scheduled backup success, failure, and recovery.
- [ ] Confirm a failed or invalid restore never clears existing retained user data.
- [ ] Confirm a backup created on one installation restores correctly on another compatible installation.

## Secondary device and final report

- [ ] Repeat install/upgrade, overlay lifecycle, gallery, touch, settings, and backup smoke tests on a second Android device/configuration.
- [ ] Record device model, Android version, build commit, APK SHA-256, test date, and tester.
- [ ] Attach screenshots/contact sheets for visual defects and logs for runtime failures.
- [ ] List every failed, blocked, or untested item. Do not turn unknown results into passes.

CI tests and successful APK assembly do not replace physical-device visual, interaction, lifecycle, battery, and persistence verification.
