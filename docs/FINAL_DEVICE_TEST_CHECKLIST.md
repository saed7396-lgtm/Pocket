# Pocket Familiar: Device Test Checklist

Use the v0.3.3 release APK for the current physical-device smoke test. Test on a physical Android 8+ device.

## Initial v0.3.3 smoke test result

**Completed on 2026-12-09:** Xiaomi 13T Pro, Android 16.

- [x] Downloaded and installed v0.3.3 successfully after redownloading the APK.
- [x] Launched the app successfully.
- [x] Confirmed the Red Bouncer floating companion appears and animates on-screen.

The first downloaded copy was rejected as invalid by Android. A fresh download installed successfully. The successful second download is the one tested here.

This confirms basic package installation, app launch, and visible overlay animation. It does not mean the full checklist below has passed.

## Install, upgrade, and migration
- [x] Install the v0.3.3 APK and confirm first launch does not crash.
- [ ] Upgrade over an older installation with a retired character selected. Confirm it falls back to Pet.
- [ ] Confirm retained character progress and saved custom familiars remain available.
- [ ] Confirm retired-character entries no longer appear in the selector or gallery.
- [ ] Confirm the four bottom destinations appear: Home, Characters, Collection, and Settings.
- [ ] Confirm the device's actual home-screen wallpaper is visible behind the app on Home, Characters, Collection, and Settings, rather than a generated gradient.
- [ ] On Android 12+, confirm the wallpaper is blurred behind the translucent app window. If system cross-window blur is disabled, confirm the wallpaper remains visible and the app stays readable.
- [ ] Confirm glass cards and bottom navigation remain translucent over the wallpaper, with readable text and icons.
- [ ] Test both system light and dark themes. Confirm headings, body text, labels, buttons, selected states, and text on tinted glass cards switch to readable matching colours without white-on-light or dark-on-dark text.
- [ ] Scroll each screen and watch for blur flicker, clipped rounded corners, blank regions, frame drops, or excessive battery/heat. Repeat with character previews animating.

## Battery and thermal behavior
- [ ] Leave the overlay idle for 10 minutes with the screen on. Confirm it remains animated without unnecessary rapid movement or visible stutter.
- [ ] Test active walking, running, dragging, and throwing. Confirm movement remains responsive at the faster update cadence.
- [ ] Enable Android Battery Saver. Confirm idle animation work is reduced while touch and movement remain usable.
- [ ] Turn the display off for several minutes, then wake it. Confirm animation/physics work resumes promptly without a large jump or position glitch.
- [ ] If gyroscope steering is enabled, confirm sensor-driven movement stops while the display is off and resumes when the display is interactive.
- [ ] Compare battery drain and device temperature during idle overlay, active play, and overlay stopped. Record the test duration and battery percentage.
- [ ] Scroll the glass UI with Battery Saver on and off. Check blur smoothness, frame drops, and heat.

## Home and navigation
- [ ] Confirm Home shows the active companion preview, companion name, steps, best juggle, battery state, and overlay controls.
- [ ] Move between all four main tabs and confirm content is not clipped or hidden behind the navigation bar.
- [ ] In Settings, tap each category tab (Access, Movement, Display, Behavior, Visitors) and confirm the matching options appear.
- [ ] Swipe left and right between Settings categories. Confirm the selected tab indicator follows the page and the correct options remain visible.
- [ ] Vertically scroll long Settings categories, then swipe horizontally. Confirm vertical scrolling does not block horizontal category navigation.
- [ ] Use Android Back from a character profile and confirm it returns to the gallery rather than unexpectedly exiting.
- [ ] Rotate/recreate the activity if supported by the device setup and confirm the selected tab/profile behaves sensibly.

## Character gallery and profiles
- [ ] Confirm the exact category labels appear: Companions, Special Companions, Experimental, and My Creation (when a custom familiar exists).
- [ ] Confirm each gallery card displays the correct character and a live animation preview, not a static image.
- [ ] Observe idle, walking, happy, jumping, and sleeping preview states. Check for blank frames, incorrect character art, flicker, or stuck states.
- [ ] Scroll through the full gallery and check animation smoothness, touch response, and memory/battery impact.
- [ ] Open every character profile and confirm the correct name, live preview, progress values, achievements, and memory/discovery history.
- [ ] Earn progress or a discovery, return to the profile, and confirm the displayed information refreshes.
- [ ] Check custom familiar profiles after creation and confirm they appear under My Creations.

