# M1 defect audit status — checkpoint 2026-12-06

**PROVISIONAL / NOT ACCEPTED / NO RELEASE.** This records proposed changes and verification, not a close-out. Do not mark D1–D11 or D13–D15 as Fixed until the applicable PR is merged and all task-specific acceptance gates are independently verified.

Source of criteria: ROADMAP.md rows M1-TST-01, M1-CI-01, M1-FIX-01…09, M1-DOC-01. This checkpoint is not a substitute for that roadmap.

| Defect(s) | Task | Proposed PR | Evidence status | Acceptance |
|---|---|---|---|---|
| D1 | M1-FIX-01 | #23 merged fix; #30 Draft RAW comparison | 20/20 RAW variants on reconstructed fixtures showed raw DDL differences; first-commit RED criterion not met historically | NOT APPROVED |
| D2/D11/D15 | M1-FIX-02 | #37 Draft | v10 duplicate archive logic and tests proposed; must pass CI and establish bounded/retention policy without silent deletion | NOT APPROVED |
| D3 | M1-FIX-03 | #31 Draft | db-tests + Clean Clone checks passed on PR HEAD after isolated test fix; UI instrumented acceptance not yet proven | NOT APPROVED |
| D4 | M1-FIX-04 | #34 Draft | Atomic cascade implementation and proposed ADR-0003; review user-data deletion policy and tests | NOT APPROVED |
| D5/D14 | M1-FIX-05 | #32 Draft | db-tests + Clean Clone checks passed on PR HEAD; still unmerged | NOT APPROVED |
| D6 | M1-FIX-06 | #35 Draft | Clock injection and proposed ADR-0004; ensure all save paths / future timestamps policy | NOT APPROVED |
| D7 | M1-FIX-07 | #33 Draft | All six valueOf read sites replaced with skip-and-count mechanism; CI on PR HEAD passed | NOT APPROVED |
| D8/D9/D10/D11 | M1-FIX-08 | #36 Draft | Conditional ALTER, ContentValues order, SHA exception; depends on upstream fixes | NOT APPROVED |
| D13 | M1-FIX-09 | #38 Draft | Typed downgrade exception + proposed recovery screen/RELEASING policy; requires Android instrumented UI evidence | NOT APPROVED |
| D12 | M4-SRC-03 | Not in M1 | Track separately in approved M4 Quranic integrity work | DEFERRED TO M4 |

M1-TST-01: bounded technical acceptance per ADM-M1-219, historical fixtures v1-v9 RECONSTRUCTED, v10 DERIVED, Issue #17 remains OPEN.
M1-CI-01: bounded technical acceptance per ADM-M1-216, without stage M1 acceptance.

**Release gates:** No M1 completion, no M2 start, no merge into protected branches, no approved release/tag. No authorization to rewrite PR #23 history. M1-DOC-01 remains NOT APPROVED until all M1-FIX tasks are accepted and closed via merged PR evidence. Any eventual v0.1.0-alpha.1 tag/change-log requires final verification and explicit release approval.

Evidence PR links:
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/30
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/31
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/32
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/33
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/34
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/35
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/36
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/37
- https://github.com/mothmane977-cmd/Almishkat-Android/pull/38
- https://github.com/mothmane977-cmd/Almishkat-Android/issues/17

Review basis: repository read / GitHub Actions per linked SHAs; not a device-level religious or release signoff. Reverify run results at close-out as these are time-sensitive.
