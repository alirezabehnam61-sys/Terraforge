# Development Log

## 2026-12-12 — TIN area test diagnosis and correction
### Investigation
- Inspected GitHub Actions run 48889959339 for commit 2105fc43c77666668924080cd3a70d2c2f6cbebb and its full job log.
- Android debug APK compilation succeeded; the unit-test task failed with exactly 1 failure out of 21 tests. Artifact upload was skipped because the workflow stops after failed tests.
- The failing test was TinAnalyzerTest.slopedTriangleHasLargerThreeDimensionalArea at line 22.
- Reviewed TinAnalyzer's cross-product implementation. For vertices (0,0,0), (3,0,0), (0,4,12), the 2D area is 6. The 3D cross-product is (0,-36,12), so the triangle's 3D area is 0.5 * sqrt(36^2 + 12^2) = 6 * sqrt(10) = approximately 18.97366596, not 18.
### Change
- Corrected the analytical expected value in TinAnalyzerTest to 6 * sqrt(10).
- Added an explicit assertion that 3D area is greater than plan area.
- The production TinAnalyzer calculation was not changed because its cross-product formula matches the independent geometric calculation.
### Validation
- Correction committed as d633aaf16c121d45f53f3b467acb5be0e66c68c8.
- CI rerun for this commit is required; no passing result is claimed yet.
- Existing 21-test suite remains intact; no tests were removed or weakened.
- Physical-device tests remain outstanding.

## 2026-12-12 — Project dashboard and project-scoped navigation
### Implemented in source
- Added a Home dashboard as the initial screen after Room migration.
- Added create, open, rename and delete project actions.
- Project deletion is disabled for the last remaining project; Room foreign-key cascade removes dependent point/surface records.
- Opening a project loads its own points before switching the active project ID, avoiding an intermediate cross-project write.
- Added a Home action in the CAD workspace and language toggle on the dashboard.

### Validation status
- GitHub Actions runs for these commits were created, but the latest observed run was still in progress. Do not claim build/test success until a completed run is inspected.
- Physical-device UI and data-isolation tests remain outstanding.

## 2026-12-12 — Initial Delaunay TIN slice
### Implemented in source
- Added a pure Kotlin Bowyer-Watson Delaunay triangulator.
- Coordinates are translated/scaled before circumcircle predicates to reduce floating-point sensitivity with UTM-sized values.
- Result faces reference original source point indices; duplicate XY observations are reported and excluded from triangulation without deleting source rows.
- Added JVM tests for triangle, square, duplicate XY, collinear and insufficient-point cases.
- Connected SURFACE > Create TIN to a 2D triangle viewport.

### Limitations
- The current algorithm is an initial implementation, not yet independently validated for all near-degenerate/cocircular datasets or large field surveys.
- TIN boundary clipping, breaklines, surface persistence, 3D inspection, comparison, volume and export are not implemented.
- CI for the new code is pending; no device acceptance has been performed.

## 2026-12-11 — XYZ/XYZD parser baseline
- Added a pure Kotlin parser with explicit format and delimiter, E,N,Z order, source line preservation, comments/header handling, malformed/non-finite rejection and duplicate warnings.
- Added JUnit tests. No CRS, units or coordinate transformation are inferred.

## 2026-12-11 — Android import, point table and local persistence
- Connected Android document picker and import preview.
- Added accepted/rejected/warning summary, sample rows and validation issues.
- Added point search, selection, edit/delete and one-step undo.
- Added Room v1 project, point and surface metadata entities and one-time legacy migration.
- Project UI was single-project before the 2026-12-12 dashboard work.

## 2026-12-11 — Latest previously confirmed CI
- Run 48870225299 passed debug APK build, unit tests and artifact upload on commit ffe32ac1966afcc634cfb6e7a3031e6474a10461.
- This is older than the current dashboard/TIN changes and is not evidence that the latest code builds.


