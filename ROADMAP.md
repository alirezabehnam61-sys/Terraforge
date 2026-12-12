# Roadmap

## Phase 0 — Engineering baseline
- [x] Confirm repository and engineering handbook.
- [x] Verify GitHub write access.
- [x] Lock Android, CAD-style, Persian + English decisions.
- [ ] Inspect legacy V60/source artifacts for reusable algorithms.

## Phase 1 — Android foundation and CAD workspace
- [x] Standalone Android project skeleton and initial CI build.
- [x] Initial CAD-inspired workspace shell.
- [x] Project dashboard source: create/open/rename/delete and project switching.
- [ ] CI confirmation and project isolation/reopen tests.
- [ ] Professional contextual panels and per-project restoration.
- [ ] Complete Persian/English localization and RTL/LTR.
- [ ] Physical-device portrait/landscape smoke tests.

## Phase 2 — Point workflow
- [x] Pure Kotlin XYZ/XYZD parser with explicit format and delimiter.
- [x] Initial parser unit tests.
- [x] Android file picker and import preview (source implemented).
- [x] Point table, search, add/edit/delete and one-step undo (source implemented).
- [ ] Physical-device import/edit/delete/undo/reopen smoke test.
- [ ] Persistence migration/reopen and export round-trip tests.
- [ ] Large-file performance and memory tests.

## Phase 3 — Project data foundation
- [x] Room v1 entities and DAOs for projects, points and surface metadata.
- [x] One-time legacy SharedPreferences-to-Room migration code.
- [x] Initial dashboard CRUD and project-scoped point loading/saving source.
- [ ] Migration idempotency, failure/retry and data-preservation tests.
- [ ] Project-isolation and project deletion cascade tests.
- [ ] Multiple-surface persistence and project-scoped organization.

## Phase 4 — Surface foundation
- [x] Initial normalized Delaunay TIN engine source and JVM tests.
- [x] Connect Create TIN to a 2D triangle viewport.
- [ ] CI confirmation and analytical TIN fixture validation.
- [ ] Deterministic behavior for cocircular/near-degenerate and large point sets.
- [ ] Boundary definition and true clipping.
- [x] Initial local TIN diagnostics and touch-driven projected 3D inspection (source implementation; CI/device acceptance pending).

## Phase 5 — Comparison and quantities
- [ ] Multiple surfaces, comparison, area and volume.
- [x] Explicit horizontal/vertical units for volume comparisons with SI-normalized results (m²/m³).
- [x] Persist project-level horizontal and vertical units with Room v3 migration.
- [ ] Persist project CRS/axis-order metadata and coordinate transformations.
- [ ] Independent analytical validation and Civil 3D interoperability.
- [ ] DXF and LandXML round-trip checks.

## Phase 6 — AI assistant
- [ ] Explanations and proposed edits with preview, explicit approval, undo and audit.
- [ ] No autonomous data mutation.

## Phase 7 — Commercial readiness
- [ ] Validate demand, prioritize value/effort, pricing, distribution and support.

## Scope guard
A phase advances only when acceptance tests pass, not when a screen or button merely exists. Code marked implemented still requires the test and device gates shown above.
