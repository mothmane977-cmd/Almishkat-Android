# M1 defect audit status — checkpoint 2026-12-07 (evidence refresh)

**PROVISIONAL / NOT ACCEPTED / NO RELEASE.** This records proposed changes and verification, not a close-out. Do not mark D1–D11 or D13–D15 as Fixed until the applicable PR is merged and all task-specific acceptance gates are independently verified.

Source of criteria: ROADMAP.md rows M1-TST-01, M1-CI-01, M1-FIX-01…09, M1-DOC-01. This checkpoint is not a substitute for that roadmap.

| Defect(s) | Task | Proposed PR | Evidence status | Acceptance |
|---|---|---|---|---|
| D1 | M1-FIX-01 | #23 merged fix; #30 Draft diagnostic/parity gate | PR #30 head `20855987d8793259807a1ff0fe0daca3ae35e457`; db-tests run 47771254954 PASSED (58/58 cases: 38 regression + 20 parity variants). Artifact 16039195635: all 20 fixture/SDK results have `normalized_schema_equal=true`; raw SQL differs only by formatting (110 whitespace differences; 30 identifier-quoting differences). On 2026-12-07, the owner explicitly approved a bounded M1-FIX-01 acceptance exception: normalized semantic `sqlite_master` parity is accepted instead of byte-for-byte SQL-string identity; the historical test-only-first-commit requirement is waived for already-merged PR #23 because its history will not be rewritten. PR #23 remains the implementation evidence; PR #30 remains the diagnostic/parity evidence. Reconstructed/derived fixture provenance remains disclosed under M1-TST-01. | EXCEPTION APPROVED BY OWNER — task closure still requires remaining applicable CI/review/merge evidence |
| D2/D11/D15 | M1-FIX-02 | #37 Draft | User approved indefinite archive retention on 2026-12-07; PR description, code comment, and regression assertion prohibit automatic expiry/purge. Updated head `7454875839d9c33c7c3a224f53305f39cbbdbc34`: db-tests run 47775280905 PASSED; clean-clone/APK run 47775280902 PASSED. Verified artifacts: regression evidence ZIP 16039298366, clean-clone Debug APK ZIP 16040766395 (16.5 MB), and Database-Regression-Reports ZIP 16040126991. User-data migration/recovery review and final PR acceptance remain pending. | NOT APPROVED — CI/recovery review pending |
| D3 | M1-FIX-03 | #31 Draft | db-tests run 47770653149 PASSED. Clean Clone run 47770653176 rerun job 146536666185 FAILED at Android API 35 emulator startup (`emulator-5554 not found`; `Timeout waiting for emulator to boot`) before `:app:connectedDebugAndroidTest` could execute; APK build/verification skipped. Regression artifact 16047873032 inspected: 38 DatabaseRegressionTest + 4 SceneLayerAssociationRegressionTest = 42 tests, 0 failures/errors/skips. `assembleDebugAndroidTest` completed in the preceding database step. | NOT APPROVED — device-level instrumented UI test and APK build still unverified |
| D4 | M1-FIX-04 | #34 Draft | Atomic cascade implementation and proposed ADR-0003; user-data deletion policy is not approved. Do not implement or accept clip deletion/cascade behavior until explicit approval. | BLOCKED — policy approval required |
| D5/D14 | M1-FIX-05 | #32 Draft | PR HEAD `483842e3c037caec5b0fc68b4c4ce58653666756`: db-tests 47713956756 PASSED; Clean Clone 47713956764 PASSED. Rollback regression test is present in the JUnit report; PR remains unmerged. | NOT APPROVED — review/merge gate pending |
| D6 | M1-FIX-06 | #35 Draft | PR HEAD `00974c68124010d4462bc4ee972109440301464d`: db-tests 47714373583 PASSED; Clean Clone 47714373576 PASSED. Audit of all seven updated_at write paths and injected-clock regression coverage was completed; PR remains unmerged. | NOT APPROVED — review/merge gate pending |
| D7 | M1-FIX-07 | #33 Draft | PR HEAD `e1e14650e0540c2cde52e80f3f07f190f3d37421`: db-tests 47715099179 PASSED; Clean Clone 47715099204 PASSED. CI grep gate blocking `valueOf(` in the database class passed; PR remains unmerged. | NOT APPROVED — review/merge gate pending |
| D8/D9/D10/D11 | M1-FIX-08 | #36 Draft | PR HEAD `e10d95ef33c20a9fc805c19a5f612baaab7bc439`: db-tests 47714693311 PASSED; Clean Clone 47714693313 PASSED. Source audit confirmed guarded-column repair, ContentValues ordering, no Int execSQL bind args on targeted path, SHA exception wrapping, and ORDER BY for LIMIT 1 queries; PR remains unmerged. | NOT APPROVED — review/merge gate pending |
| D13 | M1-FIX-09 | #38 Draft | db-tests run 47772739652 PASSED. Clean Clone run 47772739617 rerun job 146536730273 FAILED at Android API 35 emulator startup (`emulator-5554 not found`; `Timeout waiting for emulator to boot`) before `:app:connectedDebugAndroidTest` could execute; APK build/verification skipped. Regression artifact 16046819611 inspected: 38 DatabaseRegressionTest + 2 DatabaseDowngradePolicyTest = 40 tests, 0 failures/errors/skips. `assembleDebugAndroidTest` completed in the preceding database step. | NOT APPROVED — downgrade recovery screen instrumented UI test and APK build still unverified |
| D12 | M4-SRC-03 | Not in M1 | Track separately in approved M4 Quranic integrity work | DEFERRED TO M4 |

