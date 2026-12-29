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
4. A second device starts with its own local owner until the user explicitly links it with
   the shared sync passphrase. The app must never merge two owners automatically.
5. Explicit sync linking does not rewrite either device's local owner. Inside encrypted sync
   objects, operations use one shared random vault-owner identity. At the
   vault boundary, each device translates only contract-level owner fields (`id`, `userId`, and
   an owner-shaped profile document ID) between that shared identity and its own local owner.
   The shared identity is random vault metadata, not either device owner and not a cloud account.

## Local system of record

`LocalFinanceStore` is a Room-backed document store with two primary data tables plus durable synchronization metadata:

- `local_documents`: owner/collection/document JSON payload, creation/update timestamps,
  monotonically increasing local revision, sync state, and tombstone flag.
- `local_mutations`: deterministic outbox rows written in the same Room transaction as
  the document mutation. Each row records operation, payload or tombstone, base revision,
  the SHA-256 hash of the canonical base payload, atomic transaction group, resulting
  revision, attempts, and last error.
- `sync_processed_mutations`: durable exactly-once application markers for published or
  received operation IDs.
- `sync_conflicts`: conflict evidence preserved for user review instead of silent
  last-write-wins resolution.
- `sync_state`: per-owner, per-vault sync clock, parent batch and observed device-head state.

The same-transaction document+outbox rule is the core invariant: a crash may lose an
in-flight UI action, but it must not create a committed local write that future cloud sync
cannot discover. Multi-document financial writes must use one store transaction.

JSON payloads are versioned and bounded. Current writers emit `payloadVersion = 2`, in
which user-entered money is integer cents and user-entered percentages are integer basis
points; runtime models may still use their existing decimal-facing types, but persistence
and synchronization must cross one exact conversion boundary. Version-1 payloads used
decimal dollars/percentages. Live migration to schema version 3 rewrites non-deleted
version-1 documents in place, records scanned/rewritten/tombstone counts in
`migration:exactMoneyPayloadV2`, and fails closed rather than rounding fractional cents.
Unpublished mutation payloads are immutable history and are not rewritten; receivers
canonicalize legacy payloads when applying them. The document-store schema therefore need
not change for ordinary domain-field additions. Collection-specific codecs must preserve
exact cent semantics by writing the already-normalized numeric values and must never
reparse formatted currency text.

## Sync and conflict rules

The `dosync/1` foundation treats user-owned cloud storage as immutable object storage, not
as a database server and never as a live SQLite file replica. Its vault layout is:

```text
protocol.txt
keys/vault.key
epochs/1/batches/<batch-id>.op
epochs/1/heads/<device-id>.head
```

Each batch is a bounded JSON operation list encrypted with a random vault key using
AES-256-GCM; the vault key itself is wrapped with the user's explicit pairing passphrase
using PBKDF2-HMAC-SHA256 (600,000 iterations) and AES-256-GCM. The same wrapped object carries
a random stable `sync_<32 hex>` vault-owner identity, so future key rotation can preserve the
dataset identity while changing the encryption key. It never exposes either device's random local
owner inside the vault. A provider can observe object
names, sizes, timing and approximate operation counts, but not plaintext financial records.

Publishing drains `local_mutations` in creation order, chunks them without splitting an
atomic transaction group, writes the immutable batch before the per-device head, uses a
deterministic batch ID derived from device/Lamport clock/parent/mutation IDs, and acknowledges outbox rows
only after the head write. A new publish extends the visible provider head when one exists, even if a previous
local acknowledgement was interrupted. Interrupted-chain recovery may reuse a local parent only when that parent
was written by the same device identity; a genuinely new device identity starts its own root chain rather than
linking through another device's batches. A manual sync cycle drains the mutation queue present when it starts,
across as many bounded batches as necessary. If a head write fails before becoming visible, the unreferenced batch may
remain as object garbage; retrying the unchanged outbox and unchanged sync clock reuses the same batch plaintext
and object ID rather than duplicating financial operations. If the head did become visible but acknowledgement
failed, retry extends that visible chain with the same idempotent operation IDs and receivers skip duplicates
exactly once. A single atomic group may contain at most 500 operations in this v1 foundation;
larger bulk/destructive local actions still commit locally, but publishing fails closed rather
than sending a partial group. Multi-batch atomic groups or reset/snapshot operations are required
before treating very large resets as synchronizable production actions.