## 2026-12-12 — Persistent project-scoped TIN surface snapshots (implementation awaiting CI)
### Changes
- Upgraded Room schema from version 1 to version 2 with an explicit Migration 1→2. Existing project and point records are retained; existing surface metadata rows receive safe empty snapshot defaults.
- Extended each surface record to store a full immutable point snapshot, triangle index list, plan area, 3D area, point count and triangle count.
- Added a snapshot codec for round-tripping point attributes (E/N/Z/code/source line) and triangle indices.
- SURFACE > Create TIN now saves a generated TIN as a named surface in the active project, rather than leaving it only in transient Compose state.
- Added a saved-surface list, reload from persisted snapshot, and delete action. Surface rendering uses its own stored point snapshot, so later point edits do not silently alter an existing surface.
- Surface rows are scoped by project foreign key; deleting a project cascades to its surfaces.
### Current limitations
- Surface names are currently generated (Surface 1, Surface 2, ...); rename UI is not yet implemented.
- Boundary editing/clipping, breaklines, true 3D rendering, surface-to-surface comparison, cut/fill volume, DXF and LandXML are not implemented yet.
- Room migration and multi-project/multi-surface reopen behavior require integration testing on an Android device; no physical-device claim is made.
### Validation
- Database change commit: 7c05471a15573f879d496fc5e13ffaabc1b5a2d1.
- UI and surface persistence commit: c6fcc6f3fdce40bc75fded00c80cfaea2b5b80b3.
- Two GitHub Actions runs for commit c6fcc6f3fdce40bc75fded00c80cfaea2b5b80b3 (push and pull_request) were observed in progress. Do not treat this implementation as validated until both relevant checks complete.
- Previously confirmed baseline run 48892078741 passed build, all 21 unit tests, and artifact upload on d633aaf16c121d45f53f3b467acb5be0e66c68c8.


## 2026-12-12 — Clipping, 3D inspection, volume comparison and exports
### Implemented
- Added a polygon TIN clipper for simple convex and concave rings. It ear-clips the boundary, intersects each TIN face with the boundary pieces, and interpolates Z on the source face plane. Invalid/self-intersecting boundaries and non-overlap are rejected. Holes and multiple rings are not supported.
- Connected SURFACE > Boundary to a coordinate-entry workflow; a clipped result is saved as a new project surface.
- Added a static oblique 3D TIN inspection mode alongside 2D plan view.
- Added TIN-to-TIN volume integration over common XY coverage. Positive height difference is reported as cut, negative as fill; the zero-difference contour is split so cut/fill are not estimated from a face-average sign.
- Connected saved-surface comparison to the Volume module. Report explicitly assumes XY and Z units are metres.
- Added CSV point, ASCII DXF R12 POINT/3DFACE and LandXML 1.2 TIN exporters, with file-save actions.
- Added structural tests for clipping, volume, CSV, DXF and LandXML. A LandXML test expectation was corrected to compare the XML parser's decoded attribute value.
### Validation
- Run 48894886294 passed build, unit tests and artifact upload for convex/concave clipping UI on commit c4866d6d1c725c30998f5239ebb795139c7ebfd5.
- Run 48895597493 passed build and unit tests for the 3D/volume implementation on commit 34a1a8d336b5bb535a0457c268c4675b12c5ddfa.
- Run 48895959994 passed build, unit tests and artifact upload for exporters and their corrected tests on commit 84675599f655f129f77de0c80eef08501fefc1de. Artifact ID 16580187778 (16,198,689 bytes; SHA-256 71700c05b5fdb59f9e32ff3495302530ae469099d3edb741162ad236159ee987).
- Subsequent surface rename, manual point creation, generalized one-step point undo and project-context reset changes are in later commits and still require a completed CI run. The current branch tip is not yet a validated release.

## 2026-12-12 — Point editing usability and saved-surface management
- Added saved-surface rename action.
- Added manual point creation.
- Generalized one-step undo to cover import, add, edit and delete.
- Reset undo and active surface/volume state on project switches to prevent cross-project state leakage.
- Latest commit at notebook update: 253a323bb63690bf735cbe29f58ad4856b8a8c43 (workflow config only after the code changes); run 48896797046 was still in progress at the time of this note.


## 2026-12-12 — TerraForge 0.2.0 integrated debug APK
### Release candidate
- Version code/name: 2 / 0.2.0.
- Source commit: 6374ead590cdbf2c04b70a8e75013ef6f96fd492.
- GitHub Actions PR run 48897032990 completed successfully: debug APK build, unit tests and artifact upload all passed.
- Artifact ID: 16580382120; artifact name: terraforge-debug-apk; archive size: 16,211,321 bytes.
- Extracted APK was verified as an Android package at /mnt/data/terraforge_020/app-debug.apk.
- APK SHA-256: 0fa862eb3014d8170c1b701504f5e63c01b03fac8ddb817a7472472059517e32.
### Validation limits
- This is a debug APK, not a production-signed release.
- No physical Android device was available for installation, Room migration, screen-layout, or recovery acceptance.
- DXF/LandXML were structurally tested but not opened in AutoCAD/Civil 3D.
- PR #1 remains Draft and unmerged.
### Next
- Physical-device install and project/surface persistence testing.
- External validation of DXF/LandXML in Civil 3D.
- Continue remaining features listed in PROJECT_MASTER.md (breaklines, contours, multi-ring boundaries, full localization, AI approval workflow and project units/CRS).


