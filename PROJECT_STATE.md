# Almishkat Studio — Project state

Checkpoint: 2026-12-07 (provisional; evidence refreshed). Authoritative roadmap: ROADMAP.md.

- Stage: **M1 IN PROGRESS / NOT ACCEPTED**. M2 has **NOT STARTED**.
- M0 historical foundation: refer to its own verified acceptance documents.
- M1-TST-01: bounded technical acceptance only. Fixtures v1-v9 are reconstructed and v10 derived, not original database snapshots; Issue #17 remains OPEN.
- M1-CI-01: **VERIFIED ON DEVELOP**. PR #40 added the `push` trigger for `develop` and `main` and was merged after successful checks. Develop merge commit: `9cb783c514929f733f664cb5f69f44f9504477f1`; push-triggered `db-tests` run `47804195006` completed SUCCESS.
- M1-FIX-01: PR #30 head `20855987d8793259807a1ff0fe0daca3ae35e457`, db-tests run 47771254954 passed 58/58 expected variants. Artifact 16039195635 confirms 20/20 normalized sqlite_master comparisons match; raw SQL differences are formatting/identifier quoting only. Owner explicitly approved on 2026-12-07 a bounded exception accepting normalized semantic parity instead of byte-for-byte SQL identity and waiving the historical test-only-first-commit condition for already-merged PR #23 (history not rewritten). This does not waive other CI/review/merge acceptance gates; see docs/audit/STATUS.md.
- M1-FIX-02: user approved indefinite archive retention on 2026-12-07. PR #37 updated-head db-tests 47775280905 and clean-clone/APK run 47775280902 both passed; regression and APK artifacts were published. User-data migration/recovery review and PR acceptance remain pending.
- M1-FIX-03: Prior API35 attempt booted but ADB failed on `input keyevent 82` (broken pipe/exit 224); instrumented tests did not run. Workflow updated to API34 with TCG/SwiftShader, `-wipe-data`, and `-no-metrics`. New db-tests run `47805252632` and Clean Clone run `47805252603` are in progress at last check; device-level UI and APK remain unverified.
- M1-FIX-04: user approved ADR-0003 policy on 2026-12-07 (atomic dependent-row deletion, only matching project audio selection rows, preserve audio files/unrelated selections, no legacy orphan cleanup, leave foreign_keys unchanged). ADR-0003 is ACCEPTED and read back. PR #34 tests on updated head passed (db-tests 47800376258/47800357470; clean clone 47800357456); PR remains Draft/unmerged and was not authorized for merge.
- M1-FIX-05…08: respective db-tests and clean-clone runs passed; PRs #32, #33, #35, #36 remain Draft/unmerged. See docs/audit/STATUS.md for commit SHAs and evidence.
- M1-FIX-09: Prior API35 attempt booted but `connectedDebugAndroidTest` reported 0/0 tests and instrumentation process crashed. Workflow updated to API34 with TCG/SwiftShader, `-wipe-data`, and `-no-metrics`. New db-tests run `47805261903` and Clean Clone run `47805261871` are in progress at last check; downgrade recovery UI test and APK remain unverified.
- M1-DOC-01: PR #39 remains Draft/unmerged. Pre-refresh tested head `5b698481ca9c19074cbf02550e8b046adbfb5384` passed db-tests run 47789340374 and Clean Clone/APK run 47789340411 (rerun job 146536696952), including Debug APK build, verification, and artifact upload 16046537945. The subsequent documentation-only refresh recorded the latest #31/#38/#39 evidence and was read back; its own PR checks remain pending.
- Crucial blockers: no merged M1 FIX PR acceptance; bounded owner-approved exception for FIX01 semantic sqlite_master parity and historical PR #23 test-first condition is documented; fixture provenance remains explicitly reconstructed/derived; FIX03/FIX09 API34 instrumented reruns pending; FIX04 policy approved but PR review/merge pending.
- Git governance: protected main/develop; work only through feature branches and reviewed PRs. No force-push or branch deletion.
- Quran integrity: synthetic TEST_ONLY records are not authenticated Hafs/Warsh text or timings. No religious signoff.
- No approved APK, AAB or Play release. No alpha tag authorized.
- Do not merge/tag to imply M1 completion.

Next acceptance action: verify API34 instrumented reruns for #31/#38 and fix any actual test/device failure; keep FIX01's owner-approved bounded exception and provenance disclosures; complete per-PR acceptance evidence and obtain explicit merge approvals. M1-CI-01 is now verified on develop. Merge only after governance and acceptance criteria are met.

References: ROADMAP.md; docs/audit/STATUS.md; https://github.com/mothmane977-cmd/Almishkat-Android/issues/17.