Pulling decrypts per-device heads, verifies that a head is stored under its declared device
ID, follows each linear immutable parent chain, rejects cycles, missing batch objects,
cross-device chains, owner mismatches and non-contiguous atomic transaction groups, and then
orders operations deterministically by Lamport clock, device ID, batch ID and in-batch index.
Observed head sequence/batch state is durable. Once observed, a provider rollback or competing
same-sequence head fails closed instead of being silently accepted.

Remote application is conflict-preserving rather than last-write-wins:

- exact operation IDs are applied at most once;
- mutations created in one local Room transaction carry the same transaction-group ID and are
  validated as one atomic unit before any write in that group is applied;
- an upsert applies only when both its base revision and canonical base-payload hash match
  the current document, including an exact synchronized tombstone when recreating a deleted
  document. The hash normalizes top-level `id`/`userId` ownership metadata because document identity
  is already carried by the mutation key and ownership is normalized at the vault boundary. A
  version-insensitively identical resulting payload is accepted as an idempotent no-op,
  and successful application installs the operation's validated resulting revision. Payload
  hashes use a version-insensitive semantic shape so exact-cent migration does not
  invalidate pending mutation lineage; hashes are compatibility evidence only, never the
  stored financial representation. Remote upserts are stored in current payload form after
  exact conversion, while their immutable operation payloads remain unchanged;
- a delete applies only against the exact current non-deleted revision and canonical
  base-payload hash, except that a backup-derived tombstone snapshot (`baseRevision = 0`)
  is an idempotent no-op on a device that never had the document;
- rejected groups are recorded in `sync_conflicts` with remote payload/base/current revision
  evidence and are never retried indefinitely or silently discarded;
- backup-derived restore mutations use independent snapshot operation groups because backup
  restoration is a local atomic snapshot, not one financial transaction that must republish
  atomically. They carry the restored document's final revision so two empty devices
  restored from the same backup converge on the same revision rather than diverging merely
  because revision history is not portable.

### Defined production extension: atomic groups, reset snapshots and retention

This subsection is the design target, not current v1 behavior: the implementation still
fails closed when one atomic group cannot fit in one batch. The production direction is
multi-batch atomic groups for financially meaningful local transactions. Reset snapshots are
a migration/compaction mechanism, not a way to weaken financial conflict rules or hide
partial application.

A multi-batch atomic group uses the existing mutation `transactionId` as its durable group
identity. Before publication, the publisher materializes the complete local group in outbox
order. Ordinary operations ahead of it are first published in earlier complete batches; the
multi-batch group is then split into consecutive part batches. Every part batch is pure: it contains
operations from exactly one multi-batch group, at most 500 operations, and the existing
per-batch plaintext ceiling. Each part carries immutable `atomicGroup` metadata containing
the group ID, zero-based part index, total part count and total operation count. Operations
within the group remain in exact outbox order. The publisher computes every deterministic
part-batch ID before writing, writes the immutable part objects, and only then publishes the
per-device head at the final part. Part clocks are consecutive increasing Lamport values and
the head clock is the final part's clock. Operations after the group remain unpublished until
that final head exists. No intermediate head may expose a prefix of the group.
If publication is interrupted before that head is visible, exact retry reuses the same
part plaintext/object IDs; orphaned unreferenced objects are garbage, not financial history.
If the visible head already proves that publication completed, retry acknowledges the local
outbox instead of publishing duplicate operations. The proof is either a deterministic final
part ID recomputed from the durable pre-publication parent in local sync state or exact
operation IDs decoded from the visible tip chain; a mismatch is not treated as proof.

A receiving device reconstructs each device's chain before application. It rejects a chain
when a multi-batch group is missing a part, repeats or reuses a group ID outside its single
contiguous part run, has inconsistent part/operation counts, exceeds the aggregate ceiling,
or contains operations outside the pure part batch. Operations are ordered as atomic units:
the group inherits the deterministic ordering position of its first operation, operations
inside the group keep their encoded order, and concurrent operations from other devices are
ordered entirely before or after the group rather than interleaving inside it. The existing
base-revision/base-payload-hash validation then accepts or rejects the whole group in one
local database transaction; a rejected group is preserved as conflict evidence exactly like a
single-batch atomic group. The initial aggregate ceiling is 10,000 operations or 32 MiB of
plaintext operation JSON, whichever is lower. A larger destructive action must use an explicit
reset/migration flow; it must never be published as a partial operation prefix.

