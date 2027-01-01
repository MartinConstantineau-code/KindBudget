# Phase 0A source inventory — KindBudget / Économie separation

**Status:** draft audit evidence for founder review  
**Audit date:** 2027-01-01  
**Auditor:** Devin session `a1ecb64c168345b1965de8d08509f595`  
**Scope:** audit and preservation only. No pull request was merged, closed, retargeted or deleted; no production data, deployment, credential or application identity was changed.

## 1. Verified source baselines

Both repositories were already present locally and were re-read at execution start. The six GitHub pull-request refs were fetched into `refs/remotes/pr/*` before comparison.

| Source | Verified revision | Role | Result |
| --- | --- | --- | --- |
| `MartinConstantineau-code/KindBudget` `main` / `origin/main` | `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` | Original Android/Kotlin/Compose implementation | Matches the execution-brief baseline. |
| `MartinConstantineau-code/dutiva-platform` `main` / `origin/main` | `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` | Platform monorepo and newer Flutter/Rust implementation | Matches the execution-brief baseline. |
| `dutiva-platform/apps/kindbudget` at platform `main` | embedded in `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` | Transitional imported Android snapshot | Same tracked-path set as standalone KindBudget. |

### Reproducible duplicate comparison

Commands used, from the two repository roots:

```sh
git ls-tree -r HEAD                                   # in KindBudget
git ls-tree -r HEAD apps/kindbudget                   # in dutiva-platform
```

The comparison normalized the `apps/kindbudget/` prefix away and compared `(blob SHA, file mode)` by path. Result:

- standalone KindBudget tracked files: **281**
- platform `apps/kindbudget` tracked files: **281**
- common paths: **281**
- paths only in standalone KindBudget: **0**
- paths only in platform `apps/kindbudget`: **0**
- paths with different blob or mode: **1** — `gradlew.bat`

Exact `gradlew.bat` difference:

| Copy | Blob | Mode | Bytes | Line endings |
| --- | --- | --- | ---: | --- |
| `KindBudget/gradlew.bat` | `e509b2dd8fe5579a5954a2c28633ad914cd1c225` | `100644` | 2,896 | 93 CRLF lines |
| `dutiva-platform/apps/kindbudget/gradlew.bat` | `c4bdd3ab8e3ccd2ac3a2bc0db0f856f16b79ef39` | `100644` | 2,803 | 93 LF-only lines |

This reproduces the prior 280-identical-blob finding. File modes otherwise matched. No generated build output is tracked in either Android implementation, but KindBudget does track `node_modules/.package-lock.json` plus runtime-installed `node_modules` content locally; the committed source inventory is based on `git ls-tree`, not the untracked working tree.

## 2. Outstanding Économie modernization stack

All six pull requests remain open drafts. GitHub reports each as mergeable into its stacked base. The only check visible on every PR is **Devin Review — passed**; no compile, unit-test, emulator, browser or native CI check is visible on the GitHub PRs.

