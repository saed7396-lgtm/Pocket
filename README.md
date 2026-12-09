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

## Gameplay

- Persistent overlay with walking, running, climbing, ceiling crawling, sleeping, falling, jumping, grabbing, throwing, bouncing, landing, and recovery.
- Touch play: tap, pet, boop, tickle, catch, juggle, and trick throws.
- Shared physics and behavior state machine, with per-character physics and preferences.
- Per-character Bond/Play progression, steps, gifts, achievements, Charms, and discovery journal.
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
- ui: Compose screens and settings.

Abby and Red Bouncer use the manifest-driven special-character animation runtime. Other retained companions use their bundled animation strips. Core gameplay remains offline-capable.

## Build and test

Run the following Gradle tasks:
- ./gradlew testDebugUnitTest
- ./gradlew assembleDebug
- ./gradlew assembleRelease

GitHub Actions runs Android validation on changes to pocket-development. CI success verifies the configured tests and APK assembly; it does not replace physical-device visual and interaction checks.

## Development policy

- Active development: pocket-development
- Stable release: https://github.com/saed7396-lgtm/Pocket/releases/tag/v0.3.2
- main and the published stable release remain untouched by development-branch work.

See the implementation roadmap, device checklist, and changelog in this repository.
