# MOBOT Mochi Gate Controller — enclosure specification (prototype)

## Mesh dimensions
The assembled reference STL envelope is approximately **79.0 × 36.5 × 73.0 mm** (width × depth × height). These are bounds measured from the current STL meshes, not a verified physical fit.

## Estimated print mass
- Front shell STL volume: approximately **51.41 cm³**
- Rear cover STL volume: approximately **7.05 cm³**
- Combined mesh volume: approximately **58.46 cm³**
- Estimated PETG mass at 1.27 g/cm³: **74.2 g total**
- Estimated PLA mass at 1.24 g/cm³: **72.5 g total**

These are geometry-based estimates. Brim, supports, filament brand/density, slicer walls and infill may change the actual print weight. Electronics are not included.

## Known physical components
- Donor gate remote PCB: approximately 45 × 10 mm
- Donor battery: A27 12 V, attached behind the donor PCB
- Donor PCB + battery stack thickness: approximately 8–9 mm
- ESP32-C3 SuperMini board: approximately 22.5 × 18 mm
- User-cut, single-layer perfboard
- TTP223 touch sensor behind a locally thinner right-side wall
- Rear USB-C opening

## Prototype limits
The mounting positions for the donor remote, battery, perfboard, TTP sensor and charger module have not been verified against the actual parts. The shell geometry is a first-fit concept. Measure the charger board and cut perfboard before printing the final shell. Keep both RF antennas clear of metal and copper.

## Onshape
STL files are suitable for visual reference and 3D-print workflows. In Onshape they import as reference meshes, not feature-editable parametric solids. Use the OpenSCAD source for geometry changes.
