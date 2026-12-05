# MOBOT Design System
## Mochi Material 3 — v1.0.0

> A friendly companion interface, built on Material Design 3 and protected by Mochi's own visual identity.

**Status:** Design specification ready for phased implementation  
**Target:** MOBOT Android app (native Java Views, current architecture)  
**Reference UI:** MOBOT Design System playground (AppDeploy)  
**Primary modes:** Home / Ekspresi, Maps, GPX, Histori, Settings

---

## 1. Product principles

1. **Material 3 is the structure.** Use its semantic color roles, typography hierarchy, shape scale, component behavior, and adaptive navigation patterns.
2. **Mochi is the personality.** Keep the sprout, cyan face/eyes, pink cheeks, and warm companion tone recognizable even when Android Dynamic Color is enabled.
3. **Navigation is glanceable.** Distance, duration, GPS state, recording state, and stop/pause controls must be understood quickly.
4. **Mode identity is clear but related.** Each mode receives a signature accent and motion cue while sharing the same base components and spacing.
5. **Motion is purposeful.** Animate meaningful changes, not every decorative element. Preserve navigation and emergency controls during transitions.
6. **Sound is optional feedback.** Earcons are brief, quiet, nonverbal, and never replace visual status or system navigation voice.

## 2. Brand grammar

| Brand element | Meaning | Primary use |
|---|---|---|
| Mochi cyan | Technology, connection, clarity | Primary actions, active navigation, robot eyes |
| Sprout green | Ready, alive, outdoors, progress | GPX, connected/ready states, sprout mark |
| Cheek pink | Emotion, delight, personality | Expression mode, favorite, celebratory feedback |
| Warm white | Calm, friendly, spacious | Main light surfaces |
| Deep ink | Focus and legibility | Dark surfaces and primary text |

**Do not** use glow on every component. Reserve glow for Mochi's eyes, active robot connection, live GPS/recording, and one key focus state. Pink and green are brand accents, not substitutes for error/warning semantic colors.

## 3. Color tokens

The palette below is a **MOBOT brand-protected Material 3 seed**, not a Google-prescribed palette. Semantic roles are used for component states; the brand accents are additional app roles.

### Light scheme

| Role | Hex |
|---|---|
| primary | `#087F9C` |
| onPrimary | `#FFFFFF` |
| primaryContainer | `#BDEFFC` |
| onPrimaryContainer | `#003642` |
| secondary | `#56616A` |
| onSecondary | `#FFFFFF` |
| secondaryContainer | `#DFE8EC` |
| onSecondaryContainer | `#25343A` |
| tertiary | `#477C36` |
| onTertiary | `#FFFFFF` |
| tertiaryContainer | `#D9EFCB` |
| onTertiaryContainer | `#16380A` |
| error | `#BA1A1A` |
| onError | `#FFFFFF` |
| errorContainer | `#FFDAD6` |
| onErrorContainer | `#410002` |
| background | `#F8FAFC` |
| onBackground | `#17242B` |
| surface | `#FFFFFF` |
| onSurface | `#17242B` |
| surfaceVariant | `#E7EEF1` |
| onSurfaceVariant | `#3E4A50` |
| outline | `#707C82` |
| outlineVariant | `#C0CBD0` |
| inverseSurface | `#2C3337` |
| inverseOnSurface | `#EEF1F3` |
| inversePrimary | `#83DDF2` |

### Dark scheme

| Role | Hex |
|---|---|
| primary | `#83DDF2` |
| onPrimary | `#003640` |
| primaryContainer | `#164B59` |
| onPrimaryContainer | `#BDEFFC` |
| secondary | `#BAC6CB` |
| onSecondary | `#253238` |
| secondaryContainer | `#3D4A50` |
| onSecondaryContainer | `#DCE5E9` |
| tertiary | `#B1DC91` |
| onTertiary | `#1F3812` |
| tertiaryContainer | `#304C27` |
| onTertiaryContainer | `#D9EFCB` |
| error | `#FFB4AB` |
| onError | `#690005` |
| errorContainer | `#93000A` |
| onErrorContainer | `#FFDAD6` |
| background | `#111417` |
| onBackground | `#E1E7EB` |
| surface | `#191D21` |
| onSurface | `#E1E7EB` |
| surfaceVariant | `#40484D` |
| onSurfaceVariant | `#C0CBD0` |
| outline | `#8A959B` |
| outlineVariant | `#40484D` |
| inverseSurface | `#E1E7EB` |
| inverseOnSurface | `#2C3337` |
| inversePrimary | `#087F9C` |

### Brand-only accent tokens

