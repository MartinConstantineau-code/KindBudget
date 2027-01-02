# Phase 0A baseline validation report

**Status:** draft evidence for independent review and founder decision  
**Validation date:** 2027-01-01  
**Tested legacy baseline:** `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf`  
**Tested modernization tip:** PR #21 `9c6d6792349b01d370aadaa8419fcc357b3cbd4d`  
**Working branch:** `devin/1798833562-phase-0a-separation` (documentation/CI/test-validation-only changes)

## 1. Executive result

Phase 0A evidence is ready for review as a draft package. The audit confirms that the standalone Android implementation and the imported platform snapshot are effectively duplicates, that the six Économie pull requests form a linear recoverable chain, and that important parts of both implementations can still be validated locally.

**Recommendation: NO-GO for starting Phase 0B extraction or any migration/cutover today.** The correct next step is founder/independent review of this evidence and the open decisions. Extraction becomes reasonable only after immutable preservation refs/bundles exist, licensing and application identity are decided, the outstanding modernization stack is deliberately stabilized, and migration/feature-parity gaps are explicitly planned.

This is not a rejection of the direction. The Rust/Flutter implementation is a strong architectural base. It is simply not yet a feature-complete or migration-complete replacement for the working Android product.

## 2. Exact validation evidence collected in this session

### Existing Android/KindBudget baseline

Commands were run in `/home/ubuntu/repos/KindBudget` at baseline `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` plus only this branch's documentation, CI and test-validation files.

| Command / check | Exit | Result |
| --- | ---: | --- |
| `python3 scripts/check-personal-ui.py` | 0 | 182 text-role contrasts, minimum 5.33:1; 14 outline contrasts >=3:1. |
| `python3 scripts/check-coach.py` | 0 | 105 bilingual planning strings plus 137 Calm Coach resources and role colors verified. |
| `python3 scripts/check-payday-plan.py` | 0 | 15 plan fields matched domain, blueprint and Firestore allowlists. |
| `python3 scripts/check-reliability.py` | 0 | Metadata streams, transactional balance changes and backup structure checks passed. |
| `python3 scripts/check-forecast.py` | 0 | 87 bilingual forecast strings and exact-cent/owner-scope checks passed. |
| `node --check firestore.test.js` | 0 | JavaScript syntax valid. |
| `./gradlew testDebugUnitTest assembleDebug lintDebug --stacktrace` | 0 | Initial build successful; debug APK produced and lint passed. |
| `rm -rf app/build/test-results/testDebugUnitTest app/build/reports/tests/testDebugUnitTest && ./gradlew --no-build-cache testDebugUnitTest --stacktrace` | 0 | Fresh noncached test task execution: `testDebugUnitTest` was the one executed task; 34 dependency tasks were up-to-date. Strict XML verification reported **305 cases, 287 executed, 287 passed, 0 failed, 0 errored, 18 skipped across 37 classes**. |
| ordinary-unit skip classification | evidence only | The 18 skips are intentional emulator-dependent assumptions in ordinary unit execution: `FirestoreKindBudgetRepositoryBehaviorTest` 15/15 skipped and `FirestorePersonalFinanceRepositoryBehaviorTest` 3/3 skipped when emulator environment variables are absent. They are not treated as regressions because the same classes execute nonzero in the emulator job. |
| `npm run test:firestore` with default Java 21 | 1 | Correctly failed: firebase-tools requires Java 25+. This confirms the toolchain requirement is real. |
| `JAVA_HOME=/home/ubuntu/tools/jdk25 PATH=/home/ubuntu/tools/jdk25/bin:$PATH npm run test:firestore` | 0 | **21/21 Firestore rules tests passed**, 0 skipped, duration about 7.16s inside emulator. |
| `npm run test:shared-repository` with `JAVA21_HOME`, `JAVA25_HOME`, `GRADLE_JAVA_HOME`, `EMULATOR_JAVA_HOME`, `ANDROID_HOME` and `ANDROID_SDK_ROOT` explicitly set | 0 | Fresh filtered output directory plus `--no-build-cache`; Gradle reported `testDebugUnitTest` executed, not cache-reused. Strict XML verification reported **35 cases, 35 executed, 35 passed, 0 failed, 0 errored, 0 skipped across exactly four required classes**: FirestoreKindBudget 15/15, FirestorePersonalFinance 3/3, LocalKindBudget 14/14, LocalPersonalFinance 3/3. |

