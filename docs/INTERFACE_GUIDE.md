# Pocket Familiar interface guide

**Branch:** `pocket-development`  
**Target build:** v5.3.0 candidate  
**Package:** `com.mikazuki.pocketfamiliar`

This guide documents the implemented Android interface. It describes current code, not a mock-up or a promise that unverified visual behavior has passed device testing.

## Visual foundation

- The main activity is transparent and asks Android to show the device's current system wallpaper behind the app.
- Android 12+ receives a 68 dp window background-blur request. Actual blur depends on Android version and system cross-window-blur availability.
- The Compose backdrop uses a low-opacity veil and subtle ambient glows.
- Glass cards and the bottom navigation use Haze-backed blur, thin translucent borders, and low-opacity gradient fills.
- The current glass surface uses a 26 dp Haze blur. When blur is unavailable, the UI falls back to a translucent tint rather than an opaque card.
- The app does not need to read or copy the user's wallpaper image to display it behind the activity.

Implementation: `MainActivity.kt`, `HomeScreen.kt`, and `ui/components/GlassSurface.kt`.

## Main navigation

The app has four horizontally swipeable destinations, also accessible through the bottom navigation bar:

1. **Home**
2. **Characters**
3. **Collection**
4. **Settings**

The selected bottom-navigation item follows the pager. Pressing Back from another destination returns to Home.

## Home

Home shows the currently selected familiar and its animated preview, together with:

- Overlay start and stop controls.
- Overlay-permission state and a route to the required Android permission screen.
- Lifetime steps and best juggle combo.
- Battery percentage, charging state, and battery mood.
- Shortcuts to Characters, Collection, and Settings.

The Home start action uses the currently selected familiar.

## Characters

The gallery is grouped by profile metadata and only displays categories that contain profiles:

- **Companions**
- **Special Companions**
- **Experimental**
- **My Creation** (shown when a custom familiar exists)

Cards are horizontally browsable within each category. Each card shows a live animated preview, character name, and selected/active indicator. Selecting a card opens that character's profile; it does not itself start the overlay.

### Character profile actions

Each profile has its own preview, description, and distinct actions:

- **Make active companion:** changes the selected familiar used by Home.
- **Start:** starts the character whose profile is currently open by passing that profile's ID to the start handler.
- **Stop:** stops the running overlay.

The Start action is intentionally independent of the selected familiar. Opening a profile for Character B and pressing Start must start Character B even if Character A was previously selected. This behavior is implemented in `CharacterGalleryScreen.kt`; physical-device confirmation remains part of the release checklist.

The profile also displays that character's live progress snapshot, including steps, best combo, Charms, achievement count, and memory/discovery entries. Profile data refreshes while the page remains open.

## Collection and workshop

Collection provides:

- An overall achievement count.
- An all-characters filter and per-character filters.
- Earned and locked achievement cards, with requirements remaining visible.
- The custom familiar workshop.
- Manual JSON backup and restore.
- Optional scheduled backup to a user-selected folder.

Custom familiar creation supports a name, Pet/Pimon/Hsin foundation, personality, tint, and accessory. Creating the familiar saves it and selects it.

## Settings

Settings is organized into five swipeable categories:

- **Access**
- **Movement**
- **Display**
- **Behavior**
- **Visitors**

Permission shortcuts open the corresponding Android settings screens. The selected tab and horizontal page are intended to remain synchronized.

## Verification boundary

The source confirms the navigation structure, profile-specific Start wiring, and glass styling parameters. It does not prove the rendered appearance, blur quality, readability over every wallpaper, animation smoothness, or overlay lifecycle on every device. Complete the physical-device checklist before treating those items as verified.

See [the device verification checklist](FINAL_DEVICE_TEST_CHECKLIST.md) and [roadmap implementation status](ROADMAP_IMPLEMENTATION_STATUS.md).