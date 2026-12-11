# Development Log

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
- Added a pure Kotlin parser with explicit XYZ/XYZD format and delimiter, E,N,Z order, source line preservation, comments/header handling, malformed/non-finite rejection and duplicate warnings.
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
