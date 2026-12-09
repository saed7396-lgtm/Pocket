# Pocket Familiar

A free, ad-free Android companion app where animated familiars live on top of other apps as persistent floating characters.

Pocket Familiar combines overlay pets, tactile physics, touch play, progression, gifts, activity rewards, character preferences, and a light story about restoring the celestial boss **Seraphi Astrea**.

**Package:** `com.mikazuki.pocketfamiliar`  
**Min SDK:** 26 (Android 8.0)  
**Target SDK:** 35 (Android 15)

---

## Current gameplay direction

- Persistent familiar overlay with walking, running, climbing, sleeping, falling, grabbing, throwing, bouncing, and recovery
- Tactile interactions including taps, boops, petting, tickling, catches, juggling, airtime, and trick throws
- Bond XP, Play XP, per-familiar saved progression, achievements, steps, Charms, and gifts
- Character preferences that provide bonus flavor/rewards without ever blocking progression
- Cute autonomous behaviors including eating, grooming, happy reactions, sleep, and deep sleep
- Character-specific action-strip animation runtime with safe idle fallback
- Additional selectable companions include Pimon, Hsin, and Pet (seven authored action strips each), the manifest-driven Red Bouncer, The Wolf, and Abby packs, and the MonoPixelArt test warrior
- Optional Kenney CC0 Owl Spirit, Rabbit Spirit, and Frog Spirit companions use static artwork with procedural motion
- Battery/activity reaction hooks for charging, low battery, music, and walking

---

## Canon story

**Seraphi Astrea** is a Seraphim, Celestial Keeper, and boss of Emi, Kaelani, and Mira (EMK). She has lost her human form and begins the story sealed in a small celestial spirit-familiar body.

EMK help the player restore Seraphi by building Bond, Play mastery, achievements, memories, and activity progress.

### Day / night forms

- **Emi, Kaelani, Mira by day:** humanoid/chibi familiar forms
- **Emi, Kaelani, Mira by night:** anime spirit-animal forms
- Their personality remains consistent across both forms

### Seraphi progression

1. **Base Spirit Form** — initial mascot/boss state
2. **Ascended Seraphim Spirit** — six wings fully manifest after meaningful EMK progress
3. **Restored Human Form** — major story unlock earned by progressing all three attendants

See [`docs/CHARACTER_BIBLE.md`](docs/CHARACTER_BIBLE.md) for the locked character/lore spec. Current implementation gaps and verification status are tracked in [`docs/ROADMAP_IMPLEMENTATION_STATUS.md`](docs/ROADMAP_IMPLEMENTATION_STATUS.md). Release history is recorded in [`CHANGELOG.md`](CHANGELOG.md).

---

## Build

```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

Requirements: JDK 17 and Android SDK API 35.

---

## Install and run

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.mikazuki.pocketfamiliar/.MainActivity
```

1. Grant overlay permission
2. Start the familiar
3. Open another app and interact with the overlay
4. Drag, flick, catch, pet, boop, and experiment with reactions
5. Progress is persisted locally per familiar

---

## Architecture

The runtime is split into familiar definitions, behavior/state, physics, overlay rendering, progression/rewards, and persistent repositories. Canon/story definitions are deliberately kept separate from the currently selectable runtime roster so unfinished characters and future forms can be designed without forcing incomplete assets into production.

Key areas:

```text
app/src/main/kotlin/com/mikazuki/pocketfamiliar/
├── model/        familiar definitions, preferences, progression, canon, story rules
├── data/         settings and familiar progression persistence
├── pet/          animation, behavior/state, and physics
├── overlay/      WindowManager overlay and sprite renderer
├── service/      foreground overlay service and gameplay integration
├── ui/           Compose controls, progression, gifts, settings
└── util/         battery and step monitoring
```

---

## Progression philosophy

Pocket Familiar should reward normal life rather than dictate it.

- All activities can progress every character
- Favorite activities only add modest bonuses and special reactions
- Non-preferred activities never reduce XP
- No punishment for missed streaks or inactivity
- Gifts, play, steps, music, discoveries, and memories all contribute to the relationship loop

---

## Roadmap

- [x] Multi-character sprite/atlas support
- [x] Grab and two-dimensional throw physics
- [x] Per-familiar physical profiles
- [x] Cute reaction animation states
- [x] Touch play and juggle/catch scoring foundation
- [x] Bond XP, Play XP, Charms, gifts, achievements, step rewards
- [x] Locked EMK + Seraphi Astrea canon/story foundation
- [x] Day/night form switching
- [x] EMK day-form action-strip runtime with idle-strip fallback (production frame verification remains)
- [x] EMK character-specific day-form action strips packaged, including dedicated jump/land strips for all three attendants
- [ ] EMK production night spirit-animal sprite packs
- [x] Seraphi Base Spirit runtime character (production character art remains)
- [x] Seraphi Ascended Spirit progression unlock (production character art remains)
- [x] Memory/discovery system
- [x] Seraphi Restored Human story unlock (production character art remains)
- [x] Music playback reactions (Android public playback signal; no track metadata or beat analysis yet)
- [x] Cloud backup/sync (opt-in scheduled folder backup)
- [x] Original-character familiar creator (foundation, personality, tint and procedural accessories; original sprite authoring remains)
- [x] Clean character-only overlay mode (default on; hides theme overlays and decorative character effects while preserving character animation and touch interaction)
- [x] Four-section app navigation (Home, Progress, Collection, Settings), per-character Bond/Play levels on the roster, grouped settings, and refreshed visual theme
- [x] Pimon, Hsin, and Pet original character packs imported as seven-action animated companions
- [x] Manifest-driven SpecialCharacter runtime with Red Bouncer and The Wolf registered as selectable companions; see the implementation-status document for remaining verification
- [x] Abby manifest-driven animation pack bundled with its own UI portrait
- [x] MonoPixelArt test warrior integrated as a separate selectable test character; additional pack actions remain unmapped

---

## License

MIT


### Additional CC0 companions

The familiar selector also includes three locally bundled animal companions from Kenney's Animal Pack Remastered: Owl Spirit, Rabbit Spirit, and Frog Spirit. Their artwork is included in the APK, so no network access is needed at runtime. The assets are CC0; the source and license are recorded in `docs/art/third-party/kenney-animal-pack-remastered-LICENSE.txt`. These are static illustrations with procedural motion, not full frame-by-frame animation atlases.

### Additional character pack notes

Red Bouncer, The Wolf, and Abby use the manifest-driven `SpecialCharacter` animation system. Their source archives are retained under `docs/art/source-packs/special/`; Abby's manifest and animation frames are bundled under `app/src/main/assets/special_characters/abby/`. The MonoPixelArt Test Warrior is a separate test profile using selected no-weapon strips. These additions do not alter the locked EMK/Seraphi canon.
