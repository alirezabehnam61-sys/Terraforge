# Architecture and Technical Decisions
Status: approved product constraints; implementation status is tracked in PROJECT_MASTER.md and ROADMAP.md.

## Confirmed product constraints
- Android native Kotlin/Jetpack Compose.
- CAD-inspired, touch-adapted workspace. The drawing/model space must dominate; contextual panels collapse unless pinned.
- Home/dashboard for projects, independent project data, and multiple surfaces.
- Persian and English with independent language switch and consistent RTL/LTR presentation.
- Numerical correctness and data integrity outrank feature count and visual polish.
- AI may explain/propose only; every data mutation requires preview, explicit approval, undo and audit.

## Logical layers
1. Presentation: dashboard, project navigation, CAD workspace, responsive panels, localization.
2. Application/domain: project lifecycle, import validation, commands and approval workflow.
3. Survey core: coordinates, point model, TIN, boundaries, area/volume algorithms.
4. Data: Room persistence, project/surface IDs, schema migrations and backups.
5. Platform adapters: Android document picker, storage, permissions, sensors and networking.
6. AI assistance: explanations and proposals only; no silent mutation.

## Survey data invariants
- Preserve original imports and source row references.
- Store CRS, units and axis order explicitly when known.
- Never silently swap Easting/Northing, change units or infer CRS.
- Detect malformed and duplicate rows without silently deleting observations.
- Make edits traceable and reversible.
- Store algorithm/version and input provenance with computed outputs.

## Current implementation note (2026-12-12)
- The Android app uses Room v1 for projects, points and surface metadata. A one-time legacy SharedPreferences point migration is implemented.
- The active branch now launches into a project dashboard with create/open/rename/delete actions. Projects are isolated by project ID; project switching loads that project's point collection. The dashboard and lifecycle code have been committed but still require CI confirmation and physical-device tests.
- XYZ/XYZD import preview and point editing/search remain available inside the CAD workspace.
- A normalized Bowyer-Watson Delaunay TIN engine and JVM tests have been added. The SURFACE > Create TIN command is connected to a 2D triangle viewport. These changes are not yet CI-verified.
- TIN boundaries/clipping, persistent named surface models, surface comparison, volume, DXF/LandXML export and complete localization remain unimplemented. Do not represent these as working features.
- The CAD viewport outside a successfully generated TIN remains schematic and is not survey output.

## First vertical slice acceptance
App launch -> real home/dashboard -> create/open project -> enter CAD workspace -> import documented XYZ fixture -> validate and display rows/count -> edit/search points -> create TIN from non-collinear points -> save/close/reopen without data loss. Verify Persian/English and RTL/LTR. Boundary, volume and export are later gates.
