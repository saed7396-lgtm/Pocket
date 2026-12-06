# Roadmap implementation status

This document records what is actually implemented on `pocket-development`. It intentionally distinguishes runtime behavior from artwork and services that are not yet packaged.

| # | Feature | Current implementation | Remaining gap |
|---|---|---|---|
| 1 | Day/night form switching | Overlay service switches EMK forms using local time: day 06:00–17:59, night 18:00–05:59. | Device soak test and daylight-saving/time-change verification. |
| 2 | EMK day-form sprite packs | Emi, Kaelani, and Mira use their packaged 4x7 Runtime V2 atlases when available, with legacy atlas fallback. | Verify every frame visually on-device; legacy art contract still differs from the original horizontal-strip specification. |
| 3 | EMK night spirit-animal sprite packs | Each attendant has a night-form resource and state-aware procedural motion. | Dedicated multi-frame night sprite atlases for all three attendants are not yet packaged. |
| 4 | Seraphi Base Spirit | Selectable runtime character with idle/state animation routing. | Current frames reuse the Seraphi launcher foreground asset; production character animation art is still needed. |
| 5 | Seraphi Ascended Spirit | Persistent unlock is derived from all three attendants reaching Bond Lv 5 and earning at least one achievement each. Unlocked profile appears in the familiar selector with a golden visual treatment. | Dedicated ascended artwork and animation atlas are not packaged. |
| 6 | Memory/discovery | Local per-familiar discovery journal records bond, play, gift, achievement, walking, music, form, and story milestones. | Expand the journal into a richer browsable timeline with dates and descriptions. |
| 7 | Seraphi Restored Human story unlock | Final story chapter becomes available when each attendant reaches Bond Lv 10, Play Lv 5, 3 achievements, and 3 memories. Completing it records a permanent story/memory reward. | Dedicated restored-human character art and additional branching story content. |
| 8 | Music playback reactions | Overlay polls Android's public music-active signal and enters/leaves the Music state; first playback records a discovery. | No track metadata, beat analysis, or app-specific playback integration. |
| 9 | Cloud backup/sync | Portable JSON backup/restore covers gameplay stores, memories, custom familiar, Seraphi unlock, settings, and story progress. Android's document picker lets the user save to a cloud-drive provider. | This is manual export/import, not automatic background cloud synchronization. |
| 10 | Original-character familiar creator | User can name a familiar, choose an EMK foundation, and choose Playful/Calm/Social/Balanced autonomous behavior. The selection persists and affects runtime behavior. | No original generated sprite art, color/accessory editor, or custom animation authoring. |

## Safety and branch policy

- All roadmap changes are kept on `pocket-development`.
- `main` is not modified or merged.
- Backup restore is user-initiated through Android's document picker.
- A successful CI build verifies compilation and configured tests, not visual quality or on-device behavior.