The ordinary-unit skips are declared `<skipped/>` testcase outcomes in fresh XML. The shared emulator runner now refuses to start unless `FIRESTORE_EMULATOR_HOST` and `FIREBASE_AUTH_EMULATOR_HOST` are local synthetic emulator hosts, deletes only the scoped unit-result/report directories before invocation, runs the four-class filtered suite with build cache disabled, verifies exact class coverage/counts through the strict XML parser, and CI uploads the filtered XML/HTML evidence.

### New CI support validation

| Command / fixture | Exit | Result |
| --- | ---: | --- |
| Node `js-yaml` parse of `.github/workflows/baseline.yml` | 0 | Workflow parsed; jobs are `static-checks`, `android`, `firestore-emulator`, `android-instrumented`. |
| `python3 -m py_compile scripts/check-connected-test-results.py scripts/test-connected-result-verifier.py scripts/check-extraction-inventory.py scripts/test-extraction-inventory-validator.py` | 0 | Python syntax valid. |
| `bash -n scripts/test-connected.sh scripts/test-shared-repository.sh scripts/run-shared-repository-gradle.sh` | 0 | Shell syntax valid. |
| `python3 scripts/test-connected-result-verifier.py` | 0 | **21/21 permanent regression self-tests passed**. Positive cases include a valid testcase, legitimate properties/system-out/system-err metadata and real AGP `<testsuites>` aggregate shape. Negative cases include duplicate testcase identities across separate files and sibling suites, out-of-suite failure evidence, nested wrapper failure evidence, malformed XML, empty `<testsuites>`, nested/ambiguous suite structure, declared counts without testcase evidence, inconsistent outcome counts, aggregate count inconsistency, all-skipped output, zero execution, missing/unexpected class coverage, stale wrapper output, ignored outside cleanup override, symlinked cleanup escape and missing emulator environment. |
| `python3 scripts/check-extraction-inventory.py` plus `python3 scripts/test-extraction-inventory-validator.py` | 0 | Schema-2 machine-readable inventory validated: **29 entries**, exact revision `9c6d6792349b01d370aadaa8419fcc357b3cbd4d`, upstream-preserving collision-free target layout, concrete structured target paths, legacy root `app/` reservation and required closure entries present. **6/6 validator regression tests passed** for parent escapes, ambiguous alternatives, exact/nested target collisions and legacy-root collisions. Both validator and regression tests are wired into static CI. |
| Existing static resource/domain scripts (`check-personal-ui`, `check-coach`, `check-payday-plan`, `check-reliability`, `check-forecast`) plus `node --check firestore.test.js` | 0 | Existing baseline static gates pass unchanged after the correction round. |
| Retained hosted AGP XML artifact from run `53221959224` replayed through the Round 3 hardened verifier plus `scripts/connected-test-expectations.json` | 0 | **14 cases, 14 executed, 14 passed, 0 failed, 0 errored, 0 skipped across exactly six required classes**. Per-class counts: ExampleInstrumented 1, LocalDatabaseEncryptionMigration 2, LocalFinanceBackupInstrumented 1, GoogleDriveSyncRuntimeInstrumented 6, GoogleDriveSyncSettingsStoreInstrumented 3, LocalFilesystemSyncTransportInstrumented 1. |
| Missing shared emulator host negative control | nonzero | `run-shared-repository-gradle.sh` refused before Gradle with `FIRESTORE_EMULATOR_HOST is not a local synthetic emulator host`. |

The verifier no longer trusts Gradle's exit code. It requires direct testcase elements, validates recognized testcase/outcome placement recursively, permits ordinary JUnit/AGP metadata (`properties`, `system-out`, `system-err`) without treating text as outcome evidence, rejects hidden/nested outcome markers and unexpected structural test elements, validates internally consistent suite/root counts, tracks testcase class/name identity across the entire invocation (including across files and sibling suites), rejects failure/error/all-skipped output, avoids aggregate/nested double counting, verifies required exact class coverage/per-class execution counts where a baseline is supplied, and prints actual passed/failed/errored/skipped/executed counts. The connected wrapper now deletes only fixed repository-relative `app/build/outputs/androidTest-results/connected/debug`, has no caller-controlled deletion path, and refuses to delete through any symlinked path component. The schema validator distinguishes this static manifest consistency gate from compiler-proven dependency closure, which remains a Phase 0B extraction-trial requirement.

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

### Local preservation recovery rehearsal