## 2026-12-13 — Explicit units for TIN volume comparison
### Implemented
- Added horizontal and vertical input-unit choices to the surface comparison dialog: metre, international foot and US survey foot.
- Volume calculations retain geometric integration in source units, then normalize overlap area to m² and cut/fill/net quantities to m³.
- Horizontal and vertical units are independent, allowing mixed-unit datasets without silently treating elevation units as XY units.
- Existing calculator calls remain backward compatible and default to metres.
### Tests
- Added analytical conversion tests for international feet, mixed horizontal/vertical units and the exact US survey foot definition (1200/3937 metres).
### Limitations
- Unit choices are selected for each comparison and are not yet persisted per project.
- This does not define or transform a CRS, axis order, datum, grid or projection.
- CI and Android UI acceptance are pending; no APK or successful build is claimed for this change.


## 2026-12-13 — Persist volume input units per project
### Implemented
- Extended Room project metadata with independent horizontal and vertical linear-unit fields, defaulting to metres for existing and newly created projects.
- Added explicit Room v2→v3 migration; the existing v1→v2 migration remains in the migration chain.
- The volume comparison dialog initializes from the active project's saved units and stores the selected units when the user confirms a comparison.
- Project switching reloads the corresponding unit selections; older rows safely resolve to metres.
### Validation status
- Source changes are committed on `feat/unit-aware-volume`.
- Build, migration execution and physical-device acceptance are pending; do not treat this feature as validated until CI and Android upgrade tests pass.
- The same selected units are currently assumed for both compared TINs. Per-surface unit metadata and CRS/coordinate transformations remain future work.


## 2026-12-13 — Read-only survey assistant and touch-driven 3D inspection
### Implemented in source
- Added a local deterministic SurveyAssistant rules engine. It inspects point data and available TIN topology for empty/insufficient datasets, duplicate XY observations, degenerate extents, extreme aspect ratio, invalid triangle indices and potentially weak long edges.
- Added an Assistant module in the Android workspace with severity, explanation and suggested next action.
- The assistant is read-only: it does not edit points, surfaces or project metadata. The UI explicitly states that no connected language-model backend is present yet; this is not represented as generative AI.
- Reworked the projected TIN viewport to accept touch gestures for rotation, tilt, pan and zoom.
### Tests and limitations
- Added JVM tests for empty projects, duplicate XY preservation, insufficient points and long-edge diagnostics.
- The 3D viewport remains a Compose projection, not a native 3D engine. Contours, breaklines, interactive point/face picking, multi-surface comparison and a true proposal approval/audit workflow remain future work.
- GitHub Actions runs for the new assistant and viewport commits are in progress. Do not claim build/test success until the latest head run completes.
- Physical-device gesture and layout acceptance remains outstanding.


## 2026-12-13 — CI diagnosis for interactive 3D input
- First 3D gesture implementation used Compose pointer-input gesture APIs that were not resolved by the current app dependency surface; CI correctly stopped at Kotlin compilation.
- Replaced that input path with Android MotionEvent interop on the Compose Canvas. Single-finger drag changes azimuth/tilt; two-finger movement pans and pinch distance scales the view.
- Corrected the new assistant test fixtures to provide the required source-line field.
- The replacement is awaiting the next full build and test result. Physical-device gesture verification remains mandatory.


## 2026-12-13 — Latest CI result after Compose pointer interop opt-in
- Latest tested source head: `cecbc83e438e85b5edcbf970ffa4b7301f9c1718`.
- The Compose experimental pointer interop opt-in patch is present, but the latest GitHub Actions run `49041653716` failed before Kotlin compilation.
- Failure is dependency resolution: Gradle could not resolve KSP plugin `com.google.devtools.ksp` version `2.0.21-1.0.28` from the configured Google, Maven Central and Gradle Plugin Portal repositories.
- Unit tests and APK artifact upload were skipped because the build step failed.
- Therefore this run does not confirm whether the Compose API opt-in or the new assistant/3D code compiles. Resolve KSP plugin availability/version/repository configuration, rerun CI, then inspect the actual Kotlin compile and test results.
- Do not distribute an APK from this head. The older successful artifact predates the assistant and interactive 3D changes.
- Physical Android testing and external AutoCAD/Civil 3D import validation remain outstanding.