| Token | Light | Dark | Rule |
|---|---|---|---|
| mochiCyan | `#087F9C` | `#83DDF2` | Eyes, connection, key action |
| mochiPink | `#A93D74` | `#F5B4D5` | Emotion, favorites, celebration |
| mochiPinkContainer | `#FAD9E9` | `#593047` | Expression card accent |
| mochiSprout | `#477C36` | `#B1DC91` | Sprout and ready/progress accent |
| mochiSproutContainer | `#D9EFCB` | `#304C27` | GPX/ready supporting surface |

### Dynamic Color policy

- On Android 12+, allow the OS wallpaper palette to influence **neutral and supporting surfaces**.
- Keep the Mochi cyan/pink/sprout identity roles brand-protected.
- Never let wallpaper colors override semantic `error`, `warning`, GPS recording, or destructive-action states.
- On unsupported devices, use the static Light/Dark palettes above.
- Provide three theme choices: **System**, **Light**, **Dark**.
- Dynamic color may be a secondary user preference later; default behavior should preserve Mochi identity.

## 4. Typography

Use the Android system sans family for native UI consistency. The robot OLED expression typography is separate from app UI typography.

| M3 role | Native target | Weight | Use |
|---|---:|---|---|
| displaySmall | 36 sp / 44 | Bold | Occasional greeting or hero |
| headlineLarge | 32 sp / 40 | Semibold | Screen-level titles |
| headlineMedium | 28 sp / 36 | Semibold | Major sections |
| headlineSmall | 24 sp / 32 | Semibold | Card hero / summary |
| titleLarge | 22 sp / 28 | Semibold | Top-level card title |
| titleMedium | 16 sp / 24 | Medium | List/card title |
| titleSmall | 14 sp / 20 | Medium | Compact section title |
| bodyLarge | 16 sp / 24 | Regular | Main explanatory copy |
| bodyMedium | 14 sp / 20 | Regular | Standard copy |
| bodySmall | 12 sp / 16 | Regular | Supporting metadata |
| labelLarge | 14 sp / 20 | Medium | Primary button |
| labelMedium | 12 sp / 16 | Medium | Chip and tab |
| labelSmall | 11 sp / 16 | Medium | Small status label |

Rules:
- Use tabular numerals for distance, duration, speed, coordinates, and counters.
- Do not use all-caps for long labels.
- Avoid decorative fonts for GPS, telemetry, or critical actions.
- Respect Android font scaling; never clip a larger accessibility font.

## 5. Spacing, shape, and surface

### Spacing scale (4 dp base)

`4 / 8 / 12 / 16 / 20 / 24 / 32 / 40 / 48 dp`

- Screen horizontal inset: 20 dp compact, 24 dp medium, 32 dp expanded.
- Card inner padding: 16 dp standard, 20–24 dp hero.
- Vertical gap between unrelated sections: 24 dp.
- Inline control gap: 8–12 dp.
- Keep critical actions inside the comfortable thumb zone.

### Shape scale

| Token | Radius | Use |
|---|---:|---|
| shapeExtraSmall | 4 dp | Small badge/tooltip |
| shapeSmall | 8 dp | Compact control |
| shapeMedium | 12 dp | Input, chip group |
| shapeLarge | 16 dp | Standard card |
| shapeExtraLarge | 24 dp | Hero card and large panels |
| shapeDialog | 28 dp | Dialog / modal sheet |
| shapeFull | 999 dp | Pill button, status chip |

### Surface and elevation

Use tonal surfaces before shadows. Establish hierarchy with surface roles:
- Lowest: canvas/background
- Low: standard card
- Container: raised panel / navigation item
- High: floating sheet
- Highest: dialog / modal

Use a subtle shadow only when a component must visibly float over a map or image. Do not give every card a shadow.

## 6. Navigation and adaptive layout

### Primary destinations

1. **Home / Ekspresi** — Mochi companion and expression controls
2. **Maps** — external navigation launcher and trip recording status
3. **GPX** — import, preview, start/pause/stop route tracking
4. **Histori** — trips retained for 30 days
5. **Settings** — robot connection, theme, sound, accessibility

Compact width: bottom navigation with four primary destinations; Settings lives in a profile/overflow entry.  
Medium width: Navigation Rail.  
Expanded width: Navigation Rail plus bounded content column; use two panes where it improves Maps/GPX context.

Follow window size, not device labels:
- Compact: < 600 dp
- Medium: 600–839 dp
- Expanded: >= 840 dp

### Screen layouts

