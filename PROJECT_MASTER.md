# TerraForge — Project Master
_Last reviewed: 2026-12-12_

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

## Current Android implementation (2026-12-12)
- Native Kotlin/Jetpack Compose Android shell and GitHub Actions debug APK workflow.
- Strict XYZ/XYZD parser, Android document picker, configurable import preview, accepted/rejected/warning summary, point sample and issue list.
- Point table supports selection, E/N/Z/code editing, deletion, one-step undo and search by code, coordinate text and one-based row number.
- Room v1 schema and DAOs exist for projects, points and surface metadata. A one-time migration from the legacy SharedPreferences point list to the default Room project is implemented.
- **Important:** the current UI still hard-codes the legacy default project ID. There is not yet a project dashboard, project creation/switching/renaming/deletion workflow, or tested multi-project isolation. The app remains functionally single-project.
- The non-point viewport is schematic only. Real TIN generation, boundary clipping, volume calculation, DXF/LandXML export and complete localization are not implemented.
- Latest confirmed CI: run 48870225299 on commit ffe32ac1966afcc634cfb6e7a3031e6474a10461 passed debug APK build, unit tests and artifact upload. Artifact is a debug build, not a release or device-accepted APK.

## Repository truth
Repository: alirezabehnam61-sys/Terraforge; default branch: main.
Active development branch: feat/android-cad-foundation.
The active development PR is #1 and remains open as Draft; do not merge it until the agreed acceptance criteria are met.
GitHub write access is verified. Do not describe the Android app or APK as release-ready until source/build and device evidence exists.

## Definition of done
Acceptance criteria; implementation review; automated tests; integration tests; independent analytical checks for numerical outputs; Persian/English localization and RTL/LTR checks; screen/device validation where relevant; documented limitations and evidence; updated release status.

## Working agreement
At each session inspect this handbook and the actual repository before editing. At session end record changed files, commit, tests, results, risks and next verifiable step. Do not present prototypes or mockups as a functioning Android application.
