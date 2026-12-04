# Legacy Code Migration Map — TerraForge
Date: 2026-12-04
Sources inspected: V64, V65, V66 archives, their source files, test suite and Persian engineering notes.

## 1. Audit execution evidence

- Runtime used: Node.js v22.16.0.
- Executed all 63 JavaScript test files in `tests/`: **63 PASS / 0 FAIL**.
- Re-executed `tests/v60_independent_volume_benchmarks.js`: **19 PASS / 0 FAIL**.
- These are JavaScript/Node tests. They do not prove Android WebView behavior, APK installation, field accuracy or Civil 3D equivalence.
- Android build, physical-device run and real-project Civil 3D comparison remain NOT RUN.

## 2. What the legacy code actually is

V64/V65/V66 are successive snapshots of one WebView-based application, not three separate clean implementations:
- The Android host is a WebView shell around a large HTML/JavaScript application.
- `index.html` is about 140 KB and includes many inline scripts and legacy workspace layers.
- Local assets include `ui_redesign.js` and workspace generations `workspace_v35.js` through `workspace_v64.js`.
- The same `workspace_v64.js` and most other assets are byte-identical across the three archives.
- V65 adds non-blocking Leaflet loading / startup checks; V66 extends runtime error reporting. Neither is evidence of a complete root-cause repair.
- `MainActivity.kt` contains a WebView host and file chooser bridge, but source presence is not proof of correct device behavior.

**Decision:** do not use V64/V65/V66 as the clean application foundation. Preserve them as read-only reference snapshots.

## 3. Migration classification

| Component | Evidence in source | Decision | Conditions before reuse |
|---|---|---|---|
| XYZD import/parser | `volSplitLine`, `volImportFile`, point validation and code-role UI in `index.html` | REIMPLEMENT / selectively port rules | Write parser tests for header/no-header, delimiters, locale, malformed rows, units, duplicate IDs and round-trip preservation. |
| Point data model and code roles | `volPts`, `volCodes`; roles include point, break, boundary, exclude, check | KEEP CONCEPT, redesign model | Explicit schema, stable point IDs, CRS/units, immutable raw import, validation report and reversible edits. |
| Delaunay TIN | `volCircum`, `volDelaunay`, `volBuild` | CANDIDATE ALGORITHM; do not blindly port | Test collinear/near-collinear data, duplicates, large coordinate offsets, cocircular points, deterministic output and manifold topology. |
| Breakline constraint recovery | `volRecoverSegment`, `volApplyBreaks` | EXPERIMENTAL; isolate and revalidate | Crossing constraints, overlapping segments, shared vertices, ordering, breakline Z discontinuities and guaranteed failure rollback. |
| Boundary validation | `volBoundary` | REUSE RULES ONLY after tests | Currently boundary points are assembled in input order into a single ring. Validate order, duplicate/collinear vertices, concavity, self-intersection, orientation and holes/multiple rings. |
| Concave boundary triangulation/clipping | `volEarTriangulate`, `volClipXY`, `volClipTINToBoundary` | PROMISING candidate | Test concave polygons, reversed winding, edge/vertex touch, holes (currently unsupported), numerical tolerance and exact area conservation. |
| Datum cut/fill integration | `volClip`, `volPolyIntegral`, `volPlaneDz`, `volCalcDatum` | HIGH-PRIORITY candidate | Re-run independent analytical tests; add randomized property tests and exact clipped boundary cases. |
| Grid volume | `volGridCalc` | OPTIONAL APPROXIMATE method only | Always label approximate; test cell size convergence and boundary-edge bias. Never present as exact volume. |
| Two-surface comparison | `volClipConvex`, `volPlaneZ`, `volCmpClipSign`, `volCompareCalculate` | CANDIDATE WITH IMPORTANT LIMITATIONS | Current notes state second surface uses simple Delaunay and does not independently enforce its breaklines. Validate overlap, disjoint/partial coverage and independent boundaries. |
| Contours | `volContourSegments`, `volJoinContourSegments`, DXF export | DEFER | Test contour topology, flat edges/vertices, stitching, boundary clipping and DXF interoperability. |
| Project persistence | `volExportProject`, `volImportProject` | REIMPLEMENT schema, preserve compatibility reader if useful | Versioned schema, migration tests, corruption handling, atomic save, backup/restore and raw-source preservation. |
| UI/workspace layers | `workspace_v35.js` ... `workspace_v64.js`, inline UI scripts | DO NOT MIGRATE WHOLESALE | Rebuild one canonical screen/navigation/state model; borrow only verified design ideas. |
| Android WebView host | `MainActivity.kt` | REFERENCE ONLY | Rebuild native shell; test file picker/export lifecycle, permissions, rotation, process recreation and device WebView. |
| AI helper/advisor | local QA/sampling advisor functions and notes | KEEP HUMAN-APPROVAL PRINCIPLE | Suggestions only, preview impacts, explicit approval, undo and audit log. No autonomous survey-data mutation. |