## 2026-12-13 — TerraForge launcher identity
- Added a native Android adaptive launcher icon for TerraForge using vector resources (dark navy field, topographic/TIN-inspired green and gold facets, survey mark).
- Registered both `android:icon` and `android:roundIcon` in the application manifest.
- Vector/adaptive resources are source assets; visual verification on multiple Android launchers and the installed handset is still pending.
- A fresh GitHub Actions run was triggered for the icon/manifest commit. Do not treat the APK as ready until the newest head completes assembleDebug, unit tests, and artifact upload successfully.


## 2026-12-13 — UTM-offset volume precision hardening
### Finding
- Code review found the polygon shoelace area routine multiplied absolute eastings and northings before subtracting them. At UTM-scale coordinates, those large products can cause catastrophic cancellation and erase small overlap areas.
### Change
- Reworked polygon area to translate vertices to a local origin before applying the shoelace sum.
- Added an analytical regression test comparing two 10 m × 10 m TINs near E=512345.678 m, N=4123456.789 m; expected overlap is 100 m² and cut volume is 200 m³.
- Corrected malformed escaped-newline formatting in the Survey Assistant and 3D test-plan section.
### Validation
- Source and regression test committed; CI is required to execute the new test.
- No physical-device or Civil 3D interoperability test is claimed.


## 2026-12-13 — Expanded TIN volume regression suite
- Added partial-overlap fixture (only the common 50 m² footprint contributes to volume).
- Added opposite triangle winding fixture to verify orientation-independent clipping.
- Added invalid face-index rejection and equal-surface zero-cut/zero-fill fixtures.
- Updated the test plan to distinguish covered analytical fixtures from outstanding degenerate/non-manifold input, large-mesh performance and independent Civil 3D cross-checks.
- These are automated JVM tests awaiting the current GitHub Actions run; no physical-device or Civil 3D result is claimed.


## 2026-12-13 — UTM precision hardening for boundary clipping
- Review found the boundary ring's signed shoelace area used absolute coordinate products, exposing concave/convex clipping validation to cancellation at UTM easting/northing magnitudes.
- Changed signed-area evaluation to translate the ring to its first vertex before summing.
- Added a regression fixture clipping a 10 m square near E=512345.678 m, N=4123456.789 m to a 6 m × 6 m interior ring; expected area is 36 m².
- The regression is awaiting CI. Self-intersections, multi-ring holes and large/near-degenerate boundary robustness remain separate validation items.


## 2026-12-13 — LandXML coordinate unit correctness
### Finding
- LandXML export previously declared metric units unconditionally while writing raw project coordinates. Projects stored in feet could therefore be imported by Civil 3D as metre values, producing a scale error.
### Change
- LandXML exporter now accepts independent horizontal and vertical units, converts N/E and Z values to metres, and keeps the LandXML metric declaration truthful.
- Android export action now passes the active project's persisted unit selections.
- Added a regression test for international-foot input expecting metric N/E/Z values.
### Validation
- Automated test and Android compilation are pending the current CI run.
- Civil 3D import verification is still outstanding; XML well-formedness tests alone do not prove full Civil 3D interoperability.


## 2026-12-13 — CI KSP plugin resolution fix
- Latest PR build failed before Kotlin compilation: Gradle could not resolve the KSP plugin marker `com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:2.0.21-1.0.28` from the configured plugin repositories.
- The KSP version itself is intentionally retained. Added Gradle pluginManagement resolutionStrategy to map the KSP plugin ID directly to its implementation module, avoiding the marker lookup path.
- Next gate: fresh PR build must resolve KSP, compile the Android app, run JVM unit tests, and upload the APK. This change is not considered validated until all gates pass.


