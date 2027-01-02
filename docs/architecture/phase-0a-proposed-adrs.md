# Phase 0A proposed ADR amendments and decision records

**Status:** proposals only — not accepted decisions and not binding policy  
**Date:** 2027-01-01  
**Important:** This file does not amend `dutiva-platform` on main. It prepares reviewable wording for a later founder-approved platform change.

## 1. Proposed platform ADR-0043 amendment

ADR-0043 currently states in section 10 that `dutiva-platform` is the sole maintained repository and that other Dutiva repositories are retired/unavailable. That rule conflicts with the proposed independent future of `MartinConstantineau-code/KindBudget`.

### Proposed amendment text

> ### 10. Product repository ownership
>
> `dutiva-platform` remains the maintained repository for the shared Dutiva platform and the products assigned to it. KindBudget/Économie may become an approved exception only after three distinct evidence steps: immutable preservation, a successful non-sole-source extraction trial with independent CI/license/application-identity decisions, and explicit repository-ownership activation by the founder. At activation, its future development home becomes `MartinConstantineau-code/KindBudget`. The Dutiva platform copy of `apps/kindbudget` and the Économie modernization history then become preserved upstream/historical evidence, not a competing source of truth. Production migration and user cutover remain separate later gates.
>
> Independence does not merge product data, credentials, vaults, signing keys, public endpoints or release approval. The Dutiva public site may link to the independently released budgeting product through static metadata, but neither site's build may depend on the other repository. Any shared foundation copied into the independent repository becomes independently versioned and maintained there unless a concrete published-version dependency is approved.
>
> This amendment takes effect only at repository-ownership activation: immutable preservation references and rollback evidence exist, the extraction trial is accepted, license and application-identity direction are recorded, and the founder explicitly activates the exception. Until that activation evidence is recorded, the existing single-maintained-repository rule remains unchanged. User migration or production cutover is not part of this activation.

### Consequential ADR-0043 edits if accepted

- Section 10 title changes from “Single maintained repository” to “Product repository ownership”.
- The sentence “Treat other Dutiva repositories as retired and unavailable” gains the explicit KindBudget exception only after activation evidence.
- Evidence gates gain: immutable source preservation, independent clean-checkout CI, license decision, application identity/update-path decision, extraction rollback rehearsal, migration rollback rehearsal before migration/cutover, and public-site link isolation.

## 2. Proposed platform ADR-0056 amendment

ADR-0056 currently declares Dutiva Économie the canonical budgeting product consolidated from KindBudget and says new consolidation work belongs in the canonical platform repository. The proposed separation reverses the future source location while preserving the product boundary.

### Proposed amendment text

> ### KindBudget/Économie repository separation exception
>
> The consolidation direction is amended for the budgeting product only. After preservation, extraction-trial acceptance and explicit repository-ownership activation, future Économie/KindBudget development belongs in `MartinConstantineau-code/KindBudget`, starting from the existing Rust/Flutter Économie implementation rather than an unrelated rewrite. `apps/kindbudget` in `dutiva-platform` remains a transitional snapshot and historical evidence. The standalone Kotlin implementation remains the legacy migration/reference implementation until feature parity and migration evidence justify retirement.
>
> The Économie product boundary is unchanged: fixed-precision money, exact receipts, encrypted local structured storage, calm bilingual accessible presentation, no automatic financial action authority, no cross-product data sharing, no expansion of Firebase/Supabase/managed-backend dependence, and evidence-gated provider/AI behavior.
>
> This amendment does not itself approve a user cutover, rename, application-ID change, public release, sync/provider migration or AI enablement. Those require separate concrete evidence and founder approval.

### Consequential ADR-0056 edits if accepted

- Section 1 is narrowed so “canonical budgeting product” describes product ownership, not physical repository location.
- Section 3's “new consolidation work belongs in the canonical platform repository” receives the KindBudget exception.
- The deferred items are updated to reference the approved migration order/cutover plan once chosen.

## 3. Proposed independent ADR-KB-0001 — repository separation and source ownership

```text
Status: proposed
Date: 2027-01-01
```

### Decision proposal

`MartinConstantineau-code/KindBudget` becomes the only active source of truth for future budgeting development only at explicit repository-ownership activation. The Android/Kotlin implementation is preserved as the legacy migration/reference implementation. The Rust/Flutter Économie implementation extracted from the documented Dutiva pull-request stack is the future implementation base. Neither copy in `dutiva-platform` is a live write target after activation. An extraction-trial branch before activation is not sole truth, and ownership activation does not authorize production migration or user cutover.

### Rationale

- Independent product development is operationally simpler and matches the PocketForge Studio pattern.
- A wholesale monorepo copy would preserve unrelated product coupling.
- Discarding the Rust/Flutter work would waste substantial validated implementation and design evidence.
- Discarding the Kotlin implementation would destroy the only feature-complete user/data reference.

### Activation gates

Repository-ownership activation requires:

- preservation refs/bundles verified;
- license/copyright decision recorded;
- exact extraction manifest and clean-checkout CI green in the extraction trial;
- application identity/update-path direction chosen;
- extraction rollback evidence accepted;
- founder ownership-activation decision recorded.

Migration dry-run/rollback evidence is required before migration-trial or production-cutover approval, but is not the gate for merely changing the future development write target. Production cutover additionally requires migration acceptance, security/privacy review, release evidence and explicit approval for the exact operational action.

## 4. Proposed independent ADR-KB-0002 — Rust/Flutter boundary and native adapters

```text
Status: proposed
Date: 2027-01-01
```

### Decision proposal

The Rust core is the sole authority for financial state and rules: exact integer minor-unit money, currency validation, civil-date semantics, ledger mutations, operation receipts/idempotency, recurring rules, reconciliation, deterministic facts, migrations, backup/restore, synchronization and conflict/refusal behavior.

