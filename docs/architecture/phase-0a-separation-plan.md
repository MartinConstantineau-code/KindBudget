# Phase 0A separation plan — independent KindBudget architecture

**Status:** proposed plan for founder review; not an approved cutover  
**Date:** 2027-01-01  
**Decision required before Phase 0B:** explicit founder go/no-go.

## 1. Decision in plain language

KindBudget should become independently maintainable in `MartinConstantineau-code/KindBudget`, following the same practical pattern as PocketForge Studio: one repository, one product, reproducible validation, and no hidden dependence on a second monorepo checkout.

This does **not** mean throwing away the newer Dutiva Économie work. The newer Flutter/Rust implementation is the architectural starting point for the future product. The existing Android/Kotlin app remains the working legacy implementation and migration reference until the replacement is feature- and migration-complete.

Nothing in this document changes branding, distribution identity, application IDs, production data, deployed backends or the outstanding Dutiva pull requests.

## 2. Non-negotiable boundaries

1. **Zero data loss beats replacement speed.** Unsupported or ambiguous legacy data is refused/quarantined, never dropped, rounded, guessed or silently merged.
2. **The Rust core owns financial authority.** Flutter, Kotlin, widgets, notifications, sharing, screen capture and browser code are adapters only.
3. **Local-first remains the default.** No mandatory account, Firebase, hosted AI, bank/provider connection or cross-product data sharing.
4. **Exact money is integer minor units.** Floating-point money is prohibited outside controlled display/input boundaries; conversion is centralized and evidence-tested.
5. **No unrelated Dutiva products.** Shared generic foundations may be extracted, but Invest, Wellness, HR, Careers, Press, Ops, Sentinel, Library, Intelligence/Nova/GenAI and assistant-product modules do not belong in KindBudget.
6. **No dependency-on-main.** The independent repository cannot refer to a sibling checkout, monorepo-relative path, mutable branch, unpublished local artifact or unversioned generated blob.
7. **AI remains off by default.** The bounded member-endpoint implementation is reviewable evidence, not an approved product feature; validation 0269 failed the model-benefit gate.
8. **The legacy app is not rewritten in place.** It remains buildable and usable as reference/migration evidence while the Rust/Flutter replacement is extracted behind explicit gates.

## 3. Target repository shape

The target below is the single authoritative non-destructive trial layout, not a Phase 0A file move. It preserves upstream-relative Flutter/Rust paths (`apps/economie/`, `core/dutiva-core/`, `core/dutiva-sqlcipher/`, `core/dutiva-types/`, `packages/dutiva_*/`) to minimize import and generator rewrites. The existing Kotlin implementation remains at repository-root `app/`; a later move to `legacy/kindbudget-android/` is optional, non-authoritative in Phase 0A and requires separate founder approval. Product/package names and legacy app location must not change as part of the extraction trial.

```text
MartinConstantineau-code/KindBudget/
├── apps/
│   └── economie/                  # Flutter product app, Android first
├── app/                           # existing Kotlin/Compose implementation remains in place during the trial
├── core/
│   ├── dutiva-core/               # trimmed Rust core: shared storage/errors/http/time + economie modules only
│   ├── dutiva-sqlcipher/          # SQLCipher/libtomcrypt static crypto provider
│   └── dutiva-types/              # initially required by the bridge manifest; reassess only after deliberate adapter trimming
├── packages/
│   ├── dutiva_bridge/             # product-only Flutter Rust Bridge adapter and generated bindings
│   ├── dutiva_access/             # generic sensory/access settings, trimmed to shared machinery
│   ├── dutiva_design/             # generic design tokens/components needed by Économie
│   ├── dutiva_files/              # generic file support required by vault package
│   ├── dutiva_l10n/               # generic localization machinery + Économie/shared strings only
│   ├── dutiva_vault/              # native secure-key recovery/reset support
│   └── dutiva_web/                # conditional browser/device vault stubs; browser deployment may still be deferred
├── tool/                          # pinned build, generation, validation and extraction verification scripts
├── docs/
├── .github/workflows/
├── Cargo.toml / Cargo.lock        # independent Rust workspace and lockfile
├── pubspec.yaml / pubspec.lock    # independent Dart pub workspace and lockfile
└── README.md / LICENSE            # license decision required before distribution
```

