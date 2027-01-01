# Phase 0A baseline validation report

**Status:** draft evidence for independent review and founder decision  
**Validation date:** 2027-01-01  
**Tested legacy baseline:** `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf`  
**Tested modernization tip:** PR #21 `9c6d6792349b01d370aadaa8419fcc357b3cbd4d`  
**Working branch:** `devin/1798833562-phase-0a-separation` (documentation/CI-only changes)

## 1. Executive result

Phase 0A evidence is ready for review as a draft package. The audit confirms that the standalone Android implementation and the imported platform snapshot are effectively duplicates, that the six Économie pull requests form a linear recoverable chain, and that important parts of both implementations can still be validated locally.

**Recommendation: NO-GO for starting Phase 0B extraction or any migration/cutover today.** The correct next step is founder/independent review of this evidence and the open decisions. Extraction becomes reasonable only after immutable preservation refs/bundles exist, licensing and application identity are decided, the outstanding modernization stack is deliberately stabilized, and migration/feature-parity gaps are explicitly planned.

This is not a rejection of the direction. The Rust/Flutter implementation is a strong architectural base. It is simply not yet a feature-complete or migration-complete replacement for the working Android product.

## 2. Exact validation evidence collected in this session

### Existing Android/KindBudget baseline

Commands were run in `/home/ubuntu/repos/KindBudget` at baseline `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` plus only this branch's documentation/CI files.

| Command / check | Exit | Result |
| --- | ---: | --- |
| `python3 scripts/check-personal-ui.py` | 0 | 182 text-role contrasts, minimum 5.33:1; 14 outline contrasts >=3:1. |
| `python3 scripts/check-coach.py` | 0 | 105 bilingual planning strings plus 137 Calm Coach resources and role colors verified. |
| `python3 scripts/check-payday-plan.py` | 0 | 15 plan fields matched domain, blueprint and Firestore allowlists. |
| `python3 scripts/check-reliability.py` | 0 | Metadata streams, transactional balance changes and backup structure checks passed. |
| `python3 scripts/check-forecast.py` | 0 | 87 bilingual forecast strings and exact-cent/owner-scope checks passed. |
| `node --check firestore.test.js` | 0 | JavaScript syntax valid. |
| `./gradlew testDebugUnitTest assembleDebug lintDebug --stacktrace` | 0 | Build successful in 1m46s; debug APK produced (83 MiB); lint completed with 42 SARIF results serialized at level `none` and the lint task passing. A final unfiltered `./gradlew testDebugUnitTest` restored complete XML evidence: 37 files, **305 tests, 0 failures, 0 errors, 18 skipped**. |
| `npm run test:firestore` with default Java 21 | 1 | Correctly failed: firebase-tools requires Java 25+. This confirms the toolchain requirement is real. |
| `JAVA_HOME=/home/ubuntu/tools/jdk25 PATH=/home/ubuntu/tools/jdk25/bin:$PATH npm run test:firestore` | 0 | **21/21 Firestore rules tests passed**, 0 skipped, duration about 7.16s inside emulator. |
| `npm run test:shared-repository` with `JAVA21_HOME`, `JAVA25_HOME`, `GRADLE_JAVA_HOME`, `EMULATOR_JAVA_HOME`, `ANDROID_HOME` and `ANDROID_SDK_ROOT` explicitly set | 0 | Four filtered behavior-test classes ran through Firestore/Auth emulators: **35 tests, 0 failures, 0 errors, 0 skipped** in resulting XML. |

The 18 skipped tests in the full unit-test run were pre-existing skipped/ignored tests in the XML, not failures.

### New CI support validation

| Command / fixture | Exit | Result |
| --- | ---: | --- |
| Node `js-yaml` parse of `.github/workflows/baseline.yml` | 0 | Workflow parsed; jobs are `static-checks`, `android`, `firestore-emulator`, `android-instrumented`. |
| `python3 -m py_compile scripts/check-connected-test-results.py` | 0 | Python syntax valid. |
| `bash -n scripts/test-connected.sh` | 0 | Shell syntax valid. |
| Synthetic XML fixture with 2 passing tests | 0 | Verifier printed `PASS: connected Android tests: 2 tests, 0 failures, 0 errors, 0 skipped`. |
| Synthetic XML fixture with 0 tests | 1 | Verifier correctly failed with `FAIL: connectedDebugAndroidTest produced zero executed tests`. |
| Synthetic XML fixture with 1 failure | 1 | Verifier correctly failed with `FAIL: connected Android tests: 1 tests, 1 failures, 0 errors, 0 skipped`. |