## Collection and achievements
- [ ] Confirm achievement cards show an icon, title, description, and locked/completed state.
- [ ] Confirm overall collection progress is plausible and updates after earning an achievement.
- [ ] Filter by character and confirm the correct achievements appear for each selection.
- [ ] Confirm locked achievements do not appear completed and completed achievements remain completed after app restart.
- [ ] Confirm the custom familiar creator and backup/restore controls remain accessible.
- [ ] Confirm the removed Developer Tools, Gifts, and Theme Rewards sections are no longer exposed in the UI.

## Settings and Android permissions
- [ ] Open the overlay-permission shortcut and confirm it opens this app's Android overlay settings.
- [ ] Return to Pocket Familiar and confirm permission status refreshes correctly.
- [ ] On Android Q or later, open the activity-recognition permission shortcut and confirm it opens the relevant app permission page.
- [ ] Open the general app-permissions shortcut and confirm Android displays this app's system settings.
- [ ] Deny or revoke permissions and confirm the app explains/handles the missing permission without crashing.
- [ ] Confirm shortcuts do not claim permission is granted when Android reports it is denied.

## Overlay and shared play engine
- [ ] Grant overlay permission, start the companion, stop it, and start it again.
- [x] Confirm the companion is visible and animating on-screen.
- [ ] Drag, release, flick, tap, pet, boop, tickle, catch, and juggle.
- [ ] Test walking, running, climbing, ceiling crawling, manual jumping, automatic high jumps, falling, bouncing, landing, recovery, sleep, and wake-up. Leave the companion idle/walking for at least one cooldown window and confirm the high jump starts naturally, rises clearly, and lands without clipping or interrupting touch.
- [ ] Open and close the keyboard. Confirm keyboard-aware climbing stays above the IME.
- [ ] Test gyroscope steering if the device has the required sensor.
- [ ] Test surprise visitors and top-edge resting places.
- [ ] Confirm gallery previews do not start or stop the actual floating overlay service.

## Music playback and character reactions
- [ ] With Notification Access disabled, play music in a supported app and confirm AudioManager fallback behavior.
- [ ] Enable this app's Notification Access shortcut, then confirm active media-session detection starts music reactions.
- [ ] Test at least two different music apps, including one that continues playback in the background.
- [ ] Turn the screen off and back on during playback; confirm detection remains stable.
- [ ] Pause, resume, switch tracks, and stop playback. Confirm start/stop debounce avoids flicker and reactions stop after playback ends.
- [ ] Revoke Notification Access during or between playback sessions. Confirm the app falls back safely without crashing.
- [ ] Confirm music reactions wait for a calm state and never take over walking, climbing, falling, jumping, touch, dragging, throwing, or other physics-driven actions.
- [ ] Confirm each character uses only its available music animation categories and returns to an idle pose between phrases.
- [ ] Compare at least one calm, playful, and energetic profile if available. Check that phrase length and rest timing differ.
- [ ] Confirm music reactions do not request microphone permission, record audio, or claim beat/BPM synchronization.

## Retained character roster
- [ ] Test Pet, Pimon, Hsin, and MonoPixelArt Test Warrior.
- [ ] Test Abby and Red Bouncer: portrait, idle, walk/run, jump/fall, climb/ceiling crawl, reactions, sleep, and directional flipping.
- [ ] Observe special-character idle rotations and one-shot actions for awkward pacing or stuck animations.
- [ ] Create a custom familiar using each available foundation and verify its name, personality, tint, and accessory.
- [ ] Toggle Clean mode. Confirm the decorative theme overlay hides and the character remains visible.

## Progress and persistence
- [ ] Earn Bond/Play progress, steps, a reward, and an achievement.
- [ ] Open the discovery journal, search, and change category filters.
- [ ] Close and reopen the app. Confirm retained progress, memories, and settings remain.

## Backup and restore
- [ ] Export a JSON backup to a user-selected folder.
- [ ] Restore the backup and confirm retained progress, settings, memories, and custom familiar data remain intact.
- [ ] If scheduled backup is enabled, confirm its status and error messages are understandable.

## Final checks
- [ ] Revoke overlay permission and confirm the app handles it without crashing.
- [ ] Background the app while the overlay is running, then return.
- [ ] Record device model, Android version, and any crash/error text.

CI verifies configured tests and debug/release APK assembly. It does not replace these physical-device checks.
