# MOBOT Material You Implementation

## Native Android baseline
- Package: `com.mochi.robot`.
- Main UI: Java Views in `android/app/src/main/java/com/mochi/robot/MainActivity.java`.
- Material Components: `com.google.android.material:material:1.13.0`.
- Theme: `Theme.Material3.DynamicColors.DayNight.NoActionBar`.
- Minimum SDK: API 24; Android 11 / API 30 remains supported.

## Shared visual system
The native activity now uses one shared Material 3 component vocabulary across the four primary destinations:
- Top app bar and persistent Material 3 bottom navigation.
- Large mode headers with semantic eyebrow, title, supporting copy and tonal icon surface.
- Shared MaterialShapeDrawable cards, semantic typography, filled TextInputLayout fields and MaterialButton actions.
- Accessible Material ChipGroup expression controls with a minimum 48 dp touch target.
- MaterialAlertDialogBuilder and BottomSheetDialog for confirmation and profile/name flows.
- Shared 48–56 dp controls, tonal containers, outlines, ripple and rounded shape tokens.

## Brand-protected mode palettes
The native fallback palettes are sourced from `tokens.json` and `mode-themes.md`:
- Home / Ekspresi — Mochi Garden: pink-led interaction surfaces, cyan identity.
- Maps — Midnight Transit: cyan route and navigation accent.
- GPX — Fern Trail: leaf-green progress and GPS route accent.
- History — Warm Archive: amber memory accent.

Android 12+ may apply wallpaper dynamic color to neutral surface roles when the in-app theme matches system appearance. Mochi identity colors, route/GPS state colors, warning and error semantics remain protected. Android 11 and earlier use curated static light/dark palettes.

## Screen coverage
- Home: companion hero, connection state, connection input, feature overview, rename/about.
- Ekspresi: OLED quick actions, 40 active expression catalog, favorites, companion care and rest controls, robot dashboard.
- Maps: destination input, Google Maps handoff, trip recording status and explanation.
- GPX: local GPX import, route preview, start/stop tracking and guidance.
- History: local trip archive, active recording state, 30-day retention and confirmed deletion.
- Global shell: theme chooser with System / Light / Dark, sound preference, app status, bottom navigation, onboarding/name sheet and dialogs.
- System theme resolves Android's current UI mode on launch/recreation; legacy saved Light/Dark choices are migrated without changing existing users' preferences.
- Google Maps remains an external navigation handoff; MOBOT's foreground location recorder remains independent and writes local GPX history with 30-day retention.

The UI migration must preserve robot API routes, firmware protocol, GPS permissions, GPX parsing, local trip storage and the foreground recorder. A mode switch must not restart or duplicate recording.

## Verification
GitHub Actions runs static repository checks, Android debug compilation and an Android 11 / API 30 emulator smoke test. Emulator validation covers startup, Material controls, theme switching and construction of Home, Maps, GPX and History screens. It does not replace physical testing of ESP32 Wi-Fi, OLED, GPS, Google Maps handoff or real GPX files.

## Remaining QA
- Compact, medium and expanded widths, landscape and large font scaling.
- TalkBack focus order and content descriptions.
- Reduced motion and haptic preference behavior.
- Real-device tests for robot connection, GPS permissions, GPX tracking and trip-history retention.
- Confirm all data-driven screens expose loading, empty, ready, active, paused, completed, denied, offline and error states.

## Architecture guardrails
- Do not migrate the full Java activity to Compose in one pass.
- Do not invent an in-app Google Maps route feed.
- Keep trip history local with the established 30-day retention.
- Keep OLED rendering and firmware protocol independent from UI theme.
