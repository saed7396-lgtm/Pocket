# Roadmap implementation status

This document records the current implementation on `pocket-development`. Current development version: **0.4.2** (versionCode 4002; development branch only). The active roster is Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, Red Bouncer, and user-created custom familiars.

## Current implementation

| Area | Current implementation | Remaining gap |
|---|---|---|
| Shared play engine | One behavior state machine drives idle, walking, running, climbing, ceiling crawling, jumping, falling, held, thrown, landing, recovery, sleeping, music, charging, and low-battery states. | Continue regression testing as the roster and UI evolve. |
| Physics and touch play | Shared physics engine supports gravity, wall/floor collision, bouncing, dragging, throwing, catches, juggling, keyboard-aware movement, optional gyroscope steering, and occasional autonomous high jumps from grounded locomotion states. High jumps reuse existing jump/fall/land animations. | Physical-device tuning of jump height/frequency across screen sizes and character profiles, plus keyboard and sensor behavior. |
| Character profiles | Six built-in profiles: Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, and Red Bouncer. Each retains its own artwork, animation mapping, behavior preferences, and physical profile. | Validate every retained profile and profile-page data on-device. |
| Animation runtime | Strip/atlas frame primitives are shared. Abby and Red Bouncer use the manifest-driven SpecialCharacter controller with state/action category routing and safe fallbacks. | Check pacing, directional flips, one-shot completion, and fallback appearance on-device. |
| Character gallery | Dedicated Characters tab groups companions into **Companions**, **Special Companions**, **Experimental**, and **My Creation**. Gallery cards use the real PetView renderer and cycle through idle, walking, happy, jumping, and sleeping previews. | Verify preview smoothness, lifecycle cleanup, category membership, and scrolling performance on-device. |
| Character profile pages | Selecting a character opens a profile with a live preview, progress summary, achievements, and memory/discovery history. | Profile progress, memories, and achievement counts refresh from local repositories every 1.5 seconds while the profile page is active. Verify refresh timing, lifecycle cancellation, and persistence after restart/backup restore on-device. |
| Collection and achievements | Dedicated Collection tab presents icon-led achievement cards, descriptions, locked/completed states, overall progress, and per-character filtering. Custom familiar creation and backup/restore controls remain accessible in this area. | Verify achievement unlock state, filtering, accessibility/readability, and custom familiar refresh on-device. |
| Progression and rewards | Per-character Bond/Play progression, steps, Charms, achievements, and reward calculations remain in the data/model layer. | The old Gifts and Theme Rewards UI is removed. Review any remaining legacy reward data/API only if it becomes unused or causes confusion; do not delete persistence blindly. |
| Memories and discoveries | Local per-character discovery journal with timestamps, categories, descriptions, newest-first ordering, filtering, and text search. Profile pages expose the character's memory/discovery history. | Profile pages refresh repository-backed memories while active; verify that new entries appear promptly and remain correct after app restart and backup restore. |
| Settings and permissions | Five swipeable categories (Access, Movement, Display, Behavior, Visitors) with a scrollable tab strip. Tapping a tab or swiping left/right navigates between categories. Access includes direct Android shortcuts for overlay, activity-recognition, and app permission settings. | Verify horizontal swipe/tab synchronization, vertical scrolling within each category, Android-version behavior, denied/revoked permissions, and return-to-app refresh on-device. |
| Wallpaper glass interface | Translucent activity window displays the actual Android system wallpaper behind the app. The Compose root remains transparent so Android 12+ system background blur can extend across the full activity; translucent cards and navigation sit above it with theme-aware text. | Confirm full-screen wallpaper visibility, system blur availability, text contrast, scrolling frame pacing, and battery impact on-device. |
| Custom familiar creator | Name, Pet/Pimon/Hsin foundation, Playful/Calm/Social/Balanced behavior, tint, and procedural accessory choices persist and apply to the live overlay. | Original sprite authoring and custom animation authoring are not implemented. |
| Music reactions | Optional active media-session detection with AudioManager fallback and debounced transitions. Each familiar has an ordered music animation playlist with an independent cursor; available dance, expressive, play, and interaction animations are sequenced. Music-owned actions yield immediately to touch and physics. | Physical-device detection/pacing verification remains open. Track metadata and beat/BPM analysis are not implemented. |
| Battery reactions | Battery monitor drives charging and low-battery behavior. Overlay frame pacing adapts to movement/state and Android Battery Saver; the animation/physics loop sleeps with the display off, and gyroscope listeners are disabled while the display is non-interactive. | Verify thresholds, visual transitions, screen-off/resume behavior, Battery Saver pacing, and actual battery/thermal impact on-device. |
| Backup and restore | Manual JSON export/import plus optional scheduled backup to a user-selected Storage Access Framework folder. | Provider reliability and Android background scheduling vary by device and cloud provider. |
| Surprise visitors and resting | Optional companion visitors, top-edge resting places, size multiplier, and frequency controls. | Verify multi-overlay stability and battery impact. |
| Main navigation | Four destinations: Home, Characters, Collection, and Settings. Visible Developer Tools, Gifts, and Theme Rewards sections were removed from the UI. | Confirm navigation/back behavior and ensure no orphaned visible entry points remain. |

