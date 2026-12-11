# TerraForge — Project Master
_Last reviewed: 2026-12-11_

## Mission
Build a dependable Android surveying environment for professional surveyors and surveying offices. It should accelerate field-to-CAD workflows and make sound workflows accessible to less-experienced users. It is not a Civil 3D clone for Android.

## Confirmed product decisions
These are user-approved, binding design and development constraints:
- **Platform:** Android.
- **Workspace layout:** CAD-style, inspired by desktop surveying/CAD applications and deliberately adapted to Android phone/tablet interaction. The model/drawing space must remain the dominant work area; tool panels must be contextual and collapsible.
- **Languages:** Persian and English, both supported. Provide an explicit independent language switch. Each UI session must use one consistent language; do not mix Persian and English labels inconsistently. Correct RTL/LTR behavior is required.

Do not reopen these decisions as unresolved options unless the user explicitly changes them.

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

## UX direction
- Professional, uncluttered CAD-inspired workspace adapted to touch.
- Home dashboard with distinct core modules and project access.
- Drawing/model space receives the largest share of the screen.
- Context-sensitive tool panels open for the active command and close when the command ends unless pinned.
- Properties reflect the selected object; panel visibility/state is restorable per project.
- Portrait and landscape layouts must remain usable; critical controls must not be clipped.
- Persian and English are complete, separately selectable UI languages.

## Constraints
- Never invent survey observations or silently change coordinates/elevations.
- AI changes require explicit approval, preview, undo and audit trail.
- External GPS integration is postponed.
- Do not claim compass or satellite imagery works without device/network tests.
- Preserve explicit CRS, units and axis order; never infer or silently change them.

## Current Android implementation (2026-12-11)
- Kotlin/Jetpack Compose Android shell and GitHub Actions debug APK workflow.
- Strict XYZ/XYZD parser, Android document picker, configurable import preview, accepted/rejected/warning summary, point sample and issue list.
- Explicit confirmation adds accepted points to the in-memory project; point table displays E/N/Z/code.
- Current points are persisted locally in one SharedPreferences-backed collection and restored at launch. This is a single demo project, not multi-project storage.
- Point table supports selection, editing E/N/Z/code, deletion and one-step undo for the most recent deletion. The corresponding build, unit tests and artifact upload passed in CI.
- Point table search supports case-insensitive code matching, substring matching in raw and displayed three-decimal E/N/Z values, and one-based row-number matching. Filtering preserves original point indices. Dedicated unit tests pass in CI.
- Latest validation: GitHub Actions run 48807059437 completed successfully; debug APK build, unit tests and artifact upload all passed. This is CI evidence, not physical-device acceptance.
- The current viewport outside the point table is schematic only. No real TIN, boundary clipping, volume calculation, DXF/LandXML export, project database or full localization exists yet.

## Repository truth
Repository: alirezabehnam61-sys/Terraforge; default branch: main.
Active development branch: feat/android-cad-foundation.
A GitHub write-access check was successfully committed to a diagnostic branch on 2026-12-11; write access is verified. The diagnostic branch is separate from main. Do not describe the Android app or APK as release-ready until source/build and device evidence exists.

## Definition of done
Acceptance criteria; implementation review; automated tests; integration tests; independent analytical checks for numerical outputs; Persian/English localization and RTL/LTR checks; screen/device validation where relevant; documented limitations and evidence; updated release status.

## Working agreement
At each session inspect this handbook and the actual repository before editing. At session end record changed files, commit, tests, results, risks and next verifiable step. Do not present prototypes or mockups as a functioning Android application.
