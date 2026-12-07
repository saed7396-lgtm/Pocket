# Pocket Familiar Early Access Release

**Channel:** Early access / device-test candidate  
**Development branch:** `pocket-development`  
**Package:** `com.mikazuki.pocketfamiliar`

## Build status

The latest development-branch GitHub Actions run completed successfully. Unit tests passed, and both debug and release APKs were assembled and uploaded as workflow artifacts.

This is an early-access candidate, not a claim of final production readiness. CI cannot verify overlay behavior, touch interactions, battery behavior, backup permissions, or visual rendering on a physical device.

## Install

1. Open the latest successful run: https://github.com/saed7396-lgtm/Pocket/actions
2. Open the workflow run for the latest `pocket-development` commit.
3. Download the `pocket-familiar-debug-and-release-apks` artifact.
4. Extract it and install the debug APK for the first device test.

Use the release APK only for separate release-build checks. Keep the debug APK as the primary test build.

## First device-test pass

Follow [FINAL_DEVICE_TEST_CHECKLIST.md](FINAL_DEVICE_TEST_CHECKLIST.md). Record the phone model, Android version, and any crash or interaction failure before treating the build as stable.

## Known limitations

- Some character action strips are not yet authored; missing actions fall back to idle.
- Dedicated multi-frame night-form animation packs are incomplete.
- Seraphi's final original art and animation set is incomplete.
- Some reactions use state-aware procedural motion rather than dedicated animation strips.
- Music response is based on playback state, not beat detection.
- Backup and restore still require real-device permission and data-integrity testing.

## Update policy

Continue development on `pocket-development` only. Each meaningful update should run the GitHub Actions validation workflow and publish fresh APK artifacts. Do not merge into or modify `main` as part of this early-access cycle.