Flutter/Dart is the primary adaptive thin client. Kotlin and other native code are platform adapters for capabilities Flutter cannot provide cleanly: widgets, notifications, Android Keystore, share/receipts, file picking and explicitly consent-based capture. Native adapters transport input/output and platform capability; they do not calculate balances, derive affordability, rewrite operations or resolve conflicts.

### Rules

- No floating-point money in product rules.
- No ledger rule in Dart/Kotlin/Swift/TypeScript.
- No automatic network or AI action; every external effect is explicit, receipted and revocable where applicable.
- AI remains disabled by default until separately approved under evidence gates.
- The current disabled member-endpoint implementation's exact credential behavior must be preserved accurately in documentation and tests if extracted: member-owned bearer material is endpoint-bound in the encrypted vault, never a Dutiva/provider credential, excluded from logical backups/exports/audit content, cleared when the normalized endpoint changes, and revocable only by the member at their endpoint/provider. This is a statement of current behavior, not approval to enable network inference.
- Financial dates require explicit timezone/civil-date semantics; clients do not invent hidden calendar context.
- Test fakes may simulate the core only through the same narrow port and never define production behavior.

## 5. Proposed independent ADR-KB-0003 — legacy data migration and refusal boundary

```text
Status: proposed
Date: 2027-01-01
```

### Decision proposal

Migration into the Rust ledger is evidence-gated and atomic. Supported legacy input formats are limited initially to documented synthetic fixtures for:

- legacy Room/SQLCipher schema version 4 owner-scoped document payloads;
- `KINDBUDGET-LOCAL-BACKUP-1` encrypted portable backups;
- `KINDBUDGET-BACKUP-1` encrypted cloud/Firestore-owner backups.

Any future live-database or `dosync/1` vault migration is a separate ADR because Android sandbox/signing/Keystore and sync-lineage constraints differ.

### Required behavior

1. Dry-run first, with exact source counts, destination counts, financial control totals, unsupported-row counts and conflict evidence.
2. Atomic commit: all supported rows or none; never a partial financial migration.
3. Unsupported, ambiguous, conflicting, fractional-cent, out-of-range or structurally unknown data refuses or quarantines the import. It is never dropped, rounded, guessed or silently transformed.
4. Every import records artifact/source hash, format/version, operation ID, exact counts, control totals, schema versions, lineage IDs and outcome.
5. Retries and repeated startups are idempotent. Duplicate imports report identical rows rather than duplicating financial effects.
6. The source backup, database, sync vault and legacy app remain unchanged.
7. Rollback is restoration/use of the untouched legacy source, not reverse mutation of the new ledger.
8. Real user data is prohibited in development and CI.

### Application identity constraint

Because the legacy application ID `com.aistudio.kindbudget.nvqrmp` and modern Android application ID `ca.dutiva.economie` are different sandboxes, direct access to the old encrypted database or Android Keystore material is not available to a separately installed package. The default safe path is explicit user-authorized encrypted export/import. Keeping one application ID/signing lineage for an in-place upgrade is a separate release-trust decision requiring founder approval and signing continuity evidence.

## 6. Proposed independent ADR-KB-0004 — validation and release evidence baseline

```text
Status: proposed
Date: 2027-01-01
```

### Decision proposal

A claim about KindBudget capability must be tied to an automated or explicitly recorded manual artifact. “Passed locally” is evidence for development only; it is not production readiness.

Minimum legacy baseline before extraction changes:

- repository static consistency checks;
- Android unit/Robolectric tests;
- debug APK assembly;
- Android lint;
- Firestore emulator rules tests using synthetic data;
- shared Firestore/local repository emulator tests against asserted synthetic emulator endpoints, with retained XML evidence and per-required-class executed counts;
- Android emulator instrumented tests where supported, with fresh scoped XML proof of actual testcase outcomes, executed counts, zero failures/errors and required class coverage.

Minimum future extraction baseline:

- Rust fmt/clippy/test/feature-composition/security policy;
- Flutter format/analyze/unit/widget tests;
- FRB generated-output freshness;
- native bridge and WASM builds where target claims exist;
- EN/fr string parity;
- migration/backup/crash/retry/repeated-startup tests;
- clean-checkout CI with pinned actions/toolchains;
- device/browser evidence matching every user-facing platform claim.

### Required-check proposal

After the workflow proves stable, protect `main` with all four Phase 0A baseline jobs. Do not weaken existing protection silently. If hosted emulator evidence is flaky, mark the job informational temporarily and record the exact infrastructure reason; do not delete it or treat absence as a pass.

## 7. Documentation amendments needed in `dutiva-platform` after approval

These are consequential documentation edits to prepare later, not edits made now:

- `AGENTS.md`: replace the unconditional “sole maintained repository” instruction for KindBudget with the approved exception and preservation boundary.
- `docs/wiki/Imported-personal-apps.md` and roadmap/current-truth pages: state that the standalone Android implementation remains migration/reference evidence and that future budgeting development moved only after activation.
- Product catalog/public-site documentation: describe the independent product as externally linked/static metadata, never as a build dependency.
- CI/workspace references: remove Économie active-development obligations only after extraction is complete and preservation verified; do not erase historical validation records.
- ADR index/register: link the amendment and record activation evidence.

## 8. Decisions intentionally not made here

- Product rename or public branding change.
- Retirement/deletion of Dutiva implementation or legacy app.
- Merge/close/retarget of any outstanding PR.
- Production migration or user cutover.
- Provider/backend/Firebase/Drive migration.
- AI enablement.
- Application ID, signing key or store-listing change.
