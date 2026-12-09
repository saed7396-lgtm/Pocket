# Pocket Familiar

A free, ad-free Android companion app where animated characters live in a floating overlay above other apps.

Package: com.mikazuki.pocketfamiliar  
Min SDK: 26 (Android 8.0)  
Target SDK: 35 (Android 15)

## Current character roster

- Pet
- Pimon
- Hsin
- MonoPixelArt · Test Warrior
- Abby
- Red Bouncer
- Custom Familiar, created from Pet, Pimon, or Hsin as a foundation

The retired character set and its associated story, unlock, and day/night-form systems have been removed from the development branch. Existing installs migrate retired selections to Pet. Progress belonging to retained characters and saved custom familiars is preserved.

## App navigation

The redesigned interface has four main destinations:

- **Home:** active companion preview, current companion name, steps, best juggle, phone battery state, and overlay start/stop controls.
- **Characters:** a categorized gallery of retained companions and custom familiars. Cards use the in-app animation renderer for live previews rather than static artwork. The category labels are **Companions**, **Special Companions**, **Experimental**, and **My Creation**.
- **Collection:** an achievement-focused collection with icons, descriptions, completion/locked states, progress totals, and character filtering. Character profiles also surface individual progress, achievements, and discovery/memory history.
- **Settings:** app preferences and direct shortcuts to Android overlay permission, activity-recognition permission (where supported), and the app's Android permission settings.

The old visible Developer Tools, Gifts, and Theme Rewards sections are no longer part of the main UI. This is a UI cleanup, not a deletion of unrelated shared gameplay or persistence code. The custom familiar creator and backup/restore controls remain available in the Collection/workshop area.

### Glass interface

The Home, Characters, Collection, workshop, Settings, and bottom navigation surfaces use a shared glass treatment: live backdrop blur, translucent multi-tone fills, subtle material noise, soft elevation, rounded clipping, and fine edge highlights. Ambient colour fields sit behind the content so the glass has something to refract visually rather than floating over a flat sheet. The implementation uses Haze 1.6.10, chosen to fit the app's current Android/Compose toolchain without a major platform migration. Overlay rendering now adapts its update cadence to the current activity, slows ambient updates further in Android Battery Saver, and pauses animation/physics work while the display is off. Gyroscope sensors are unregistered while the display is non-interactive. Visual quality, scrolling smoothness, and real-world battery impact still require physical-device validation.

## Gameplay

- Persistent overlay with walking, running, climbing, ceiling crawling, sleeping, falling, jumping, grabbing, throwing, bouncing, landing, and recovery.
- Touch play: tap, pet, boop, tickle, catch, juggle, and trick throws.
- Shared physics and behavior state machine, with per-character physics and preferences.
- Per-character Bond/Play progression, steps, achievements, Charms, and discovery journal. Legacy reward data remains in persistence where needed, but the removed reward UI is not exposed in the redesigned navigation.
- Music, battery, charging, keyboard, and gyroscope reactions.
- Clean mode to hide the decorative theme overlay, plus size/speed controls, surprise visitors, and favorite resting places.
- Custom companion creator with name, personality, tint, and procedural accessories.
- Manual JSON backup/restore and optional scheduled backup to a user-selected folder.

## Architecture

The character roster is separate from the shared play engine. Removing a character does not remove the common systems used by the remaining characters.

- model: character profiles, settings, progression rules, and rewards.
- data: settings, progress, memories, gameplay counters, and backup persistence.
- pet/behavior: shared behavior state machine.
- pet/physics: shared movement and collision simulation.
- pet/animation: animation frame and strip primitives.
- overlay: character rendering and overlay windows.
- service: overlay lifecycle, input, sensors, music, battery, and keyboard behavior.
- ui: Compose navigation, character gallery/profiles, collection, and settings.

Abby and Red Bouncer use the manifest-driven special-character animation runtime. Other retained companions use their bundled animation strips. Gallery previews reuse the same renderer and animation assets as the overlay. Core gameplay remains offline-capable.

## Build and test

Run the following Gradle tasks:
- ./gradlew testDebugUnitTest
- ./gradlew assembleDebug
- ./gradlew assembleRelease

GitHub Actions runs Android validation on changes to pocket-development. CI success verifies the configured tests and APK assembly; it does not replace physical-device visual and interaction checks.

**Current development version:** 0.3.5 (versionCode 3005). This is a development-branch build, not a published release.

**Device smoke test:** v0.3.3 was installed and launched successfully on a Xiaomi 13T Pro running Android 16. The Red Bouncer floating companion was confirmed visible and animating on-screen. This verifies basic installation, launch, and overlay rendering only. The broader checks in `docs/FINAL_DEVICE_TEST_CHECKLIST.md`, including touch interactions, permissions, gallery/profile behavior, persistence, and backup/restore, remain open.

## Development policy

- Active development: pocket-development
- Stable release: https://github.com/saed7396-lgtm/Pocket/releases/tag/v0.3.2
- Development release: https://github.com/saed7396-lgtm/Pocket/releases/tag/v0.3.3
- main and the published stable release remain untouched by development-branch work.

See the implementation roadmap, device checklist, and changelog in this repository.


### Music playback detection

Music detection prefers Android active media sessions when the user enables Notification Access in Settings. The permission is optional; AudioManager activity detection remains as a fallback. Playback transitions are debounced (shorter confirmation for start, longer for stop), and music animation only takes over calm states so movement, physics, and direct interactions remain in control. Pocket Familiar does not read or store notification text.


### Music animation behavior

While media is playing, each familiar performs short phrases instead of cycling a fixed queue: groove actions lead, expressive or playful actions add accents, recent actions are avoided, and a brief idle pose creates a natural breath between phrases. Each character keeps its own performance state. New manifest-based characters inherit sensible defaults or can define `music_animation_order`, `music_performance_style` (`calm`, `playful`, or `energetic`), and optional `music_animation_roles`. Touch, dragging, and physics-driven movement take priority. This is animation choreography, not beat/BPM synchronization; no microphone permission, audio capture, or recording is used. Device-level playback detection still needs physical testing.


### Autonomous high-jump behavior

Grounded companions can occasionally perform an automatic high jump while idle, walking, or running. The behavior uses the existing per-character jump animation and shared upward physics, then hands off to the existing falling and landing animations. It does not require new sprite assets and yields to touch, dragging, climbing, sleep, music, and other active interactions. Jump frequency and visual pacing still need physical-device validation.