## 4. Important algorithmic limits documented by the source

1. Breakline edge recovery is described as experimental. Complex/crossing constraints and duplicate XY need more QA.
2. The boundary is a single ordered ring. Holes and multiple rings are not supported.
3. Grid volume is cell-center sampling and approximate; boundary cells are not fractionally clipped.
4. Two-surface comparison uses a simple Delaunay TIN for the second dataset; its breaklines are not independently enforced.
5. The 3D view is an interactive mesh viewer; vertex editing is not yet a graphical drag/edit workflow.
6. No external AI model/service is connected; local helpers provide advisory warnings only.
7. APK compilation, physical-device field validation and production Civil 3D validation were not performed in the legacy audit evidence.

## 5. What the 19 independent volume assertions establish

The V60 benchmark calculates expected values analytically rather than calling TerraForge's own clipping/integration helpers. The passing cases cover:
- flat surface area and constant-height volume;
- linear and diagonal planes crossing a datum, split into positive/negative volumes;
- parallel surfaces;
- partial overlap;
- concave boundary clipping;
- disjoint surfaces and explicit no-overlap warning.

They do **not** certify arbitrary survey datasets, CRS/unit handling, breakline quality, TIN topology under degeneracy, complex boundaries or production accuracy.

## 6. Recommended clean implementation sequence

### Slice A — Pure survey core (no Android UI)
Create a standalone calculation module with documented inputs/outputs and deterministic tests:
1. Point schema, units and coordinate metadata.
2. XYZD parser and validation report.
3. Delaunay triangulation.
4. Boundary validation and clipping.
5. Datum volume integration.
6. Two-surface comparison.
7. Breaklines only after constraint-recovery tests are robust.

Do not rewrite every algorithm at once. Port one isolated function group, compare its outputs against the legacy fixtures and independent analytical expectations, then accept or reject it.

### Slice B — First Android workflow
Create a minimal native Android project:
1. Launch to a clear home screen.
2. Create/open a project.
3. Import XYZ/XYZD.
4. Show accepted/rejected row counts and a point table.
5. Save, close and reopen without data loss.
6. Test the exact workflow on the user's phone.

### Slice C — Surface workflow
Only after Slice A and B pass:
- build TIN;
- show 2D triangle mesh and diagnostics;
- add 3D inspection;
- add boundary editing;
- then add area/volume and surface comparison.

### Slice D — AI and commercialization
AI suggestions remain reviewable and opt-in. Commercial priorities should be validated with surveyors and offices after reliability/interoperability gates pass.

## 7. Immediate next engineering task

Create a clean `survey-core` module and first implement the **point schema + XYZD parser + parser tests**, not the entire TIN engine. This gives a small, testable foundation and prevents UI problems from being confused with data/calculation problems.

## 8. Open evidence required from the user/device

The precise V66 runtime failure still requires the actual diagnostic overlay from the phone (file, line, column and stack). Until then, the exact cause of the black screen must remain unconfirmed.
