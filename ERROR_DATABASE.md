# Error Database and Lessons

## E-001 — Layered legacy versions / patch-on-patch development
Impact: unclear source of truth and regressions.
Prevention: clean repository, one canonical app module, selective migration only.
Verification: clean checkout build and understandable module graph.

## E-002 — Black/empty app screen; Select action did nothing
Impact: APK unusable despite being produced.
Prevention: define loading/empty/success/error states; wire every primary action; UI smoke tests and physical-device checks.
Verification: launch, exercise import/select, confirm visible response and successful import.

## E-003 — Build success mistaken for product correctness
Impact: compilable app may still be inaccurate or unusable.
Prevention: report build, unit, integration, UI, device and domain validation separately.
Verification: release checklist.

## E-004 — Visible controls without working implementation
Impact: user trust loss.
Prevention: hide or clearly disable unimplemented controls; acceptance test for every visible action.
Verification: manual UI control inventory and action-by-action smoke test.

## E-005 — Numerical confidence not independently established
Impact: incorrect surface, boundary, area or volume risk.
Prevention: analytical fixtures, independent calculations, explicit coordinate/unit conventions and Civil 3D cross-check.
Verification: TEST_PLAN.md.

## E-006 — Repository write-access assumptions
Earlier writes returned 403. Current repository metadata reports push access, but file and blob writes through this integration still return 403. Do not claim a commit until verified on GitHub.
