# Pocket Familiar: Master Autonomous Completion Prompt

This document is the consolidated execution specification for completing the existing Pocket Familiar Android project. It is an engineering contract, while `docs/ROADMAP_IMPLEMENTATION_STATUS.md` is the authoritative live status tracker. Keep both synchronized with source.

## Mission

Complete the existing Android application in-place. Do not replace it with a demo, prototype, unrelated rewrite, or static mock-up. Every claimed feature must be implemented as real, persistent, usable Android functionality and integrated into the current application.

## Repository and immutable constraints

- Repository: https://github.com/saed7396-lgtm/Pocket
- Development branch: `pocket-development`
- Package/application ID: `com.mikazuki.pocketfamiliar`
- Platform: native Android, Kotlin, Jetpack Compose.
- Keep all development commits on `pocket-development`.
- Never commit to, merge into, rebase, reset, or otherwise modify `main`.
- Preserve the existing architecture, project identity, canon, MIT license, existing user data, DataStore/preferences, overlay service, and working functionality.
- Prefer additive, reversible changes. Avoid unnecessary dependencies, paid APIs, mandatory accounts, and network requirements for core gameplay.
- Do not ask the user to make routine implementation decisions, do not pause for approval, and do not stop after planning. Make sensible engineering decisions and continue through implementation.
- Do not claim a feature is complete when only its UI, placeholder, static illustration, procedural effect, or documentation exists.
- Reuse existing project assets where appropriate. Do not replace Emi, Kaelani, Mira, or Seraphi with generic unrelated characters.
- Do not remove existing functionality merely to make a build pass.

## Product identity and gameplay

Pocket Familiar is a free, ad-free Android companion in which animated familiars inhabit a persistent floating overlay above other apps. The core loop includes autonomous behavior, touch interaction, movement/physics, Bond and Play progression, gifts, achievements, memories, discoveries, character preferences, and a light story.

Preserve and improve:
- Persistent overlay lifecycle and permission flow.
- Walking, running, climbing, sleeping, falling, grabbing, throwing, bouncing, landing, and recovery.
- Tap, boop, pet, tickle, catch, juggling, airtime, and trick-throw interactions.
- Per-character behavior, preferences, physics, and saved progression.
- Bond XP, Play XP, Charms, gifts, achievements, steps/activity rewards, and discovery journal.
- Battery, charging, low-battery, walking, and music reaction hooks.
- Settings, accessibility, backup/restore, and reliable state recovery after process death.

Progression philosophy:
- Normal life should be rewarded, never dictated.
- Every activity can progress every character.
- Favorite activities may grant modest bonuses and special reactions.
- Non-preferred activities never subtract XP.
- No punishment for missed streaks or inactivity.
- Do not add manipulative streak pressure, paywalls, ads, or paid service dependencies.

## Canon and character requirements

### Emi, Kaelani, and Mira (EMK)

- Preserve each attendant's distinct personality, behavior, preferences, physics, visual identity, and lore.
- Day form: humanoid/chibi attendant form.
- Night form: anime spirit-animal form.
- Support automatic local-time switching (day 06:00–17:59, night 18:00–05:59), plus persisted manual Day, Night, and Automatic selection.
- Keep the chosen mode consistent across app UI, overlay runtime, process restarts, and backup/restore.
- Package genuine character-specific multi-frame animation strips/atlases for both forms and their meaningful actions: idle, walk, run, jump/land, signature action, happy/reaction, sleep, and recovery where appropriate.
- Validate frame dimensions, strip slicing, frame order, transparency, cropping, frame timing, and runtime state mapping.
- Missing optional art must fail safely and transparently; never pretend a static image or procedural bob is a complete animation pack.
- Do not invent character details that contradict `docs/CHARACTER_BIBLE.md` or the existing canon.

### Seraphi Astrea

Seraphi is the Seraphim and Celestial Keeper, boss of Emi, Kaelani, and Mira. Her story begins with her sealed in a small celestial spirit-familiar body. EMK and the player restore her through meaningful relationship progress.

Implement and preserve three distinct progression states:
1. **Base Spirit Form**: available as the initial Seraphi state.
2. **Ascended Seraphim Spirit**: unlock after each attendant has at least one achievement and at least three recorded memories/discoveries.
3. **Restored Human Form**: unlock the final story chapter after each attendant has at least three achievements and at least five recorded memories/discoveries; completing the chapter grants a permanent story/memory reward and unlocks the selectable restored form.

Each form must have its own correct character identity, visual treatment, profile, state behavior, and unlock persistence. Production-quality dedicated artwork and animation are required; reusing the launcher icon/foreground as a character animation is only a temporary placeholder and must remain labelled as such until replaced. Preserve story prerequisites, unlock integrity, and progress through backup/restore.

