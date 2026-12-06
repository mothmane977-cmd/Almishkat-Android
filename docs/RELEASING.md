# Almishkat Studio — Release / Database Downgrade Policy

Status: PROPOSED, M1-FIX-09 (D13). Date: 2026-12-06. Not a published release.

## Database compatibility
The current QuranLocalDatabase is schema version 11. Installing a build with an older schema handler over a newer on-device database is not a supported in-place migration. The app must not drop tables, reset user_version, delete data, or attempt a destructive downgrade.

The SQLiteOpenHelper onDowngrade path raises DatabaseDowngradeException with the installed and supported schema versions. The app root probes the database before showing project-backed screens and instead displays Arabic recovery instructions when that exception occurs.

## Safe recovery
1. Do not clear app data or uninstall with data removal. Both can permanently destroy project records.
2. Obtain and install a trusted application build whose schema version is at least the installed database version, with the same application ID/signing compatibility. Prefer the currently supported release.
3. Keep existing device/app backups before any manual recovery and verify the restored copy in a separate safe environment.
4. If compatible build is unavailable, retain the database unchanged; escalate to technical support or restore a previously verified backup after explicit user consent.
5. Never downgrade user data automatically. A future migration requires new versioned logic and tests.

## Evidence required for acceptance
- JVM native SQLite test: downgrade from v12 to v11 raises typed exception without deleting rows or changing PRAGMA user_version.
- Instrumented Android activity/UI test: incompatible DB displays the recovery screen and does not crash/relaunch in a loop.
- No migration, wipe or user-record change introduced by this policy.
- Documentation and APK compatibility must be verified before marking task Approved.

Links: ROADMAP.md M1-FIX-09. Branch PR is draft pending tests and review.