## 2026-12-13 — Isolated demonstration project and viewport controls
### Finding
- Code review of the successful run 49043935975 found that the "Load sample surface" action assigned the 25 sample points directly to the currently active project's Compose state. The point persistence effect could then write those sample points into the user's real project.
### Change
- Replaced the destructive sample-load path with a dedicated project using stable ID `terraforge-demo-project`.
- Seed the 5×5 BM/TOPO dataset and its initial TIN snapshot only when that dedicated project is first created, inside a Room transaction.
- Reopening the demonstration project reads its existing persisted points and surfaces; it does not reseed or replace user edits. If the demo project's surfaces were removed, a new TIN is rebuilt from its current points without replacing those points.
- Added deterministic `SampleProjectFactory` and JVM coverage for the 25-point grid, unique XY positions, BM/TOPO coding, finite elevations and repeatability.
- Bounded rendered pan offsets in the 2D and 3D viewports so repeated dragging cannot move the TIN completely out of the viewport.
- Added 3D zoom-in, zoom-out and reset controls alongside touch rotation, tilt, pan and pinch zoom.
### Validation
- Source changes are committed on `feat/unit-aware-volume`; CI validation is pending.
- Run 49043935975 passed build, unit tests and artifact upload for its own commit `7b981601806cf720109d50c291d978a025772533`. Its APK is not the build of the new isolation/viewport patches.
- Physical-device gesture testing, project A/B data-isolation acceptance, Room upgrade testing and independent Civil 3D import checks remain outstanding.


### Follow-up — viewport state and project-switch TIN preservation
- Pan offsets are now clamped during touch-event updates as well as during rendering, preventing accumulated off-screen drag state.
- The active project ID is included in TIN invalidation state observation. Opening a different project now clears stale TIN state even when its point list happens to equal the previous project's points.
- Loading the demonstration project explicitly preserves its selected persisted TIN snapshot while the project switch is applied.
- CI for this latest code commit is pending; physical gesture and project-isolation checks remain outstanding.


## 2026-12-13 — Build dependency fallback: KSP to KAPT
### CI finding
- Workflow run 49045117436 failed during Gradle configuration before Android compilation. The KSP implementation artifact `com.google.devtools.ksp:symbol-processing-gradle-plugin:2.0.21-1.0.28` could not be resolved from Google, Maven Central or the Gradle Plugin Portal.
- Unit tests and APK upload were skipped. This was a build-tool dependency-resolution failure, not a Kotlin source/test failure.
### Change
- Replaced the Room compiler integration from KSP to Kotlin KAPT, using the Kotlin 2.0.21 KAPT plugin and the existing Room compiler 2.6.1.
- Removed the KSP-specific plugin resolution override from settings.
- No Room entities, schema, migration SQL or database behavior were changed by this build configuration switch.
### Validation
- A fresh CI run on the updated branch is required to verify KAPT plugin resolution, Room code generation, APK compilation and the full unit-test suite.


### CI compile correction
- Run 49045270607 confirmed the KAPT switch resolved the earlier KSP plugin-resolution failure and Room annotation processing completed.
- Kotlin compilation then exposed a Compose scope error: the 3D viewport `Column.align(Alignment.BottomEnd)` had been placed outside its parent `Box`.
- Moved the closing Box scope after the 3D zoom/reset controls. This keeps `Modifier.align` in the valid BoxScope receiver and leaves the controls overlaid on the viewport.
- Commit `8e3062e296ee77de491d27d4544e1641e7b30325`; next PR CI must verify compilation and unit tests.


## 2026-12-13 — Plan-view contour and point-label foundation

- Added deterministic per-triangle contour interpolation from TIN elevations. The generator rejects invalid contour intervals, invalid triangle indices, non-finite vertices, and excessive contour-level ranges.
- Integrated contour display into the 2D plan viewport with a quick interval cycle (0.5 / 1 / 2 m) and an on/off control.
- Added independently switchable Point Number, Elevation, and Description (point code) labels in the plan viewport.
- Added tap selection of point symbols with a visible selected-point highlight; the selected index is passed back to the existing point editor workflow.
- Automated unit tests added for contour interpolation and invalid input handling. Android build and device-level visual verification remain pending for this commit.


## 2026-12-13 — TIN contour edge-case hardening

### Changes
- Reworked contour extraction to classify each triangle vertex relative to the contour elevation with a scale-aware tolerance.
- A contour passing exactly through a vertex now produces a single segment when the opposite edge crosses the level.
- A contour coincident with a TIN edge is retained.
- Shared contour edges are deduplicated across adjacent faces.
- Fully flat faces at the contour elevation do not invent a perimeter.
- Invalid triangle indices, non-finite geometry, invalid intervals and excessive contour-level ranges are rejected safely.
- Added focused JVM regression tests for interpolation, vertex crossing, flat/shared edges and invalid input.