### Why not copy the monorepo wholesale

The platform monorepo contains multiple unrelated products, backends and product-specific assistant machinery. Copying it wholesale would create a second monorepo and preserve the exact problem Phase 0A is meant to solve. The correct extraction is a product-scoped subset with a reproducible manifest and compiler evidence that unrelated modules are absent.

## 4. Source-of-truth and ownership matrix

| Component | Phase 0A truth | Proposed independent truth | Dutiva platform after separation | Notes |
| --- | --- | --- | --- | --- |
| Existing Android/Kotlin product | `KindBudget/main` `b4fc7f2` | Repository-root `app/` during the trial; optional later `legacy/kindbudget-android/` move only after separate approval | `apps/kindbudget/` remains immutable historical snapshot | No retirement or deletion proposed. |
| Économie Flutter app | Pending PR stack tip `9c6d6792` | `apps/economie/` after extraction approval | Original history preserved in platform/PR refs | No product cutover until parity/migration gates pass. |
| Rust exact ledger | Pending PR stack tip `9c6d6792` | `core/dutiva-core/` trimmed product workspace | Platform copy becomes historical/upstream reference | Include only shared infrastructure plus `economie*` modules. |
| Flutter Rust Bridge | Pending PR stack tip `9c6d6792` | `packages/dutiva_bridge/` product-only generated surface | Platform copy becomes historical/upstream reference | Regenerate and diff-check in independent repo. |
| Design/l10n/access/vault/web foundations | Platform packages at PR tip | Selectively extracted generic packages | Platform may keep its own copies | Shared foundations must not copy unrelated product catalog strings or modules. |
| Sync protocol | Legacy `dosync/1` implementation in KindBudget | Initially reference only; future Rust design requires separate decision | No dependency | Do not promise compatibility without protocol review. |
| Public Dutiva site/catalog | Dutiva platform | Independent product metadata/page or external link target | May continue linking to independently released product | Linking must not create build coupling. |
| Product name/branding | Existing KindBudget/Dutiva Économie evidence | Unchanged pending founder decision | Unchanged | Repository separation is not a renaming decision. |

## 5. Extraction manifest proposal

The exact extraction commit must carry a machine-readable manifest with source SHA, source path, destination path, disposition and required tests. Initial proposed manifest:

