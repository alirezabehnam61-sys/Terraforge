# Roadmap

## Phase 0 — Engineering baseline
- [x] Confirm repository and engineering handbook.
- [x] Verify GitHub write access.
- [ ] Establish build/CI baseline on main.
- [ ] Inspect legacy V60/source artifacts for reusable algorithms.
- [x] Lock Android, CAD-style, Persian + English decisions.

## Phase 1 — Android foundation and CAD workspace
- [x] Standalone Android project skeleton and initial CI build.
- [x] Initial CAD-inspired workspace shell (visual prototype, not complete UX).
- [ ] Professional dashboard and project navigation.
- [ ] Smart contextual panels and per-project restoration.
- [ ] Complete Persian/English localization and RTL/LTR.
- [ ] Physical-device portrait/landscape smoke tests.

## Phase 2 — Point workflow
- [x] Pure Kotlin XYZ/XYZD parser with explicit format and delimiter.
- [x] Initial unit tests for axis order, delimiters, decimal comma, headers, malformed rows and duplicates.
- [x] Android file picker and import preview (source implemented; physical-device workflow test remains).
- [x] Point table, search, code filtering, add/edit/delete and one-step undo (CI build and unit tests passed).
- [ ] Persistence migration/reopen and export round-trip tests.
- [ ] Large-file performance and memory tests.
- [ ] Physical-device import/edit/delete/undo/reopen smoke test.

## Phase 3 — Project data foundation
- [x] Initial Room v1 entities and DAOs for projects, points and surface metadata.
- [x] One-time legacy SharedPreferences-to-Room migration code.
- [ ] Migration idempotency, failure/retry and data-preservation tests.
- [ ] Create/open/rename/delete projects with safe confirmation and independent point collections.
- [ ] Active-project switching and project-scoped persistence/reopen tests.
- [ ] Multiple-surface management and project-scoped organization.

## Phase 4 — Surface foundation
- [ ] Deterministic TIN generation and 2D/3D inspection.
- [ ] Boundary definition and true clipping.
- [ ] Surface quality diagnostics.

## Phase 5 — Comparison and quantities
- [ ] Multiple surfaces, comparison, area and volume.
- [ ] Independent analytical validation and Civil 3D interoperability.

## Phase 6 — AI assistant
- [ ] Explanations and proposed edits with preview, explicit approval, undo and audit.
- [ ] No autonomous data mutation.

## Phase 7 — Commercial readiness
- [ ] Validate demand, prioritize value/effort, pricing, distribution and support.

## Scope guard
A phase advances only when acceptance tests pass, not when a screen or button merely exists.
