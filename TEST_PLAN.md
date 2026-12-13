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
- [ ] Confirm gestures do not modify saved surface geometry.

## Unit-aware quantities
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


## Demonstration project isolation
- [ ] From a real project containing known points, load the demonstration project and verify the real project's point count, coordinates, codes and saved surfaces remain unchanged.
- [ ] Verify first-time demo creation stores the 25 BM/TOPO points and initial TIN under the dedicated demo project ID only.
- [ ] Edit/add/delete demo points, leave the demo project, reopen it and verify edits persist.
- [ ] Load the demo project repeatedly and verify it is not reseeded and no duplicate sample surfaces are created.
- [ ] Delete demo surfaces, reopen the demo project and verify any rebuilt surface uses the demo project's current points without changing them.
- [ ] Compare and export demo surfaces without changing data in other projects.

## Viewport interaction and bounds
- [ ] 2D: one-finger pan, two-finger pinch in/out, simultaneous pinch-center translation, zoom buttons and reset.
- [ ] 3D: one-finger orbit/tilt, two-finger pan and pinch in/out, zoom buttons and reset.
- [ ] Repeated large drags in every direction must keep a visible part of the TIN in the viewport.
- [ ] Check portrait, landscape and narrow/wide display sizes.
- [ ] Confirm gestures change only viewport state and never saved points or TIN snapshots.
- [ ] Physical-device touch acceptance on Android remains mandatory; JVM tests do not simulate real MotionEvent sequences.


## 2D TIN contours and point labels

- [ ] Verify contours appear on a non-flat TIN and disappear when toggled off.
- [ ] Verify contour interval cycles through 0.5, 1, and 2 source vertical units.
- [ ] Verify Point Number, Elevation, and Description labels can each be independently shown/hidden.
- [ ] Verify tapping a point symbol selects the correct point and opens the existing edit workflow from the point panel.
- [ ] Verify labels remain legible at minimum and maximum zoom and do not prevent point selection.
- [x] Add automated cases for interpolation, contour through a vertex, contour coincident with a flat edge, shared-edge deduplication, flat-face handling and invalid input.
- [ ] Verify contour extraction handles large elevation ranges and representative survey datasets without excessive memory or latency.
- [ ] Confirm visual output and touch selection on a physical Android device.
- [x] Confirm contour implementation passes GitHub Actions build and unit tests (run 49156188924; 56/56 tests and artifact upload succeeded).


## 2D viewport performance and contour regression
- [x] Cache contour extraction across Canvas redraws; invalidate when points, TIN faces, contour interval or visibility changes.
- [x] Cache point label strings; invalidate when point data or label visibility changes.
- [x] Fix contour test fixtures to provide required SurveyPoint sourceLine.
- [x] Verify contour-correction run completes APK assembly, JVM tests and artifact upload (run 49156188924).
- [ ] Verify point-picker and map-to-editor handoff changes pass the current GitHub Actions run.
- [ ] Profile interaction with representative large survey datasets on physical Android hardware.
- [ ] Verify point selection, labels and contour rendering at multiple zoom levels on device.


## Latest contour integration checkpoint (2026-12-13)
- [x] Android debug APK assembly task completed successfully on source commit 3420df353fff5f0900611c3ddf28b78e40d9c7da (run 49111069405).
- [x] Diagnosed run 49111069405: APK assembly succeeded; 55/56 JVM tests passed; artifact upload was skipped.
- [x] Corrected the analytical fixture: the triangle with elevations 0,10,10 has two valid isolines at interval 5 (the interior z=5 segment and the z=10 edge).
- [x] Strengthened the regression to assert both contour elevations and exact endpoint pairs; production contour code and the remaining tests were left unchanged.
- [ ] Rerun CI and confirm APK artifact upload after the corrected test.
- [ ] Confirm point tap opens the point editor on a physical Android device.
- [ ] Confirm stable point-number semantics; current display is list-index-derived and is not yet a persistent point ID.
- [ ] Stitch contour segments into polylines and add index-contour styling/labels.
- [ ] Physical-device performance and zoom-level legibility checks.


## Contour interpolation expected geometry (2026-12-13)
- [x] For triangle A(0,0,0), B(10,0,10), C(0,10,10) at interval 5, assert both the z=5 interior segment ((5,0)–(0,5)) and z=10 edge segment ((10,0)–(0,10)).
- [ ] Verify CI passes with this stronger analytical regression and uploads the debug APK.


## Map point selection handoff
- [x] Extract nearest-point hit testing into a pure, deterministic helper with a fixed pixel hit radius.
- [x] On a 2D TIN tap, resolve the picked point against the active project's editable point records before switching to the Points module.
- [x] Keep Edit as an explicit user confirmation/action; a map tap selects but does not modify point data.
- [x] Reject surface-only vertices that do not match a project point instead of selecting a row by unrelated list index.
- [ ] Verify map tap → selected row → Edit dialog on a physical Android device, including a clipped/saved surface.


