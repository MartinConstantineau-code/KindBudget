# KindBudget local-first account/data architecture

KindBudget's financial ledger must be usable on the phone first. Google sign-in and
Firestore are optional continuity/backup services, not prerequisites for creating or
using the ledger. This document is the migration contract; it does not weaken any of the
financial-safety rules in `docs/personal-reliability-phase-6.md` or the Canada planning docs.

## Ownership model

1. A fresh install creates a stable `local_<32 lowercase hex>` owner ID in
   `LocalIdentityStore`. The ID is random, device-local, and is not a credential.
2. The local owner ID scopes every local row. Google sign-in can later be linked to that
   owner as continuity metadata; linking never rewrites the local owner silently.
3. Cloud sign-out does not lock the user out of their data. Cloud account removal is a
   separate destructive action and must use the existing backup/export confirmation path.
4. A second device starts with its own local owner until the user explicitly links or
   migrates it. The app must never merge two owners automatically.

## Local system of record

`LocalFinanceStore` is a Room-backed document store with two tables:

- `local_documents`: owner/collection/document JSON payload, creation/update timestamps,
  monotonically increasing local revision, sync state, and tombstone flag.
- `local_mutations`: deterministic outbox rows written in the same Room transaction as
  the document mutation. Each row records operation, payload or tombstone, base revision,
  attempts, and last error.

The same-transaction document+outbox rule is the core invariant: a crash may lose an
in-flight UI action, but it must not create a committed local write that future cloud sync
cannot discover. Multi-document financial writes must use one store transaction.

JSON payloads are versioned (`payloadVersion = 1`) and bounded. The document-store schema
therefore need not change for ordinary domain-field additions. Collection-specific codecs
must preserve exact cent semantics by writing the already-normalized numeric values and
must never reparse formatted currency text.

## Sync and conflict rules

Cloud sync is deliberately not hidden inside these primitives. When enabled, a later sync
worker must:

1. drain `local_mutations` in creation order;
2. write with the base revision/idempotency information needed to detect a repeated retry;
3. acknowledge a mutation only after the server confirms the exact intended write;
4. pull remote changes into separate pending-review state where conflict semantics differ
   by collection;
5. never overwrite a newer local revision with an older remote echo.

Financial records are not collaborative documents. Automatic last-write-wins is acceptable
only for low-risk profile preferences. Ledger balances, account transfers, debt payments,
and recurring-rule state need deterministic operation IDs or user review when both sides
changed. If a write timed out, retry only after inspecting whether it was already applied;
the existing no-silent-retry rule remains binding.

## Migration phases

### Phase 1 — foundation

- Add the Room document store, mutation outbox, local identity store, payload codecs, and
  regression tests.
- Keep the production UI on the existing Firestore path. The incomplete local mode is not
  exposed until the core repository backend lands.

### Phase 2 — core ledger backend

- Implement the core repository contract against the local store for profile,
  budgets, transactions, savings, debts, impulses, reminders, and coach history.
- Preserve transaction invariants for savings reversals, debt payments, account balance
  deltas, and coach action receipts.
- Run Firestore and local implementations through shared behavioral tests.

Current implementation status: both `LocalKindBudgetRepository` and the production
Firestore `KindBudgetRepository` implement the shared `KindBudgetCoreRepository` contract,
and production call sites depend on that contract. Mixed upsert/delete financial operations
use Room transactions locally, and committed writes carry outbox rows.
`FinancialSnapshot.pendingWrites` remains false for locally committed data because it
confirms local persistence rather than cloud upload; `observePendingSyncCount` is the
local-only signal future sync UI can use. `KindBudgetCoreRepositoryBehaviorTest` runs the
same domain behavior suite against both backends: profile/preferences, exact budget transfer
and failure atomicity, transaction lifecycle, cash-account balance updates, recurring-rule
occurrence idempotency, savings reversal, debt-payment reversal, coach confirmation
undo/redo, bill-handling idempotency, impulse-pause lifecycle and deletion, coach-history
clearing without ledger loss, and clean-slate reset behavior. The Firestore half is
emulator-backed through `npm run test:shared-repository`.
`PersonalFinanceRepositoryBehaviorTest` also runs payday-plan compare-write token/deletion
semantics, forecast-event compare-write/review/ordering/deletion semantics, and atomic
registered-finance room invalidation against both backends. Production module repositories
expose injectable store interfaces so those emulator tests use the production Firestore
path, and matching Room implementations exist.

