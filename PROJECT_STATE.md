# Almishkat Studio — Project state

Checkpoint: 2026-12-07 (provisional; evidence refreshed). Authoritative roadmap: ROADMAP.md.

- Stage: **M1 IN PROGRESS / NOT ACCEPTED**. M2 has **NOT STARTED**.
- M0 historical foundation: refer to its own verified acceptance documents.
- M1-TST-01: bounded technical acceptance only. Fixtures v1-v9 are reconstructed and v10 derived, not original database snapshots; Issue #17 remains OPEN.
- M1-CI-01: **NOT CURRENTLY VERIFIED ON DEVELOP**. At develop SHA `e7cee403036fa3e1f24afb0594b86384aa237f7c`, `.github/workflows/db-tests.yml` has no `push` trigger and `.github/workflows/build-current-source.yml` only pushes on the historical M0 feature branch; required trigger additions exist in Draft PR #30 but are not on develop. No push workflow run was returned for that develop SHA.
- M1-FIX-01: PR #30 head `20855987d8793259807a1ff0fe0daca3ae35e457`, db-tests run 47771254954 passed 58/58 expected variants. Artifact 16039195635 confirms 20/20 normalized sqlite_master comparisons match. The raw SQL-string differences are only whitespace formatting (110 row-level differences) and identifier quoting (30); no normalized schema entries differ. This is semantic normalized parity, not byte-for-byte SQL text identity. The required test-only first commit for #23 is not evidenced: its first commit combined fix and tests.
- M1-FIX-02: user approved indefinite archive retention on 2026-12-07. PR #37 updated-head db-tests 47775280905 and clean-clone/APK run 47775280902 both passed; regression and APK artifacts were published. User-data migration/recovery review and PR acceptance remain pending.
- M1-FIX-03: db-tests 47770653149 passed. Clean Clone run 47770653176 failed at Android API 35 emulator boot (`emulator-5554 not found`, timeout), before app assertions; second failed-job rerun job 146526216194 is in progress.
- M1-FIX-04: clip deletion/cascade policy in ADR-0003 remains unapproved. No behavior requiring that policy may be implemented or accepted without explicit user approval.
- M1-FIX-05…08: respective db-tests and clean-clone runs passed; PRs #32, #33, #35, #36 remain Draft/unmerged. See docs/audit/STATUS.md for commit SHAs and evidence.
- M1-FIX-09: db-tests 47772739652 passed. Clean Clone run 47772739617 failed at Android API 35 emulator boot (`emulator-5554 not found`, timeout), before app assertions; second failed-job rerun job 146526228044 is in progress.
- M1-DOC-01: status refreshed with the exact parity artifact evidence and current in-progress test states; PR #39 remains Draft/unmerged; updated head `98ca486335b94e15737a21abbcbb5608d27e932a` has db-tests run 47789210812 and Clean Clone/APK run 47789210779 in progress. Prior head `50aa903effc7d86cd7c4d0e1a4b3b75f87be0a14` passed both checks (47781837196, 47781837199).
- Crucial blockers: no merged M1 fix PR acceptance; raw sqlite_master equality, fixture provenance and historical TDD gaps; M1-CI-01 missing push verification on develop; FIX03/FIX09 instrumented reruns not complete; FIX04 deletion policy unapproved.
- Git governance: protected main/develop; work only through feature branches and reviewed PRs. No force-push or branch deletion.
- Quran integrity: synthetic TEST_ONLY records are not authenticated Hafs/Warsh text or timings. No religious signoff.
- No approved APK, AAB or Play release. No alpha tag authorized.
- Do not merge/tag to imply M1 completion.

Next acceptance action: obtain final CI results for #31 and #38, resolve M1-FIX-01 parity/provenance/TDD gaps without weakening the gate, obtain explicit policy approval for FIX04 before any dependent change, and revalidate required workflows on develop only through the approved PR path. Merge only after all governance and acceptance criteria are met.

References: ROADMAP.md; docs/audit/STATUS.md; https://github.com/mothmane977-cmd/Almishkat-Android/issues/17.