## Contour correction CI evidence
- [x] Run 49156188924: debug APK build successful.
- [x] Run 49156188924: all 56 JVM tests successful.
- [x] Run 49156188924: APK artifact upload successful (artifact 16694021647).
- [ ] Latest point-picker UI handoff source head: 627183ae4e6af56fd197f2501056f7c59f169e47; CI run 49156741587 must pass before treating this newer source as validated.


## Point-picking CI checkpoint (2026-12-13)
- [x] Run 49156687744: debug APK build, JVM test task and artifact upload succeeded for the point-picker helper and initial module handoff.
- [x] Four pure Kotlin hit-test cases are included: nearest point, radius rejection, invalid coordinates and invalid/empty input.
- [ ] Revalidate the final search-filter reset patch after the transient Maven Central HTTP 429 failure in run 49156741587.
- [ ] Physical-device tap → selected point row → explicit Edit action.


## Stable point identity (schema v4)
- [x] Add an opaque stable identity to the survey-point model; generated independently of row position.
- [x] Upgrade Room schema to v4 and migrate old positional primary keys once to stable UUID-like IDs.
- [x] Persist/restore stable IDs through Room, SharedPreferences compatibility data and saved surface snapshots (legacy snapshot decode remains supported).
- [x] Display stable short point tokens in the point list and TIN; include full IDs in CSV/TXT exports.
- [x] Add a parser test for uniqueness and identity stability under list reordering.
- [ ] CI: compile, run all unit tests and upload APK with schema-v4 migration changes.
- [ ] Device acceptance: upgrade an existing pre-v4 installation with saved projects and verify point IDs remain stable after reopen, reorder, edit, delete/undo and surface save/load.
- [ ] Confirm all project-import paths preserve identity and no clipped/interpolated vertex is accidentally mapped to a project point.

- [x] Audit all Room-to-domain load paths (startup, project open, project switch, demo project) to restore the persisted ID rather than regenerate it.
- [x] Confirm point edit uses data-class copy and therefore retains the stable ID.
- [x] Extend identity regression to ensure editing/copying a point retains its ID.


## 2026-12-14 — Stable demo identity regression gate
- [x] Demo project points use deterministic project-scoped IDs independent of random UUID generation used for ordinary survey points.
- [x] Regression test checks 25 unique demo IDs and identical IDs across repeated factory calls.
- [ ] Run full GitHub Actions build and JVM suite on the correction commit; require artifact upload.
- [ ] Device acceptance: demo project create/reopen/edit isolation and Room v3→v4 migration.
- [ ] Volume release acceptance: compare known analytical datasets against an independent trusted implementation and Civil 3D; verify unit selectors and reports on Android.


## 2026-12-14 — Contour presentation acceptance
- [x] Major/minor contour classification every five minor intervals, with negative elevations and configurable base datum covered by unit tests.
- [x] Viewport differentiates major/minor line weight and tone; major contour elevation labels can be toggled.
- [ ] Verify on-device label readability, density and touch interaction at multiple zoom levels.
- [ ] Future: stitch contour segments into continuous polylines and implement collision-aware label placement before claiming production cartography.


## Multi-surface import workflow
- [ ] Import set A, build/save Surface A, then import set B using Replace current point set; verify Surface A snapshot and metrics remain unchanged.
- [ ] Build/save Surface B and verify its stored point snapshot contains only set B, not set A.
- [ ] Reopen each saved surface and verify its points and triangles are independent of the current editable point set.
- [ ] Compare A/B and validate cut/fill sign, overlap footprint and units against analytical fixtures and an independent trusted implementation.
- [ ] Verify append mode remains additive and replacement mode is undoable before further point edits.
- [ ] Physical Android acceptance of the full two-dataset workflow is mandatory.

## Assistant geometry-integrity diagnostics
- [x] Detect non-finite E/N/Z before triangulation and reject unsafe TIN input.
- [x] Detect exact duplicate XY including signed-zero equivalence; identify groups with conflicting elevations.
- [x] Detect collinear/nearly-collinear plan positions using normalized area.
- [x] Detect invalid face indices, duplicate faces, degenerate faces, non-manifold edges and disconnected face groups.
- [x] Preserve read-only behavior; no automatic deletion, correction or geometry mutation.
- [ ] Validate diagnostics against representative field datasets and false-positive review.
- [ ] Add independent geometry and volume comparison against Civil 3D or another trusted implementation.

- [ ] Load Surface A, replace the working point set with set B, then inspect Surface A; verify assistant diagnostics use A's saved point/face snapshot, not B's editable points.
