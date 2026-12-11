# Architecture and Technical Decisions
Status: approved product constraints and approved multi-project data design; implementation is pending CI/device verification.

## A-001 — Clean rebuild
Start with a minimal standalone Android project. Treat legacy repositories, ZIPs and APKs as reference material. Reuse proven algorithms/assets selectively; do not copy old scaffolding wholesale.

## A-002 — Android platform (confirmed)
TerraForge is an Android application. Use native Android/Kotlin unless a documented evaluation demonstrates a better fit and the user approves a change.

## A-003 — CAD-style workspace (confirmed)
The primary work environment is CAD-inspired and adapted for touch: home/dashboard, dominant model space, command ribbon, contextual toolspace and properties. Temporary panels collapse when a command ends unless pinned. Portrait and landscape must be deliberately supported.

## A-004 — Persian and English (confirmed)
Support both languages with a clear independent switch. Keep each screen internally consistent. Implement correct RTL/LTR, including alignment, navigation and coordinate presentation. Localization must not alter survey values or coordinate order.

## Logical layers
1. Presentation: screens, navigation, responsive CAD workspace, accessibility and localization.
2. Application/domain: use cases, validation, commands and approval workflow.
3. Survey core: coordinates, point model, TIN, boundaries and area/volume algorithms.
4. Data: project persistence, import/export, versioned schema and backups.
5. Platform adapters: Android file picker, storage, permissions, sensors and networking.
6. AI assistance: explanations and proposals only; no silent mutation.

Keep survey calculations independent of Android UI classes for JVM testing.

## A-005 — Multi-project persistence (approved design, implementation pending)
Use Room as the local source of truth. Proposed schema:
- SurveyProject: stable UUID primary key, name, createdAt, updatedAt.
- SurveyPoint: stable UUID primary key, projectId foreign key, ordinal, Easting, Northing, elevation, optional code, sourceLine. Index projectId and ordinal; preserve original order.
- SurveySurface: stable UUID primary key, projectId foreign key, name and timestamps/status metadata. This is organizational metadata only; no TIN geometry is implied at this stage.
- Project-scoped queries must always filter by projectId. No global mutable point list may remain the authoritative store after migration.

### Legacy migration safety
Existing SharedPreferences keys are terraforge_project / points_v1. Migration creates a deterministic legacy project identity and imports points in their existing order. Use a Room transaction and stable deterministic point IDs (derived from project identity plus ordinal/source identity) or a persisted migration key so retry cannot duplicate rows. Write the completion marker only after the transaction succeeds. Do not clear or overwrite the legacy preference during the first implementation. On app restart, the project and points must reopen identically. Test empty legacy data, populated data, malformed legacy JSON, and simulated interruption/retry.

### Project lifecycle
Create/open/rename projects with stable IDs. Switching projects must never leak points across projects. Delete requires a clear confirmation and transactionally deletes only the selected project's dependent records. Prevent deletion of the last remaining project unless a replacement/default project is created in the same transaction.

## A-006 — Survey data invariants
Preserve original imports. Store CRS, units and axis order explicitly when known. Never silently swap Easting/Northing, change units or infer CRS. Detect malformed/duplicate rows. Make edits traceable and reversible. Store algorithm/version and input provenance with computed outputs.

## A-007 — AI approval
AI may explain and propose. Show affected records and expected impact. Require explicit user approval before mutation. Keep undo/redo and audit history.

## Current implementation note (2026-12-11)
The current app stores one point list in a SharedPreferences JSON key; it is not multi-project. Point editing/search/deletion and one-step deletion undo are implemented and covered by CI unit/build evidence. The non-point viewport is schematic, not survey output.

## First vertical slice
App launch -> create/open project -> enter workspace -> import documented XYZ fixture -> validate and display rows/count -> actionable errors -> save/close/reopen without data loss. Verify both language modes and core RTL/LTR behavior. Do not start TIN/volume until this is stable.
