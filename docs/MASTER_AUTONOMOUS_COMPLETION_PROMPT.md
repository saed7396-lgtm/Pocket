# Pocket Familiar: Stabilization and Maintenance Contract

This document governs work on the existing Pocket Familiar Android project. It is not permission to rewrite the app, add characters, or start a feature sprint.

## Repository and release safety

- Repository: https://github.com/saed7396-lgtm/Pocket
- Active branch: \`pocket-development\`
- Package: \`com.mikazuki.pocketfamiliar\`
- Stack: Kotlin, Android, Jetpack Compose.
- Keep every development commit on \`pocket-development\`.
- Never merge, reset, force-push, or otherwise modify \`main\`.
- Preserve the published v0.4.3 release and its tag.
- Do not execute \`.github/workflows/import-pocket-familiar.yml\`. It is a destructive import workflow that can replace repository contents and push to \`main\`. Recommend disabling it through GitHub Actions settings.
- Do not publish a new release automatically. Prepare and verify a candidate first.
- Do not introduce paid APIs, accounts, unnecessary dependencies, or runtime network requirements.
- Do not claim tests, builds, visual inspection, signing, or device checks passed without actual evidence.

## Non-negotiable asset and data rules

- Preserve working functionality.
- Do not add new characters or major features during stabilization.
- Preserve original character artwork, models, proportions, and animation identity.
- Never stretch, distort, or arbitrarily crop character artwork.
- Never delete original source archives or licensed source materials.
- Stage and validate complete generated packs before replacing existing output.
- Never destroy retained-character progress, achievements, memories, settings, or saved custom familiars during migration or restore.
- Prefer small, reversible changes over rewrites and avoid overengineering.

## Actual built-in roster

Exactly nine built-in characters:

- **Companions:** Pet, Pimon, Hsin, Blue-haired Girl.
- **Special Companions:** Abby, Red Bouncer, Sonic.
- **Experimental:** MonoPixelArt Test Warrior, Male Hero.

Custom familiars remain supported. Their current foundations are Pet, Pimon, and Hsin.

Do not reintroduce retired character/story/day-night systems during this stabilization cycle.

## Stabilization priorities

1. **Repository safety:** inspect workflows, branch settings, required checks, tags, and release source selection. Keep development and release workflow responsibilities separate.
2. **Documentation:** reconcile README, changelog, roadmap, device checklist, autonomous completion contract, and asset credits with the actual code and nine-character roster.
3. **Build reproducibility:** run importers before resource compilation; keep generated resources out of source control; provide clear Python/Pillow errors; make imports deterministic and safe to repeat; clean only known generated outputs.
4. **Assets:** validate ZIP CRC, manifests, frame counts/dimensions, PNG decoding, transparency, visible content, alpha bounds, edge clearance, scale, baseline, avatars, routing, pacing, and loops. Generate contact sheets and inspect them.
5. **Sonic:** audit all 30 categories and 240 frames. Verify both source-pack integrity and runtime routing, clipping, scale, loop/pacing, and character consistency.
6. **Abby:** inspect the conversion workflow for shared scale/baseline and correct final manifest totals after all replacement animations are applied.
7. **Runtime:** audit PetRegistry metadata, SpecialCharacterRepository, PetView, PetOverlayManager, PetOverlayService, state machine, physics, gallery/profile previews, and cleanup.
8. **Progression/persistence:** audit Bond/Play XP, levels, Charms, achievements, memories, steps, custom familiars, migration, backup, and restore. Fix ignored XP or remove obsolete behavior cleanly.
9. **Testing/CI:** add focused tests, Python importer validation, Android Lint, unit tests, debug/release APK assembly, and release signing-certificate verification.
10. **Physical device:** use Xiaomi 13T Pro as primary and another Android configuration when possible. Record actual failures and observations.

## Runtime invariants

- Repeated service start commands must not duplicate receiver/listener registration.
- Stop/destroy must clean overlay windows, jobs, receivers, sensors, and callbacks.
- Missing special-character assets must produce diagnostics and must not silently show unrelated character art.
- Gallery portraits/previews must correspond to the selected character.
- Touch and physics actions outrank ambient and music animations.
- Shared behavior/physics/rendering systems remain separate from character-specific manifests and art.
- Saved custom familiars and retained-character progress must survive migration.

## Required verification

Run the configured Python importer tests, Android unit tests, Android Lint, debug APK assembly, release APK assembly, and release certificate verification. Inspect the actual GitHub Actions jobs and artifacts.

A clean checkout must build using the documented procedure. A build that succeeds only because generated files already exist in a developer workspace is not reproducible.

Physical-device verification must include installation/upgrade, permissions, overlay lifecycle, all retained characters, gallery/profile previews, Sonic's key animations, clipping/scale/directional flipping, touch/physics, music, battery/screen-off, settings, custom familiar creation, achievements, memories, progression, and backup/restore.

## Final report

Report:
- exact development branch head and commit IDs;
- confirmation that \`main\` and v0.4.3 remain untouched;
- workflow and branch-protection findings;
- completed fixes and files changed;
- actual importer, unit-test, Lint, debug/release build, and signature results;
- GitHub Actions run IDs and artifacts;
- unresolved defects and license questions;
- required physical-device checks.

Do not publish another release without explicit approval after the candidate is verified.
