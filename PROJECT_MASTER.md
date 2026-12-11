# TerraForge — Project Master
_Last reviewed: 2026-12-11_

## Mission
Build a dependable Android surveying environment for professional surveyors and surveying offices. It should accelerate field-to-CAD workflows and make sound workflows accessible to less-experienced users. It is not a Civil 3D clone for Android.

## Confirmed product decisions
- Android native Kotlin application.
- CAD-inspired workspace adapted to phone/tablet touch; model/drawing space remains dominant, with contextual collapsible panels.
- Persian and English with independent switch and consistent language per session; correct RTL/LTR.
- Numerical correctness and data integrity outrank visual breadth and commercial polish.
- AI may explain and propose; never mutate survey data without preview and explicit approval.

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

## Current Android implementation (2026-12-11)
- Kotlin/Jetpack Compose shell; GitHub Actions builds debug APK, runs unit tests and uploads artifact.
- Strict XYZ/XYZD parser; Android document picker; configurable preview and validation summary.
- Explicit confirmation adds accepted points; point table supports search, selection, edit, delete and one-step undo.
- Current point collection is stored locally in one SharedPreferences JSON key. This is still a single-project interim store.
- Point search covers code, raw/displayed coordinate text and one-based row number; filtering preserves original indices.
- Latest CI run 48807059437 passed build, unit tests and artifact upload. CI is not physical-device acceptance.
- Non-point viewport is schematic only. No real TIN, clipping, volume, DXF/LandXML export, Room database or complete localization exists yet.

## Multi-project architecture decision (design approved for implementation)
- Replace the single SharedPreferences collection with a versioned Room database.
- Stable UUID project IDs; point rows belong to a project through projectId and have stable point IDs plus an ordinal preserving display/import order.
- Surface metadata belongs to a project through projectId; actual TIN geometry is a later phase and must not be implied by metadata records.
- Project deletion must require explicit confirmation and use a database transaction/foreign-key cascade so only that project's points/surfaces are deleted.
- Legacy migration must be idempotent: create a deterministic legacy project, import existing SharedPreferences points in order, and mark migration complete only after the Room transaction succeeds. Keep the legacy preference untouched until migration and reopen verification pass.
- A failed/interrupted migration must be safely retryable without duplicating points or losing the old collection.
- Do not implement cloud sync in this slice.

## Constraints
Never invent survey observations or silently change coordinates/elevations. Preserve CRS, units and axis order when available; never infer or silently change them. External GPS integration is postponed. Do not claim compass or satellite imagery works without device/network tests.

## Definition of done
Acceptance criteria; implementation review; automated tests; integration tests; independent analytical checks for numerical outputs; Persian/English localization and RTL/LTR checks; device validation where relevant; documented limitations and evidence; updated release status.

## Working agreement
At each session inspect this handbook and the actual repository before editing. At session end record changed files, commit, tests, results, risks and next verifiable step. Do not present prototypes or mockups as functioning application features.