### Validation
- Source and tests committed on `feat/unit-aware-volume`.
- GitHub Actions run 49110487622 (`TerraForge Android Build`) was observed in progress after the code changes. Build, unit-test and artifact-upload completion must be checked before this work is marked validated.
- No physical Android-device verification is claimed.


## 2026-12-13 — Contour rendering performance and CI correction

### CI findings
- Run 49110487622: Android debug APK assembly succeeded; JVM tests failed to compile because contour test fixtures omitted the required `SurveyPoint.sourceLine` constructor argument.
- Added a test fixture helper that supplies `sourceLine`; this fixes the test-source compile error.
- Run 49110973133 then failed during Gradle dependency resolution before source compilation because multiple transitive artifacts from Maven Central/Google Maven were temporarily unavailable. This is an infrastructure/dependency-resolution failure, not evidence of a source compile failure.
- Latest head has a new CI run in progress; wait for its build, unit tests and artifact-upload results.

### Performance change
- Contour geometry is now memoized by point data, TIN faces, interval and visibility state rather than regenerated on every Canvas redraw/gesture frame.
- Point label strings are memoized by point data and label visibility settings rather than formatted for every frame.
- This reduces repeated CPU work during pan, pinch zoom and selection. Large-survey profiling on a physical Android device is still required.


## 2026-12-13 — Current contour/label integration checkpoint

### Current source state
- Contour generation and point-label formatting are memoized outside the Canvas redraw loop.
- 2D plan view includes contour visibility/interval controls, independently configurable Point Number/Elevation/Description labels, and tap-based point selection.
- The current contour implementation is segment-based; stitched contour polylines, index/major contour styling, contour labels and boundary-aware contour clipping are not yet complete.
- Point Number display currently derives from the point's list position; a persistent survey point identifier is still required before treating it as a stable Civil 3D-style point number.

### CI checkpoint
- Workflow run 49111069405, source commit 3420df353fff5f0900611c3ddf28b78e40d9c7da.
- Android debug APK assembly completed successfully.
- JVM unit tests were still running at the time this note was written; artifact upload was pending.
- Therefore this checkpoint is not a full green CI result and no new APK is declared ready for delivery.
- The run validates compilation of the Android debug APK task, but the complete unit-test and artifact gates must finish successfully.

### Next engineering steps
1. Confirm the full CI conclusion and inspect failures/logs if any.
2. Verify point selection actually opens the point-edit workflow, not merely a highlight.
3. Replace list-index labels with a stable point-number model and an explicit Room migration strategy.
4. Improve contour output by stitching segments into polylines, classifying index contours, and adding non-overlapping elevation labels.
5. Keep all geometry deterministic and tested; do not allow AI to silently modify survey data.
6. Perform physical-device tests for pan/zoom, point selection, labels and contour rendering before calling the viewport accepted.


### Final CI result — run 49111069405
- Android debug APK assembly and Kotlin compilation succeeded.
- JVM suite ran 56 tests; 55 passed and one failed: `TinContoursTest.interpolatesContourAcrossTriangle` at line 17.
- APK artifact upload was skipped because the test step failed.
- This is a real test assertion failure in the contour interpolation fixture, not a dependency-resolution or Kotlin compilation failure. The failing expectation must be inspected against the actual segment output; do not weaken or remove the test without understanding the geometry.
- Next action: inspect `TinContoursTest.kt` line 17 and `TinContours.kt`, determine whether the generator or expected endpoints are wrong, add/adjust a mathematically justified regression assertion, then rerun the full CI. No current-head APK is ready to distribute.


## 2026-12-13 — Mathematical correction to contour interpolation regression
### Diagnosis
- Inspected workflow run 49111069405 and its job log: `:app:assembleDebug` succeeded, while `:app:testDebugUnitTest` failed with 55/56 tests passing. Artifact upload was skipped.
- The failing assertion at line 17 expected one contour segment for a triangle with elevations 0, 10, 10 and interval 5.
- This expectation omitted a mathematically valid contour at elevation 10. For a piecewise-planar TIN face, the z=5 isoline crosses the interior from (5,0) to (0,5); the z=10 isoline is exactly the edge from (10,0) to (0,10). The generator's two returned segments are correct for this fixture.
### Change
- Strengthened `TinContoursTest.interpolatesContourAcrossTriangle` to assert exactly two segments, their distinct elevations (5 and 10), and both analytically derived endpoint pairs.
- Kept all existing contour tests and production geometry implementation unchanged; no assertion was removed or relaxed.
### Validation
- The test and engineering notebook correction are committed on `feat/unit-aware-volume`; CI must now be rerun.
- APK assembly from run 49111069405 is not a distributable artifact because the test gate failed and upload was skipped.
- Physical-device contour rendering and selection tests remain outstanding.


