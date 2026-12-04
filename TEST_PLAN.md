# Test Plan and Release Gates

## Test levels
- Static/build: clean checkout, Gradle wrapper, compile, lint.
- Unit: parsers, coordinate/unit handling, geometry, triangulation, boundaries, area/volume.
- Integration: import -> validation -> persistence -> reopen -> export.
- UI: navigation, empty/loading/error/success states, all visible actions.
- Device: physical Android install and primary workflow.
- Domain: analytical fixtures and independent Civil 3D comparison.

## App shell
- No blank/black dead-end screen.
- Clear project/create/import actions.
- Every visible button works or is explicitly disabled with explanation.
- Predictable back/navigation.
- Usable phone layout without clipped critical controls.

## XYZ import
Test header/no header; supported delimiters; decimal/locale handling; blank/malformed rows; missing columns; nonnumeric values; duplicate IDs/coordinates; large files; accepted/rejected row counts; preservation of source data.

## Survey calculations (later)
Coordinate order, units, precision; collinear/degenerate sets; duplicates; TIN topology; boundary clipping; surface vs plan area; cut/fill sign and volume method; analytical solids; Civil 3D cross-check with matching inputs and conventions.

## Release gate
Clean build, relevant unit/integration tests, no critical/high defects, UI smoke test, physical-device primary workflow, domain checks for advertised numerical features, changelog/limitations/artifact identity. Green CI alone is not a release gate.
