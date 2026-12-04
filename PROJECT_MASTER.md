# TerraForge — Project Master
_Last reviewed: 2026-12-04_

## Mission
Build a dependable Android surveying assistant for professional surveyors and surveying offices. It should accelerate field-to-CAD workflows and make sound workflows accessible to less-experienced users. It is not a Civil 3D clone for Android.

## Users and markets
Initial users: surveyors and surveying offices. Initial markets: Iran and international.

## Priority
1. Numerical correctness and data integrity.
2. Coherent, usable mobile UX.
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

## Constraints
- Never invent survey observations or silently change coordinates/elevations.
- AI changes require explicit approval, preview, undo and audit trail.
- External GPS integration is postponed.
- Do not claim compass or satellite imagery works without device/network tests.
- Localization must not mix Persian and English labels inconsistently.

## Repository truth
Repository: alirezabehnam61-sys/Terraforge; default branch: main.
The repository was verified empty before handbook initialization. No Android source, Gradle project, APK or CI workflow has yet been validated here. Legacy code remains separate.

## Definition of done
Acceptance criteria; implementation review; automated tests; integration tests; independent analytical checks for numerical outputs; screen/device validation where relevant; documented limitations and evidence; updated release status.

## Working agreement
At each session inspect this handbook and the actual repository before editing. At session end record changed files, commit, tests, results, risks and next verifiable step.
