# Roadmap implementation status

This document records what is actually implemented on `pocket-development`. It intentionally distinguishes runtime behavior from artwork and services that are not yet packaged.

| # | Feature | Current implementation | Remaining gap |
|---|---|---|---|
| 1 | Day/night form switching | Overlay service supports automatic local-time switching (06:00–17:59 day, 18:00–05:59 night) plus persisted manual Day/Night overrides and an Automatic setting in the home screen. The selected mode is included in JSON backup/restore. | Device soak test and daylight-saving/time-change verification. |
| 2 | EMK day-form sprite packs | Emi, Kaelani, and Mira use packaged character-specific horizontal strips for idle, locomotion, signature, reaction, and sleep actions, with the 4x7 Runtime V2 atlas retained as a per-action fallback. Emi also has a dedicated jump/land strip. | Kaelani/Mira jump-land still use atlas rows because their reference strips contain presentation marks; verify all packaged frames visually on-device. |
| 3 | EMK night spirit-animal sprite packs | Each attendant has a night-form image with animated character-specific aura and orbiting motes, plus state-aware procedural motion. | Dedicated multi-frame night sprite atlases for all three attendants are not yet packaged. |
| 4 | Seraphi Base Spirit | Selectable runtime character with state routing, procedural motion, pulsing celestial halo, and orbiting particles. | Current character frames reuse the Seraphi launcher foreground asset; production character animation art is still needed. |
| 5 | Seraphi Ascended Spirit | Persistent unlock is derived from all three attendants reaching Bond Lv 5 and earning at least one achievement each. Unlocked profile appears in the familiar selector with a golden visual treatment. | Dedicated ascended artwork and animation atlas are not packaged. |
| 6 | Memory/discovery | Local per-familiar discovery journal records bond, play, gift, achievement, walking, music, form, and story milestones. Entries are displayed newest-first with category labels, short descriptions, and discovery timestamps. | Add filtering/search and a dedicated full-screen timeline. |
| 7 | Seraphi Restored Human story unlock | Final story chapter becomes available when each attendant reaches Bond Lv 10, Play Lv 5, 3 achievements, and 3 memories. Completing it records a permanent story/memory reward and unlocks a selectable Restored Human runtime profile with celestial effects. | Dedicated restored-human character art and additional branching story content; the selectable profile currently reuses Seraphi's launcher foreground art. |
| 8 | Music playback reactions | Overlay polls Android's public music-active signal and enters the Music state from idle, walking, or sleep; it restores the interrupted idle/walk/sleep state when playback ends, unless the user has interacted in the meantime. First playback records a discovery. | No track metadata, beat analysis, or app-specific playback integration. |
| 9 | Cloud backup/sync | Manual JSON export/import plus opt-in scheduled background sync to a user-selected SAF folder, network-constrained WorkManager jobs, immediate first sync, and a disable control. Backup covers gameplay stores, memories, custom familiar, Seraphi unlock, settings, and story progress. | Provider reliability depends on the selected cloud app's persistent folder grant; periodic sync follows Android's minimum scheduling interval and is not instant per event. |
| 11 | Additional CC0 animal companions | Owl Spirit, Rabbit Spirit, and Frog Spirit are bundled locally from Kenney's Animal Pack Remastered. They appear as selectable profiles and use the existing procedural motion system. The CC0 license and source are recorded under docs/art/third-party. | Static source illustrations only; bespoke animation frames and EMK-matched redesigns are still needed. |
| 10 | Original-character familiar creator | User can name a familiar, choose an EMK foundation, choose Playful/Calm/Social/Balanced autonomous behavior, select a Violet/Cyan/Rose/Gold runtime tint, and equip a procedural Halo/Crown/Star/Bow accessory. All creator choices persist in the custom_familiar preference store, are included in backup, and render on the live overlay. | No original generated sprite art or custom animation authoring. |

## Safety and branch policy

- All roadmap changes are kept on `pocket-development`.
- `main` is not modified or merged.
- Backup restore is user-initiated through Android's document picker.
- A successful CI build verifies compilation and configured tests, not visual quality or on-device behavior.
