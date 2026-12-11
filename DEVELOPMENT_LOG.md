# Development Log

## 2026-12-11 — XYZ/XYZD parser baseline
- Added pure Kotlin parser with explicit XYZ/XYZD and delimiter; preserves E,N,Z order, code and source line.
- Supports comma, semicolon, tab and whitespace delimiters, plus decimal-comma tokens with non-comma delimiters.
- Skips blank/comment lines and first-row header; rejects malformed rows and non-finite values.
- Duplicate coordinates are retained with warning; empty XYZD codes rejected. Unit tests added.
- CRS, units and coordinate transformations are not inferred.

## 2026-12-11 — Product baseline and GitHub write access
- Confirmed Android, CAD-style touch-adapted workspace, Persian/English independent switch and RTL/LTR.
- Repository write access verified. Numerical correctness and data integrity remain first priority.

## 2026-12-11 — Import, point table and local persistence
- Added Android document picker and XYZ/XYZD preview with validation counts, samples and issues.
- Confirmation appends accepted points; point table displays No., Easting, Northing, Z and Code.
- Current single project's point list is stored in SharedPreferences and restored at launch.
- Limitation: local single-project storage only; no cloud sync or database-backed project management.

## 2026-12-11 — Point editing, deletion, undo and search
- Added row selection, E/N/Z/code editing, selected-point deletion and one-step undo.
- Added case-insensitive code search, raw/displayed coordinate matching and one-based row-number matching.
- Filtering preserves original point indices.
- Initial CI issues (missing import and ambiguous numeric row search) were corrected.
- Latest CI run 48807059437 succeeded: debug APK build, unit tests and artifact upload passed.
- CI evidence does not replace physical-device validation.

## 2026-12-11 — Multi-project data design
- Inspected current handbook, current branch and Gradle configuration before planning the storage change.
- Approved Room as the local source of truth with stable project, point and surface metadata IDs; point order is retained with an ordinal.
- Defined safe, idempotent migration from SharedPreferences keys terraforge_project / points_v1. The legacy data must remain untouched until migration and reopen verification pass.
- Defined project isolation, transactional deletion, and prevention of accidental last-project deletion.
- This commit records architecture and test gates only. No Room dependency, database, project selector or multi-project UI has been implemented yet.
- Current Gradle uses AGP 8.7.3, Kotlin 2.0.21, Compose plugin 2.0.21, Java 17 and compileSdk 35. Dependency/KSP compatibility must be verified before adding Room.
- Latest confirmed code CI: run 48807059437, success. Physical-device validation remains outstanding.

## Next verifiable step
Add compatible Room/KSP dependencies and a versioned database with JVM-testable data access. Then implement and test the idempotent legacy migration before wiring project switching into the UI.
