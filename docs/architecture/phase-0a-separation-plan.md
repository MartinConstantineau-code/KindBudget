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

The target below is a post-approval target, not a Phase 0A file move. Keeping familiar paths where practical lowers extraction risk, but names can be product-neutralized later once the founder makes branding/license decisions.

```text
MartinConstantineau-code/KindBudget/
├── apps/
│   └── economie/                  # Flutter product app, Android first
├── legacy/
│   └── kindbudget-android/        # preserved Kotlin/Compose implementation, reference/migration adapter
├── core/
│   ├── dutiva-core/               # trimmed Rust core: shared storage/errors/http/time + economie modules only
│   └── dutiva-sqlcipher/          # SQLCipher/libtomcrypt static crypto provider
├── packages/
│   ├── dutiva_bridge/             # product-only Flutter Rust Bridge adapter and generated bindings
│   ├── dutiva_access/             # generic sensory/access settings, trimmed to shared machinery
│   ├── dutiva_design/             # generic design tokens/components needed by Économie
│   ├── dutiva_files/              # generic file support required by vault package
│   ├── dutiva_l10n/               # generic localization machinery + Économie/shared strings only
│   ├── dutiva_vault/              # native secure-key recovery/reset support
│   └── dutiva_web/                # browser vault/origin support, if web remains a target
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
| Existing Android/Kotlin product | `KindBudget/main` `b4fc7f2` | `legacy/kindbudget-android/` after approval | `apps/kindbudget/` remains immutable historical snapshot | No retirement or deletion proposed. |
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
| `apps/economie/` | `apps/economie/` | Extract product app; remove monorepo workspace assumptions. | `flutter analyze`, `flutter test`, Android build, browser/WASM build when capability gates exist. |
| `core/dutiva-core/src/economie.rs` | `core/dutiva-core/src/economie.rs` | Extract exact-money ledger. | Rust unit tests, exact-money/property tests. |
| `core/dutiva-core/src/economie_activity.rs` | same relative path | Extract deterministic facts/pace. | Core tests plus golden factual outputs. |
| `core/dutiva-core/src/economie_backup.rs` | same relative path | Extract backup/restore/CSV/artifact logic. | Backup round-trip, conflict, crash/retry and tamper tests. |
| `core/dutiva-core/src/economie_facade.rs` | same relative path | Extract product facade. | Product-feature composition test. |
| `core/dutiva-core/src/economie_ai.rs` | same relative path | Extract only as disabled/reviewable implementation evidence. | AI-off-by-default test; no product enablement. |
| `core/dutiva-core/src/migrations/economie/` | same relative path | Extract append-only schema migrations. | migration checksum/open/downgrade-refusal tests. |
| shared `core/dutiva-core` infrastructure (`error`, `store`, `http`, `model_api`, safety/time/support modules actually referenced) | trimmed `core/dutiva-core` | Extract only after compiler-driven dependency closure; do not copy unrelated product modules. | `cargo clippy/test` with `--no-default-features --features economie`; prove no unrelated feature modules compile. |
| `core/dutiva-sqlcipher/` | same relative path | Extract storage crypto provider. | native SQLCipher open/wrong-key/corruption tests. |
| `packages/dutiva_bridge/rust/src/api/economie.rs` | same relative path | Extract product bridge API. | regenerate FRB surface; compile native and WASM. |
| `packages/dutiva_bridge/rust/src/frb_generated_economie.rs` and `lib/src/rust_economie/` | same relative paths | Regenerate, not hand-copy as authority. | committed-output diff check. |
| `packages/dutiva_access/` | `packages/dutiva_access/` | Extract generic access machinery needed by app; prune unrelated product assumptions if present. | package tests. |
| `packages/dutiva_design/` | `packages/dutiva_design/` | Extract tokens/components needed by app. | package tests, light/dark contrast checks. |
| `packages/dutiva_l10n/` | `packages/dutiva_l10n/` | Extract localization machinery plus Économie/shared strings only; do not copy unrelated product catalogues. | EN/fr parity and placeholder tests. |
| `packages/dutiva_files/` | `packages/dutiva_files/` | Extract only because `dutiva_vault` depends on it. | package tests. |
| `packages/dutiva_vault/` | `packages/dutiva_vault/` | Extract native secure-store recovery/reset support. | targeted native-key tests and platform matrix plan. |
| `packages/dutiva_web/` | `packages/dutiva_web/` | Extract only if browser target remains approved; otherwise defer. | real-browser persistence matrix before claims. |
| `tool/` bridge/build/check scripts actually needed | `tool/` | Extract minimal pinned validation/build scripts, not whole platform gate suite. | clean-checkout CI. |
| `.github/` or `.gitlab-ci.yml` platform configuration | `.github/workflows/` | Do not copy wholesale; design independent required checks. | GitHub Actions evidence on independent repo. |
| `docs/wiki`, ADRs, validation records | `docs/` | Copy only relevant excerpts as historical evidence with source SHAs; do not import platform authority wholesale. | documentation provenance review. |
| `apps/kindbudget/` in platform | nowhere new | Do not extract; it duplicates standalone KindBudget except `gradlew.bat` line endings. | duplicate comparison remains documented. |
| unrelated product apps/packages/backends | nowhere | Exclude. | manifest proves absence. |
| legacy `KindBudget` root implementation | `legacy/kindbudget-android/` in a later approved move, or root during transition | Preserve exactly; eventually move only if needed for workspace clarity. | Android baseline remains green before and after any move. |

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

Must not own:

- rendering, navigation, platform share sheets, notifications, widgets, permissions or account UI;
- provider credentials for outside services;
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

1. static consistency checks and JavaScript syntax check;
2. JDK 21 Android unit/Robolectric tests, debug APK assembly and lint;
3. Firestore emulator rules and shared-repository emulator tests using JDK 25 for firebase-tools and JDK 21 for Gradle;
4. Android 36 emulator instrumented tests, with a post-run XML verifier that fails if Gradle prints success but zero tests actually ran.

Branch protection is **not** changed in Phase 0A. Proposed future required checks are all four jobs. The emulator job may initially be informational if hosted Android virtualization proves flaky, but it must not be silently removed; any waiver needs a recorded reason.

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

## 9. Sequence for Phase 0B, if approved

1. Founder reviews Phase 0A and explicitly answers go/no-go, license, product naming, application-ID/update path, preservation namespace and target-platform questions.
2. Create immutable preservation refs/bundles for both baselines and the six PR heads; verify clean-clone recovery.
3. Land or otherwise stabilize the six stacked PRs only through founder-approved review. Do not retarget or delete them mechanically.
4. Create extraction branch in KindBudget from the approved baseline.
5. Extract the minimal compiler-driven source closure in small commits according to the manifest.
6. Establish independent Rust/pub workspaces and lockfiles; remove monorepo-relative assumptions.
7. Regenerate bindings and prove exact output freshness.
8. Run clean-checkout CI and fix only extraction integration defects; do not redesign the app in the same step.
9. Build migration mapping/fixtures and dry-run evidence.
10. Only after feature parity and migration acceptance, propose any user-visible beta/cutover.

## 10. Rollback plan

At every point before user cutover:

- The original KindBudget repository history remains unchanged and buildable.
- The Dutiva platform history, PR refs and topic branches remain unchanged.
- The independent extraction branch can be abandoned without affecting either source.
- The legacy Android app remains the authoritative working implementation for existing users.
- No production Firebase, Google Drive vault, signing key, app-store listing, package identity or user database is touched.

If a migration rehearsal fails after import into a synthetic replacement vault, rollback means discarding the synthetic target and restoring/reopening the untouched legacy source. There is no in-place destructive migration design.

## 11. Acceptance criteria for independent architecture readiness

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

## 12. Public site/catalog continuity

The Dutiva public site can continue to present or link the budgeting product through static product metadata and external links. It must not compile against, fetch from or depend on the independent product repository. A link is presentation only. Any shared design language must be copied/versioned deliberately, not imported through a live monorepo dependency.

## 13. Open founder decisions

1. Go/no-go for Phase 0B extraction.
2. Whether the independent product legally remains KindBudget, Dutiva Économie, or another approved name.
3. License/copyright text for the independent repository.
4. Whether the future Android update path keeps the legacy application ID/signing lineage or uses explicit encrypted export/import into a different application ID.
5. Whether browser, Windows, Linux and iOS are active targets now or deferred behind Android-first evidence.
6. Whether `dosync/1` compatibility is required, replaced, or explicitly deferred.
7. Whether tracked media/assets may remain public or must be replaced with synthetic evidence.