## Retired systems

The following character-specific content has been removed from this branch: Emi, Kaelani, Mira and their night forms; Seraphi Base/Ascended/Restored forms; The Wolf; Owl, Rabbit, and Frog Spirits; Familiar; Moonwing; Shinobu Kocho; and Shinobu Oshino.

Their character artwork, story content, unlock logic, and day/night switching were removed. Shared gameplay systems were retained and are still used by the remaining characters.

## Data migration

- Old selected IDs for retired characters normalize to Pet.
- Retired-character progress, gameplay counters, and memories are cleared on upgrade.
- Progress for Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, Red Bouncer, and saved custom familiars is preserved.
- Existing custom familiar foundations that referenced a retired character migrate to Pet.
- Backup restore also normalizes retired character IDs.
- Removing visible Gifts/Theme Rewards UI does not by itself delete legacy reward persistence or shared progression calculations.

## Latest UI and device validation

- UI implementation commit: `597f37813cdd7acb853ac70394927b3cdab25e60`.
- Android validation run #405 passed on that commit, including configured unit tests and debug/release APK assembly.
- Android validation run #421 passed after the release-workflow safeguards were updated.
- Signed v0.3.3 release workflow completed successfully and published the v0.3.3 APK.
- **Physical-device smoke test completed:** Xiaomi 13T Pro running Android 16 successfully installed and launched v0.3.3 after a fresh redownload. The Red Bouncer floating companion was visible and animating on-screen.
- This is a limited smoke test, not full device validation. Touch/gesture behavior, start-stop lifecycle, gallery previews, character profiles, collection, permission shortcuts, persistence, migration, and backup/restore remain unverified on-device. Track them in `docs/FINAL_DEVICE_TEST_CHECKLIST.md`.

## Branch and verification policy

- Development changes stay on pocket-development.
- main and the published v0.3.2 release remain untouched.
- Backup restore is user-initiated through Android's document picker.
- CI validates configured unit tests and debug/release APK assembly.
- CI success does not replace physical-device visual, interaction, lifecycle, and migration checks.


## Music playback detection hardening

- [x] Optional active-media-session detection through Android Notification Access.
- [x] Keep AudioManager as a no-extra-permission fallback.
- [x] Debounce playback start/stop signals to filter transient audio-focus gaps.
- [x] Keep music animation from taking over walking, climbing, direct interactions, or physics states.
- [ ] Verify playback detection on-device across multiple music apps and screen-off/background playback. This remains unverified; playlist implementation proceeded without that device test.
- [x] Implement per-character phrase-based music choreography with independent performance state, animation-derived timing, expressive accents, anti-repeat selection, and idle-pose rests.


## Glass interface

- [x] Add a reusable glass surface and shared backdrop state.
- [x] Make the activity window translucent and request the actual system wallpaper behind the app.
- [x] Apply Android 12+ system background blur to the wallpaper behind the window, with a translucent fallback when cross-window blur is disabled.
- [x] Reduce card fill opacity so the wallpaper remains visible through the glass.
- [x] Add ambient background gradients, soft shadows, noise, and thin edge highlights.
- [x] Keep the effect on the existing Android/Compose toolchain rather than requiring a major platform migration.
- [x] Add adaptive overlay frame pacing, reduced ambient update frequency in Android Battery Saver, screen-off simulation pause, and screen-off gyroscope unregistration.
- [ ] Check contrast, clipping, animation-preview readability, scroll smoothness, and battery/thermal impact on physical devices.


## Autonomous high jumps

- [x] Add occasional automatic high jumps from grounded idle, walking, and running states.
- [x] Reuse the existing jump animation and shared physics; normal airborne movement then uses each character's fall animation and existing landing sequence.
- [x] Keep the behavior out of sleep, music, climbing, keyboard, rest, visitor, and inverted-gravity situations.
- [ ] Tune high-jump frequency, height, and visual transitions on a physical device for each character.


## Future character music integration

- [x] Manifest-driven special characters load their music profile from the selected character ID; unavailable animation categories are skipped.
- [x] Packs can customize `music_animation_order`, `music_performance_style` (`calm`, `playful`, or `energetic`), and optional `music_animation_roles` (`groove`, `accent`, or `playful`).
- [x] Built-in profiles use the same profile-driven settings. No music-specific character-ID registration or service edits are needed; a new character still needs normal roster/gallery onboarding.
- [x] Phrase choreography adds anti-repeat selection, varied animation timing, and an idle-pose rest between phrases.
- [x] No microphone permission, audio capture, or recording is used. Beat/BPM synchronization remains future work.

## Incoming character requests

- [x] **Sonic source pack** — 30 animation categories / 240 normalized frames, manifest and UI avatar generated; importer validation passed.
- [ ] **Sonic runtime verification** — confirm roster, gallery category, profile page and on-screen animation behavior in the Android build.
- [ ] **Horror-themed character** — planned incoming character; specific character/design to be decided.

Both additions must receive the full character integration: in-app animation assets, a usable UI portrait/avatar, gallery category placement, profile page support, and appropriate animation/runtime configuration.