### Memories and discoveries

- Persist a per-familiar discovery journal.
- Record meaningful Bond, Play, gift, achievement, walking/activity, music, form, and story milestones.
- Preserve timestamps, category, description, and association with the correct familiar.
- Show newest-first entries with a useful full-screen timeline.
- Add category filtering and text search.
- Ensure entries are not duplicated by repeated polling or process recreation.
- Include journal data in backup/restore and validate migration behavior.

### Music reactions

- React to actual playback using Android's permission-safe public playback signals.
- Enter a looping music reaction while playback is active and restore the previous appropriate state when playback ends, without overriding a more recent user interaction.
- Avoid one-shot animations for a state that remains active.
- Add track metadata or beat/BPM synchronization only when a reliable, privacy-conscious API is available and tested. Never claim beat synchronization based solely on `AudioManager.isMusicActive()`.
- Do not request broad notification-listener access merely to decorate the feature.

### Cloud backup and synchronization

- Keep manual JSON export/import.
- Support opt-in scheduled backup/sync to a user-selected Storage Access Framework folder.
- Use WorkManager with appropriate network constraints and Android scheduling limits.
- Make the first sync behavior explicit; provide enable/disable controls and clear last-sync/error status.
- Preserve user-selected folder grants where Android/provider behavior permits.
- Cover settings, gameplay/progression stores, memories, custom familiar, Seraphi unlocks, and story progress.
- Validate schema versions, malformed input, partial writes, duplicate restores, provider failures, revoked permissions, and conflict behavior.
- Cloud sync must remain optional; the app must work offline.

### Original familiar creator

- Provide a usable integrated creator, not just a roadmap card.
- Support name, EMK base/foundation, personality (Playful, Calm, Social, Balanced), visual tint, and accessory selection.
- Persist every choice and apply it to the live overlay and selector.
- Include creator data in backup/restore.
- Expand toward genuinely original sprite/art customization and custom animation authoring without overwriting canon characters.
- Validate names, tint/accessory values, unknown IDs, and restore behavior.

### Additional companions

- Existing Kenney CC0 Owl Spirit, Rabbit Spirit, and Frog Spirit may remain as optional bonus companions with proper attribution/license documentation.
- Do not present static art with procedural motion as bespoke frame animation.
- Keep the canonical EMK and Seraphi work as the priority.

## Engineering and UX quality

- Maintain clear separation between model/canon, persistence, progression, animation, physics, overlay/service, story, and Compose UI.
- Avoid main-thread blocking, unbounded polling, leaked receivers/jobs/windows, and unsafe background work.
- Handle configuration changes, process death, permission revocation, app upgrades, missing resources, and invalid persisted values.
- Keep dynamic resource references protected from resource shrinking.
- Provide meaningful empty, loading, success, and error states.
- Ensure all interactive controls are reachable and understandable.
- Update README, `CHANGELOG.md`, roadmap status, asset documentation, and character documentation whenever implementation changes. Keep the release notes factual and list only changes included in the tagged commit.
- Remove stale comments and descriptions that contradict actual runtime behavior.
- Add unit tests for business rules, progression gates, persistence serialization, animation slicing/state routing, and edge cases.
- Add UI/instrumentation tests where the current project setup supports them.

## Execution protocol

1. Inspect the current repository and branch before editing.
2. Read the README, character bible, roadmap, implementation status, source, tests, asset manifests, and CI configuration.
3. Create or maintain a truthful gap list from actual code, not assumptions.
4. Implement all remaining roadmap items in coherent batches, preserving existing behavior.
5. Use original project assets or properly licensed assets. Any new visual assets must match the canon and be packaged locally for offline use. If an asset cannot be created or integrated, document the exact gap instead of pretending.
6. Do not run the final validation gate until implementation batches are complete, unless a focused test is necessary to diagnose a specific defect.
7. Then run unit tests, lint/static checks available in the project, debug assembly, and release assembly. Fix every actionable failure and rerun.
8. Inspect GitHub Actions results and uploaded artifacts. A successful build proves compilation/tests only, not visual quality or device-level correctness.
9. Commit and push every coherent completed batch to `pocket-development` only.
10. Verify branch comparison against `main`; `main` must remain unchanged.
11. Update the roadmap status with exact implemented behavior and remaining gaps.
12. Report commits, tests, build artifacts, and limitations accurately. Never call the project complete while any required feature or validation remains unfinished.

## Definition of completion

The roadmap is complete only when all required functionality is integrated, persists correctly, has appropriate tests, has canon-consistent packaged character artwork and animation for the promised forms/actions, survives backup/restore and lifecycle changes, and passes debug/release validation. Device-level visual and interaction testing must be explicitly recorded; CI success alone is not the finish line.
