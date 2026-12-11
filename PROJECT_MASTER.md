# TerraForge — Project Master
_Last reviewed: 2026-12-12_

## Mission
Build a dependable Android surveying environment for professional surveyors and surveying offices. It should accelerate field-to-CAD workflows and make sound workflows accessible to less-experienced users. It is not a Civil 3D clone for Android.

## Confirmed product decisions
- **Platform:** Android.
- **Workspace:** CAD-style, inspired by desktop surveying/CAD and adapted for touch. The model/drawing space is dominant; tool panels are contextual and collapsible.
- **Languages:** Persian and English, independently selectable, with consistent RTL/LTR and no mixed labels.

## Users and markets
Initial users: surveyors and surveying offices. Initial markets: Iran and international.

## Priority
1. Numerical correctness and data integrity.
2. Coherent, usable Android CAD-style UX.
3. Civil 3D and surveying-format interoperability.
4. AI assistance with explicit human approval.
5. Commercial readiness.

## Planned scope
- Project and multiple-surface management.
- XYZ/XYZD import, point-code validation and editing.
- TIN creation and 2D/3D inspection.
- Boundary definition, correction and true clipping.
- Surface comparison, area and volume calculations.
- Exports independently checkable in Civil 3D.
- AI explanations and proposed actions, never silent edits.

## Current implementation (2026-12-12)
- Native Kotlin/Jetpack Compose Android shell and GitHub Actions debug APK workflow.
- Project dashboard source provides create/open/rename/delete, project count, and language toggle. Project data is loaded/saved by Room project ID; physical-device and data-isolation verification are still pending.
- XYZ/XYZD parser, Android file picker, import preview, accepted/rejected/warning summary, point table, search, edit/delete and one-step undo.
- Room v2 entities/DAOs for projects, points and full TIN surface snapshots; explicit v1→v2 migration preserves existing records; one-time legacy SharedPreferences-to-Room migration.
- Initial normalized Delaunay TIN engine, tests and a SURFACE > Create TIN action/2D triangle rendering.
- TinAnalyzer computes plan and 3D area using cross products. The previous failing test used an incorrect expected value; corrected test now expects 6*sqrt(10) for the documented sloped triangle. The correction passed in run 48892078741: debug APK build, all 21 unit tests and artifact upload succeeded.
- Project-scoped TIN surface snapshots can be created, reloaded, renamed and deleted. Each saved surface stores its own points, triangles and area metrics.
- Convex/concave single-ring TIN clipping is implemented and creates a new saved surface; self-intersections and non-overlap are rejected. Polygon holes/multiple rings are not supported.
- 2D/oblique 3D TIN display is available. The 3D mode is static (no orbit/rotation controls).
- TIN comparison and cut/fill/net volume integration over common XY overlap are implemented. Output assumes metre units; project CRS/units configuration is not implemented.
- CSV, DXF R12 POINT/3DFACE and LandXML 1.2 export actions are implemented and structurally tested. Independent opening in Civil 3D/AutoCAD has not yet been verified.
- No AI mutation or autonomous edit functionality is implemented. External GPS remains postponed.
- The CAD viewport outside a successfully generated TIN remains schematic and is not survey output.

## Repository truth
Repository: alirezabehnam61-sys/Terraforge; default branch: main.
Active development branch: feat/android-cad-foundation.
PR #1 remains open as Draft and must not be merged until acceptance criteria pass.
Run 48889959339 on commit 2105fc43c77666668924080cd3a70d2c2f6cbebb: debug APK build succeeded; 21 unit tests ran with 1 failure; artifact upload was skipped. The failure was an incorrect expected 3D triangle area in TinAnalyzerTest, not a production calculation defect. Test correction commit: d633aaf16c121d45f53f3b467acb5be0e66c68c8; run 48892078741 passed and published artifact 16578267124. Subsequent Room v2/surface-persistence commits c6fcc6f3fdce40bc75fded00c80cfaea2b5b80b3 have push and PR CI runs in progress; no validation claim until completion.

## Latest validated build (2026-12-12)
- Run 48895959994 passed debug APK build, unit tests and artifact upload on commit 84675599f655f129f77de0c80eef08501fefc1de. Artifact ID 16580187778; SHA-256 71700c05b5fdb59f9e32ff3495302530ae469099d3edb741162ad236159ee987.
- This validated build includes Room v2 surface snapshots, convex/concave clipping, static 3D view, TIN volume comparison and CSV/DXF/LandXML export.
- Later commits add saved-surface rename, manual point creation and broader undo. They must pass CI before being called validated or released.

## Definition of done
Clean build and relevant tests; project isolation and persistence/reopen integration tests; independent analytical checks for numerical outputs; Persian/English localization and RTL/LTR; screen/device validation; documented limitations and evidence. Green CI alone is not a release gate.

## Working agreement
Inspect this handbook and the actual repository before editing. At session end record changed files, commit, tests, results, risks and next verifiable step. Do not present prototypes or mockups as functioning surveying features.