A local non-mutating bundle/clean-clone rehearsal passed and is committed as `docs/validation/phase-0a-preservation-rehearsal.md`. Exact rehearsal bundle SHA-256 values: KindBudget all-refs bundle `9af2a8dff8424c7f592a3f370a20b6194908b12dc4ed000109f0249e054c93c8`; Dutiva Économie preservation bundle `a01ad814d78ad4cf146253c132cde57145bd404eef8102302d2fe8e3655100e6`. Recovery produced 29 KindBudget preservation refs including `main` `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf`, plus Dutiva `main` `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` and all six exact modernization heads. This validates the mechanism only; it is not the required founder-approved redundant immutable archive.

## 3. Pull-request stack review result

All six PRs remain open drafts. They are linear ancestors in the order #15, #16, #18, #19, #20, #21. The detailed source-specific audit matrix, including exact implementation/validation references, negative-path gaps and per-layer dispositions, is in `docs/architecture/phase-0a-source-inventory.md` under “Source-specific per-PR audit matrix”. Exact heads:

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

4. **AI quality evidence failed.** Validation 0269 did not pass the deterministic model-benefit gate. The bounded endpoint implementation can remain only as disabled review evidence; it is not approved functionality. Its current implementation does store member-owned endpoint bearer material endpoint-bound in the encrypted vault when configured; that behavior is excluded from backups/exports and must be described accurately rather than falsely simplified as “the core has no credentials”.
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
16. **Hosted Android emulator CI was initially unproven but is no longer unrun.** Final first-round hosted run `53200156852` passed on PR head `d119129c546e84b58b152ef971ce0abd51eadfbf`; `actions/checkout` materialized ephemeral merge commit `fbc3ba085bdcb7661a82db9b4670dc986794f1a2` (`Merge d119129c... into b4fc7f2...`). The emulator job genuinely executed 14/14 tests. The remaining risk is not absence of hosted proof, but that first-round XML validation was weaker than the hardened verifier introduced in the current correction round.

### Low severity / hygiene

17. **`gradlew.bat` differs only in line endings.** Not a functional source divergence, but the preservation inventory must keep the exact blob facts.
18. **Dependency recency noise exists in Flutter resolution.** The workspace lockfile controls current testing, but independent extraction needs explicit lockfile/update policy.
19. **PR evidence artifacts use ephemeral local paths.** Validation documents reference `/home/ubuntu` logs by hash without committing the artifacts; reviewers cannot inspect all raw evidence from git alone.
20. **No full historical secret scan was performed.** Targeted tracked-source scan found no obvious live credential, but this is not a complete historical audit.

## 5. Baseline CI introduced in this branch

The draft branch adds `.github/workflows/baseline.yml` with least-privilege `contents: read`, concurrency cancellation and commit-pinned actions:

1. `static-checks` — Python consistency checks, permanent connected-result verifier regression self-tests, extraction-inventory validation plus validator regressions and Firestore test syntax.
2. `android` — JDK 21 fresh noncached unit tests with strict XML outcome verification, then debug APK and lint; explicitly installs `platforms;android-37.2` and `build-tools;37.0.0` because the project compiles against Android 37.2.
3. `firestore-emulator` — Node 26, JDK 25 for firebase-tools, JDK 21 for Gradle, explicit Android SDK setup, synthetic-emulator endpoint assertions, fresh filtered XML, exact four-class coverage/count verification and retained XML/HTML artifacts.
4. `android-instrumented` — KVM, Android 36 google_apis x86_64 emulator, boot verification, animation disabling, deletion-safe fixed-path cleanup, connected tests and invocation-scoped strict XML verification of exact six-class coverage/counts.

The workflow uses `ubuntu-24.04` rather than floating `ubuntu-latest`; every job records `ImageOS`, `ImageVersion`, kernel and relevant tool versions in its log. GitHub does not offer an immutable hosted-image pin through `runs-on`, so the remaining image drift is explicit and recorded rather than hidden.

Third-party action risk is reduced by using only official `actions/*` commits after the initial emulator-runner action was found unsuitable: the available `reactivecircus/android-emulator-runner` release was old and used Node 12, so the workflow now boots the emulator with direct Android SDK commands instead.

**Round 3 local correction evidence:** the strict verifier passed 21/21 permanent self-tests, replayed retained real AGP XML successfully, and validated the existing fresh ordinary JVM XML shape (**305 cases, 287 executed, 287 passed, 0 failed, 0 errored, 18 skipped across 37 classes**). The inventory checker passed 29 entries and 6/6 validator regression tests. Wrapper deletion-safety tests prove that stale fixed-path output is removed, an outside `CONNECTED_RESULTS_DIR` override cannot delete its marker because the variable is ignored, and a symlinked `app/build` path is refused before deletion while its target marker survives. The exact Round 3 hosted head/run/job/artifact evidence is recorded in the PR body because a run identifier cannot be known before its commit is pushed.

