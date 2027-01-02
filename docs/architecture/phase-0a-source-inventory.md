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

This reproduces the prior 280-identical-blob finding. File modes otherwise matched. No generated build output is tracked in either Android implementation. `node_modules/` is ignored and **no path under `node_modules/` is tracked** in standalone KindBudget (`git ls-files node_modules` returns zero paths); the committed source inventory is based on `git ls-tree`, not the runtime working tree.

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


### Source-specific per-PR audit matrix

Line references below are to the cumulative PR #21 tip (`9c6d6792349b01d370aadaa8419fcc357b3cbd4d`) unless a validation record is named. The per-increment file diffs establish which layer introduced or changed the area. This is a focused architecture/preservation audit, not a claim that every generated bridge line or every user-facing string received a second full implementation review.

#### PR #15 — ledger essentials (`970fb878735fd8e8a223ca2858d3d7550948ba72`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Exact minor-unit ledger and bounded balances | `core/dutiva-core/src/economie.rs:1-5` states integer minor units; bounds and checked arithmetic are at `core/dutiva-core/src/economie.rs:1159-1204`; account/transaction models use `*_minor` at `core/dutiva-core/src/economie.rs:216-292` and `457-531`. | Local independent PR-tip run: 138/138 Rust tests at the cumulative tip; validation 0265 records 123/123 at this layer (`docs/validation/0265-economie-wave-r1-ledger.md:25-39`). | No independent fuzz/property testing of arithmetic boundaries; legacy importer mappings absent. | **Keep** as implementation baseline; **review before stabilization** with import/property evidence. |
| Exactly-once operation receipts and conflict refusal | `validate_operation_id` at `core/dutiva-core/src/economie.rs:935-943`; `begin_operation` canonical kind/hash conflict handling at `core/dutiva-core/src/economie.rs:1036-1075`; completion/replay at `1077-1105`. | Rust tests at PR tip include duplicate/conflicting operation cases around `core/dutiva-core/src/economie.rs:5472-5485`. | Incomplete-operation crash windows are represented by `operation_incomplete`, but crash-recovery drills are not externally documented. | **Keep**; require crash/rollback drill before migration use. |
| Atomic transaction posting, transfer linkage, immutable transfer identity | `insert_transaction_in_transaction` starts operation receipt then validates account/category/currency and inserts linked rows at `core/dutiva-core/src/economie.rs:1376-1605`; edit restrictions are documented at `core/dutiva-core/src/economie.rs:596-599`. | Validation 0265 browser drill covers create/edit/delete exact cash effects (`docs/validation/0265-economie-wave-r1-ledger.md:47-59`); widget tests cover transfer paths. | Browser drill did not drill transfer capture end-to-end; validation 0265 explicitly limits that to widget/core coverage (`docs/validation/0265-economie-wave-r1-ledger.md:65-75`). | **Keep**; transfer UX needs review before stabilization. |
| Correction/deletion and tombstone preservation | Edit path at `core/dutiva-core/src/economie.rs:2651-2895`; deletion inserts tombstone and balance effects at `core/dutiva-core/src/economie.rs:3035-3144`. | Validation 0265 drilled delete and exact balance restoration (`docs/validation/0265-economie-wave-r1-ledger.md:47-59`). | No durable raw browser artifact is committed; no real-phone drill. | **Keep**; evidence artifacts must be retained in future gates. |
| Exact amount-entry helpers | Signed/nonnegative/positive parsers and expression evaluator at `core/dutiva-core/src/economie.rs:4509-4605`. | Covered by Rust/widget tests in validation 0265. | Locale-specific input edge cases beyond tested examples not independently proven. | **Keep**. |
| Increment ownership | 22-file diff from `main`: new Flutter ledger screens plus core/facade/bridge/l10n/docs. | PR has only Devin Review on GitHub; no platform CI evidence. | Large generated `frb_generated*` files were inspected as generated surfaces, not manually line-reviewed. | **Keep source**; do not treat generated-surface coverage as a full security review. |

