# Pocket Familiar: Autonomous Development Contract

This document defines how to continue the existing Pocket Familiar Android project. The live implementation status is recorded in docs/ROADMAP_IMPLEMENTATION_STATUS.md.

## Mission

Improve the existing native Android application in-place. Do not replace it with a demo, unrelated rewrite, or static mock-up. Implement real, persistent functionality and integrate it with the current app.

## Repository constraints

- Repository: https://github.com/saed7396-lgtm/Pocket
- Active branch: pocket-development
- Package: com.mikazuki.pocketfamiliar
- Kotlin, Android, and Jetpack Compose.
- Keep all development commits on pocket-development.
- Never modify, reset, merge into, or publish from main.
- Preserve the published v0.3.2 release.
- Avoid unnecessary dependencies, paid APIs, mandatory accounts, and network requirements for core gameplay.
- Do not claim tests or builds passed without checking their actual results.
- Do not remove existing working functionality merely to make a build pass.

## Current roster

The only built-in selectable characters are:
- Pet
- Pimon
- Hsin
- MonoPixelArt Test Warrior
- Abby
- Red Bouncer

The custom familiar creator supports Pet, Pimon, and Hsin as foundations.

Do not reintroduce the retired characters or their associated content: Emi, Kaelani, Mira, their night forms, Seraphi's forms, The Wolf, Owl/Rabbit/Frog Spirits, Familiar, Moonwing, Shinobu Kocho, or Shinobu Oshino. Their story, unlock, and day/night form systems have been retired from this branch.

## Shared systems to preserve

The roster is separate from the common play engine. Preserve and improve:
- Overlay lifecycle, permission handling, and foreground service.
- Behavior state machine and autonomous behavior.
- Physics, gravity, wall/floor collision, bouncing, throwing, catching, and dragging.
- Animation frame/strip primitives and state-to-animation routing.
- Character rendering, procedural motion, and overlay windows.
- Touch interactions, rewards, achievements, steps, gifts, and per-character progression.
- Discovery journal, settings, backup/restore, battery and music reactions.
- Clean mode that hides the decorative theme overlay without hiding the active character.
- Keyboard-aware climbing, gyroscope steering, visitors, and top-edge resting.
- Custom familiar creation and its saved appearance/personality.

A character-specific asset or profile may be removed only after confirming it is not a shared dependency. If a removed character supplied a generic helper, replace that dependency with a retained asset/profile before deleting the original resource.

## Engineering requirements

- Keep model, persistence, animation, physics, overlay/service, and Compose UI concerns separated.
- Avoid main-thread blocking, leaked jobs/receivers/windows, unsafe background work, and unnecessary polling.
- Handle process death, permission revocation, upgrades, missing assets, invalid persisted IDs, and backup restore.
- Use safe fallbacks for missing animation assets.
- Keep user-created familiar data and retained-character progress intact during migrations.
- Update README, changelog, roadmap, device checklist, and asset credits when behavior changes.
- Add focused tests for progression, persistence, animation slicing/state routing, and edge cases.

## Execution protocol

1. Inspect the current branch, README, roadmap, relevant source, tests, assets, and CI configuration.
2. Build a gap list from the actual implementation.
3. Make focused changes on pocket-development, preserving shared systems.
4. Run unit tests, static checks available in the project, and debug/release APK assembly.
5. Fix actionable failures and rerun the checks.
6. Inspect the actual GitHub Actions run and artifacts.
7. Update documentation to match the code.
8. Verify the branch head and confirm main and v0.3.2 remain untouched.
9. Report exact commits, tests, build results, artifacts, and remaining device checks.

CI success proves only the configured tests and build steps. Physical-device visual and interaction testing must be recorded separately.
