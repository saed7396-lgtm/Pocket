# Pocket Familiar device verification checklist

**Target build:** v5.4.0 release candidate (Android versionCode 5004000, source branch `pocket-development`).  
**Latest published baseline:** v5.1.0.  
**Primary device:** Xiaomi 13T Pro.  
**Secondary device:** one different Android manufacturer, screen size, or Android version where available.

## v5.4.0 CI and release evidence

- [x] Previous v5.3.0 candidate validation run [#985](https://github.com/saed7396-lgtm/Pocket/actions/runs/49135201065) passed on commit [`07b9e678`](https://github.com/saed7396-lgtm/Pocket/commit/07b9e6782a3ff0db09c932e094ec957dc641f25f).
- [x] Unit tests, Android Lint, debug/release APK assembly, release APK signature verification, and certificate continuity passed.
- [x] Debug, release, and instrumentation-test APK artifacts uploaded.
- [ ] Create and publish the signed v5.4.0 GitHub Release from the final documented `pocket-development` commit.
- [ ] Install the published v5.4.0 APK and complete physical-device checks below.
- [ ] Record APK SHA-256 and device verification results.

**Important:** CI success does not equal physical-device verification. The instrumentation APK was built and uploaded; it was not run on the phone by this workflow.

## Release candidate application changes

- [x] Red Bouncer restitution raised to 0.90.
- [x] Red Bouncer gravity scale set to 0.82.
- [x] Red Bouncer air drag set to 0.68.
- [x] Red Bouncer maximum throw speed raised to 2,800 px/s.
- [x] Throw remains release-velocity-based; no fixed-strength throw was introduced.
- [ ] Test bounce height and repeated rebound behavior on the phone.
- [ ] Test soft flick, fast flick, drag-and-release, and max-speed clamping.
- [ ] Test floor, left/right wall, ceiling, and inverted-gravity collisions.
- [ ] Confirm impact animation chain and haptics align with actual impacts.

## Installation, upgrade, and migration

- [ ] Install v5.4.0 from a fresh APK and confirm package/version details.
- [ ] Upgrade over the previous installed release without uninstalling. Confirm Android accepts the update and app data remains.
- [ ] Confirm retained character progress, settings, achievements, memories, and custom familiar data survive upgrade.
- [ ] Confirm the current gallery contains exactly 11 built-in characters plus custom familiars when created.
- [ ] Confirm core overlay/gameplay works offline after installation.

## Character gallery and profile

- [ ] Confirm Companions: Pet, Pimon, Hsin.
- [ ] Confirm Special Companions: Abby, Red Bouncer, Sonic, Forest Fairy, ChatGPT Cloud.
- [ ] Confirm Experimental: MonoPixelArt Test Warrior, Male Hero, Split Golem.
- [ ] Confirm each gallery card uses the correct character portrait and live preview.
- [ ] Open each profile and confirm **Start** starts that profile's character, independently of current selection.
- [ ] Confirm **Make active companion** changes selection without conflating it with Start.
- [ ] Confirm previews stop when their screen/view is disposed.

## Red Bouncer animation and physics

- [ ] Inspect all 12 animation states and all 462 frames for clipping, transparency, scale, and baseline consistency.
- [ ] Test idle, bounce, throw, hit, hit+bounce, fall, fall+hit+bounce, roll, sleep, happy, surprised, and interaction.
- [ ] Test complete throw -> fall -> impact -> rebound chain.
- [ ] Confirm sleep loop begins at its configured loop-start frame.
- [ ] Test pet, boop, tickle, drag, throw, catch, and juggle routing.
- [ ] Confirm right and left wall impacts both register consistently.
- [ ] Confirm repeated rebounds remain stable and do not gain unintended energy.

## Overlay lifecycle

- [ ] Grant overlay permission and start the floating companion.
- [ ] Send repeated start commands while the overlay is already running. Confirm no duplicate windows, receivers, sensors, or callbacks.
- [ ] Stop and restart several times. Confirm cleanup and correct state.
- [ ] Revoke overlay permission and confirm safe shutdown and useful permission messaging.
- [ ] Background the app while overlay runs, then return. Confirm service state and UI controls agree.
- [ ] Confirm gallery previews never start, stop, or duplicate the real overlay service.

## Visual quality and glass UI

- [ ] Check wallpaper visibility and blur on Android 12+.
- [ ] Check translucent fallback when system blur is unavailable.
- [ ] Verify text contrast, glass cards, navigation, scrolling, and display cutouts.
- [ ] Check sprite alpha edges, clipping, visible scale, baseline, and left/right flipping.
- [ ] Inspect Forest Fairy jump, happy, and play frames for edge clipping.
- [ ] Review Split Golem's 100 frames and detached-arm special action.
- [ ] Review Sonic's 240 frames and all animation transitions.
- [ ] Confirm portraits belong to their corresponding character packs.

## Gameplay and persistence

- [ ] Test tap, double tap, pet, boop, tickle, drag, release, flick, throw, catch, and juggle.
- [ ] Test walk, run, climb, ceiling crawl, jump, fall, land, recover, sleep, and wake.
- [ ] Confirm touch and physics actions take priority over ambient/music animations.
- [ ] Create a custom familiar from Pet, Pimon, and Hsin foundations. Test name, personality, tint, and accessory.
- [ ] Earn Bond XP, Play XP, Charms, steps, achievements, and memories. Restart and confirm persistence.
- [ ] Export and restore a JSON backup. Test invalid JSON and failed storage access; existing data must remain intact.

## Settings, music, battery

- [ ] Navigate Access, Movement, Display, Behavior, and Visitors by tapping and swiping.
- [ ] Open Android permission settings and return; confirm permission state refreshes.
- [ ] Test Notification Access enabled/disabled and at least two media applications.
- [ ] Turn the screen off/on during overlay and music playback.
- [ ] Observe idle and active overlay battery/thermal behavior for a repeatable interval.
- [ ] Test Android Battery Saver and confirm adaptive pacing remains responsive.

## Final report

- [ ] Record device model, Android version, build commit, APK SHA-256, date, and tester.
- [ ] Attach actual device screenshots for visual defects and logs for runtime failures.
- [ ] List every failed, blocked, or untested item. Do not turn unknown results into passes.

A successful build or emulator run does not replace physical-device visual, interaction, lifecycle, battery, and persistence verification.

## v5.5.0 focused verification

- [ ] Verify the familiar, visitors, and swing artwork remain below the camera cutout/status-bar safe boundary.
- [ ] Drag the familiar toward the top edge; confirm it cannot overlap the camera lens.
- [ ] Check all eleven built-in characters reach their own favorite top-edge perch; confirm Pet-left, Pimon-center, and Hsin-right remain unchanged.
- [ ] Confirm only characters with authored swing animations use the swing (Abby, Forest Fairy, and Sonic); others rest naturally without a fake swing.
- [ ] Check swing seat/body pivot alignment and synchronized motion at multiple character sizes.
- [ ] Turn Haptic feedback OFF and verify throws and left/right/floor impacts are silent.
- [ ] Turn Haptic feedback ON and verify throws and left/right/floor impacts vibrate again.
- [ ] Restart the app and confirm the haptic setting persists.
- [ ] Export a backup with haptics OFF, restore it, and confirm the setting remains OFF.
- [ ] Repeat top-edge and swing checks after rotation and display-size changes.