| Source at PR #21 `9c6d6792` | Proposed destination | Disposition | Required validation |
| --- | --- | --- | --- |
| `apps/economie/` | `apps/economie/` | Extract product app at its upstream-relative path; remove monorepo workspace assumptions without product/package renaming in the trial. | `flutter analyze`, `flutter test`, Android build, browser/WASM build when capability gates exist. |
| `core/dutiva-core/src/economie.rs` | `core/dutiva-core/src/economie.rs` | Extract exact-money ledger. | Rust unit tests, exact-money/property tests. |
| `core/dutiva-core/src/economie_activity.rs` | `core/dutiva-core/src/economie_activity.rs` | Extract deterministic facts/pace. | Core tests plus golden factual outputs. |
| `core/dutiva-core/src/economie_backup.rs` | `core/dutiva-core/src/economie_backup.rs` | Extract backup/restore/CSV/artifact logic. | Backup round-trip, conflict, crash/retry and tamper tests. |
| `core/dutiva-core/src/economie_facade.rs` | `core/dutiva-core/src/economie_facade.rs` | Extract product facade. | Product-feature composition test. |
| `core/dutiva-core/src/economie_ai.rs` and `core/dutiva-core/src/migrations/economie/0003_ai_insights.sql` | `core/dutiva-core/src/economie_ai.rs` and `core/dutiva-core/src/migrations/economie/0003_ai_insights.sql` | Founder chooses one concrete extraction disposition before Phase 0B: (a) preserve schema/credential behavior only as disabled, testable implementation evidence; (b) isolate it behind an explicit removable feature/adapter; or (c) remove it with a migration that verifiably drops local AI settings/audit rows. No silent inclusion as a live feature. | AI-off-by-default test; backup exclusion test; no network/product enablement; migration test for chosen disposition. |
| `core/dutiva-core/src/migrations/economie/` | `core/dutiva-core/src/migrations/economie/` | Extract append-only schema migrations. | migration checksum/open/downgrade-refusal tests. |
| shared `core/dutiva-core` infrastructure (`error`, `store`, `http`, `model_api`, safety/time/support modules actually referenced) | `core/dutiva-core/src/` | Extract only after compiler-driven dependency closure; do not copy unrelated product modules. | `cargo clippy/test` with `--no-default-features --features economie`; prove no unrelated feature modules compile. |
| `core/dutiva-sqlcipher/` | `core/dutiva-sqlcipher/` | Extract storage crypto provider. | native SQLCipher open/wrong-key/corruption tests. |
| `core/dutiva-types/` | `core/dutiva-types/` | Include initially because `packages/dutiva_bridge/rust` declares it as a non-optional path dependency; reassess only through explicit adapter trimming. | `cargo metadata` and clean extraction compile prove no dangling path dependency. |
| `core/dutiva-speech/` and `core/dutiva-jxl/` | no destination | Exclude; trim the optional bridge/core feature references that point at them. | `cargo metadata` proves neither package nor dangling feature reference exists. |
| `packages/dutiva_bridge/rust/src/api/economie.rs` | `packages/dutiva_bridge/rust/src/api/economie.rs` | Extract product bridge API. | regenerate FRB surface; compile native and WASM. |
| `packages/dutiva_bridge/rust/src/frb_generated_economie.rs` and `packages/dutiva_bridge/lib/src/rust_economie/` | `packages/dutiva_bridge/rust/src/frb_generated_economie.rs` and `packages/dutiva_bridge/lib/src/rust_economie/` | Regenerate, not hand-copy as authority. | committed-output diff check. |
| `packages/dutiva_access/` | `packages/dutiva_access/` | Extract generic access machinery needed by app; prune unrelated product assumptions if present. | package tests. |
| `packages/dutiva_design/` | `packages/dutiva_design/` | Extract tokens/components needed by app. | package tests, light/dark contrast checks. |
| `packages/dutiva_l10n/` | `packages/dutiva_l10n/` | Extract localization machinery plus Économie/shared strings only; do not copy unrelated product catalogues. | EN/fr parity and placeholder tests. |
| `packages/dutiva_files/` | `packages/dutiva_files/` | Extract only because `dutiva_vault` depends on it. | package tests. |
| `packages/dutiva_vault/` | `packages/dutiva_vault/` | Extract native secure-store recovery/reset support. | targeted native-key tests and platform matrix plan. |
| `packages/dutiva_web/` | `packages/dutiva_web/` | Extract the package because the app imports it unconditionally; browser deployment may be deferred while conditional device/web stubs remain. | Device compile uses stub path; real-browser persistence matrix before any web claim. |
| `tool/` bridge/build/check scripts actually needed | `tool/` | Extract minimal pinned validation/build scripts, not whole platform gate suite. | clean-checkout CI. |
| `.github/` or `.gitlab-ci.yml` platform configuration | `.github/workflows/` | Do not copy wholesale; design independent required checks. | GitHub Actions evidence on independent repo. |
| `docs/wiki`, ADRs, validation records | `docs/` | Copy only relevant excerpts as historical evidence with source SHAs; do not import platform authority wholesale. | documentation provenance review. |
| `apps/kindbudget/` in platform | no new destination | Do not extract; it duplicates standalone KindBudget except `gradlew.bat` line endings. | duplicate comparison remains documented. |
| unrelated product apps/packages/backends | no destination | Exclude. | manifest proves absence. |
| legacy `KindBudget` root implementation | `app/` during the extraction trial | Preserve exactly in place; `legacy/kindbudget-android/` is only an optional later move requiring separate founder approval and is not part of the default trial layout. | Android baseline remains green before and after any separately approved move. |

## 6. Package boundaries

### Rust core — authoritative

Owns:

- exact ledger state and invariants;
- integer minor-unit arithmetic and currency validation;
- civil-date/timezone financial rules;
- operation receipts/idempotency;
- reconciliation and balance effects;
- recurring rules and occurrence outcomes;
- deterministic Activity facts;
- migrations and schema compatibility;
- encrypted logical backup/restore, CSV, artifact receipts;
- vault identity, tombstones and conflict/refusal semantics;
- any future synchronization protocol;
- deterministic AI safety validation if AI is ever approved.