#### PR #16 — planning operations (`7787972f19d546855b0aeb1ba479632e644d3179`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Effective-dated budget allocations and exact budget transfer | Allocation validation/upsert around `core/dutiva-core/src/economie.rs:2426-2490`; transfer operation and allocation insertion around `2494-2576`; monthly position query at `2583` onward. Flutter controls: `apps/economie/lib/planning_budget.dart:1-274`. | Validation 0266 records 24 widget tests and 124/124 Rust tests (`docs/validation/0266-economie-wave-r1-planning.md:24-39`) plus a browser edit/move drill. | No property tests over historical effective-month ordering; legacy allocation migration absent. | **Keep**; review before stabilization. |
| Append-only reconciliation truth | Reconciliation input/model at `core/dutiva-core/src/economie.rs:635-663`; recording path at `3152-3238`, including exact difference and balance effects. UI: `apps/economie/lib/reconciliation.dart`. | Validation 0266 browser drill edits/moves exact values and exercises reconciliation paths; core tests cover deletion around reconciliations (`core/dutiva-core/src/economie.rs:5030-5052`). | Same-day ordering and timezone behavior need migration-specific fixtures; no real-device date/time tests. | **Keep**; migration must fail closed on ambiguous timestamps. |
| Recurring rules, occurrences, review state and deterministic automation | Recurring models at `core/dutiva-core/src/economie.rs:673-757`; creation/edit/log/skip/archive/restore/process paths span `3297-4270`; occurrence operation IDs derive from batch/rule/period at `1632` and `3563`. UI: `apps/economie/lib/planning_recurring.dart`. | Validation 0266 scope/evidence at `docs/validation/0266-economie-wave-r1-planning.md:15-39`; core tests cover manual, automatic, pause/archive/restore/review/stale/overlap cases around `core/dutiva-core/src/economie.rs:5135-5832`. | Negative-path coverage exists in core tests, but real scheduler/notification behavior is absent; optimistic UI concurrency is mostly widget-fake evidence. | **Keep** core; **review UI before stabilization**. |
| Friendly missing-account behavior and dependency review | Recurring review item support at `core/dutiva-core/src/economie_facade.rs:207-241` and UI `apps/economie/lib/planning_recurring.dart`. | Widget/core coverage in validation 0266. | No production persistence or multi-device clock evidence. | **Keep** with local-only scope. |
| Increment ownership | 9 additional/changed implementation files beyond PR #15 plus regenerated bridge/docs. | No independent CI on the PR itself. | Generated bridge and l10n catalogue not manually line-reviewed; relying on compile/tests/wording checks. | **Keep source**. |

#### PR #18 — history, export and recovery (`3af1785f244805ba79703399452bb5c07d93825d`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Stable Activity history paging/filtering | `apps/economie/lib/activity.dart` increment; validation 0267 scope includes stable keyset-paged history (`docs/validation/0267-economie-wave-r1-history-data.md:15-25`). | Validation 0267 records widget/core/browser evidence (`docs/validation/0267-economie-wave-r1-history-data.md:26-88`). | Browser history drill did not prove long-running/offline storage or every filter combination; screen-reader behavior untested. | **Keep**; review before stabilization. |
| Encrypted backup cryptography | `core/dutiva-core/src/economie_backup.rs:1-5` states PBKDF2-HMAC-SHA256 600k, AES-256-GCM, header AAD and bounded canonical JSON; constants at `23-31`; encryption/decryption at `284-345`. | Independent PR-tip Rust tests passed; validation 0267 records a 10,176-byte encrypted backup and browser restore (`docs/validation/0267-economie-wave-r1-history-data.md:57-63`). | Cryptographic implementation uses established primitives but no external cryptographic review; passphrases are user-chosen and brute-force resistance depends on user behavior. | **Keep**; independent crypto/security review before production migration. |
| Preview exact counts, conflict and tombstone refusal | Table inventory excludes AI tables (`core/dutiva-core/src/economie_backup.rs:40-101`); preview counts/conflicts/tombstones at `980-1065`. | Core tests include identity conflict, row conflict and tombstone cases (`1728-1751`, `1936-1998`). | Widget restore uses fake core port; browser drill covers fresh-vault restore, not every different-vault merge path (`docs/validation/0267-economie-wave-r1-history-data.md:89-112`). | **Keep** core; merge UI requires review before stabilization. |
| Atomic merge-only restore and receipts | Restore transaction/idempotency/merge refusal at `core/dutiva-core/src/economie_backup.rs:1067-1192`. | Rust tests passed at tip; artifact receipt distinctions tested around `2176` onward. | Crash recovery during restore is transaction-protected by SQLite but not externally crash-drilled. | **Keep**; migration requires additional restore rehearsal. |
| Backup excludes AI credentials/settings/audits | Regression test `ai_settings_credentials_and_audits_stay_out_of_backups` at `core/dutiva-core/src/economie_backup.rs:2138-2174`; table list at `40-101` contains no `economie_ai_*`. | 138/138 Rust tests at independent tip run. | Exclusion is structural in current schema but must remain a permanent regression test if tables change. | **Keep as mandatory invariant**. |
| Native reset/key handling | `apps/economie/lib/native_reset_io.dart` deletes vault files/keys; `packages/dutiva_vault/lib/src/native_key_io.dart` uses `FlutterSecureStorage` around lines 68-143; widget erase flow at `apps/economie/test/widget_test.dart:2144-2162`. | Validation 0267 records native Linux erase evidence and widget coverage (`docs/validation/0267-economie-wave-r1-history-data.md:26-88`). | Android/iOS secure storage and physical-device reset behavior not tested. | **Review before stabilization**; platform adapters cannot be presumed correct. |
| Increment ownership | New `data_controls.dart`, reset adapters, settings/shell integration, vault changes and tests. | No committed raw browser artifact. | The core backup/CSV implementation predates this PR in modern `main`; this PR's newness is primarily member-facing controls/integration, not creation of the core crypto. | **Keep with corrected attribution**. |

