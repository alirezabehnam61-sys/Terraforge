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
- Point rows can be selected, edited (E/N/Z/code), deleted and the latest deletion undone.
- Point search supports case-insensitive code matching, coordinate substring matching (raw and displayed three-decimal values), and one-based row-number matching. Filtering preserves original point indices.
- Room v1 entities and DAOs now exist for projects, points and surface metadata. A one-time migration copies the legacy SharedPreferences point list into a default Room project.

### Important implementation boundary
- Although Room has project and surface tables, the current Compose screen still hard-codes LEGACY_PROJECT_ID. There is no create/open/rename/delete project workflow or project switcher yet; the app is still functionally a single-project demo.
- The migration marker is stored in SharedPreferences. Migration failure is surfaced at startup; first-run, retry, reopen and data-integrity scenarios still need dedicated tests.
- Room writes currently replace the active project's full point list after state changes. Transactional behavior and stable point identity need review before expanding to multi-project editing.
- Point import/edit/delete/undo have CI coverage for build and domain tests, but physical-device workflow and persistence/reopen acceptance remain outstanding.

## 2026-12-11 — Latest CI evidence
- Active branch: feat/android-cad-foundation.
- Latest tested commit: ffe32ac1966afcc634cfb6e7a3031e6474a10461.
- GitHub Actions run 48870225299 (run #29) completed successfully: debug APK build, unit tests and artifact upload all passed.
- Artifact: terraforge-debug-apk, approximately 16.1 MB; retained by GitHub until 2026-12-25.
- A duplicate run #30 for the same commit was still in progress when inspected; run #29 is the confirmed successful run.
- CI success is not physical-device acceptance and does not make the prototype release-ready.

## Next verifiable step
Complete the multi-project workflow on top of the existing Room schema: project dashboard/list, create/open/rename/delete with safe confirmation, active-project switching, project-scoped point loading/saving, and migration/reopen/isolation tests. Before changing this, review the current Room write strategy and add tests for migration idempotency and preservation of the legacy points. Then verify Persian/English labels and RTL/LTR, and test on a physical Android device.
