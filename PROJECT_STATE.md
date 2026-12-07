# Almishkat Studio — Project state

Checkpoint: 2026-12-07 (provisional; evidence refreshed). Authoritative roadmap: ROADMAP.md.

- Stage: **M1 IN PROGRESS / NOT ACCEPTED**. M2 has **NOT STARTED**.
- M0 historical foundation: refer to its own verified acceptance documents.
- M1-TST-01: technically accepted **within bounded fixture limitations**; Issue #17 OPEN.
- M1-CI-01: **NOT CURRENTLY VERIFIED ON DEVELOP**. At develop SHA `e7cee403036fa3e1f24afb0594b86384aa237f7c`, `.github/workflows/db-tests.yml` has no `push` trigger and `.github/workflows/build-current-source.yml` only pushes on the historical M0 feature branch; the required trigger additions exist in Draft PR #30 but are not on develop. No `push` workflow run was returned for that develop SHA.
- M1-FIX-01…09: multiple Draft PRs exist, but no blanket acceptance. See docs/audit/STATUS.md and each PR's CI evidence.
- Crucial blockers: raw sqlite_master equality is not achieved for 10 reconstructed/derived inputs (PR #30); first-commit RED requirement for original fix PR #23 was not met historically and cannot be repaired by rewriting history; FIX02 retention policy was approved on 2026-12-07 and documented in PR #37; its updated-head db-tests (47775280905) and clean-clone/APK build (47775280902) both passed, with regression and APK artifacts published. FIX03 and FIX09 Android API 35 instrumented reruns (47770653176 and 47772739617) are still running at the Compose instrumented-test step; no failure is currently reported, but no pass has yet been recorded.
- Git governance: protected main/develop; work only through feature branches and reviewed PRs. No force-push or branch deletion.
- Quran integrity: synthetic TEST_ONLY records are not authenticated Hafs/Warsh text or timings. No religious signoff.
- No approved APK, AAB or Play release. No alpha tag authorized.
- M1-DOC-01: this checkpoint records truthfully incomplete evidence. Do not merge/tag to imply M1 completion.

Next acceptance action: obtain CI evidence for each Draft PR, address failures without bypass, perform required Android device/instrumented tests and review data-preserving migrations, merge only after governance/acceptance. All operational decisions stay traceable to the linked PR SHA and run IDs.

References: ROADMAP.md; docs/audit/STATUS.md; https://github.com/mothmane977-cmd/Almishkat-Android/issues/17.