#### Home / Ekspresi — “Mochi Space”
- Greeting / identity at top.
- Companion face and live expression are the visual anchor.
- Connection state is a compact status row, not a large dashboard panel.
- Primary action: expression gallery / interaction.
- Secondary cards: mood/needs, favorites, recent journal.
- Keep expression preview large enough to recognize eyes and mouth.

#### Maps — “Navigation Space”
- Map/navigation content receives the largest area.
- Floating bottom sheet contains destination, route state, and MOBOT GPS recording state.
- Show location permission, GPS lock, and recording status as text + icon.
- Primary navigation controls must remain reachable and must not be covered by decorative overlays.
- MOBOT records its own GPS track; do not suggest that it receives Google Maps turn-by-turn history.

#### GPX — “Adventure Space”
- Clear import and route preview.
- Recording status remains persistent.
- Primary metrics: elapsed time and distance; speed is secondary.
- Start / Pause / Finish are distinct states, with Finish visually separated from Pause.
- Empty, invalid-file, no-location, GPS-searching, GPS-locked, paused, completed, and permission-denied states are specified.

#### Histori — “Memory Space”
- Timeline grouped by day.
- Each trip card: name, date/time, duration, distance, track preview.
- Retention label: “30 hari terakhir”.
- Empty state explains how to create first trip.
- Destructive delete-all requires confirmation.
- Local-only retention; expired GPX files are purged after 30 days.

#### Settings
- Robot connection and Wi-Fi are in a dedicated device section.
- Theme selection: System / Light / Dark.
- Sound: master toggle and optional volume.
- Accessibility: reduce motion and haptic preference.
- About / firmware version and troubleshooting.

## 7. Component specifications

| Component | MOBOT rule |
|---|---|
| Top app bar | 56 dp compact; title + at most two actions |
| Bottom navigation | 4 destinations, icon + short label; never more than 5 |
| Navigation rail | Medium/expanded layouts |
| Filled button | Main task only; min 48 dp touch height |
| Tonal button | Secondary actions |
| Outlined button | Neutral/low emphasis actions |
| Text button | Tertiary inline action |
| FAB | One main contextual action only; no duplicate CTA |
| Card | Use surface roles; padding 16–24 dp; 16/24 dp corners |
| Assist/filter chip | Compact filtering and mode selection |
| Status chip | Icon + text + optional dot; never color-only |
| Dialog | Confirm destructive actions; one clear primary decision |
| Modal bottom sheet | Route detail / action details; preserve map context |
| List row | 56–72 dp minimum depending on content |
| Switch | Settings with immediate on/off effect |
| Snackbar | Brief non-critical confirmation; no GPS emergency state |

## 8. Mode signatures

The implementation now uses four independent dark-first themes: **Mochi Garden** for Home/Ekspresi, **Midnight Transit** for Maps, **Fern Trail** for GPX, and **Warm Archive** for Histori. See [mode-themes.md](mode-themes.md) for exact light/dark-ready values and motif rules.

| Mode | Accent | Material role | Visual motif |
|---|---|---|---|
| Home / Ekspresi | Pink + Mochi cyan | tertiary / custom brand accent | cheeks, eye glow, soft companion card |
| Maps | Cyan | primary / primaryContainer | route line, compass, floating sheet |
| GPX | Sprout green + cyan | tertiary / primary | trace line, location pulse, metrics |
| Histori | Pink-soft + neutral | custom brand accent / surfaceContainer | timeline, trip memory, mini route |
| Settings | Neutral with cyan focus | surface / primary | calm grouped lists |

Mode accent never changes error, warning, success, or destructive semantics.

## 9. Motion specification

Values here are MOBOT design decisions, not mandatory Google timings.

| Token | Duration | Easing | Use |
|---|---:|---|---|
| motionPress | 100 ms | standard | Button press/selection |
| motionMicro | 140 ms | standard | Chip / small state |
| motionContent | 220 ms | emphasized | Card reveal / content swap |
| motionMode | 280 ms | emphasized | Mode transition |
| motionSheet | 320 ms | emphasized decelerate | Bottom sheet |
| motionDialog | 200 ms | standard | Dialog |
| motionExpression | 450 ms | spring, low bounce | Mochi face/expression |
| motionRouteMorph | 420 ms | emphasized | Route line to history preview |

### Transition choreography
- **Home → Maps:** Mochi gaze shifts toward the map; companion panel fades/scales down; map fades in; route sheet rises.
- **Maps → GPX:** route line becomes the GPX trace; GPS status chip appears; metrics reveal.
- **GPX → Histori:** route trace contracts into the trip-card thumbnail; summary values appear.
- **Maps → Home:** map sheet fades away; Mochi face returns; happy/neutral expression follows the actual robot state.
- Keep app state and last map camera/route selection; mode switching must not reset data.
- Reduced-motion mode: replace spatial choreography with a 120–160 ms crossfade and no repeated pulse.
- Never animate a stop/finish button away while recording.

