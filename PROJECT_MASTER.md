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
- Database schema: Room v2, explicit migration from v1.
- Repository: `alirezabehnam61-sys/Terraforge`.
- Active branch: `feat/android-cad-foundation`.
- Main branch: `main`.
- PR #1 remains Draft and must not be merged until acceptance checks pass.

## Implemented and connected in the current development branch
### Projects and data
- Project dashboard with create/open/rename/delete.
- Points are stored by project ID; project deletion cascades to dependent points and surfaces.
- XYZ/XYZD import parser, file picker, import preview and validation report.
- Point list, search, edit/delete, manual point creation and one-step undo for import/add/edit/delete.
- Room v2 stores project-owned surfaces with independent immutable point and triangle snapshots, area metrics and counts.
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
- 3D display is static; no orbit/rotation controls.
- Volume calculations assume XY and Z units are metres. Project CRS and unit settings are not implemented.
- DXF and LandXML are structurally tested but not yet independently opened/accepted in AutoCAD or Civil 3D.
- Room migration, project isolation, reopen/recovery and layout still need physical Android-device testing.
- Full Persian/English localization is incomplete; RTL/LTR switching exists but not every label is localized consistently.
- AI assistant, preview/approve/cancel workflow and automated suggestions are not implemented.
- No production signing key or Play Store release build is configured.
- External GPS remains postponed.

## CI and APK evidence
### Latest fully validated source build
- Commit: `2a5fd0449674ddaea2d5c55600bcdceec35df994`.
- GitHub Actions run: `48896539340`.
- Build: success.
- Unit tests: success.
- Artifact upload: success.
- Artifact ID: `16581185719`, name `terraforge-debug-apk`, size 16,211,316 bytes.
- Artifact SHA-256: `9d1ba0af107947da17d19b3f08ba6d76218a3d1024270146dea7f72e19aee6f3`.
- This artifact was built before the version bump to 0.2.0.

### Current candidate
- Version code/name changed to `2 / 0.2.0`.
- Commit: `6374ead590cdbf2c04b70a8e75013ef6f96fd492`.
- GitHub Actions push run `48897027078` and pull-request run `48897032990` were in progress when this note was written. Do not call the 0.2.0 APK validated until an artifact is published successfully.

### Historical TIN test correction
- Run `48889959339` had 1 failure in 21 tests because the expected 3D area was wrong.
- Correct analytical area for the test triangle is `6 * sqrt(10)`; production cross-product implementation was correct.
- Corrected run `48892078741` passed build, all 21 tests and artifact upload.

## Required next acceptance work
1. Confirm 0.2.0 build and artifact publication.
2. Install and exercise on physical Android devices; verify database v1→v2 migration and project/surface isolation.
3. Validate exported DXF/LandXML by opening in AutoCAD/Civil 3D.
4. Complete missing surface/breakline/contour/edit tools and complete localization.
5. Add AI assistance with explicit approve/cancel/undo.
6. Add production signing only after a stable signing-key decision.

## Working rules
- Read this file and DEVELOPMENT_LOG.md before major changes.
- Preserve user data; migrations must be explicit and tested.
- Never claim a button is functional unless its workflow is implemented.
- Never claim a build, test, export or device validation without evidence.
- Keep PR #1 unmerged until acceptance criteria pass.
