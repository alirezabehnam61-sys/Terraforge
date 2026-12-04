# TerraForge — clean engineering baseline

This repository is a clean rebuild, not a continuation of the layered legacy WebView app.

## Current slice: `survey-core`

A platform-independent Kotlin/JVM module containing the first version of the survey point model and strict XYZ/XYZD text importer.

### Explicit behavior
- XYZ = Easting, Northing, Elevation.
- XYZD = Easting, Northing, Elevation, Code (fourth field is a code, not an assumed point ID). The default is XYZ; select XYZD explicitly when importing four columns.
- No CRS, units, axis order, coordinate, or elevation conversion is performed.
- Original source row and source line are retained.
- Invalid rows are reported with line number and original text.
- Exact duplicate XYZ triples are retained and warned about; the parser never silently deletes survey observations.
- Decimal separator and field delimiter can be selected explicitly.

## Build and test

Requires JDK 17+ and Gradle. Run:

```bash
gradle :survey-core:test
```

The `tools/ParserSmokeTest.kt` file is a dependency-free smoke-test runner that can also be compiled with the installed Kotlin compiler. It is not a substitute for Gradle/JUnit CI.

## Not implemented yet
Android app shell, persistence, coordinate reference systems, point editing, TIN, boundaries, volume, export, and AI. Do not treat this starter as a usable app or production surveying engine.
