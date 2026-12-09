# Pocket Familiar: Final Device Test Checklist

Use the debug APK from the latest successful Android validation run. Test on a physical Android 8+ device.

## Install and launch
- [ ] Install the debug APK and launch the app.
- [ ] Confirm first launch does not crash.
- [ ] Grant overlay permission and start a familiar.
- [ ] Stop and restart the familiar service.

## Overlay interaction
- [ ] Confirm the familiar stays visible over another app.
- [ ] Drag, release, flick, tap, and pet the familiar.
- [ ] Confirm movement, reactions, and recovery remain responsive.
- [ ] Switch between Emi, Kaelani, and Mira.
- [ ] Test Red Bouncer, The Wolf, and Abby: selector portraits, idle, walk/run, jump/fall, climb/ceiling crawl, reactions, sleep, and directional flipping where applicable.
- [ ] Observe each special character for at least two minutes; confirm idle actions do not switch too frequently and one-shot actions finish before returning to normal behavior.
- [ ] Check The Wolf's climb/ceiling-crawl wall/platform artwork and Red Bouncer's repeated hold frames for visual glitches or awkward pacing.
- [ ] Test MonoPixelArt Test Warrior: idle, walk/run, jump/fall, climb, sleep, special, dash, and hurt.

## Progress and persistence
- [ ] Earn Bond/Play progress and a reward.
- [ ] Close and reopen the app; confirm progress remains.
- [ ] Open the memory journal, search, and change category filters.
- [ ] Test day/night selection and automatic mode.
- [ ] Test music and battery reactions where the device supports them.

## Backup and restore
- [ ] Export a backup to a user-selected folder.
- [ ] Import that backup and confirm progress/settings remain intact.
- [ ] If scheduled backup is enabled, confirm its status/error display is understandable.

## Final checks
- [ ] Rotate the device if supported by its configuration.
- [ ] Revoke overlay permission and confirm the app handles it without crashing.
- [ ] Leave the overlay running, background the app, and return.
- [ ] Record device model, Android version, and any crash/error text.

## Known limitations before device sign-off
- Dedicated production multi-frame night-form art for Emi, Kaelani, and Mira is not complete.
- Seraphi's three progression forms still need dedicated production character artwork/animation.
- The familiar creator has a working foundation, but original sprite/animation authoring is not complete.
- CI verifies unit tests and debug/release APK assembly. It does not replace the physical-device checks above.