A reset snapshot is an immutable encrypted manifest plus content-addressed encrypted chunks.
The manifest records protocol/epoch, snapshot ID, schema versions, creation time, the vector
of per-device head batch IDs/sequences included in the snapshot, ordered chunk object IDs and
SHA-256 plaintext hashes, and per-document metadata (`collection`, `documentId`, revision,
deletion state and payload hash). Payloads live only in bounded chunks, so manifest size does
not grow linearly with payload bytes. Snapshot objects are immutable and discovered by listing
the snapshot prefix; competing snapshots whose vectors are incomparable fail closed rather than
using last-write-wins. A snapshot is either complete and authenticated or it is not used at all.
Snapshot creation must quiesce or account for the local outbox: unpublished local mutation
lineage must not be silently omitted merely because its operations are not yet in provider
heads.

Seeding a new empty vault or replacement provider may use a snapshot because there is no
existing target lineage to conflict with. The seeding operation must still validate every
chunk/hash and install the snapshot atomically before the vault is offered for pairing.
Compaction inside a live vault is stricter: objects or tombstones older than a snapshot may
be deleted only after device registration/signing exists, the snapshot's vector is durable,
and every enrolled active device has either written a device-namespaced acknowledgement for
that vector or been explicitly expired/revoked. Wall-clock age alone is never sufficient
tombstone-retention proof because a
restored or offline device may still need the old operation history. Until those enrollment
and acknowledgement semantics exist, retention is fail-closed: batch objects, heads and
tombstones are retained rather than compacted.

Provider migration does not rewrite the old vault. It creates a replacement vault, seeds it
from a complete local snapshot, and requires explicit user pairing. Preserved document
revisions remain compatibility metadata, not proof that no intervening history existed.
Concurrent or previously published divergent lineages remain conflict-preserving; a snapshot
must not silently overwrite them.

This is a foundation, not production sync. It is not currently wired to a user-facing pairing
screen, background worker, Google Drive/provider adapter, device registration/signing,
revocation, conflict-resolution UI, snapshot/compaction, multi-batch atomic transaction groups
or cross-device owner-linking flow.
This is a foundation, not production sync. Vault-boundary owner linking is implemented and
cross-owner convergence/conflict tests pass. A Google Drive object-storage adapter now implements
resumable encrypted-object uploads, paging, checksum validation, duplicate fail-closed behavior,
token invalidation/retry and Play-services OAuth authorization plumbing. A local-owner pairing
screen now distinguishes explicit vault creation from joining, binds the selected Google account,
stores the vault key only in Android-Keystore-wrapped device configuration, and exposes manual
synchronization. The random sync device identity is stable for the app installation and intentionally
survives unpairing, because unpairing is not remote revocation and the local mutation lineage belongs
to the same device. Sync clocks, parent batches and observed head checkpoints are scoped by vault-owner
identity, so reusing that stable device identity in an independent vault cannot overwrite another vault's
rollback/fork evidence. When a joining device first imports a remote profile lineage, one narrow bootstrap
case is resolved atomically: an untouched, unpublished, exactly default system-generated local profile
is superseded so the existing budget settings can import. Any user edit, additional local document or
previously published local lineage remains conflict-preserving rather than being overwritten. It has not
yet run against a real Google account, automatic background sync is
not enabled, and device registration/signing, revocation, conflict-resolution UI,
snapshot/compaction, vault migration/reset republishing and multi-batch atomic transaction
groups remain absent. The reference
filesystem transport's conditional writes are process-local test semantics, and Google Drive provides no documented
create-if-absent or compare-and-swap guarantee for this design. The shared vault key authenticates
ciphertext but does
not yet attribute individual writes to a device signature. A fresh device that has never observed
a head cannot detect that the provider already rolled that head back. A backup restored into
an existing synchronization lineage is a new fork when that lineage has advanced after the
backup; revision numbers are preserved for fresh-vault convergence, not as proof of missing
intervening history. Financial records
remain non-collaborative: concurrent revision forks require review rather than automatic merging.
Wall-clock timestamps in synchronized document metadata are monotonic compatibility values,
not causal ordering proof; Lamport clocks carry sync ordering. Schema v1 mutation rows created
before base-payload hashes existed are backfilled from intact local mutation chains during the
v1→v2 migration; rows whose pre-image chain is incomplete cannot prove their base and therefore
fail closed if published rather than being treated as authoritative history.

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
authenticated header rather than by file name. Version-1 backup payloads are migrated to
the current exact-cent representation during authenticated decryption; a fractional-cent
legacy value makes the backup unreadable rather than being silently rounded.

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

- Wire the object-sync foundation into explicit pairing, a production provider adapter,
  authenticated sync worker, outage/backoff behavior, conflict review, and any needed
  cloud-owner import/migration.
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
