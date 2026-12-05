# MOBOT Motion, Audio & Haptics

## Motion principles
- Animate state changes, not decoration.
- Maintain continuity: route lines, selected destination and trip metrics should not reset on mode change.
- One motion focus per transition; avoid competing pulses and scale effects.
- Respect system animation reduction and provide a static equivalent.
- Never hide navigation, pause or finish controls during an active trip.

## Timing tokens

| Token | Duration | Easing | Behavior |
|---|---:|---|---|
| press | 100 ms | standard | Press scale to 0.98, then restore |
| micro | 140 ms | standard | Chip selection and small feedback |
| content | 220 ms | emphasized | Fade + 6–10 dp rise |
| mode | 280 ms | emphasized | Crossfade with shared anchor |
| sheet | 320 ms | emphasized decelerate | Bottom sheet enters |
| dialog | 200 ms | standard | Fade + subtle scale |
| expression | 450 ms | spring, low bounce | Mochi facial expression |
| routeMorph | 420 ms | emphasized | Route preview morphs into history thumbnail |

## Mode choreography

### Home → Maps
1. Mochi gaze shifts in map direction (subtle 120 ms cue).
2. Hero card fades/scales down (180 ms).
3. Map canvas fades in (220 ms).
4. Route sheet rises (320 ms).
5. Play one road signature earcon only after the target mode is ready.

### Maps → GPX
1. Existing route line morphs into GPX trace (420 ms).
2. GPS state chip appears.
3. Metrics reveal after state is established.
4. Never restart GPS or clear route data as a side effect of tab transition.

### GPX → History
1. Route trace contracts toward trip thumbnail.
2. Summary values appear in order: date, duration, distance.
3. Saved confirmation appears once.
4. Avoid a large celebratory motion if trip contains an error or incomplete track.

### Maps → Home
1. Route sheet dismisses.
2. Map fades out.
3. Mochi returns to center.
4. Expression must reflect actual companion state, not always force a happy face.

## Reduced-motion behavior
- Replace shared-element morph and spatial slide with 120–160 ms crossfade.
- Disable looping GPS pulse; use static icon + label.
- Expression transition becomes a direct frame swap or short fade.
- Do not remove state feedback; only remove movement.

## SFX signature library

| Event | Character | Duration | Relative mix | Haptic |
|---|---|---:|---|---|
| App hello | 3-note upward, warm and soft | 300–400 ms | low | light |
| Expression | double sparkle / “puchi” | 180–260 ms | low | selection |
| Enter Maps | ascending road motif | 250–330 ms | low | light |
| GPS lock | two rounded ticks | 180–240 ms | low | confirmation |
| GPX start | warm rising 3-note motif | 250–360 ms | low-medium | medium |
| GPX pause | descending two-note | 160–220 ms | low | light |
| Trip saved | short bright resolve | 220–320 ms | low-medium | success |
| Connection lost | muted low double tone | 200–280 ms | low | warning |
| Error | short distinct low motif | 180–260 ms | low-medium | warning |

### SFX behavior rules
- Master mute is available in Settings.
- No sound on each GPS coordinate, map pan, blink, animation frame or periodic polling.
- Do not compete with turn-by-turn spoken navigation; keep earcons brief and low.
- Do not play success sounds if saving failed.
- System/critical alerts keep their semantic priority.
- Haptic is optional and supplemental; never use it as the only status cue.
- Avoid looping audio during recording; a persistent notification/status indicator is sufficient.

## QA cases
- Switch modes while GPS recording: no duplicate recorder and no route reset.
- Switch modes with reduced motion: no large slide/morph.
- Mute sound: all app earcons are silent.
- Weak GPS and permission denied: status text still appears; no fake “GPS locked” sound.
- Save failure: no success earcon or success haptic.
