# Test Plan and Release Gates

## Test levels
- Static/build: clean checkout, compile, lint.
- Unit: parsers, search, coordinate/unit handling, geometry, triangulation, boundaries, area/volume.
- Integration: import -> validation -> persistence -> reopen -> export.
- UI/device: navigation, visible actions, physical Android workflow, portrait/landscape.
- UX/localization: complete Persian RTL and English LTR, language switch.
- Domain: analytical fixtures and independent Civil 3D comparison.

## App shell
- No blank/black dead-end screen; clear project/create/import actions.
- Model space remains dominant; panels are contextual and touch-usable.
- Every visible button works or is explicitly disabled with explanation.
- Portrait and landscape do not clip critical controls.

## XYZ/XYZD and point workflow
- [x] Explicit XYZ/XYZD selection; E,N,Z order.
- [x] Comma, semicolon, tab and whitespace delimiters.
- [x] Decimal comma with semicolon delimiter.
- [x] Header/comments, malformed rows, non-finite numbers, empty codes.
- [x] Duplicate-coordinate warning while retaining original rows.
- [x] Android file picker and import preview implemented; CI build passes.
- [x] Point search: code, raw/displayed coordinate text, row number, original-index preservation; unit tests pass.
- [x] Point add/edit/delete/one-step undo source implemented; CI build passes.
- [ ] Physical-device verification of picker, preview, confirmation, edit/delete/undo.
- [ ] Persistence/reopen and export round trip.
- [ ] Large-file performance and memory tests.

## Multi-project database acceptance
- [ ] Room database opens with explicit schema version.
- [ ] Existing populated SharedPreferences data migrates once without loss or duplicate rows.
- [ ] Empty and malformed legacy preference states are handled without crashing or destructive clearing.
- [ ] Interrupted migration is safely retryable.
- [ ] Two projects retain isolated point sets across app restart.
- [ ] Create, rename, switch and delete operations affect only the intended project.
- [ ] Last-project deletion is prevented or atomically replaced.
- [ ] Surface metadata is project-scoped.
- [ ] Database/repository tests verify order, IDs, foreign keys and transactions.

## Survey calculations
Test units, precision, degenerate/duplicate sets, TIN topology, clipping, area convention, cut/fill sign and volume method; cross-check independent analytical fixtures and Civil 3D.

## Release gate
Clean build, relevant tests, no critical/high defects, UI and physical-device tests, localization checks, domain checks for advertised numerical features, documented limitations and artifact identity. Green CI alone is not a release gate.