This guard directly addresses the known Android false-pass failure mode where `connectedDebugAndroidTest` can print `BUILD SUCCESSFUL` while producing zero executed tests.

### Modern Flutter/Rust PR-tip revalidation

A detached worktree at PR #21 `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` was used.

| Command | Exit | Result |
| --- | ---: | --- |
| `cd apps/economie && flutter analyze` | 0 | No issues found, Flutter 3.50.3 stable. |
| `cd apps/economie && flutter test` | 0 | **41/41 widget tests passed**. |
| `cargo test -q -p dutiva-core --no-default-features --features economie` | 0 | **138/138 tests passed**. SQLCipher HMAC errors in output were expected negative-path wrong-key/corruption drill output. |

These are useful reproductions of local evidence, but they do not close missing real-device, native-rendering, production-hosting or complete-product gates.

### Duplicate-repository comparison

Reproduced from git tree metadata:

- standalone KindBudget tracked files: **281**
- platform `apps/kindbudget` tracked files: **281**
- common paths: **281**
- different blobs/modes: **1**, only `gradlew.bat`
- standalone blob `e509b2dd8fe5579a5954a2c28633ad914cd1c225`: 2,896 bytes, CRLF
- platform blob `c4bdd3ab8e3ccd2ac3a2bc0db0f856f16b79ef39`: 2,803 bytes, LF

## 3. Pull-request stack review result

All six PRs remain open drafts. They are linear ancestors in the order #15, #16, #18, #19, #20, #21. Exact heads:

| PR | Head SHA | Independent result |
| --- | --- | --- |
| #15 | `970fb878735fd8e8a223ca2858d3d7550948ba72` | Foundation appears consistent with exact integer ledger design, but draft/local-only evidence. |
| #16 | `7787972f19d546855b0aeb1ba479632e644d3179` | Planning operations build coherently on ledger; migration parity not present. |
| #18 | `3af1785f244805ba79703399452bb5c07d93825d` | Backup/restore design is unusually careful: preview, exact counts, transaction atomicity, conflict/tombstone refusal, artifact receipts and cryptographic golden vectors exist. Legacy import absent. |
| #19 | `0bf152cb401b0a2a195801d1e51ddf7f2b417620` | Deterministic Activity facts are test-covered; they do not replace missing legacy forecasting/planning features. |
| #20 | `713c0ad12798679f89ab7100de7baf4281a09562` | AI implementation is bounded and hidden, but model-benefit evidence failed; must remain disabled. |
| #21 | `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` | Polish/accessibility evidence improved; no real-phone or production readiness proof. |

GitHub shows **Devin Review passed** as the only visible check on every PR. No independent compile/test/emulator/browser CI checks are visible on those PRs. PR descriptions are treated as claims, not proof. Child-session independent review could not be created because Devin child-session creation returned an organization billing `out_of_quota` error; this report therefore does not claim independent subagent review.

## 4. Findings by severity

### Critical blockers to any cutover or production migration

1. **No migration importer exists.** Modern schema includes `legacy_source`/`legacy_source_id` hooks and a `kindbudget_import` artifact kind, but no code imports `KINDBUDGET-LOCAL-BACKUP-1`, `KINDBUDGET-BACKUP-1`, live Room schema version 4 or `dosync/1` state.
2. **No feature parity.** Goals, debts, Coach, voice brain dump, receipt OCR, Smart Drop/media extraction, payday planning, forecasts, registered Canadian planning, impulse/reward/ADHD flows, notifications, widget, sync and Firestore cloud path are missing or non-functional in the modern implementation.
3. **Application identity boundary is unresolved.** Legacy Android ID `com.aistudio.kindbudget.nvqrmp` and modern Android ID `ca.dutiva.economie` are separate sandboxes. The new app cannot read the old app's SQLCipher key wrapped under Android Keystore alias `kindbudget-local-db-wrap-v1`. A direct in-place migration requires a separate application-ID/signing-lineage decision; otherwise migration must use explicit encrypted export/import.

### High severity