#### PR #19 — deterministic Activity intelligence (`0bf152cb401b0a2a195801d1e51ddf7f2b417620`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Deterministic exact facts, not financial advice | `core/dutiva-core/src/economie_activity.rs` opens with deterministic exact facts; public reports start at `:19-165`; core entry points at `:575` and `:622`; evidence keys at `:618` onward. UI rendering: `apps/economie/lib/activity_intelligence.dart`. | Validation 0268 records 128/128 Rust tests and widget/browser evidence (`docs/validation/0268-economie-wave-r1-activity.md:26-68`). | Facts are not safe-to-spend, forecast or advice; no legacy Insights parity proof. | **Keep** as deterministic foundation. |
| Filters/search/count honesty | `apps/economie/lib/activity_filters.dart` defines filters; validation 0268 limits note exact filter-count/no-match copy coverage (`docs/validation/0268-economie-wave-r1-activity.md:69-78`). | Widget tests around `apps/economie/test/widget_test.dart:1945-1968`. | Browser semantics/filter interactions not fully proven; large-history performance not measured. | **Keep**; review before stabilization. |
| Recurring/reconciliation interaction in facts | `core/dutiva-core/src/economie_activity.rs` includes exact period/pace calculations and reconciliation-aware source rows (references through `:765`). | Rust tests passed at cumulative tip. | Timezone/month-boundary matrix is limited; no property tests. | **Keep** with further boundary fixtures required. |
| Increment ownership | New `core/dutiva-core/src/economie_activity.rs`, filter/intelligence UI, facade/bridge/l10n changes. | GitHub PR lacks compile/test CI. | Generated bridge files not manually line-reviewed. | **Keep source**. |