M1-TST-01: bounded technical acceptance per ADM-M1-219; historical fixtures v1-v9 are RECONSTRUCTED and v10 is DERIVED, not original user database snapshots. Issue #17 remains OPEN. Do not describe these fixtures as source-authentic.

M1-CI-01: NOT CURRENTLY VERIFIED ON DEVELOP. At develop SHA `e7cee403036fa3e1f24afb0594b86384aa237f7c`, `db-tests.yml` has no push trigger and `build-current-source.yml` only pushes on the historical M0 feature branch. PR #30 contains the required develop/main push triggers but remains Draft/unmerged. No push workflow run was returned for the current develop SHA. The earlier bounded evidence (ADM-M1-216) does not satisfy this current-develop revalidation gate.

**Release gates:** No M1 completion, no M2 start, no merge into protected branches, no approved release/tag. No authorization to rewrite PR #23 history. Pre-refresh PR #39 tested head `5b698481ca9c19074cbf02550e8b046adbfb5384`: db-tests run 47789340374 PASSED; Clean Clone/APK run 47789340411 rerun job 146536696952 PASSED, including Debug APK build, file verification, and artifact upload (16046537945). The subsequent documentation-only refresh is awaiting its own PR checks. M1-DOC-01 remains NOT APPROVED until all M1-FIX tasks are accepted and closed via merged PR evidence. Any eventual v0.1.0-alpha.1 tag/change-log requires final verification and explicit release approval.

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

Review basis: repository files read on exact feature/develop refs and GitHub Actions runs/artifacts inspected on 2026-12-07. For #31 and #38, unit/regression suites passed, but Android API 35 emulator boot failed before instrumented test execution; do not treat this as either an app assertion failure or a passed instrumented test. This is not a device-level religious or release signoff.


## Owner-approved bounded exception — M1-FIX-01 (2026-12-07)

The owner explicitly approved the following limited exception after reviewing the evidence: (1) accept normalized semantic `sqlite_master` parity for all 20 fixture/SDK comparisons instead of byte-for-byte raw SQL equality, because observed raw differences are formatting/identifier-quoting only and normalized schema entries match; and (2) waive the historical test-only-first-commit condition for already-merged PR #23, whose history must not be rewritten. PR #23 remains the implementation record; PR #30 remains the comparison/test evidence. This exception does not waive regression test success, fixture provenance disclosure, CI, review, merge, or any other M1 acceptance requirement. M1-FIX-01 is not marked closed solely by this exception.
