# TerraForge

TerraForge is an Android surveying workspace in active development. It is designed as a touch-adapted CAD environment for surveyors, not a mobile clone of Civil 3D.

## Current development slice
- Room-backed project storage and project dashboard source (create/open/rename/delete).
- XYZ/XYZD point import preview and editable/searchable point table.
- Initial normalized Delaunay TIN engine with a 2D triangle viewport.
- Persian/English language switch is present, but complete localization and RTL/LTR acceptance are not finished.

## Important limitations
The dashboard and TIN changes are still awaiting CI confirmation and physical-device tests. Boundary clipping, persistent named surfaces, breaklines, 3D inspection, comparison, area/volume, DXF/LandXML export, AI workflows and complete localization are not yet implemented. Do not use the current build as a production surveying deliverable.

## Build
Requires JDK 17 and Gradle 8.9. From this directory:

```bash
cd android
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

The CI workflow builds a debug APK. A successful debug build is not equivalent to a signed release or physical-device acceptance.
