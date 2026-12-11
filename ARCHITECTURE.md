# Architecture and Technical Decisions
Status: approved product constraints; implementation architecture remains a proposal until committed and tested.

## A-001 — Clean rebuild
Start with a minimal standalone Android project. Treat legacy repositories, ZIPs and APKs as reference material. Inspect and selectively reuse proven algorithms/assets; do not copy old project scaffolding wholesale.

## A-002 — Android platform (confirmed)
TerraForge is an Android application. Use native Android/Kotlin unless a documented technical evaluation demonstrates a better fit and the user approves a change.

## A-003 — CAD-style workspace (confirmed)
The primary work environment is CAD-inspired and adapted for touch:
- Home/dashboard for projects and core modules.
- Drawing/model space is the dominant workspace.
- Tool ribbon/command access, contextual toolspace and properties panels.
- Contextual panels open for the active command; only relevant panels should be open by default.
- Temporary panels collapse when a command ends unless pinned.
- Properties adapt to the selected point, entity, triangle or surface.
- Users can manually show/hide/pin panels; per-project panel state is restorable.
- Portrait and landscape must be deliberately supported; do not merely scale a desktop layout down.

## A-004 — Persian and English (confirmed)
Support both Persian and English with a clear independent language switch. Keep each screen/session internally consistent rather than mixing labels. Implement correct RTL for Persian and LTR for English, including text alignment, navigation, numeric/coordinate presentation and icons where direction matters. Survey data and coordinate values must not be altered by UI localization.

## Proposed logical layers
1. Presentation: screens, navigation, responsive CAD workspace, accessibility, localization and RTL/LTR.
2. Application/domain: use cases, validation, commands and approval workflow.
3. Survey core: coordinates, point model, TIN, boundaries, area/volume algorithms.
4. Data: project persistence, import/export, versioned schema and backups.
5. Platform adapters: Android file picker, storage, permissions, sensors, networking.
6. AI assistance: explanations and proposals only; no silent mutation.

Keep survey calculations independent of Android UI classes for JVM testing.

## Proposed technology
Native Android with Kotlin; committed Gradle Wrapper; compatible pinned JDK/Gradle/AGP/Kotlin versions; stable minimal dependencies; CI clean build from checkout. Confirm SDK levels against device coverage before implementation.

## Survey data invariants
Preserve original imports. Store CRS, units and axis order explicitly when known. Never silently swap Easting/Northing, change units or infer CRS. Detect malformed/duplicate rows. Make edits traceable and reversible. Store algorithm/version and input provenance with computed outputs.

## AI approval
AI may explain and propose. Show affected records and expected impact. Require explicit user approval before mutation. Keep undo/redo and audit history.

## Current implementation note (2026-12-11)
The Android shell currently uses a single SharedPreferences JSON key for the point list. This is an interim single-project persistence mechanism only. Before multi-project support, migrate to a versioned Room database with stable project/surface IDs and explicit schema migrations. Point edit/delete/one-step deletion undo are implemented in the UI branch but await CI and device validation. The non-point CAD viewport is still a schematic illustration and must not be used as survey output.

## First vertical slice
App launch -> real home screen -> create/open project -> enter CAD-style workspace -> import documented XYZ fixture -> validate and display rows/count -> actionable errors -> save/close/reopen without data loss. Verify both language modes and core RTL/LTR behavior. Do not start TIN/volume until this is stable.