| PR | Head SHA | Base branch | Scope | Ancestry / size relative to platform `main` | Independent audit status |
| --- | --- | --- | --- | --- | --- |
| [#15](https://github.com/MartinConstantineau-code/dutiva-platform/pull/15) | `970fb878735fd8e8a223ca2858d3d7550948ba72` | `main` | Ledger essentials | 1 commit ahead; 22 files | Draft/local evidence only. |
| [#16](https://github.com/MartinConstantineau-code/dutiva-platform/pull/16) | `7787972f19d546855b0aeb1ba479632e644d3179` | `devin/1798598515-economie-r1-ledger` | Planning operations | 2 commits ahead; 31 files | Draft/local evidence only. |
| [#18](https://github.com/MartinConstantineau-code/dutiva-platform/pull/18) | `3af1785f244805ba79703399452bb5c07d93825d` | `devin/1798610400-economie-r1-planning` | History, export and recovery | 3 commits ahead; 45 files | Draft/local evidence only. |
| [#19](https://github.com/MartinConstantineau-code/dutiva-platform/pull/19) | `0bf152cb401b0a2a195801d1e51ddf7f2b417620` | `devin/1798611716-economie-r1-history-data` | Deterministic Activity intelligence | 4 commits ahead; 51 files | Draft/local evidence only. |
| [#20](https://github.com/MartinConstantineau-code/dutiva-platform/pull/20) | `713c0ad12798679f89ab7100de7baf4281a09562` | `devin/1798615256-economie-r1-activity` | Bounded AI insight evidence | 5 commits ahead; 63 files | Draft/local evidence; AI benefit gate failed. |
| [#21](https://github.com/MartinConstantineau-code/dutiva-platform/pull/21) | `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` | `devin/1798619585-economie-r1-ai` | Validation, polish and accessibility | 6 commits ahead; 68 files | Draft/local evidence only. |

Verified ancestry:

```text
main fa29fc1e
  └─ 970fb878 Implement Economie ledger essentials
      └─ 7787972f Implement Economie planning operations
          └─ 3af1785f Implement Economie history and data controls
              └─ 0bf152cb Implement Economie deterministic Activity intelligence
                  └─ 713c0ad1 Implement Economie bounded AI insight evidence
                      └─ 9c6d6792 Validate and polish Economie Wave R1
```

`git merge-base --is-ancestor` confirmed every earlier PR head is an ancestor of the next PR head. The cumulative diff at PR #21 is approximately **20,221 insertions and 962 deletions across 68 files**. The remote topic branches for every layer still exist under `origin/devin/1798598515-economie-r1-ledger` through `origin/devin/1798621500-economie-r1-polish`, so non-tip work is currently recoverable independently of the GitHub PR refs.

Commit authors/timestamps are Martin C. `<martin.constantineau@dutiva.ca>`, 2026-12-30 between 03:50:54Z and 11:32:29Z.

### Validation evidence claimed by the stack

The PR descriptions and validation records claim local gates, widget tests, Rust tests, browser drills and static checks. The validation records themselves are careful to say that these are not real-phone, public-hosting, production deployment or complete product evidence. Important limitations:

- Evidence logs and screenshots are referenced by ephemeral absolute `/home/ubuntu/...` paths plus SHA-256 values; those artifacts are not committed in the PRs, so an independent reviewer cannot currently re-inspect most raw browser logs from the repository alone.
- PR #20 / validation 0269 is explicitly **mixed**, not passed: deterministic safety and mechanics passed, but the ADR-0047 model-benefit gate did **not** pass. Qwen2.5 7B was semantically unreliable/rejected, Qwen3 8B exceeded the bounded timeout on the test machine, and Phi-4 mini failed deterministic evidence validation. The model-backed surface must remain hidden/disabled.
- Validation 0270 states 41/41 widget tests and local compiled-browser evidence, but no Android/iOS/Windows/macOS native rendering, physical keyboard, screen reader, touch screen, device reduced-motion or system high-contrast evidence.
- Validation 0267 states native Linux erase evidence, but also records pre-existing broader `dutiva_vault` test-suite limitations.
- The outstanding stack has no legacy KindBudget importer, synchronization, bank/provider integration, Coach chat, sensory capture, production persistence, public hosting or real-phone proof.

## 3. Phase 0A independent revalidation of the PR tip

A detached local worktree at PR #21 (`9c6d6792349b01d370aadaa8419fcc357b3cbd4d`) was used. These results reproduce parts of the claimed evidence but are not a substitute for the missing device/browser matrix.

| Command | Result | Exact evidence |
| --- | --- | --- |
| `cd apps/economie && flutter analyze` | exit 0 | “No issues found” in 14.9 s, Flutter 3.50.3 stable. |
| `cd apps/economie && flutter test` | exit 0 | **41/41 widget tests passed**. |
| `cargo test -q -p dutiva-core --no-default-features --features economie` | exit 0 | **138/138 tests passed**. SQLCipher HMAC errors in output were expected negative-path wrong-key/corruption drill output, consistent with validation 0269. |

The dependency resolution output also showed many newer versions of transitive pub packages. That is not automatically a defect because the workspace lockfile controls the tested resolution, but it reinforces the need for versioned extraction and a reproducible lockfile policy.

## 4. Preservation inventory

### Existing preservation mechanisms already present

- Standalone KindBudget has full git history locally and multiple remote feature branches recording the exact-money, SQLCipher, backup, object-sync, Drive, device-registry and conflict-resolution development sequence.
- Platform `main` contains the transitional `apps/kindbudget` snapshot.
- Each Économie modernization layer exists as both a GitHub PR ref and a named remote topic branch.
- The stacked PR chain is linear, so preserving the topic branches plus platform `main` preserves every commit in the modernization stack.
- No tags exist in standalone KindBudget; `dutiva-platform` has `deployed/prod`, which is not a preservation tag for this stack.

### Required preservation rule before Phase 0B

Before any extraction, force-push, branch cleanup, PR close or repository retirement:

1. Fetch and record `main`, all six `pull/*/head` refs and all `devin/17985*`/`devin/17986*` Économie topic branches.
2. Create immutable preservation references outside the mutable PR branches, for example founder-approved tags or a preservation branch namespace. This is proposed, not performed in Phase 0A.
3. Create a verified git bundle or off-repository archive containing platform `main` plus the six PR heads and relevant named branches; verify it with `git bundle verify` and a clean clone.
4. Record SHA-256 of the bundle and store it in at least two founder-controlled locations.
5. Do not use the bundle as a second permanent source of truth. It is disaster evidence only; the selected independent repository becomes the only write target after founder approval.

## 5. Feature and implementation inventory

“Legacy main” means standalone KindBudget at `b4fc7f2` (same as the platform snapshot apart from `gradlew.bat`). “Modern main” means `apps/economie` in platform `main`. “Pending stack” means cumulative PR #21.

| Capability | Legacy main | Modern main | Pending PR stack | Migration/parity consequence |
| --- | --- | --- | --- | --- |
| Accounts / cash tracking | Implemented: manual cash accounts including credit-card semantics, exact signed integer cents and reconciliation metadata. | Basic shell/scaffolding only. | Implemented: accounts, exact opening positions, archive/restore, append-only reconciliation and exact balance effects. | Core model exists, but legacy account semantics and defaults need a field-level importer mapping. |
| Budget categories / buckets and monthly limits | Implemented. | Basic shell/scaffolding only. | Implemented: categories/buckets, effective-dated allocations, zero/no-limit distinction, budget transfers. | Mapping appears conceptually compatible; exact IDs, names, icons/colors, months and historic allocations require evidence. |
| Transactions | Implemented, including tax metadata, transfer/debt linkage fields and exact account balance delta evidence. | Not product-complete. | Implemented: expense/refund/income/transfer, exact amount expressions, correction/deletion, stable paging/filter/search. | Legacy transfer and debt linkage are not one-to-one with the new matrix; unsupported fields need explicit migration decisions. |
| Recurring rules | Implemented with cadence, auto logging and local notification/receiver support. | Not product-complete. | Implemented: weekly/biweekly/semimonthly/monthly rules, manual/automatic occurrence processing, skip/review and optimistic edits. | Cadences overlap, but period keys, notification behavior and accountless semantics need migration mapping. |
| Reconciliation | Implemented as account metadata/balance behavior in local models. | Not product-complete. | Implemented as strict append-only reconciliation with cutoff ordering and exact effects. | Legacy timestamps/revision evidence cannot simply be flattened; ambiguous same-day ordering must fail closed. |
| Savings goals and debts | Implemented. | Goals is a non-functional preview. | Still missing/non-functional. | Major product-parity gap; do not cut over. |
| Insights / detailed spending intelligence | Implemented through legacy Insights and summaries. | Activity exists as shell/scaffold. | Implemented deterministic Activity facts/pace/search/filter; AI interpretation hidden because quality gate failed. | Partial replacement for some insights only; no automatic AI parity. |
| Coach | Implemented with cloud/local fallback behavior and guarded actions. | Non-functional preview. | Still non-functional. | Major product-parity gap; do not cut over. |
| Voice brain dump, receipt OCR, Smart Drop, media/document extraction | Implemented with on-device-first parsing and Firebase/cloud fallback paths. | Missing. | Missing. | Major feature gap and privacy-sensitive migration design needed. |
| Payday planning, bills, reminders | Implemented. | Missing. | Missing. | Major feature gap. |
| Forecasts/dated planning | Implemented. | Missing. | Missing. | Major feature gap. |
| Registered Canadian planning (TFSA/FHSA/RRSP) | Implemented. | Missing. | Missing. | Major feature gap; amounts have a larger legacy registered maximum (`100,000,000,000` cents) than the core ledger’s general 1,000,000,000-cent bound. |
| Impulse Shield / rewards / ADHD-support flows | Implemented. | Some shared low-stimulation/access settings exist. | Access settings polished; product-specific impulse/reward/ADHD flows missing. | Major feature gap. |
| Notifications and Android widget | Implemented. | Missing. | Missing. | Native Android adapter requirement. |
| Portable encrypted backup/restore | Implemented: both legacy Firestore-owner format and full-fidelity local document format. | Missing in main. | Implemented in Rust core with `.dutivabak`, preview, exact counts, conflict/tombstone refusal and artifact receipts. | Formats differ. Legacy import is explicitly absent and must be evidence-gated. |
| CSV export | Implemented. | Missing in main. | Implemented exact human-readable CSV. | Partial parity; column/format compatibility must be assessed before user migration. |
| Synchronization | Implemented foundation: `dosync/1`, encrypted immutable batches, owner mapping, device registration/revocation, conflict preservation, Google Drive adapter, manual sync. | None. | None. | No sync parity. Do not cut over sync users. |
| Firestore cloud path | Implemented as optional owner-scoped cloud path. | None. | None. | Independence plan must not require Firebase or force provider migration. |
| AI | Firebase AI fallback and Coach behavior exist; local parsing first. | None exposed. | Bounded member-endpoint implementation exists but is hidden because model-benefit evidence failed. | AI remains disabled by default; no feature enablement in Phase 0A/0B without separate approval. |
| Bilingual EN/fr-CA and accessibility | Implemented across Android resources and static checks. | Shared design/l10n shell exists. | Expanded and polished in widget/browser evidence. | Promising foundation, but legacy feature coverage is broader. |
| Platforms | Android only. | Android/iOS/Linux/web scaffolding. | Same scaffolding; local browser and one Linux erase path evidence only. | Android-first remains the only credible initial target. Windows/iOS/web are not release-evidenced. |

## 6. Data-format, schema and ownership inventory

### Legacy Android runtime

- Application ID: `com.aistudio.kindbudget.nvqrmp`; version `1.0` / versionCode `1`; minimum SDK 26, target/compile Android 37.2.
- Release signing is environment/file based (`KEYSTORE_PATH` or `my-upload-key.jks`); debug signing uses generated `debug.keystore`. Neither production signing material nor `google-services.json` is committed.
- SQLCipher database: `kindbudget-local.db`; raw database passphrase is random high-entropy hex wrapped by Android Keystore alias `kindbudget-local-db-wrap-v1`; no plaintext-key fallback.
- Room schema version: **4** with exported schemas `app/schemas/com.example.data.local.LocalFinanceDatabase/{1,2,3,4}.json`.
- Core tables: `local_documents`, `local_mutations`, `sync_processed_mutations`, `sync_conflicts`, `sync_state`.
- Current writer payload representation: `payloadVersion = 2`; money is integer cents and percentages integer basis points. Version-1 decimal payloads are migrated in place; fractional cents fail closed.
- Collections: `profile`, `budgets`, `transactions`, `savingsGoals`, `debts`, `impulseItems`, `reminders`, `coachMessages`, `cashAccounts`, `recurringRules`; validators additionally cover `paydayPlans`, `plannedEvents` and `registeredFinance`.
- Local owner: stable random `local_<32 lowercase hex>`; explicit vault-owner translation occurs only at the encrypted sync-vault boundary. Owners are never silently merged.
- Sync metadata includes operation IDs, base revisions, canonical base payload hashes, transaction groups, resulting revisions, conflict evidence, signed device registration/revocation, snapshot/acknowledgement state and provider head clocks.

### Legacy encrypted backup formats

| Format | Magic / shape | Limits | Coverage |
| --- | --- | --- | --- |
| Cloud/Firestore-owner backup | `KINDBUDGET-BACKUP-1`, PBKDF2-HMAC-SHA256 600,000 rounds + AES-256-GCM with complete header as AAD | 8 MiB, 5,000 records | Legacy cloud collections; exact-money fields with legacy decimal conversion that fails closed on fractional cents. |
| Local document backup | `KINDBUDGET-LOCAL-BACKUP-1`, same passphrase envelope | 16 MiB, 5,000 documents | Full-fidelity owner-scoped local documents including tombstones; local mutations are derived on restore; external attachments are explicitly excluded because they are not in the local database. |

### `dosync/1` synchronization vault

- Immutable object layout: `protocol.txt`, `keys/vault.key`, `epochs/1/batches`, `heads`, `devices`, `revocations`, `snapshots`, `snapshot-acks`.
- Vault key: random, wrapped with explicit user pairing passphrase using PBKDF2-HMAC-SHA256 600,000 rounds and AES-256-GCM.
- Operations: encrypted bounded JSON batches, deterministic operation IDs, exactly-once application, atomic transaction groups, conflict preservation rather than last-write-wins.
- Devices: random sync identity plus ECDSA P-256 signing key; private key is Android-Keystore-wrapped device configuration. Revocation is signed and immutable.
- Provider boundary: Google Drive object storage adapter exists, but automatic background sync, device-revocation UI and complete conflict-resolution UI are not enabled production proof.

### Modern Rust Économie store

- Android application ID in the pending implementation: `ca.dutiva.economie`; iOS bundle identifier: `ca.dutiva.dutivaEconomie`; browser namespaces `economie` / `dutiva-economie`.
- Store: SQLCipher encrypted SQLite through `Store::open_economie`; composable append-only migrations in namespace `economie` recorded in `dutiva_schema_migrations` with checksums.
- Current migrations: `0001_initial.sql`, `0002_artifact_receipts.sql`, `0003_ai_insights.sql`.
- Money: signed integer minor units (`i64`, CAD-only writes in the current slice). General account and transaction money bounds are capped at **1,000,000,000 cents**; reconciliation differences at **2,000,000,000 cents**. This is smaller than some legacy registered-planning bounds and must be treated as an explicit import constraint.
- Tables include operations/receipts, accounts, categories, allocations, recurring rules/occurrences, transactions, reconciliations, balance effects, backup artifact receipts, tombstones, vault identity, AI settings and AI audits.
- Native vault keys are platform secure-store entries through `dutiva_vault`/`flutter_secure_storage`; browser persistence uses product-scoped OPFS/WebCrypto vault machinery. No shared keychain, application group, Android shared user ID or cross-product browser vault is documented.
- Backup format: `DUTIVA-ECONOMIE-BACKUP-1`, `dutiva-economie-backup` version 1, PBKDF2-HMAC-SHA256 600,000 rounds + AES-256-GCM, bounded one-shot canonical JSON, maximum 16 MiB. Logical rows only; no live SQLCipher file export.
- Migration hooks exist (`legacy_source` / `legacy_source_id` accepting `kindbudget-local-backup-1` and `kindbudget-backup-1`, plus artifact kind `kindbudget_import`) but **no importer exists**.

### Unsupported or unresolved migration fields/protocols

The pending Rust ledger has no destination for at least: savings goals, debts, impulse items, reminders, coach messages/actions, payday plans, forecast events, registered finance records, rewards/streak state, Smart Drop/media artifacts, notification/widget state, Firestore owner/cloud revision data, `dosync` device heads/outbox state, and conflict-resolution evidence. Some transaction linkage fields also have no proven one-to-one mapping. These must be refused or quarantined rather than dropped silently.

## 7. Dependency, generated-source and license inventory

### Existing Android baseline

- Gradle wrapper: Gradle `9.9.4`.
- Android Gradle Plugin `9.5.3`, Kotlin `2.5.0`, KSP `2.3.16`, Compose BOM `2026.12.00`, Room `2.8.5`, SQLCipher Android `4.22.0`, Robolectric `4.18.1`, Firebase BOM `35.3.0`.
- Validation toolchain documented locally: JDK 21 for Android/Robolectric, JDK 25+ for firebase-tools, Node for rules tests, Android SDK platform 37.2.
- No `LICENSE` file exists in standalone KindBudget. This is a release/legal blocker, not a code-compile blocker.
- `google-services.json` is intentionally untracked; `app/google-services.json.example` contains placeholders only.

### Modern Flutter/Rust stack

- Flutter SDK used in Phase 0A validation: `3.50.3` stable.
- Dart SDK constraint: `^3.14.0`; Dart/Flutter use a pub workspace with one lockfile in the monorepo.
- Rust workspace uses edition 2024, proprietary workspace license metadata, and `flutter_rust_bridge` exactly `2.13.0` in both Dart and Rust.
- Économie depends directly on `dutiva_access`, `dutiva_bridge`, `dutiva_design`, `dutiva_l10n`, `dutiva_vault`, `dutiva_web` plus external packages (`cupertino_ui`, `material_ui`, `lucide_icons_flutter`, `file_selector`, `path_provider`, `share_plus`, `shared_preferences`).
- `dutiva_vault` also depends on `dutiva_files` and `flutter_secure_storage`; `dutiva_web` depends on `dutiva_bridge` and browser `web` APIs.
- `dutiva-core` feature `economie` pulls `store`, `safety`, `jiff`, `sha2`, `aes-gcm`, `pbkdf2`, `zeroize`, `getrandom`, `ureq`, `wasm-bindgen`, `web-sys` and `js-sys`; storage pulls `rusqlite`, `libsqlite3-sys`, `dutiva-sqlcipher` and `sqlite-wasm-rs`.
- `dutiva-sqlcipher` uses `sqlcipher-src = 420.0.0` and libtomcrypt, intentionally avoiding OpenSSL.
- Flutter Rust Bridge generated files are large committed generated sources. Any extraction must include a reproducible generation check rather than hand-editing or blindly copying stale generated output.
- `dutiva-platform` is proprietary under `LICENSE.md`. It grants Martin Constantineau a broad personal perpetual right, but that exception is personal and does not automatically license other recipients. Repository separation therefore requires an explicit founder license/copyright decision for the independent KindBudget repository before public distribution or third-party contribution.
- External dependencies remain governed by their own licenses. A machine-generated license inventory is required in Phase 0B before release; Phase 0A did not treat package metadata alone as legal review.

## 8. Tracked media/artifact privacy scan

Tracked public assets under `public/assets/aistudio/` include six phone screenshots, two extensionless JPEG photographs and two large screen-recordings (about 38 MiB and 31 MiB). Visual inspection shows app screens using the name “Martin”, financial-looking sample amounts, a transaction-like merchant/name row, and photographs of computer screens containing development prompts/task text. No embedded secret was confirmed, and no GPS/serial metadata was found in the limited metadata scan, but the assets are not clearly synthetic and are unnecessary runtime inputs.

Severity: **medium privacy/release risk**. Before wider release, Martin must decide whether to remove, replace with synthetic fixtures or explicitly approve these assets. Deleting history is not required or recommended in Phase 0A; the files remain as evidence until a separate decision.

Secret scanning of tracked source found no obvious live credential, private key or filled `google-services.json`. Matches were documentation, placeholders, tests or variable names. This was a targeted scan, not a full historical secret scan.

## 9. License/history/artifact conclusions

- The Android duplicate snapshot is evidence, not a second active source of truth.
- The six PR heads and named branches currently preserve all modernization work, but immutable preservation refs/bundles are still required before any destructive or extraction operation.
- The modern stack is substantial and validated locally, but is not feature parity and is not production ready.
- The independent repository can start from the existing Rust/Flutter implementation only if extraction preserves exact source revisions and does not copy unrelated Dutiva product modules.
- Standalone KindBudget currently lacks a license; copying proprietary Dutiva code into it requires an explicit legal/licensing decision even though Martin personally has broad rights under the platform license.
