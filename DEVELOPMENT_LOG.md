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
- No CRS, units, point ID or coordinate transformation is inferred.
- Large-file, persistence, end-to-end and physical-device tests remain outstanding.
- CAD viewport remains schematic; no TIN or volume calculation exists yet.

## 2026-12-11 — Product baseline and GitHub write access
- User confirmed Android, CAD-style, touch-adapted workspace, Persian/English with independent switch and correct RTL/LTR.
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
- No import duplicate resolution workflow or export round-trip yet.

## 2026-12-11 — Point editing, deletion and undo
- Added point-row selection, edit dialog for E/N/Z/code, selected-point deletion and one-step undo of the most recent deletion.
- Changes use the existing state-backed local persistence.
- GitHub Actions run 48802946346 completed successfully: debug APK build, unit tests and artifact upload all passed. Physical-device validation remains outstanding.

## 2026-12-11 — Point search and CI correction
- Added point-table search for case-insensitive point-code matching, coordinate substring matching (raw and displayed three-decimal values), and one-based displayed row numbers.
- Extracted filtering into pure Kotlin PointSearch. Results retain original project indices so edit/delete actions on filtered rows still address the correct source point.
- Added unit tests for empty query/order, case-insensitive code, raw/displayed coordinate precision, one-based row-number behavior and original-index preservation.
- Initial CI exposed a missing import in MainActivity; the import was added. A subsequent unit test exposed ambiguity between numeric row-number queries and numeric coordinate substrings.
- Fixed the defined behavior: when the trimmed query is a valid in-range one-based row number, row-number matching takes precedence; other queries continue searching code and coordinate text.
- Latest commit: 4162cd92bc83f394809b7d3b09302e4037c34662.
- GitHub Actions run 48807059437 completed successfully: debug APK build, unit tests and artifact upload all passed.
- This is automated CI evidence only. Physical-device testing, complete localization, multi-project storage and numerical surface functions remain outstanding.

## Next verifiable step
Design and implement multi-project local persistence without losing the existing SharedPreferences point collection. Inspect current Gradle setup and document the migration strategy before changing storage. Then test first-run migration, reopen, project isolation and safe project deletion.
