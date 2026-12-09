# Pocket Familiar: Device Test Checklist

Use the debug APK from the latest successful Android validation run. Test on a physical Android 8+ device.

## Install, upgrade, and migration
- [ ] Install the debug APK and confirm first launch does not crash.
- [ ] Upgrade over an older installation with a retired character selected. Confirm it falls back to Pet.
- [ ] Confirm retained character progress and saved custom familiars remain available.
- [ ] Confirm retired-character entries no longer appear in the selector.

## Overlay and shared play engine
- [ ] Grant overlay permission, start the companion, stop it, and start it again.
- [ ] Confirm the companion stays visible over another app.
- [ ] Drag, release, flick, tap, pet, boop, tickle, catch, and juggle.
- [ ] Test walking, running, climbing, ceiling crawling, jumping, falling, bouncing, landing, recovery, sleep, and wake-up.
- [ ] Open and close the keyboard. Confirm keyboard-aware climbing stays above the IME.
- [ ] Test gyroscope steering if the device has the required sensor.
- [ ] Test surprise visitors and top-edge resting places.

## Retained character roster
- [ ] Test Pet, Pimon, Hsin, and MonoPixelArt Test Warrior.
- [ ] Test Abby and Red Bouncer: portrait, idle, walk/run, jump/fall, climb/ceiling crawl, reactions, sleep, and directional flipping.
- [ ] Observe special-character idle rotations and one-shot actions for awkward pacing or stuck animations.
- [ ] Create a custom familiar using each available foundation and verify its name, personality, tint, and accessory.
- [ ] Toggle Clean mode. Confirm the decorative theme overlay hides and the character remains visible.

## Progress and persistence
- [ ] Earn Bond/Play progress, steps, a reward, and an achievement.
- [ ] Open the discovery journal, search, and change category filters.
- [ ] Close and reopen the app. Confirm retained progress and settings remain.

## Backup and restore
- [ ] Export a JSON backup to a user-selected folder.
- [ ] Restore the backup and confirm retained progress, settings, and custom familiar data remain intact.
- [ ] If scheduled backup is enabled, confirm its status and error messages are understandable.

## Final checks
- [ ] Revoke overlay permission and confirm the app handles it without crashing.
- [ ] Background the app while the overlay is running, then return.
- [ ] Record device model, Android version, and any crash/error text.

CI verifies configured tests and debug/release APK assembly. It does not replace these physical-device checks.