Current implementation fact that must not be misstated: the disabled member-endpoint AI implementation can store a **member-owned endpoint bearer credential** in the encrypted SQLCipher vault (`economie_ai_settings.endpoint_key` in migration `0003_ai_insights.sql`). Its exact current boundary is: endpoint-bound storage, consent reset and credential clearing when the normalized endpoint changes, explicit local clear, no logical backup/CSV export of AI settings/credentials/audit rows, and local audit metadata limited to host/model/context hash/byte counts/outcome rather than credential, prompt, response or transaction text. No product telemetry is established by this implementation. Clearing local state does not revoke the credential at the member's endpoint/provider; revocation is the member's external action. The threat model must therefore state that compromise of the vault encryption key can compromise the endpoint credential, and that an explicitly consented endpoint receives the bounded financial context needed for evaluation. This is not a Dutiva/provider-owned credential and not authorization to enable external inference. Whether this implementation is preserved as disabled testable behavior, isolated behind a stronger adapter, or removed is an explicit extraction decision; simply claiming the core has no credentials is inaccurate.

Must not own:

- rendering, navigation, platform share sheets, notifications, widgets, permissions or account UI;
- Dutiva-controlled provider credentials for outside services (those belong in a product-owned backend/gateway, never this client);
- automatic financial action authority;
- product branding decisions.

### Flutter/Dart — adaptive thin client

Owns:

- Android-first adaptive UI, then capability-evidenced desktop/browser/iOS targets;
- calm bilingual presentation, accessibility settings and platform-native behavior;
- collection of user input and display of core-produced facts;
- platform file/share/download handoff;
- explicit consent UI and local settings;
- narrow `EconomieCorePort` seam for tests.

Must not own:

- ledger arithmetic, reconciliation decisions, migration semantics or conflict resolution;
- hidden network calls or automatic AI invocation;
- financial authority in fake/test ports beyond test fixtures.

### Kotlin/native Android — adapters and legacy reference

Retains two separate roles:

1. The current Kotlin/Compose app remains the production-history/reference implementation and migration source.
2. Future native adapters may implement Android-only capabilities: widgets, exact alarms/notifications, receipts/share intents, consent-based screen capture, Android Keystore integration and file picking. They must call core contracts or export/import evidence rather than reimplementing money rules.

### Other languages

- TypeScript/Node is justified now only for Firestore emulator rule tests in the legacy baseline.
- Swift may be justified later for iOS keychain/share/widget adapters only after an iOS target is approved.
- Go is not currently justified.
- No language is added merely for uniformity.

## 7. Migration design requirements

A real migration is outside Phase 0A. The following gates are required before any user-visible migration trial.

### Inputs

1. Live legacy Android Room/SQLCipher database, version 4.
2. `KINDBUDGET-LOCAL-BACKUP-1` full-fidelity encrypted local backup.
3. `KINDBUDGET-BACKUP-1` cloud/Firestore-owner encrypted backup.
4. Optional `dosync/1` vault objects and device metadata.
5. Legacy CSV/export artifacts only as user evidence, not authoritative migration input.

### Required mapping evidence

For every input collection and field, the migration spec must state one of:

- exact supported mapping;
- supported lossless transformation with inverse evidence;
- preserved-but-inactive evidence storage;
- unsupported/refused with user-facing explanation.

The mapping must preserve exact integer cents/basis points, currency, owner scope, IDs or deterministic ID lineage, timestamps, civil-date semantics, recurring rules/period keys, account balance effects, reconciliation cutoffs, tombstones, revision/conflict evidence, transaction groups and relationship integrity.

### Package identity and cryptographic boundary

The legacy app ID (`com.aistudio.kindbudget.nvqrmp`) and modern Android ID (`ca.dutiva.economie`) are different Android sandboxes. A new package cannot read the old app's Android Keystore-wrapped database key or private files. Direct database migration is therefore impossible unless both are shipped as the same application ID/signing lineage, which is a separate release-trust decision.

The safe default path is:

1. legacy app creates a user-authorized encrypted portable backup;
2. user explicitly imports that backup into the replacement;
3. replacement decrypts with the user-entered passphrase in memory;
4. migration dry-run reports exact collection/document counts, supported/refused rows, financial control totals and conflicts;
5. user reviews and confirms;
6. atomic import commits all rows or none;
7. receipt records counts, hashes, source format/version, destination schema and outcome;
8. original backup/device data remains untouched;
9. repeated startup and retry resume/idempotency tests prove no duplicates.

