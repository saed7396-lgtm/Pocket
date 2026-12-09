# Roadmap implementation status

This document records the current implementation on pocket-development. The active roster is Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, Red Bouncer, and user-created custom familiars.

## Current implementation

| Area | Current implementation | Remaining gap |
|---|---|---|
| Shared play engine | One behavior state machine drives idle, walking, running, climbing, ceiling crawling, jumping, falling, held, thrown, landing, recovery, sleeping, music, charging, and low-battery states. | Continue regression testing as the roster changes. |
| Physics and touch play | Shared physics engine supports gravity, wall/floor collision, bouncing, dragging, throwing, catches, juggling, keyboard-aware movement, and optional gyroscope steering. | Physical-device tuning across screen sizes, keyboards, and sensor behavior. |
| Character profiles | Six built-in profiles: Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, and Red Bouncer. Each retains its own artwork, animation mapping, behavior preferences, and physical profile. | Validate every retained profile on-device. |
| Animation runtime | Strip/atlas frame primitives are shared. Abby and Red Bouncer use the manifest-driven SpecialCharacter controller with state/action category routing and safe fallbacks. | Check pacing, directional flips, one-shot completion, and fallback appearance on-device. |
| Progression and rewards | Per-character Bond/Play progression, steps, gifts, Charms, achievements, and reward calculations. | Continue testing persistence and backup migration. |
| Memories and discoveries | Local per-character discovery journal with timestamps, categories, descriptions, newest-first ordering, filtering, and text search. | Confirm search/filter usability on a small screen. |
| Custom familiar creator | Name, Pet/Pimon/Hsin foundation, Playful/Calm/Social/Balanced behavior, tint, and procedural accessory choices persist and apply to the live overlay. | Original sprite authoring and custom animation authoring are not implemented. |
| Music reactions | Uses Android's public music-active signal. Music state restores the interrupted state when playback ends, unless the user has interacted in the meantime. | Track metadata and beat/BPM analysis are not implemented. |
| Battery reactions | Battery monitor drives charging and low-battery behavior. | Verify thresholds and visual transitions on-device. |
| Backup and restore | Manual JSON export/import plus optional scheduled backup to a user-selected Storage Access Framework folder. | Provider reliability and Android background scheduling vary by device and cloud provider. |
| Surprise visitors and resting | Optional companion visitors, top-edge resting places, size multiplier, and frequency controls. | Verify multi-overlay stability and battery impact. |
| Compose UI | Home, Progress, Collection, and Settings sections. The selector shows only retained profiles and custom familiars. Clean mode hides the decorative theme overlay while leaving the character visible. | Check roster layout and controls on small screens. |

## Retired systems

The following character-specific content has been removed from this branch: Emi, Kaelani, Mira and their night forms; Seraphi Base/Ascended/Restored forms; The Wolf; Owl, Rabbit, and Frog Spirits; Familiar; Moonwing; Shinobu Kocho; and Shinobu Oshino.

Their character artwork, story content, unlock logic, and day/night switching were removed. Shared gameplay systems were retained and are still used by the remaining characters.

## Data migration

- Old selected IDs for retired characters normalize to Pet.
- Retired-character progress, gameplay counters, and memories are cleared on upgrade.
- Progress for Pet, Pimon, Hsin, MonoPixelArt Test Warrior, Abby, Red Bouncer, and saved custom familiars is preserved.
- Existing custom familiar foundations that referenced a retired character migrate to Pet.
- Backup restore also normalizes retired character IDs.

## Branch and verification policy

- Development changes stay on pocket-development.
- main and the published v0.3.2 release remain untouched.
- Backup restore is user-initiated through Android's document picker.
- CI validates configured unit tests and debug/release APK assembly.
- CI success does not replace physical-device visual, interaction, lifecycle, and migration checks.