## 10. SFX and haptics

SFX are optional earcons and must not compete with navigation speech or alerts.

| Event | Signature | Target duration | Haptic |
|---|---|---:|---|
| App hello | soft 3-note upward motif | 300–400 ms | light |
| Expression change | short “puchi” double sparkle | 180–260 ms | selection |
| Enter Maps | clean ascending road motif | 250–330 ms | light |
| GPS lock | two soft ticks | 180–240 ms | confirmation |
| GPX start | warm rising 3-note motif | 250–360 ms | medium |
| GPX pause | short descending two-note | 160–220 ms | light |
| Trip saved | short bright resolve | 220–320 ms | success |
| Connection lost | low muted double tone | 200–280 ms | warning |
| Error | distinct brief low motif | 180–260 ms | warning |

Mixing:
- Keep UI earcons short and quiet; default them below spoken navigation and OS notifications.
- No sound on every GPS update, map pan, or animation frame.
- Respect mute, device silent mode where appropriate, and app-level audio setting.
- Use haptic as supplemental feedback only; always show a visual/text state.
- Do not generate continuous sound while tracking.

## 11. Accessibility and resilience

- Minimum touch target: 48 × 48 dp.
- Text and icon contrast: target WCAG AA (4.5:1 normal text, 3:1 large text/UI graphics where applicable).
- Status must never be communicated by hue alone.
- Add content descriptions for icon-only controls.
- Respect font scaling and display size.
- Support screen reader focus order and keyboard/D-pad where applicable.
- Honor system “remove animations” / reduced motion.
- Map controls remain visible and operable at high text scale.
- Provide empty, loading, error, offline, and permission-denied states.
- Destructive actions require confirmation and a clear consequence.

## 12. Android implementation plan

The first native theme slice is now present: per-mode palette changes apply to screen canvas, cards, buttons, tabs, text fields, GPX trace and status accents. History is now a dedicated fourth destination instead of appearing only beneath Maps/GPX. Global Light/Dark selection and full component migration remain future phases.

Current repository facts:
- Android app uses Java Views in `MainActivity.java`.
- `android/app/build.gradle` currently has no UI dependencies.
- `AppTheme` currently inherits `android:style/Theme.Material.Light.NoActionBar`.
- The current project is not yet fully themed with Material 3. This document is the target specification, not a claim that every screen already implements it.

Phased migration:
1. Add design tokens as Android resources (`colors.xml`, `dimens.xml`, typography/style resources); preserve existing robot/network behavior.
2. Introduce a Material 3-compatible Android Views theme and migrate buttons, cards, chips, dialogs, sheets and navigation one component at a time.
3. Extract reusable Java view builders into shared components; remove repeated inline color/radius definitions.
4. Add System/Light/Dark theme selection and brand-protected Dynamic Color for supported Android versions, with static fallback.
5. Add responsive layout decisions using window width / insets; verify compact, medium and expanded widths.
6. Add motion tokens and optional SFX/haptic preferences; keep reduced-motion behavior.
7. Run accessibility checks and physical-device QA before release.

Do not replace the whole Java activity with Compose in one pass. Consider Compose for new screens only after the existing connection, GPS, GPX and trip-history flows are protected by tests.

## 13. Acceptance checklist

- [ ] Light and dark schemes map every visible component to semantic roles.
- [ ] Wallpaper/Dynamic Color cannot erase the Mochi identity.
- [ ] All primary actions meet 48 dp touch target.
- [ ] Maps and GPX state survives mode changes.
- [ ] GPS permission/error/empty/locked states have text + icon.
- [ ] Histori shows only the 30-day retention window and offers confirmed deletion.
- [ ] Reduced-motion mode removes spatial transitions and loops.
- [ ] SFX can be muted; no repeated audio during tracking.
- [ ] Font scale and TalkBack order are usable.
- [ ] No regression in ESP32 connection, expression, Maps, GPX or trip storage.

## 14. References

- Material Design 3: https://m3.material.io/
- Material 3 for Android: https://developer.android.com/develop/ui/compose/designsystems/material3
- Adaptive layouts: https://developer.android.com/develop/ui/compose/layouts/adaptive
- Android accessibility: https://developer.android.com/guide/topics/ui/accessibility
- Edge-to-edge: https://developer.android.com/develop/ui/views/layout/edge-to-edge

---

**Change management:** update `tokens.json` first, then this specification and the AppDeploy playground. Native Android implementation must consume the same token names and acceptance checklist.
