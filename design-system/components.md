# MOBOT Component Specification

This file is the component-level contract for the native app and the interactive design-system playground.

## Global shell
- App bar height: 56 dp compact / 64 dp where supporting actions require room.
- Page inset: 20 dp compact, 24 dp medium, 32 dp expanded.
- Content max width: 720 dp for text-led pages; Maps can use available width.
- Section spacing: 24 dp. Card padding: 16 dp, hero card 20–24 dp.
- Every tappable row or icon control must expose a 48 × 48 dp target.

## Component inventory

### Buttons
- Filled: one primary action per visible region; cyan semantic primary.
- Tonal: secondary, low-risk action; primaryContainer surface.
- Outlined: neutral action or alternative.
- Text: inline, tertiary action.
- Destructive: error role; never use pink as destructive red.
- Disabled: reduce emphasis and block interaction; preserve readable label.
- Height: 48 dp standard; icon-only controls still receive 48 dp hit area.

### Cards
- Standard: surfaceContainerLow, 16 dp radius, 16 dp padding.
- Hero: surface role, 24 dp radius, 20–24 dp padding.
- Map floating card: elevated surface with restrained shadow and scrim as needed.
- Do not nest multiple cards unnecessarily.

### Navigation
- Compact: 4-item bottom navigation (Home, Maps, GPX, Histori); Settings under profile/overflow.
- Medium: Navigation Rail.
- Expanded: Navigation Rail + content; optional list/detail two-pane for history.
- Preserve selected destination after app process restoration where applicable.

### Chips and status
- Filter chips: history filters (7 hari, 30 hari, all if product policy permits).
- Assist chips: shortcuts (Pilih GPX, Sambungkan robot).
- Status chips always combine icon + concise text.
- Avoid status communicated only through cyan/green/pink.

### Dialogs and sheets
- Dialog: delete trip confirmation, permission rationale.
- Bottom sheet: route options, destination detail, GPX file detail.
- Keep map context visible behind sheet.
- Provide clear cancel/confirm actions with non-ambiguous labels.

### Lists
- History list rows show trip title, date, duration, distance.
- Journal list rows show event and time.
- Settings grouped by Device, Appearance, Feedback, Accessibility, About.
- Avoid dense paragraphs in list rows.

## Mode-specific layouts

### Home / Ekspresi
1. Small greeting and robot connection state.
2. Hero companion panel: expression artwork is primary.
3. Main action: expression gallery / interact.
4. Supporting modules: mood/needs, favorites, journal.
5. Empty/error connection state must not hide expression gallery.

### Maps
1. Map is the primary canvas.
2. Route/navigation sheet contains destination and MOBOT recording status.
3. GPS permission and GPS lock are explicit text+icon states.
4. Keep stop/finish accessible; no decorative overlay can cover it.
5. MOBOT's recorder and Google Maps external session are separate systems.

### GPX
1. Import action and route preview at top.
2. Persistent status: locating / recording / paused / completed / failed.
3. Metrics: elapsed + distance primary, speed secondary.
4. Start, pause, finish distinct; finish uses destructive/strong confirmation when data loss is possible.
5. Invalid file, empty route, no permission, location disabled, and weak GPS accuracy states.

### History
1. Header: “Perjalanan 30 hari terakhir”.
2. Date-grouped timeline.
3. Trip cards: title/date/duration/distance/route thumbnail.
4. Empty state suggests a Maps or GPX trip.
5. Delete-all confirmation clearly states that local GPX files are removed.

### Settings
- Device: connection, SSID, firmware, OLED state.
- Appearance: System/Light/Dark and Dynamic Color policy.
- Feedback: master sound, optional haptics.
- Accessibility: reduced motion.
- About: app and firmware version.

## Adaptive rules
- Compact < 600 dp: bottom bar and one column.
- Medium 600–839 dp: rail and wider card layout.
- Expanded >= 840 dp: rail plus bounded main content; two-pane where useful.
- Use window width and safe insets, not device labels alone.
- Test landscape and font scaling.

## States each data-driven screen must support
- Loading / locating.
- Empty.
- Ready.
- Active / recording.
- Paused.
- Completed.
- Permission denied.
- Offline / robot disconnected.
- Error / retry.
- Disabled / unavailable.

See `tokens.json` for exact semantic roles and `motion-sfx.md` for transition behavior.


## Mode theme application

Each mode uses a dedicated palette and surface motif, defined in [mode-themes.md](mode-themes.md) and `tokens.json`. The native tab bar has four destinations arranged as two rows on compact phones so labels remain readable:
- Ekspresi — Mochi Garden (pink-led)
- Google Maps — Midnight Transit (cyan-led)
- Maps GPX — Fern Trail (leaf-green-led)
- Riwayat — Warm Archive (amber-led)

Mode theme is applied to the page canvas, app cards, primary/neutral buttons, section heading, text fields, tabs, route preview and status accents. Error and warning states continue to use semantic status roles.
