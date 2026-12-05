# MOBOT Mode Theme Matrix

Each mode has its own visual environment. These are **dark-first app themes** with separate page background, card, border, supporting surface, primary action and illustration colors. The shared semantic rules remain: error stays red, permission and GPS states always include text/icon, and action hierarchy never changes.

| Mode | Theme name | Background | Card | Accent | Visual language |
|---|---|---|---|---|---|
| Home / Ekspresi | Mochi Garden | `#211620` | `#2E202D` | cheek pink `#F5B4D5` | Sparkles, soft glow, companion warmth |
| Maps | Midnight Transit | `#0E1A27` | `#182A3B` | signal cyan `#83DDF2` | Night-city depth, route ribbon, compass |
| GPX | Fern Trail | `#102117` | `#1B3024` | leaf `#B1DC91` | Mountain layers, trail line, outdoor calm |
| Histori | Warm Archive | `#251A12` | `#35251B` | memory amber `#FFD18A` | Warm paper, route-memory cards, golden trace |

## Mode-specific rules

### Home / Ekspresi — Mochi Garden
- Cyan remains Mochi's face/eye identity; pink leads the interaction surface.
- Use rounded, soft surfaces and light sparkle motifs.
- Expression/favorite/companion actions use pink accent; device connectivity keeps cyan.

### Maps — Midnight Transit
- Dark navy canvas with sky-cyan primary actions and route accents.
- Keep map labels and GPS status legible against the map surface.
- Navigation sheet uses a separate elevated navy card; road illustration uses muted city silhouettes.
- Never use an animated pulse as the only GPS signal.

### GPX — Fern Trail
- Deep forest canvas, leaf-green primary actions and pale-trail route accent.
- Route preview background uses an inset forest surface.
- Start/pause/finish states remain explicitly labeled; route start and finish markers are visually distinct.

### Histori — Warm Archive
- Warm brown/ink page and archive cards; amber for saved memories.
- Use a golden route line and a warm timeline instead of the Home pink.
- Trip distance/time use tabular numerals; date and retention information remain visible.
- Deleting local GPX history still uses semantic error/destructive styling, not amber.

## Light/Dark extension
The Android app now supports a saved Light/Dark choice across all four modes. Each mode retains its own accent while the neutral canvas, cards, borders, text fields and status/navigation bars move to the corresponding light or dark roles. The header sun/moon control animates its thumb and glyph between states. Do not apply one global accent to all screens.
