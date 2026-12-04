# Architecture and Technical Decisions
Status: proposal baseline; no Android implementation is committed yet.

## A-001 — Clean rebuild
Start with a minimal standalone Android project. Treat legacy repositories, ZIPs and APKs as reference material. Inspect and selectively reuse proven algorithms/assets; do not copy old project scaffolding wholesale.

## Proposed logical layers
1. Presentation: screens, navigation, responsive workspace, accessibility, localization.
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

## First vertical slice
App launch -> real home screen -> create/open project -> import documented XYZ fixture -> validate and display rows/count -> actionable errors -> save/close/reopen without data loss. Do not start TIN/volume until this is stable.
