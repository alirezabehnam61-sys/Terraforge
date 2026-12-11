# Development Log

## 2026-12-11 — XYZ/XYZD parser baseline
### Implemented
- Added a pure Kotlin parser in the Android survey domain package.
- Requires explicit XYZ vs XYZD format and delimiter; preserves E,N,Z order, code and source line.
- Supports comma, semicolon, tab and whitespace delimiters.
- Supports decimal-comma tokens with non-comma delimiters.
- Skips blank/comment lines and a first-row header; rejects malformed rows and non-finite values.
- Duplicate coordinates are retained with a warning; empty XYZD codes are rejected.
- Added JUnit tests for these cases.

### Limitations
- Not yet connected to Android document picker or import preview.
- No CRS, units, point ID or coordinate transformation is inferred.
- Large-file, persistence, end-to-end and physical-device tests remain outstanding.
- CAD viewport remains schematic; no TIN or volume calculation exists yet.

### Next verifiable step
Connect Android file selection to a preview of accepted/rejected rows and warnings. Do not persist or mutate project data before user confirmation.

## 2026-12-11 — Product baseline and GitHub write access
- User confirmed Android, CAD-style touch-adapted workspace, Persian/English with independent switch and correct RTL/LTR.
- Repository write access verified by a diagnostic-branch commit; diagnostic branch is not main.
- Preserve numerical correctness and data integrity. Do not claim features without build/test evidence.


## 2026-12-11 — Android import, point table and local persistence
### Implemented
- Android OpenDocument picker connected to POINT > Import XYZ.
- Preview dialog supports XYZ/XYZD and explicit delimiter selection; reports accepted, rejected and warning counts, sample points and validation issues.
- User confirmation appends accepted points to the project; the point table displays No., Easting, Northing, Z and Code.
- Current single project's point list is saved to SharedPreferences and restored when the app launches.

### Limitations
- Persistence is local and currently stores one project only; it is not Room/database-backed, cloud-synced or multi-project.
- No point search/filter, import duplicate resolution workflow or export round-trip yet.
- Current CAD viewport remains schematic; no TIN, boundary clipping or volume calculation exists.

## 2026-12-11 — Point editing and delete undo (CI pending)
- Added row selection and edit dialog for E/N/Z/code; coordinate fields must parse as finite numbers before saving.
- Added delete for the selected point and one-step undo for the most recent deletion. Changes flow through the existing local persistence state.
- Build and unit-test workflow is running; do not mark this slice accepted until CI completes. Physical Android testing remains outstanding.


## 2026-12-11 — Point editing, deletion and undo
- Added point-row selection, edit dialog for E/N/Z/code, selected-point deletion and one-step undo of the most recent deletion.
- Changes use the existing state-backed local persistence.
- GitHub Actions push run 48802946346 completed successfully: debug APK build, unit tests and artifact upload all passed. Physical-device validation remains outstanding.

## 2026-12-11 — Point search
- Added a search field to the point table.
- Search matches point code (case-insensitive), text within Easting/Northing/Elevation, and exact displayed row number.
- Filtering retains each point's original project index, so selecting/editing/deleting a filtered row still targets the correct underlying point.
- CI for commit b2e6fd57 is pending at the time of this log update.


## 2026-12-11 — Search correctness and unit tests
- Extracted point-table filtering into pure Kotlin PointSearch.
- Search now matches code case-insensitively, raw coordinate values, displayed three-decimal coordinate values and one-based row numbers.
- Filtered results preserve original point indices, preventing edit/delete from targeting the wrong point.
- Added JVM unit tests for empty query, code case, coordinate precision, one-based row numbering and index preservation.
- Commit cd095cdc; CI pending.


## 2026-12-11 — Search build failure diagnosis
- Both push and pull-request CI runs for the search increment failed during Kotlin compilation, before unit tests or artifact upload.
- Root cause found in the logs: `MainActivity.kt` referenced `PointSearch` without importing `com.terraforge.android.survey.PointSearch`. The remaining reported type-inference errors in the filtered-row block are cascading from that unresolved reference.
- Added the missing import. This fix is not accepted until a fresh CI run builds the APK and executes all unit tests.
