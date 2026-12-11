# Development Log

## 2026-12-12 — TIN area test diagnosis and correction
### Investigation
- Inspected GitHub Actions run 48889959339 for commit 2105fc43c77666668924080cd3a70d2c2f6cbebb and its full job log.
- Android debug APK compilation succeeded; the unit-test task failed with exactly 1 failure out of 21 tests. Artifact upload was skipped because the workflow stops after failed tests.
- The failing test was TinAnalyzerTest.slopedTriangleHasLargerThreeDimensionalArea at line 22.
- Reviewed TinAnalyzer's cross-product implementation. For vertices (0,0,0), (3,0,0), (0,4,12), the 2D area is 6. The 3D cross-product is (0,-36,12), so the triangle's 3D area is 0.5 * sqrt(36^2 + 12^2) = 6 * sqrt(10) = approximately 18.97366596, not 18.
### Change
- Corrected the analytical expected value in TinAnalyzerTest to 6 * sqrt(10).
- Added an explicit assertion that 3D area is greater than plan area.
- The production TinAnalyzer calculation was not changed because its cross-product formula matches the independent geometric calculation.
### Validation
- Correction committed as d633aaf16c121d45f53f3b467acb5be0e66c68c8.
- CI rerun for this commit is required; no passing result is claimed yet.
- Existing 21-test suite remains intact; no tests were removed or weakened.
- Physical-device tests remain outstanding.

## 2026-12-12 — Project dashboard and project-scoped navigation
### Implemented in source
- Added a Home dashboard as the initial screen after Room migration.
- Added create, open, rename and delete project actions.
- Project deletion is disabled for the last remaining project; Room foreign-key cascade removes dependent point/surface records.
- Opening a project loads its own points before switching the active project ID, avoiding an intermediate cross-project write.
- Added a Home action in the CAD workspace and language toggle on the dashboard.

### Validation status
- GitHub Actions runs for these commits were created, but the latest observed run was still in progress. Do not claim build/test success until a completed run is inspected.
- Physical-device UI and data-isolation tests remain outstanding.

## 2026-12-12 — Initial Delaunay TIN slice
### Implemented in source
- Added a pure Kotlin Bowyer-Watson Delaunay triangulator.
- Coordinates are translated/scaled before circumcircle predicates to reduce floating-point sensitivity with UTM-sized values.
- Result faces reference original source point indices; duplicate XY observations are reported and excluded from triangulation without deleting source rows.
- Added JVM tests for triangle, square, duplicate XY, collinear and insufficient-point cases.
- Connected SURFACE > Create TIN to a 2D triangle viewport.

### Limitations
- The current algorithm is an initial implementation, not yet independently validated for all near-degenerate/cocircular datasets or large field surveys.
- TIN boundary clipping, breaklines, surface persistence, 3D inspection, comparison, volume and export are not implemented.
- CI for the new code is pending; no device acceptance has been performed.

## 2026-12-11 — XYZ/XYZD parser baseline
- Added a pure Kotlin parser with explicit format and delimiter, E,N,Z order, source line preservation, comments/header handling, malformed/non-finite rejection and duplicate warnings.
- Added JUnit tests. No CRS, units or coordinate transformation are inferred.

## 2026-12-11 — Android import, point table and local persistence
- Connected Android document picker and import preview.
- Added accepted/rejected/warning summary, sample rows and validation issues.
- Added point search, selection, edit/delete and one-step undo.
- Added Room v1 project, point and surface metadata entities and one-time legacy migration.
- Project UI was single-project before the 2026-12-12 dashboard work.

## 2026-12-11 — Latest previously confirmed CI
- Run 48870225299 passed debug APK build, unit tests and artifact upload on commit ffe32ac1966afcc634cfb6e7a3031e6474a10461.
- This is older than the current dashboard/TIN changes and is not evidence that the latest code builds.


## 2026-12-12 — Persistent project-scoped TIN surface snapshots (implementation awaiting CI)
### Changes
- Upgraded Room schema from version 1 to version 2 with an explicit Migration 1→2. Existing project and point records are retained; existing surface metadata rows receive safe empty snapshot defaults.
- Extended each surface record to store a full immutable point snapshot, triangle index list, plan area, 3D area, point count and triangle count.
- Added a snapshot codec for round-tripping point attributes (E/N/Z/code/source line) and triangle indices.
- SURFACE > Create TIN now saves a generated TIN as a named surface in the active project, rather than leaving it only in transient Compose state.
- Added a saved-surface list, reload from persisted snapshot, and delete action. Surface rendering uses its own stored point snapshot, so later point edits do not silently alter an existing surface.
- Surface rows are scoped by project foreign key; deleting a project cascades to its surfaces.
### Current limitations
- Surface names are currently generated (Surface 1, Surface 2, ...); rename UI is not yet implemented.
- Boundary editing/clipping, breaklines, true 3D rendering, surface-to-surface comparison, cut/fill volume, DXF and LandXML are not implemented yet.
- Room migration and multi-project/multi-surface reopen behavior require integration testing on an Android device; no physical-device claim is made.
### Validation
- Database change commit: 7c05471a15573f879d496fc5e13ffaabc1b5a2d1.
- UI and surface persistence commit: c6fcc6f3fdce40bc75fded00c80cfaea2b5b80b3.
- Two GitHub Actions runs for commit c6fcc6f3fdce40bc75fded00c80cfaea2b5b80b3 (push and pull_request) were observed in progress. Do not treat this implementation as validated until both relevant checks complete.
- Previously confirmed baseline run 48892078741 passed build, all 21 unit tests, and artifact upload on d633aaf16c121d45f53f3b467acb5be0e66c68c8.
