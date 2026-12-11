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