#### PR #20 — bounded member-endpoint AI evidence (`713c0ad12798679f89ab7100de7baf4281a09562`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Current credential implementation truth | Migration stores `endpoint_key` in the encrypted SQLCipher vault (`core/dutiva-core/src/migrations/economie/0003_ai_insights.sql:1-14`). `AiEndpointInput.key` is documented as optional member-owned bearer material (`core/dutiva-core/src/economie_ai.rs:60-71`); `AiCredentialState` is local-only state at `core/dutiva-core/src/economie_ai.rs:83-91`. | Validation 0269 covers endpoint normalization/binding, consent, backup exclusion and audit behavior (`docs/validation/0269-economie-wave-r1-ai.md:51-69`). | Any document claiming the core “does not own/store credentials” is wrong for the current implementation. The correct distinction is **member-owned endpoint credential stored endpoint-bound in the encrypted vault**, not Dutiva provider credentials on the client. | **Describe accurately; keep disabled or isolate only after founder decision**. |
| Endpoint binding/revocation/clearing | Endpoint credential is endpoint-bound and cleared when normalized endpoint changes (`core/dutiva-core/src/economie_ai.rs:1309-1344`); explicit clear removes URL/model/key (`1347-1361`); changing endpoint resets own-endpoint consent (`1331-1335`). | Rust tests at cumulative tip; validation 0269 records consent/endpoint-change rejection while requests are in flight (`docs/validation/0269-economie-wave-r1-ai.md:58-65`). | No physical secure-enclave/keystore-backed storage for this SQLCipher-resident key; compromise of vault key implies credential compromise. Revocation at the provider is necessarily member-managed. | **Review before stabilization**; threat model must be explicit. |
| Network boundary and caps | OpenAI-compatible POST to `{endpoint}/chat/completions`, optional bearer header, 90-second timeout, 400 completion tokens, 64 KiB prompt cap and 256 KiB response cap at `core/dutiva-core/src/economie_ai.rs:27-35` and `1701-1744`. | Localhost/fake endpoint evidence in validation 0269; no real member endpoint or commercial provider tested (`docs/validation/0269-economie-wave-r1-ai.md:153-169`). | Browser CORS/mixed-content restrictions limit real use; external inference privacy depends entirely on member endpoint. | **Keep disabled**; do not enable in Phase 0B. |
| Consent/audit/no-backup invariants | Consent modes at `core/dutiva-core/src/economie_ai.rs:37-58`; audit schema has host/context hash/byte counts/outcome but not key (`0003_ai_insights.sql:16-33`); backup exclusion regression at `core/dutiva-core/src/economie_backup.rs:2138-2174`. | Validation 0269 passed deterministic safety/privacy/settings/audit mechanics. | Audit rows remain local operational evidence and are excluded from backups; retention/deletion UX beyond vault erase is not deeply reviewed. | **Keep as mandatory invariant if implementation is extracted**. |
| Model-benefit gate | Validation 0269 is explicitly mixed: deterministic implementation passed but model benefit failed (`docs/validation/0269-economie-wave-r1-ai.md:11-45`); model evaluation details at `docs/validation/0269-economie-wave-r1-ai.md:105-153`. | Independent reading confirms no enablement approval; Flutter surface defaults off through `const bool.fromEnvironment('ECONOMIE_AI_SURFACE')` at `apps/economie/lib/app.dart:141`. | No future model quality evidence exists; compile-time evaluation switch is not product enablement. | **Do not enable. Extraction disposition: preserve schema/behavior for disabled tests or isolate/remove only through a concrete approved migration/feature strategy.** |
| Increment ownership | New AI core/UI/eval fixture/migration plus generated bridge and docs. | 37/37 widget tests in validation 0269; 138/138 Rust tests independently reproduced at PR #21 tip. | AI implementation is not a product feature merely because it exists; no network call may be enabled by extraction. | **Defer/keep disabled; not a stabilization blocker if isolated**. |

#### PR #21 — validation, polish and accessibility (`9c6d6792349b01d370aadaa8419fcc357b3cbd4d`)

