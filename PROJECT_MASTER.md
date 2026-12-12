# TerraForge — Project Master
_Last reviewed: 2026-12-12_

## Product mission
A dependable Android surveying environment for professional surveyors, surveying offices and guided beginner workflows. This is a mobile surveying/CAD tool, not a Civil 3D clone.

## Product priorities
1. Numerical correctness and data integrity.
2. Stability and reliable project persistence.
3. Professional CAD-oriented mobile workflow.
4. Civil 3D interoperability.
5. AI assistance with explicit user approval.
6. Commercial readiness.

## Architecture
- Android native app: Kotlin + Jetpack Compose.
- Local persistence: Room.
- Geometry engines kept in pure Kotlin survey package.
- Database schema: Room v3, explicit v1→v2→v3 migrations.
- Repository: `alirezabehnam61-sys/Terraforge`.
- Active development branch: `feat/unit-aware-volume` (PR #2, Draft).
- Main branch: `main`.
- PR #1 is the 0.2.0 foundation; PR #2 carries unit-aware comparison and project-level unit persistence. Keep both unmerged until acceptance checks pass.

## Implemented and connected in the current development branch
### Projects and data
- Project dashboard with create/open/rename/delete.
- Points are stored by project ID; project deletion cascades to dependent points and surfaces.
- XYZ/XYZD import parser, file picker, import preview and validation report.
- Point list, search, edit/delete, manual point creation and one-step undo for import/add/edit/delete.
- Room v2 (before the unit-settings migration) stores project-owned surfaces with independent immutable point and triangle snapshots, area metrics and counts.
- Surface create/reload/rename/delete workflows.

### TIN and geometry
- Initial normalized Bowyer-Watson Delaunay triangulation.
- Plan and 3D area via cross-product calculations.
- 2D triangle view and static oblique 3D inspection view.
- Convex and concave single-ring boundary clipping with interpolated Z.
- Self-intersecting, invalid and non-overlapping boundaries are rejected.
- TIN-to-TIN overlap comparison with cut/fill/net volume integration; the zero-difference contour is split for separate cut/fill integration.

### Export
- CSV points.
- ASCII DXF R12 POINT and 3DFACE entities.
- LandXML 1.2 TIN.
- Export files can be saved through Android's document picker.

## Known limitations — do not present as complete
- No polygon holes or multiple boundary rings.
- No breakline editing, contour generation or full surface editing tools.
- 3D display is currently a Compose-projected TIN viewport with touch rotation, tilt, pan and zoom. It is not yet a full native 3D engine; contours, breaklines, surface editing and multi-surface 3D comparison remain outstanding.
- Volume comparison asks for independent horizontal and vertical input units (metres, international feet or US survey feet), normalizes outputs to m²/m³, and persists the last selected units per project through Room v2→v3 migration. The unit choice applies to both compared surfaces; different units between the two surfaces are not yet supported. Project CRS, axis-order metadata and coordinate transformations remain unimplemented.
- DXF and LandXML are structurally tested but not yet independently opened/accepted in AutoCAD or Civil 3D.
- Room migration, project isolation, reopen/recovery and layout still need physical Android-device testing.
- Full Persian/English localization is incomplete; RTL/LTR switching exists but not every label is localized consistently.
- A local deterministic survey-assistant module now reports basic point/TIN diagnostics (duplicate XY, degenerate extent, sparse/long edges, invalid triangle references) and is read-only. It is not a connected language-model assistant. Proposal preview/approve/cancel, undo/audit workflow and contextual AI guidance remain outstanding; no autonomous mutation is permitted.
- No production signing key or Play Store release build is configured.
- External GPS remains postponed.

## Current feature branch validation\n- Unit-aware volume and Room v3 project-unit persistence passed GitHub Actions run `49040133333` (build, unit tests and artifact upload). Artifact ID `16644463192`, SHA-256 archive digest `655b21b2653370f9e7b8c1f9f1b1c4cf41211f5a6d98a1b680891ab02f262c71`.\n- New read-only assistant and touch-driven 3D viewport commits are being validated in later PR workflow runs; do not claim them validated until the latest run completes.\n\n## CI and APK evidence
### Latest validated build — TerraForge 0.2.0
- Version code/name: `2 / 0.2.0`.
- Source commit: `6374ead590cdbf2c04b70a8e75013ef6f96fd492`.
- GitHub Actions PR run: `48897032990` — build, unit tests and artifact upload all succeeded.
- Artifact ID: `16580382120`, name `terraforge-debug-apk`, archive size 16,211,321 bytes.
- Extracted APK SHA-256: `0fa862eb3014d8170c1b701504f5e63c01b03fac8ddb817a7472472059517e32`.
- This is a debug APK; physical-device acceptance and production signing are not complete.

### Historical TIN test correction
- Run `48889959339` had 1 failure in 21 tests because the expected 3D area was wrong.
- Correct analytical area for the test triangle is `6 * sqrt(10)`; production cross-product implementation was correct.
- Corrected run `48892078741` passed build, all 21 tests and artifact upload.

## Required next acceptance work
1. Confirm 0.2.0 build and artifact publication.
2. Install and exercise on physical Android devices; verify database v1→v2→v3 migration and project/surface isolation.
3. Validate exported DXF/LandXML by opening in AutoCAD/Civil 3D.
4. Complete missing surface/breakline/contour/edit tools, persist project CRS/axis-order and coordinate transformations, and complete localization.
5. Add AI assistance with explicit approve/cancel/undo.
6. Add production signing only after a stable signing-key decision.

## Working rules
- Read this file and DEVELOPMENT_LOG.md before major changes.
- Preserve user data; migrations must be explicit and tested.
- Never claim a button is functional unless its workflow is implemented.
- Never claim a build, test, export or device validation without evidence.
- Keep PR #1 unmerged until acceptance criteria pass.