4. **AI quality evidence failed.** Validation 0269 did not pass the deterministic model-benefit gate. The bounded endpoint implementation can remain only as disabled review evidence; it is not approved functionality.
5. **Outstanding modernization work is not immutable preservation yet.** The six heads and named topic branches are currently recoverable, but no founder-approved immutable tags/bundles/off-repository archive exist. Mutable PR branches are not sufficient disaster evidence.
6. **No license decision for independent KindBudget.** Standalone KindBudget has no license file. The platform license is proprietary and its broad exception is personal to Martin; it does not automatically establish repository licensing for recipients or contributors.
7. **Legacy data model has destinations missing.** Savings goals, debts, reminders, coach messages/actions, impulse items, payday plans, planned events, registered finance, Smart Drop/media artifacts, cloud/sync metadata and conflict evidence lack complete target mappings. These must refuse/quarantine, never drop silently.
8. **Money bounds differ.** Legacy registered planning allows values up to 100,000,000,000 cents in some paths; the Rust general ledger bound is 1,000,000,000 cents. Import must detect and refuse out-of-range values explicitly.
9. **No real-device production evidence.** Existing modern evidence is local widget/core/browser oriented; no physical Android, iOS, Windows/macOS native rendering, screen reader, device reduced-motion/high-contrast or public hosting proof exists.
10. **Browser/web target is not yet independently justified for extraction.** `dutiva_web` and WASM support exist, but browser persistence/security evidence is incomplete. Android-first extraction should not silently inherit unsupported web-release claims.

### Medium severity

11. **Tracked public media privacy risk.** Public assets include screenshots/photos/screen recordings with the name “Martin”, financial-looking sample amounts and development screens. No secret was confirmed, but they are not clearly synthetic and need a founder decision before wider release.
12. **Passphrase handling crosses language/runtime boundaries.** Core backup code zeroizes key material and the Rust input string after decrypt, but Dart/FFI/platform copies cannot be fully controlled. This is a normal mobile limitation, yet it must be recorded in the threat model rather than overclaimed.
13. **Generated Flutter Rust Bridge outputs are large committed artifacts.** Extraction must regenerate and freshness-check them; copying them as opaque blobs risks silent drift.
14. **Modern backup excludes AI settings/audits intentionally.** That is privacy-positive, but users may perceive settings loss after restore. The behavior must be disclosed if/when backup becomes user-visible.
15. **External attachments are excluded from legacy local backup format.** This is documented, but migration/user messaging must not claim “everything” is inside the encrypted backup.
16. **Hosted Android emulator CI is unproven.** The new workflow uses explicit SDK installation, KVM setup, boot verification and nonzero-test XML validation, but it has not yet run on GitHub-hosted infrastructure.

### Low severity / hygiene

17. **`gradlew.bat` differs only in line endings.** Not a functional source divergence, but the preservation inventory must keep the exact blob facts.
18. **Dependency recency noise exists in Flutter resolution.** The workspace lockfile controls current testing, but independent extraction needs explicit lockfile/update policy.
19. **PR evidence artifacts use ephemeral local paths.** Validation documents reference `/home/ubuntu` logs by hash without committing the artifacts; reviewers cannot inspect all raw evidence from git alone.
20. **No full historical secret scan was performed.** Targeted tracked-source scan found no obvious live credential, but this is not a complete historical audit.

## 5. Baseline CI introduced in this branch

The draft branch adds `.github/workflows/baseline.yml` with least-privilege `contents: read`, concurrency cancellation and commit-pinned actions:

1. `static-checks` — Python consistency checks plus Firestore test syntax.
2. `android` — JDK 21 unit tests, debug APK and lint; explicitly installs `platforms;android-37.2` and `build-tools;37.0.0` because the project compiles against Android 37.2.
3. `firestore-emulator` — Node 26, JDK 25 for firebase-tools, JDK 21 for Gradle; runs Firestore rules and shared repository emulator contracts.
4. `android-instrumented` — KVM, Android 36 google_apis x86_64 emulator, boot verification, animation disabling, connected tests and nonzero-test XML verification.

Third-party action risk is reduced by using only official `actions/*` commits after the initial emulator-runner action was found unsuitable: the available `reactivecircus/android-emulator-runner` release was old and used Node 12, so the workflow now boots the emulator with direct Android SDK commands instead.