| Area / invariant examined | Source-specific evidence | Executed or available validation | Negative-path gaps / explicitly unreviewed | Disposition |
| --- | --- | --- | --- | --- |
| Access settings model and persistence | `packages/dutiva_access/lib/dutiva_access.dart:57` onward defines low-stimulation, larger text, hide counts, reduce motion, focus mode, high contrast and numeric-measure settings. | Package/widget evidence in validation 0270 (`docs/validation/0270-economie-wave-r1-polish.md:27-74`); tests at `packages/dutiva_access/test/dutiva_access_test.dart:20-275`. | Device/system setting interaction is partially modeled but not physical-device tested. | **Keep**. |
| Product-aware high contrast | Tests verify Économie token isolation and contrast behavior (`dutiva_access_test.dart:60-123`). | Shared package gates passed in validation 0270. | Contrast was not externally audited with a screen reader or visual-design tool; no every-screen matrix. | **Keep**; accessibility review before stabilization. |
| Hide counts/focus mode preserve exact facts | Économie tests at `apps/economie/test/widget_test.dart:1856-1908` cover hidden passive amounts and exact facts; money rendering uses `apps/economie/lib/ui.dart:146-151`. | Validation 0270 browser drill exercised settings. | Rounding confirmation and every passive surface not exhaustively drilled in browser. | **Keep**; review before stabilization. |
| Reduced motion/adaptive navigation/quick find | Shared frame rail tests at `packages/dutiva_design/test/frame_test.dart:227-241`; wide shell widget test at `apps/economie/test/widget_test.dart:1253`; validation 0270 browser drill used Alt+K/Alt+1/Alt+2. | Validation 0270 phone/wide screenshots are referenced but not committed as durable repo artifacts. | Flutter web semantics limitation is explicitly documented (`docs/validation/0270-economie-wave-r1-polish.md:75-92`); no physical keyboard or screen reader. | **Keep**; do not claim full accessibility compliance. |
| Increment ownership | Cross-cutting app polish plus access/design/l10n changes and final validation record. | 41/41 widget tests independently reproduced at this tip. | Validation evidence is local compiled-browser only; no Android/iOS/native rendering evidence. | **Keep source**; stabilization remains blocked pending device matrix. |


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
5. Do not use the bundle as a second permanent source of truth. It is disaster evidence only; the selected independent repository becomes the only write target only at explicit repository-ownership activation, which is distinct from extraction-trial authorization and production cutover approval.

A local non-mutating rehearsal has now been performed and is recorded in `../validation/phase-0a-preservation-rehearsal.md`: both bundles passed `git bundle verify`, clean clones recovered the expected refs, KindBudget recovered 29 preservation refs including `main` `b4fc7f2`, and the Dutiva rehearsal recovered platform `main` `fa29fc1e` plus all six exact modernization heads. Bundle SHA-256 values are recorded there. This proves the mechanism but is **not** the required redundant founder-controlled archive: the bundles remain local to the validation VM and no remote immutable refs were created.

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
| Portable encrypted backup/restore | Implemented: both legacy Firestore-owner format and full-fidelity local document format. | **Core exists in modern main**: encrypted `.dutivabak` generation, preview and merge-only restore are already in `core/dutiva-core/src/economie_backup.rs`, but there is no product-complete Flutter control in main. | Pending stack exposes member-facing backup/restore controls and keeps the core's exact counts, conflict/tombstone refusal and artifact receipts. | Formats differ. Legacy import is explicitly absent and must be evidence-gated. |
| CSV export | Implemented. | **Core exists in modern main** (`economie_export_csv`), without the pending member-facing control. | Pending stack exposes the CSV control around the existing exact human-readable core export. | Partial parity; column/format compatibility must be assessed before user migration. |
| Synchronization | Implemented foundation: `dosync/1`, encrypted immutable batches, owner mapping, device registration/revocation, conflict preservation, Google Drive adapter, manual sync. | None. | None. | No sync parity. Do not cut over sync users. |
| Firestore cloud path | Implemented as optional owner-scoped cloud path. | None. | None. | Independence plan must not require Firebase or force provider migration. |
| AI | Firebase AI fallback and Coach behavior exist; local parsing first. | None exposed. | Bounded member-endpoint implementation exists but is hidden because model-benefit evidence failed. | AI remains disabled by default; no feature enablement in Phase 0A/0B without separate approval. |
| Bilingual EN/fr-CA and accessibility | Implemented across Android resources and static checks. | Shared design/l10n shell exists. | Expanded and polished in widget/browser evidence. | Promising foundation, but legacy feature coverage is broader. |
| Platforms | Android only. | Android/iOS/Linux/web scaffolding. | Same scaffolding; local browser and one Linux erase path evidence only. | Android-first remains the only credible initial target. Windows/iOS/web are not release-evidenced. |

## 6. Data-format, schema and ownership inventory

### Legacy Android runtime

- Application ID: `com.aistudio.kindbudget.nvqrmp`; version `1.0` / versionCode `1`; minimum SDK 26, target SDK 37, compile SDK Android 37.2 (`release(37) { minorApiLevel = 2 }`).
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