Signed-out users can now choose “Use on this device.” That path creates/reuses the stable
local owner and wires the production UI to the Room-backed core ledger, cash accounts,
recurring rules, payday plans, forecast events, and registered finance. The same owner is
accepted by home-screen widget freshness checks, gentle reminders, recurring auto-log
restore/processing, and Screen Glance session validation. If Firebase configuration is
missing, the app enters the local owner path instead of blocking startup. Google sign-in
remains a separate cloud owner; linking, counted import, and cross-device migration are
still future phase-4/5 work and must never merge the two owners silently. When a local
owner opens the explicit account chooser, automatic Google restoration is disabled there
so that simply opening the chooser cannot silently switch owners.

Local-owner mode exposes the same encrypted backup/restore screen through a distinct
local-document envelope. Smart Drop's individual core writes use the local repository, but a
single atomic cross-record Smart Drop batch receipt is still not implemented on either backend.
That is an explicit degradation boundary, not a silent cloud fallback.

## Portable local backup and restore

The local backup is a full-fidelity, owner-scoped snapshot of `local_documents`, including
tombstones. It deliberately does not copy historical `local_mutations` rows: restore derives one
idempotent mutation for each restored document so future sync can publish final state without
replaying superseded writes. Restore orders dependent reference data before dependent records
(for example cash accounts before transactions and registered accounts before registered entries). Attachments and large files stored outside the database are not
covered.

`KINDBUDGET-LOCAL-BACKUP-1` is a bounded authenticated envelope independent of the database's
device-bound keystore key. The plaintext snapshot is JSON, encrypted with AES-GCM using a key
derived from the user's passphrase by PBKDF2-HMAC-SHA256 with 600,000 iterations; the magic,
salt and IV are authenticated as additional data. The format accepts at most 16 MiB and 5,000
documents, embeds a coverage map, validates every collection, document ID, payload, timestamp,
revision, canonical collection codec shape and supported financial bound, and is detected by its
authenticated header rather than by file name.

Restore is portable across fresh local installs. The random backup owner ID is rewritten to the
current local owner in owner-scoped `id`/`userId` payload fields and in the profile document ID;
other document IDs remain stable. Restore never overwrites an existing ID: semantically identical
records are idempotent skips and differing records are refused as conflicts. Validation and all
writes run in one Room transaction, so interruption cannot leave a partially restored document
set. Restoring a trusted backup can intentionally resurrect records that were deleted after that
backup was made; this is why the UI requires passphrase entry, preview counts and confirmation.

### Phase 3 — personal finance modules

- Migrate cash accounts, recurring rules, payday plans, forecast events, registered finance,
  and Smart Drop atomic batches.
- Add local implementations or explicitly degrade unavailable cloud-only surfaces without
  throwing authentication errors.

### Phase 4 — local account entry and migration

- Make “use on this device” the default account path; Google becomes optional linking.
- Import existing Firestore data only after explicit user confirmation and an encrypted
  backup. Show counts before and after import; never merge duplicate owners silently.

### Phase 5 — optional cloud continuity

- Implement the authenticated sync worker, outage/backoff behavior, conflict review, and
  cross-device migration.
- Keep Firebase AI/cloud AI strictly as fallback for features that cannot run locally.

## Security and privacy boundaries

- Local rows live in a SQLCipher-encrypted Room database. The database passphrase is a random
  high-entropy value generated on device, wrapped with Android Keystore, and never stored as
  plaintext application data. Existing plaintext local databases are exported into the encrypted
  store with `sqlcipher_export`, full schema/table-count/`user_version` fingerprint verification,
  integrity-checked crash recovery and removal of the verified plaintext migration source.
  SQLCipher 4.22.0 is used because it is the latest stable SQLCipher for Android release with
  Room 2 integration. File deletion removes the plaintext migration source from the filesystem
  namespace; it is not a hardware guarantee that every stale flash block was erased.
- Android Keystore wrapping is device-bound protection, not automatic recovery. A wiped keystore
  or lost device can make the local database unreadable unless the user has a current portable
  passphrase-encrypted backup. The encrypted store also does not claim protection from an
  already-unlocked or compromised device.
- The local owner ID is not suitable for server authorization. Cloud writes still require
  Firebase Auth and the existing Firestore rules.
- Export/restore remains user-initiated and passphrase-encrypted. Local-first storage is not a
  substitute for a current backup, and the backup passphrase cannot be recovered by KindBudget.
- No real financial records, production Firebase configuration, keystores, or passphrases
  belong in tests or fixtures.

## Done criteria for the full migration

- Airplane-mode cold start can create a profile, complete onboarding, log/edit/delete core
  entries, use savings/debt/impulse flows, and relaunch with the same state.
- Google sign-in is optional. Revoking network or Firebase config never deletes or hides
  local records.
- Every mutation is either locally committed with an outbox row or not committed.
- Cloud sync is explicitly observable: pending, confirmed, failed, or needing review.
- Existing Firestore users are offered a counted, backup-first migration path.
