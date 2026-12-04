# Core Slice 001 — Point model and XYZ/XYZD importer

Date: 2026-12-04
Status: initial implementation; dependency-free compiler smoke tests executed locally.

## Scope
- Independent Kotlin/JVM `survey-core` module.
- Explicit XYZ and XYZD layout.
- Preserve source row and source line.
- Report malformed records without discarding the rest of the file.
- Keep duplicate coordinate rows and emit warnings.

## Decisions
- Column order is Easting, Northing, Elevation; no automatic axis swapping.
- XYZD fourth field is code. Point numbering is generated for imported rows and is not misrepresented as a source ID.
- Default layout is XYZ; XYZD must be explicitly selected.
- CRS and units remain unspecified until supplied by the user/import profile.
- Decimal separator is explicit; no silent locale conversion.

## Deferred
Header-driven arbitrary column mapping, quoted CSV fields, point-ID column, CRS metadata, unit conversion, persistent project schema, UI, Android integration.

## Acceptance checks
1. Whitespace XYZ import.
2. Header + comma-separated XYZD import.
3. Malformed row reported with exact original line.
4. Duplicate coordinate rows retained with warning.
5. NaN/Infinity rejected.
6. Explicit comma-decimal mode.
