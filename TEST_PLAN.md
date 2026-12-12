# Test Plan and Release Gates

## Test levels
- Static/build: clean checkout, compile, lint.
- Unit: parsers, coordinate/unit handling, geometry, triangulation, boundaries, area/volume.
- Integration: import -> validation -> persistence -> reopen -> export.
- UI/device: navigation, all visible actions, physical Android workflow, portrait/landscape.
- UX/localization: complete Persian RTL and English LTR, language switch.
- Domain: analytical fixtures and independent Civil 3D comparison.

## App shell and projects
- No blank/black dead-end screen; dashboard loads after successful data migration.
- Create, open, rename and delete projects; last project cannot be deleted.
- Project switching must never write one project's points into another.
- Create/import/edit/delete/reopen data in project A; verify project B remains unchanged.
- Model space remains dominant; panels are contextual and touch-usable.
- Every visible button works or is explicitly disabled with explanation.
- Portrait and landscape do not clip critical controls.

## Localization
- All user-facing screens, dialogs, validation and command labels in both languages.
- Correct RTL/LTR; no mixed-language labels.
- Language switching must not alter survey data or coordinate order.

## XYZ/XYZD parser and point workflow
- [x] Explicit XYZ/XYZD selection; E,N,Z order.
- [x] Comma, semicolon, tab and whitespace delimiters.
- [x] Decimal comma with semicolon delimiter.
- [x] Header/comments, malformed rows, non-finite numbers, empty codes.
- [x] Duplicate-coordinate warning while retaining original rows.
- [ ] Physical-device verification of picker, preview, confirmation, edit/delete/undo.
- [ ] Persistence/reopen and export round trip.
- [ ] Large-file performance and memory tests.

## TIN engine
- Triangle, square, duplicate XY, collinear and insufficient-point fixtures.
- All triangle indices must refer to original source records.
- Duplicate XY observations must remain in source data and be reported.
- Cross-check analytical fixtures, edge coverage, triangle orientation and no overlapping faces.
- Test cocircular/near-collinear, large UTM coordinate and large point-set cases.
- Validate boundary clipping and breakline constraints before advertising production surfaces.

## Survey assistant
- [x] Empty project and insufficient point counts produce clear findings.
- [x] Duplicate XY observations are reported without deleting or changing source points.
- [x] Degenerate extents, invalid triangle references and potentially weak long edges are reported.
- [ ] Assistant never mutates points, surfaces or project settings (code is read-only; regression coverage still needed).
- [x] UI clearly distinguishes deterministic local checks from a connected AI model.

## 3D surface inspection
- [ ] Drag/gesture rotation, tilt, pan and pinch zoom on physical Android devices.
- [ ] TIN remains stable and all triangle indices are validated before drawing.
- [ ] Confirm gestures do not modify saved surface geometry.\n\n## Unit-aware quantities
- [x] Verify metre inputs preserve the existing m²/m³ analytical results.
- [x] Verify international-foot XY and Z inputs convert independently to SI.
- [x] Verify horizontal feet with vertical metres (mixed-unit input).
- [x] Verify US survey foot uses the exact 1200/3937 metre definition.
- [ ] Verify the Android comparison dialog exposes and clearly labels both independent unit selectors.
- [x] Persist the selected horizontal and vertical units per project through Room v2→v3 migration.
- [ ] Verify Room v1→v2→v3 upgrade against a real pre-existing database on Android.
- [ ] Persist project CRS/axis-order metadata and define coordinate transformation behavior.

## TIN volume regression coverage
- [x] Constant cut, constant fill, and mixed cut/fill analytical fixtures.
- [x] No-overlap rejection and partial common-footprint area.
- [x] Opposite triangle winding and invalid point-index rejection.
- [x] Equal-surface zero-volume case.
- [x] Metre, international-foot, US-survey-foot and mixed vertical/horizontal units.
- [x] Large UTM coordinate offset precision regression.
- [ ] Degenerate faces, overlapping/non-manifold input faces, and large-mesh performance.
- [ ] Independent benchmark against a trusted surface-volume implementation and Civil 3D.
- [x] LandXML export converts stored horizontal and vertical units to the declared metric coordinates (automated fixture; Civil 3D import still pending).

## Survey calculations
Test units, precision, degenerate/duplicate sets, TIN topology, clipping, area convention, cut/fill sign and volume method; cross-check independent analytical fixtures and Civil 3D.

## Release gate
Clean build, relevant tests, no critical/high defects, UI and physical-device tests, localization checks, domain checks for advertised numerical features, documented limitations and artifact identity. Green CI alone is not a release gate.