## 2026-12-13 — TIN point-pick handoff to the point editor panel
### Review finding
- The 2D TIN viewport already performed a nearest-point hit test and updated a selected list index, but it left the workspace on the Surface module. The point editor action lives in the Points module, so a map tap did not take the user to the editing panel.
- Saved/clipped surface snapshots can contain vertices that are not present in the active project's editable point list. Those must not be mapped to an unrelated row by index.
### Change
- Extracted the screen-space nearest-point/tolerance calculation into a pure Kotlin helper with deterministic tests.
- A successful map pick now resolves the picked surface point against the active project's point values. If a match exists, the app switches to the Points module and selects that exact editable row; the existing Edit action remains an explicit user action.
- A surface-only vertex with no matching editable project point is rejected with a clear message instead of opening the wrong record.
### Validation
- Automated helper tests cover nearest candidate, hit-radius rejection, invalid screen coordinates and empty input.
- GitHub Actions and physical-device touch behavior remain to be verified.


## 2026-12-13 — Contour regression CI passed
- Run 49156188924 completed successfully on commit 6f7c23672e72a7c4433ac33b006500356e7ee658.
- Android debug APK assembly, Kotlin compilation, all 56 JVM tests and artifact upload passed.
- Artifact: terraforge-debug-apk, ID 16694021647, 16,277,907-byte ZIP; SHA-256 of extracted app-debug.apk: e1f4c8be4aad5aa7793d2b2c9984511e44758fd7dacdee90cef19b3437b27366.
- This confirms the mathematical contour test correction; it does not yet validate the later point-picker UI handoff.
- Subsequent point-picker helper, four JVM tests and map-to-Points-panel handoff are committed on the current branch. Their CI run is being tracked separately; physical-device touch acceptance remains outstanding.


## 2026-12-13 — Point-picking handoff CI checkpoint
- Run 49156687744 completed successfully on commit 43c722660b854d5393b2880bd7adff364fa8e042.
- Debug APK assembly, JVM test task and artifact upload all succeeded. The artifact is 16694645145 (terraforge-debug-apk); extracted APK SHA-256: a3b97dcf0773e736a872e2578009c76b6fe54188eb41d20d53f4f463199b03cd.
- This validated the pure Kotlin nearest-point picker, its four tests, and the first map-to-Points-panel handoff implementation.
- A later commit added clearing the active point-search filter when a map point is selected. Run 49156741587 for that exact head failed during dependency resolution because Maven Central returned HTTP 429 (Too Many Requests); Kotlin compilation and tests did not run in that attempt.
- A fresh CI attempt for the latest branch head is in progress. The latest point-search handoff patch is not yet claimed as validated.
- Physical-device map tap, selected-row visibility and Edit dialog acceptance remain outstanding.


## 2026-12-13 — Stable survey-point identity
### CI checkpoint
- Run 49157145259 completed successfully on source head 6c220ec8b672f4138f221a8f6787bb64fe2586c0 after the map-to-point selection filter reset; debug APK build, JVM tests and artifact upload all passed (artifact 16694042670).
### Implementation
- Added a stable UUID identity to the survey point domain model. Imported and manually created points receive an identity once; model copies retain it.
- Room database schema advanced from version 3 to 4. Migration 3→4 replaces legacy list-index-derived point primary keys exactly once with random opaque IDs.
- Room persistence now uses the domain point ID rather than "$projectId-point-$index"; loading a project restores that ID.
- SharedPreferences compatibility serialization and saved surface snapshots now preserve point IDs. The snapshot decoder remains backward-compatible with older five-field point rows.
- Point list and TIN labels display a short stable point token; CSV/TXT exports include the full ID. LandXML continues to use one-based positional references for broad importer compatibility.
- Added parser regression coverage for unique point identities and identity preservation when list order changes.
### Validation
- New migration, snapshot round-trip and export behavior require the next CI run. Existing Room data migration must be tested on-device against a database containing pre-v4 points before release.


