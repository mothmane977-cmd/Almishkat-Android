# Almishkat Studio — Project state

Checkpoint: 2026-12-07 (provisional; evidence refreshed). Authoritative roadmap: ROADMAP.md.

- Stage: **M1 IN PROGRESS / NOT ACCEPTED**. M2 has **NOT STARTED**.
- M0 historical foundation: refer to its own verified acceptance documents.
- M1-TST-01: bounded technical acceptance only. Fixtures v1-v9 are reconstructed and v10 derived, not original database snapshots; Issue #17 remains OPEN.
- M1-CI-01: **NOT CURRENTLY VERIFIED ON DEVELOP**. At develop SHA `e7cee403036fa3e1f24afb0594b86384aa237f7c`, `.github/workflows/db-tests.yml` has no `push` trigger and `.github/workflows/build-current-source.yml` only pushes on the historical M0 feature branch; required trigger additions exist in Draft PR #30 but are not on develop. No push workflow run was returned for that develop SHA.
- M1-FIX-01: PR #30 head `20855987d8793259807a1ff0fe0daca3ae35e457`, db-tests run 47771254954 passed 58/58 expected variants. Artifact 16039195635 confirms 20/20 normalized sqlite_master comparisons match; raw SQL differences are formatting/identifier quoting only. Owner explicitly approved on 2026-12-07 a bounded exception accepting normalized semantic parity instead of byte-for-byte SQL identity and waiving the historical test-only-first-commit condition for already-merged PR #23 (history not rewritten). This does not waive other CI/review/merge acceptance gates; see docs/audit/STATUS.md.
- M1-FIX-02: user approved indefinite archive retention on 2026-12-07. PR #37 updated-head db-tests 47775280905 and clean-clone/APK run 47775280902 both passed; regression and APK artifacts were published. User-data migration/recovery review and PR acceptance remain pending.
- M1-FIX-03: db-tests 47770653149 passed. Clean Clone rerun job 146536666185 failed at Android API 35 emulator boot (`emulator-5554 not found`, `Timeout waiting for emulator to boot`) before instrumented tests; APK steps skipped. Artifact 16047873032: 42 unit/regression tests (38 database + 4 scene-layer), all passed; `assembleDebugAndroidTest` succeeded. Device-level UI test and APK build remain unverified.
- M1-FIX-04: clip deletion/cascade policy in ADR-0003 remains unapproved. No behavior requiring that policy may be implemented or accepted without explicit user approval.
- M1-FIX-05…08: respective db-tests and clean-clone runs passed; PRs #32, #33, #35, #36 remain Draft/unmerged. See docs/audit/STATUS.md for commit SHAs and evidence.
- M1-FIX-09: db-tests 47772739652 passed. Clean Clone rerun job 146536730273 failed at Android API 35 emulator boot (`emulator-5554 not found`, `Timeout waiting for emulator to boot`) before instrumented tests; APK steps skipped. Artifact 16046819611: 40 unit/regression tests (38 database + 2 downgrade-policy), all passed; `assembleDebugAndroidTest` succeeded. Downgrade recovery instrumented UI test and APK build remain unverified.
- M1-DOC-01: PR #39 remains Draft/unmerged. Pre-refresh tested head `5b698481ca9c19074cbf02550e8b046adbfb5384` passed db-tests run 47789340374 and Clean Clone/APK run 47789340411 (rerun job 146536696952), including Debug APK build, verification, and artifact upload 16046537945. The subsequent documentation-only refresh recorded the latest #31/#38/#39 evidence and was read back; its own PR checks remain pending.
- Crucial blockers: no merged M1 fix PR acceptance; raw sqlite_master equality, fixture provenance and historical TDD gaps; M1-CI-01 missing push verification on develop; FIX03/FIX09 instrumented reruns not complete; FIX04 deletion policy unapproved.
- Git governance: protected main/develop; work only through feature branches and reviewed PRs. No force-push or branch deletion.
- Quran integrity: synthetic TEST_ONLY records are not authenticated Hafs/Warsh text or timings. No religious signoff.
- No approved APK, AAB or Play release. No alpha tag authorized.
- Do not merge/tag to imply M1 completion.

Next acceptance action: resolve the Android emulator startup problem or provide a supported device-runner path so #31/#38 instrumented tests and APK build can execute; resolve M1-FIX-01 parity/provenance/TDD gaps without weakening the gate; obtain explicit policy approval for FIX04 before dependent changes; and revalidate required workflows on develop only through the approved PR path. Merge only after all governance and acceptance criteria are met.

References: ROADMAP.md; docs/audit/STATUS.md; https://github.com/mothmane977-cmd/Almishkat-Android/issues/17.
