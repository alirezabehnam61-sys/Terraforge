# Test Plan and Release Gates

## Test levels
- Static/build: clean checkout, Gradle wrapper, compile, lint.
- Unit: parsers, coordinate/unit handling, geometry, triangulation, boundaries, area/volume.
- Integration: import -> validation -> persistence -> reopen -> export.
- UI: navigation, empty/loading/error/success states, all visible actions.
- Device: physical Android install and primary workflow.
- UX/localization: CAD workspace behavior, portrait/landscape, Persian RTL, English LTR, language switching and persistence.
- Domain: analytical fixtures and independent Civil 3D comparison.

## App shell and CAD workspace
- No blank/black dead-end screen.
- Clear project/create/import actions.
- Home modules navigate to real screens.
- Model/drawing space remains the dominant work area on supported phone/tablet sizes.
- Contextual tool panels open for the active command and close at command end unless pinned.
- Properties reflect the selected object type.
- Manual panel visibility/pinning works; per-project panel state restores correctly.
- Every visible button works or is explicitly disabled with explanation.
- Predictable back/navigation.
- Portrait and landscape layouts remain usable without clipped critical controls.

## Persian and English
- Both languages cover all user-facing screens, dialogs, validation messages and command labels.
- Language switch is explicit and independent of device language.
- Persian uses correct RTL layout; English uses LTR.
- Switching language does not modify project data, coordinate order, numeric precision or imported source text.
- No accidental mixed-language labels within a screen.
- Verify text truncation, alignment, icon direction and coordinate/table readability in both modes.

## XYZ import
Test header/no header; supported delimiters; decimal/locale handling; blank/malformed rows; missing columns; nonnumeric values; duplicate IDs/coordinates; large files; accepted/rejected row counts; preservation of source data.

## Survey calculations (later)
Coordinate order, units, precision; collinear/degenerate sets; duplicates; TIN topology; boundary clipping; surface vs plan area; cut/fill sign and volume method; analytical solids; Civil 3D cross-check with matching inputs and conventions.

## Release gate
Clean build, relevant unit/integration tests, no critical/high defects, UI smoke test, physical-device primary workflow, Persian/English localization checks, domain checks for advertised numerical features, changelog/limitations/artifact identity. Green CI alone is not a release gate.