**Prior hosted correction-run evidence:** correction implementation head `2c5d25f1f042671326384539c332c691290bfd07` produced run [`53220566695`](https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53220566695). GitHub's pull-request checkout materialized ephemeral merge revision `26ff6045bbb78460e21f51445337f4d6276e0461` (`Merge 2c5d25f1f042671326384539c332c691290bfd07 into b4fc7f2179452a7d6e6f7769442e22dcf933dfaf`). All four workflow jobs passed:

| Job | Job ID | Exact verified outcome |
| --- | ---: | --- |
| Static consistency checks | `164809929489` | 14/14 verifier regression tests passed, including real AGP aggregate positive and negative false-pass fixtures; extraction inventory validation passed with 28 entries. |
| Firestore emulator contract tests | `164809929715` | Firestore rules `tests 21`, `pass 21`, `fail 0`; shared repository verifier reported **35 cases, 35 executed, 35 passed, 0 failed, 0 errored, 0 skipped across exactly four required classes**. Artifact `18433438341` retained 14 XML/report files. |
| Android emulator regression tests | `164809929775` | Fresh invocation-scoped connected verifier reported **14 cases, 14 executed, 14 passed, 0 failed, 0 errored, 0 skipped across exactly six required classes**. Artifact `18433159247` retained 19 Android-test result files. |
| Android unit tests, APK and lint | `164809929965` | `testDebugUnitTest` itself executed (not `FROM-CACHE`); verifier reported **305 cases, 287 executed, 287 passed, 0 failed, 0 errored, 18 skipped across 37 classes**. APK assembly and lint passed. Artifact `18434296425` retained 102 report/result files. |

Observed hosted runtime facts for that run: Ubuntu 24.04.5, runner image `ubuntu-24.04` version `20261129.29.1`, Node `v26.13.1`, Temurin Java `21.0.13.1`, and Temurin Java `25.0.5.1` where applicable. The exact 18 ordinary-unit skips were the intentional emulator-dependent classes documented above; the same classes executed nonzero in the emulator job. This run is the strongest execution evidence, but it predates the final documentation-only commit that records it; the exact final PR head/run is recorded in the PR body because a run identifier cannot be known before its commit is pushed.

Artifact URLs from run `53220566695`:

- Shared emulator evidence: <https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53220566695/artifacts/18433438341>
- Android instrumented evidence: <https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53220566695/artifacts/18433159247>
- Android unit/build/lint evidence: <https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53220566695/artifacts/18434296425>

**Earlier hosted CI evidence:** the first run of commit `13a04d02cf1aef383d776d70c91ec44b3e76f9db` produced mixed infrastructure evidence. Static consistency checks passed, Devin Review passed, and the Firestore emulator contract job passed. The Android unit/APK/lint job failed before tests because Maven Central returned HTTP 429 while downloading `org.robolectric:nativeruntime-dist-compat:1.0.20`; this was an external dependency-fetch failure, not a test failure. The instrumented job installed the Android image but the emulator could not find the newly created `phase0a` AVD because AVD home discovery differed on the hosted runner; the step then waited for a nonexistent device until its honest 30-minute timeout.

Commit `b76aed3` corrected AVD discovery and enabled Gradle caching. In its hosted run, the Android 36 emulator genuinely booted and executed **14 instrumented tests with 0 failures, 0 errors and 0 skipped**, but the first zero-test verifier misread Gradle's real `<testsuites>` aggregate document. Commit `b777ff8` corrected that parser shape. The final first-round documentation head was `d119129c546e84b58b152ef971ce0abd51eadfbf`. Its hosted run [`53200156852`](https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53200156852) passed all four workflow jobs: **Firestore emulator contract tests** job `164745226290`, **Android emulator regression tests** job `164745226524`, **Static consistency checks** job `164745226586`, and **Android unit tests, APK and lint** job `164745226659`. GitHub's pull-request checkout materialized ephemeral merge revision `fbc3ba085bdcb7661a82db9b4670dc986794f1a2` (`Merge d119129c546e84b58b152ef971ce0abd51eadfbf into b4fc7f2179452a7d6e6f7769442e22dcf933dfaf`). No failure was waived. The independent review correctly noted that this evidence still predates the stricter count/coverage/freshness validator introduced in the current correction round.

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
- The attached independent Phase 0A review was fully addressed as an external review input, but no *new* independent review of this corrected final head has yet occurred. An additional child-session review could not be created because the Workspace returned `out_of_quota`.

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