### Stable identity load-path audit
- Audited every Room-to-domain conversion in startup, project open, project switch after deletion, and demo-project load. All now restore the persisted entity ID instead of generating a new ID.
- Editing uses `copy`, so coordinate/code changes retain the same point ID. The manual add and import paths generate IDs once at creation.
- Saved surface snapshots include IDs; older snapshots without an ID still decode, and the map-selection handoff has an exact-coordinate fallback for matching their original project vertices.
- Follow-up CI is running against the schema-v4 branch head. Do not treat schema migration as release-ready until the build/tests pass and an existing database has been upgraded on a device.


## 2026-12-14 — Stable-ID regression in deterministic demo data
### Diagnosis
- Latest branch head `708fc6388932a696fb4272285393966fe30feeab` built the debug APK successfully, but CI run `49158246340` failed one JVM test: `SampleProjectFactoryTest.createsStableIndependentFiveByFiveSurveyDataset`.
- The demo factory created fresh `SurveyPoint` instances without supplying IDs. Since normal survey points now receive random UUIDs, two calls to the deterministic demo factory returned unequal datasets even though their survey coordinates and attributes matched.
### Correction
- Assigned each demo point a deterministic, project-namespaced identity derived from its fixed grid row and column. This preserves stable IDs across repeated demo creation without making ordinary imported/manual point IDs predictable or dependent on list order.
- Strengthened the existing test to assert 25 unique IDs, repeat-call identity equality, and the demo-project namespace. No tests were removed or weakened.
### Parallel engineering review
- Confirmed the source already contains a TIN-to-TIN volume integration engine, explicit horizontal/vertical unit conversion, cut/fill split integration, project-persisted unit settings and analytical regression fixtures.
- This is not yet a claim that the full volume workflow is release-ready: current CI must execute the latest tests, and device workflows plus independent Civil 3D cross-checks remain release gates.
### Validation
- The correction and notebook updates are committed together; the resulting CI run must pass APK assembly, the complete JVM suite and artifact upload before a new APK is distributed.
- PR #2 remains Draft and unmerged. No merge was performed.


## 2026-12-14 — Major/minor contour presentation
- Added deterministic major-contour classification: every fifth contour interval is major, measured from the configured base elevation and supporting negative elevations.
- Surface viewport now distinguishes major contours (stronger warm line) from minor contours (lighter thin line) and can label sufficiently long major segments with their elevation.
- Contour elevation labels are independently toggleable from point number, point Z and point-code labels.
- Added unit tests for major interval classification, negative levels, non-zero datum and invalid inputs.
- This is a presentation enhancement over the existing TIN contour generator; contour segments are still not stitched into continuous polylines, and label placement is segment-based rather than cartographic collision-avoiding placement.


## 2026-12-14 — Independent point-set workflow for multi-surface projects
- Added an explicit import choice: append observations to the current point set, or replace the current working point set.
- Replacing points clears only the active in-memory TIN selection and volume result; it does not delete or rewrite any saved surface snapshot.
- This supports a safe workflow: import set A → build/save Surface A → import set B with Replace → build/save Surface B → compare the two saved surfaces.
- Undo snapshot is captured before replacement. Saved surfaces retain their own immutable point/face snapshots.
- The append option remains the default to preserve the established import behavior.
- Automated UI/device acceptance remains required; no physical handset validation is claimed.

## 2026-12-14 — Stronger deterministic survey assistant and TIN input gate
- The assistant now reports non-finite source rows, exact duplicate plan positions (including signed-zero normalization), conflicting elevations at repeated XY, collinear/nearly-collinear plan data, duplicate faces, degenerate faces, non-manifold edges, disconnected face groups and suspicious long edges.
- TIN triangulation now rejects any dataset containing non-finite E, N or Z before geometry processing; it no longer attempts a mesh from corrupted coordinates.
- Diagnostics remain read-only and explainable. They do not auto-delete duplicate points, flatten outliers, alter breaklines or change a surface.
- Added regression tests for collinearity, duplicate/non-manifold faces, invalid coordinates, non-finite triangulation input and signed-zero duplicate XY.
- Threshold-based warnings are not certification; independent Civil 3D cross-check and physical-device acceptance remain release gates.

- Assistant inspection now follows the active saved surface snapshot when one is loaded, rather than pairing its triangle indices with the project's currently editable point set. This prevents cross-dataset false diagnostics after switching between surfaces.