**Hosted CI evidence:** the first run of commit `13a04d02cf1aef383d776d70c91ec44b3e76f9db` produced mixed infrastructure evidence. Static consistency checks passed, Devin Review passed, and the Firestore emulator contract job passed. The Android unit/APK/lint job failed before tests because Maven Central returned HTTP 429 while downloading `org.robolectric:nativeruntime-dist-compat:1.0.20`; this was an external dependency-fetch failure, not a test failure. The instrumented job installed the Android image but the emulator could not find the newly created `phase0a` AVD because AVD home discovery differed on the hosted runner; the step then waited for a nonexistent device until its honest 30-minute timeout.

Commit `b76aed3` corrected AVD discovery and enabled Gradle caching. In its hosted run, static checks, Firestore emulator contracts, Android unit tests/APK/lint and Devin Review passed. The Android 36 emulator then genuinely booted and executed **14 instrumented tests with 0 failures, 0 errors and 0 skipped**. However, the new zero-test verifier initially reported zero because Gradle writes a `<testsuites>` aggregate document while the verifier only accepted a root `<testsuite>` element. Replaying the exact uploaded CI XML through the corrected verifier locally exits 0 and reports `PASS: connected Android tests: 14 tests, 0 failures, 0 errors, 0 skipped`; nested-pass and zero-test synthetic fixtures still exit 0 and 1 respectively. The verifier-format correction was pushed as commit `b777ff8`. Its hosted run passed every check: **Static consistency checks** (job `164742745551`), **Firestore emulator contract tests** (job `164742745504`), **Android unit tests, APK and lint** (job `164742745561`), **Android emulator regression tests** (job `164742745213`) and **Devin Review**. No failure was waived.

## 6. Environment/toolchain facts used

- Flutter: `3.50.3` stable.
- Cargo/Rust: cargo `1.100.0` locally.
- Node: `v26.15.1` locally.
- Gradle/Android Java: JDK 21 at `/home/ubuntu/tools/jdk21`.
- firebase-tools emulator Java: JDK 25 at `/home/ubuntu/tools/jdk25`.
- Android SDK: `/home/ubuntu/android-sdk`; installed compile platforms include `android-37.0` and `android-37.2`; emulator image `system-images/android-36/google_apis/x86_64` is installed.
- API 36 is used because prior environment evidence says API 36.1 crashed SurfaceFlinger.

## 7. What was not validated

- No production Firebase, Google Drive, signing, app-store, hosting or user data was touched.
- No real user financial data was used.
- No live legacy SQLCipher database migration was attempted.
- No `dosync/1` vault migration was attempted.
- No physical Android device test was run in this session.
- No iOS, Windows, macOS or native Linux rendering test was run for the modern app.
- No screen-reader or system-level accessibility setting test was run.
- No complete historical secret scan or legal dependency-license review was performed.
- No independent human/subagent code review was obtained; child sessions were unavailable because of billing quota.

## 8. Go/no-go recommendation

| Decision | Recommendation | Reason |
| --- | --- | --- |
| Review Phase 0A evidence | **Go** | Documents and baseline CI are ready for founder/independent review. |
| Create immutable preservation refs/bundles | **Go, as first Phase 0B prerequisite after approval** | Required before extraction or cleanup; must be explicit and verified. |
| Start source extraction immediately | **No-go** | License, identity, preservation, stack stabilization and extraction manifest decisions are unresolved. |
| Merge/close/retarget existing six PRs mechanically | **No-go** | They are drafts with local-only validation and architectural consequences; independent review is required. |
| Any user migration or production cutover | **No-go** | Importer, parity, application identity and rollback evidence are absent. |
| Enable AI surface | **No-go** | Model-benefit evidence failed; remain hidden/disabled. |
| Retire Dutiva implementation or legacy app | **No-go** | Both are required preservation/migration evidence. |

## 9. Immediate founder decisions needed before Phase 0B

1. Approve or reject independent KindBudget extraction in principle.
2. Decide legal license/copyright wording for `MartinConstantineau-code/KindBudget`.
3. Decide whether the future Android update path preserves the legacy application ID/signing lineage or uses explicit encrypted export/import into a different ID.
4. Approve creation of immutable preservation refs/bundles and their storage locations.
5. Decide whether Android is the only active target initially, with web/iOS/desktop deferred.
6. Decide whether `dosync/1` compatibility is required, replaced or explicitly deferred.
7. Decide whether tracked media/assets remain public, become synthetic or are removed in a separate history-preserving change.