### Mandatory tests before cutover approval

- Synthetic encrypted fixtures for every schema/payload version and collection.
- Exact count and financial reconciliation control totals before/after.
- Fractional-cent legacy decimal payload refusal.
- Oversized/out-of-range amount refusal, including mismatch between legacy registered-planning bounds and modern ledger bounds.
- Missing relationship, duplicate name, archived dependency, currency mismatch and unsupported enum refusal.
- Tombstone/recreation and conflict-evidence preservation.
- Retry after process death before preview, after preview, mid-decrypt, mid-transaction, post-commit and post-receipt.
- Same backup imported twice: idempotent identical-row reporting, never duplicate financial effects.
- Different-owner/different-vault merge: explicit confirmation and lineage preservation.
- Backup restore onto non-empty replacement: conflict preview and whole-import refusal.
- Rollback/recovery drill proving the legacy backup still restores into the legacy implementation.
- Repeated startup with encrypted store and wrong-key/corruption negative controls.
- No real user data in development or CI.

## 8. Baseline protection requirements

### Current Android baseline gates introduced in this draft PR

The draft PR adds `.github/workflows/baseline.yml` with revision-pinned actions and four independent jobs:

1. static consistency checks, JavaScript syntax check and permanent verifier regression self-tests;
2. JDK 21 Android unit/Robolectric tests with fresh noncached test execution and strict XML outcome verification, then debug APK assembly and lint;
3. Firestore emulator rules and shared-repository emulator tests using JDK 25 for firebase-tools and JDK 21 for Gradle, explicit Android SDK setup, synthetic-emulator endpoint assertions, fresh filtered XML, exact four-class coverage/executed counts and retained XML/HTML artifacts;
4. Android 36 emulator instrumented tests, with invocation-scoped fresh XML verification of actual testcase outcomes, exact required class coverage, executed counts and zero failures/errors.

Branch protection is **not** changed in Phase 0A. Proposed future required checks are all four jobs. The emulator job must not be silently removed or treated as passing by absence; any temporary infrastructure waiver needs a founder-visible recorded reason and does not count as execution evidence.

### Future Rust/Flutter gates required after extraction

- `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test` for the product feature.
- Product feature-composition check proving only Économie/shared modules compile.
- `cargo deny check advisories bans sources` or equivalent vulnerability/license/source policy.
- Flutter format/analyze/test for app and every extracted package.
- Native Rust bridge build for Android arm64-v8a/x86_64 and Linux; WASM bridge build when web remains in scope.
- FRB generated-output freshness check.
- EN/fr string parity, placeholder parity and no-hardcoded-user-string checks.
- Accessibility/contrast/reduced-motion widget tests.
- Migration, backup/restore, crash/retry and repeated-startup tests.
- Dependency and secret scanning with tracked suppressions.
- Real Android emulator/device tests before release claims; browser matrix before web claims; iOS only after concrete target approval.

## 9. Distinct authorization gates

These gates are deliberately separate. Approval of one does not imply approval of the next.

| Gate | What it authorizes | What it does not authorize | Required evidence/decision |
| --- | --- | --- | --- |
| 0. Phase 0A review acceptance | Continue planning and prepare preservation/extraction machinery. | Extraction, ownership transfer, migration or cutover. | Independent review accepts corrected Phase 0A evidence; founder explicitly says go. |
| 1. Preservation authorization | Create immutable refs, tags, bundles and clean-clone recovery evidence. | Deleting/closing/retargeting PRs or changing production source behavior. | Founder approves preservation namespace/storage; bundle verification and hashes recorded. |
| 2. Extraction-trial authorization | Copy/trim source into a non-sole-source KindBudget branch and iterate on compile/CI integration. | Treating KindBudget as the only active write target, retiring Dutiva copies or touching user data. | Founder approves exact manifest, license direction, AI disposition and target-platform scope after Gate 1. |
| 3. Repository-ownership activation | Make `MartinConstantineau-code/KindBudget` the sole active write target for future budgeting development; Dutiva copies become preserved upstream/history. | Production migration, app-store/package change, user cutover or deletion of upstream evidence. | Clean extraction rehearsal, independent CI, license/application-identity decisions and rollback evidence accepted. |
| 4. Migration-trial authorization | Build and test synthetic legacy import/migration rehearsals. | Real-user migration or production data access. | Feature-parity gap plan, importer spec, synthetic fixtures, rollback/recovery and exact-count evidence accepted. |
| 5. Production cutover approval | Any user-visible beta, production migration, package/signing/update-path change or retirement decision. | Nothing is implicit; each operational action needs its own concrete approval. | Migration acceptance, security/privacy review, release evidence and explicit founder approval for the exact action. |

