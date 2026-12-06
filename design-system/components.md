# MOBOT Material You Component Specification

Shared contract for the native Android app and AppDeploy design-system preview.

## Global shell
- Compact: 4-item Material 3 bottom navigation (Mochi, Maps, GPX, Riwayat).
- Medium/expanded: use a navigation rail and bounded content when adaptive layouts are implemented.
- App bar: 56–64 dp; page inset 20 dp compact, 24 dp medium, 32 dp expanded.
- Section spacing: 16–24 dp; standard card padding 16–20 dp.
- Every interactive target is at least 48 × 48 dp.

## Components
### Buttons
- Filled: one primary action per visible region.
- Tonal: supporting action on a container surface.
- Outlined: neutral alternative.
- Text: low-emphasis inline action.
- Destructive actions use semantic error colors, never brand pink/amber.
- Standard control height 48–52 dp; icon controls have 48 dp hit area.

### Surfaces and cards
- Standard cards use surfaceContainerLow, subtle outline and 24–28 dp rounded corners.
- Hero surfaces use mode-specific tonal containers and 28–32 dp corners.
- Map floating controls use elevated surface and never obscure stop/finish actions.
- Avoid unnecessary nested cards.

### Text fields
- Filled Material text fields with floating labels, semantic focus outline, clear-text affordance and readable error state.
- Labels and helper/error text remain visible in both schemes.

### Chips and status
- Expression catalog uses accessible tonal chips with 48 dp minimum touch targets.
- Filter chips show selected state through container, text and accessibility state.
- Status combines icon and text; color is never the only signal.

### Dialogs and sheets
- Material dialogs for destructive confirmation and permission rationale.
- Bottom sheets for pet naming and contextual options.
- Confirm destructive actions with explicit consequences and a cancel path.

### Navigation
- Four primary destinations: Mochi, Maps, GPX, Riwayat.
- Preserve selected destination and do not reset GPX/recorder state during mode changes.

## Mode-specific visual systems
### Home / Ekspresi — Mochi Garden
- Pink-led interaction containers; cyan stays Mochi's face/connection identity.
- Hero companion artwork, expressive catalog, quick actions and care tools.
- Favorites and recent expressions remain available.

### Maps — Midnight Transit
- Cyan route/navigation accent on cool neutral surfaces.
- Destination field and Google Maps handoff are primary.
- Recording status and GPS permission are explicit text + icon states.

### GPX — Fern Trail
- Leaf-green progress and route accents.
- Import, preview, GPS state and start/stop controls are visually distinct.
- File validation, location permission and weak GPS states remain explicit.

### History — Warm Archive
- Warm amber accent on neutral archive surfaces.
- Trip rows show title, date, duration and distance when available.
- 30-day retention and confirmed local deletion remain visible.

## Adaptive and accessibility rules
- Compact < 600 dp: one column and bottom navigation.
- Medium 600–839 dp: navigation rail and wider content.
- Expanded >= 840 dp: rail + bounded content; two-pane history where useful.
- Support landscape, large font scale, TalkBack and reduced motion.
- Loading, empty, ready, active, paused, completed, permission-denied, offline and error states must be distinguishable.

Exact semantic colors and motion tokens are in `tokens.json`; mode accents and motifs are in `mode-themes.md`.