The revision-pinned machine-readable extraction inventory is [`phase-0a-extraction-inventory.json`](phase-0a-extraction-inventory.json). It records the exact source revision (`9c6d6792349b01d370aadaa8419fcc357b3cbd4d`), reproducible `cargo metadata`/`cargo tree` and `flutter pub deps` commands, direct dependency/feature edges, asset/license/generated-source/build inputs, per-path include/trim/regenerate/defer dispositions and verification gates. Schema version 2 makes the separation plan's single non-destructive trial layout authoritative: preserve upstream-relative paths (`apps/economie/`, `core/dutiva-core/`, `core/dutiva-sqlcipher/`, `core/dutiva-types/`, `packages/dutiva_*/`) while the existing Kotlin implementation remains at repository-root `app/`. Destination paths are structured arrays of concrete normalized repository-relative paths; excluded entries have empty arrays and explicit conditions. The static checker rejects ambiguous alternatives, absolute or parent-escaping paths, exact/nested target collisions and modern extraction targets underneath legacy `app/`. This remains a consistency gate, not proof of compiler dependency closure. Important closure facts:

- Flutter SDK used in Phase 0A validation: `3.50.3` stable; Dart SDK observed: `3.14.3`.
- Dart SDK constraint: `^3.14.0`; Dart/Flutter use a pub workspace with one lockfile in the monorepo. A standalone extraction must regenerate a product-local lockfile rather than copying the all-products workspace resolution blindly.
- Rust workspace uses edition 2024, proprietary workspace license metadata, and `flutter_rust_bridge` exactly `2.13.0` in both Dart and Rust.
- Économie depends directly on `dutiva_access`, `dutiva_bridge`, `dutiva_design`, `dutiva_l10n`, `dutiva_vault`, `dutiva_web` plus external packages (`cupertino_ui`, `material_ui`, `lucide_icons_flutter`, `file_selector`, `path_provider`, `share_plus`, `shared_preferences`).
- Transitive local package closure adds `dutiva_files`: `dutiva_vault` depends on it, while `dutiva_web` depends on `dutiva_bridge`, `dutiva_design`, `dutiva_l10n` and browser `web` APIs.
- `dutiva_web` is an unconditional app dependency and is imported by the application. Deferring browser deployment therefore does **not** permit dropping its package/device stubs; it only defers the web runtime/deployment target.
- `packages/dutiva_bridge/rust` has a **non-optional** path dependency on `core/dutiva-types`. Even though Économie does not directly use assistant records, extraction must either include `dutiva-types` or deliberately trim that dependency in the same rehearsal.
- Optional unrelated Rust path dependencies are not part of the Économie runtime closure but still constrain manifests: `dutiva-speech` behind `local-voice`/`voice-tuning` and `dutiva-jxl` behind `shelf_jxl`. The extraction manifest must either remove those feature/dependency references or extract unrelated modules, so trimming is required to satisfy the no-unrelated-modules rule.
- `dutiva-core` feature `economie` pulls `store`, `safety`, `jiff`, `sha2`, `aes-gcm`, `pbkdf2`, `zeroize`, `getrandom`, `ureq`, `wasm-bindgen`, `web-sys` and `js-sys`; storage pulls `rusqlite`, `libsqlite3-sys`, `dutiva-sqlcipher` and `sqlite-wasm-rs`.
- `dutiva-sqlcipher` uses `sqlcipher-src = 420.0.0` and libtomcrypt, intentionally avoiding OpenSSL.
- Flutter Rust Bridge generated files are large committed generated sources. Extraction must carry or rewrite `tool/gen_economie_bridge.sh`, `tool/frb_pool.dart` and the bridge configuration and require a clean regeneration diff rather than hand-editing or blindly copying stale generated output.
- Asset/license inputs are explicit: Lora font files travel with `fonts/Lora-OFL.txt`; design tokens and generated token outputs require the token generator; web icons/manifest/service worker and platform scaffolds are build inputs, not incidental assets.
- Platform scaffolds are not all release evidence. Android is the credible initial target; browser/iOS/Linux deployment remains deferred, but their compile-time package or device stubs may still be needed depending on the approved target matrix.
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