Until Gate 3, the current KindBudget Android implementation and the Dutiva platform PR stack remain the preserved sources of their respective implementations; an extraction branch is a trial copy, not sole truth. Even after Gate 3, Gates 4 and 5 remain separate.

## 10. Sequence for Phase 0B, if approved

1. Founder reviews Phase 0A and explicitly answers go/no-go, license, product naming, application-ID/update path, preservation namespace, AI extraction disposition and target-platform questions.
2. Gate 1: create immutable preservation refs/bundles for both baselines and the six PR heads; verify clean-clone recovery. The local mechanism rehearsal in `../validation/phase-0a-preservation-rehearsal.md` passed, but it is not itself Gate 1 because it is local-only and not founder-controlled redundant storage.
3. Land or otherwise stabilize the six stacked PRs only through founder-approved review. Do not retarget or delete them mechanically.
4. Gate 2: create an extraction-trial branch in KindBudget from the approved baseline. This branch is not yet sole source of truth.
5. Extract the minimal compiler-driven source closure in small commits according to the manifest.
6. Establish independent Rust/pub workspaces and lockfiles; remove monorepo-relative assumptions.
7. Regenerate bindings and prove exact output freshness.
8. Run clean-checkout CI and fix only extraction integration defects; do not redesign the app in the same step.
9. Gate 3: only after the extraction trial and rollback evidence are accepted, activate independent repository ownership.
10. Gate 4: build migration mapping/fixtures and dry-run evidence.
11. Gate 5: only after feature parity and migration acceptance, propose any user-visible beta/cutover as a separately approved action.

## 11. Rollback plan

At every point before user cutover:

- The original KindBudget repository history remains unchanged and buildable.
- The Dutiva platform history, PR refs and topic branches remain unchanged.
- The independent extraction branch can be abandoned without affecting either source.
- The legacy Android app remains the authoritative working implementation for existing users.
- No production Firebase, Google Drive vault, signing key, app-store listing, package identity or user database is touched.

If a migration rehearsal fails after import into a synthetic replacement vault, rollback means discarding the synthetic target and restoring/reopening the untouched legacy source. There is no in-place destructive migration design.

## 12. Acceptance criteria for independent architecture readiness

The independent architecture is ready for implementation review only when all are true:

- Clean checkout builds without `dutiva-platform` present.
- No path dependency escapes the repository.
- Every external dependency is versioned and lockfile-controlled.
- Generated bindings are reproducible and freshness-checked.
- No unrelated Dutiva product source is present.
- Rust core tests, Flutter tests, Android build, migration fixture tests and security scans run in CI.
- Legacy import refuses unsupported data safely and reconciles exact supported fixture totals.
- License and branding ownership are explicit.
- The founder has approved the preservation bundle and application identity strategy.

## 13. Public site/catalog continuity

The Dutiva public site can continue to present or link the budgeting product through static product metadata and external links. It must not compile against, fetch from or depend on the independent product repository. A link is presentation only. Any shared design language must be copied/versioned deliberately, not imported through a live monorepo dependency.

## 14. Open founder decisions

1. Go/no-go for Phase 0B extraction.
2. Whether the independent product legally remains KindBudget, Dutiva Économie, or another approved name.
3. License/copyright text for the independent repository.
4. Whether the future Android update path keeps the legacy application ID/signing lineage or uses explicit encrypted export/import into a different application ID.
5. Whether browser, Windows, Linux and iOS are active targets now or deferred behind Android-first evidence.
6. Whether `dosync/1` compatibility is required, replaced, or explicitly deferred.
7. Whether tracked media/assets may remain public or must be replaced with synthetic evidence.
8. Which disabled-AI extraction disposition is approved: preserve schema/credential behavior only as disabled test evidence, isolate it behind a removable feature/adapter, or remove it with a verified migration. None of these choices enables AI.
