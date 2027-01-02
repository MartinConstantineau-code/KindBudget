# KindBudget Phase 0B founder decision and preservation gate packet

**Prepared:** 2027-01-01/02  
**Status:** decision packet only — not authorization to extract, migrate, cut over, enable AI, change identity/signing/branding, modify upstream PRs or touch production systems.  
**Phase 0A reviewed head:** `aa0f51ce2e0c793ed5f5a8c05a974806104a651a`  
**Phase 0A merge SHA:** `8a84d0ec452833ae2bc3030df9202825c9bb5647`

## 1. Exact Phase 0A acceptance boundary

Round 3 independent review approved only the Phase 0A documentation, CI and validation infrastructure at `aa0f51ce2e0c793ed5f5a8c05a974806104a651a`. PR #30 was then marked ready and merged into KindBudget `main` as merge commit `8a84d0ec452833ae2bc3030df9202825c9bb5647` under explicit founder authorization.

GitHub's Devin Review commit status is `success`, but its exact description is **“Full review skipped: trial expired and no credits remaining.”** It must not be represented as a completed automated independent review. The approval basis is the separate Round 3 independent review plus the exact four GitHub Actions gates.

This acceptance does **not** approve Phase 0B extraction, repository-ownership activation, migration, user cutover, production changes, upstream cleanup, AI enablement, signing/application-ID changes, branding changes or retirement of either implementation.

## 2. References that must remain intact

Immediately before any extraction trial, verify these exact refs again and preserve them immutably:

| Repository / ref | Exact revision | Required disposition |
| --- | --- | --- |
| KindBudget pre-Phase-0A base `main` | `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` | Preserve as legacy baseline. |
| KindBudget Phase 0A reviewed head | `aa0f51ce2e0c793ed5f5a8c05a974806104a651a` | Preserve as independently reviewed evidence head. |
| KindBudget post-merge `main` | `8a84d0ec452833ae2bc3030df9202825c9bb5647` | Preserve as Phase 0A merge/acceptance point. |
| dutiva-platform `main` | `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` | Preserve as upstream baseline. |
| dutiva-platform PR #15 | `970fb878735fd8e8a223ca2858d3d7550948ba72` | Keep open draft unchanged. |
| dutiva-platform PR #16 | `7787972f19d546855b0aeb1ba479632e644d3179` | Keep open draft unchanged. |
| dutiva-platform PR #18 | `3af1785f244805ba79703399452bb5c07d93825d` | Keep open draft unchanged. |
| dutiva-platform PR #19 | `0bf152cb401b0a2a195801d1e51ddf7f2b417620` | Keep open draft unchanged. |
| dutiva-platform PR #20 | `713c0ad12798679f89ab7100de7baf4281a09562` | Keep open draft unchanged. |
| dutiva-platform PR #21 | `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` | Keep open draft unchanged. |

The existing local bundle rehearsal predates the final corrected head and merge. It is useful mechanism evidence only; it is not a durable founder-controlled backup and cannot substitute for the requirements below.

## 3. Mandatory preservation gate before any extraction trial

All items must pass before Phase 0B extraction is authorized:

1. **Founder-controlled immutable refs.** Create protected immutable tags or equivalent immutable refs for every row in section 2. Mutable branches alone are insufficient.
2. **Independent redundant archives.** Create verified Git bundles or equivalent complete repository archives in at least two founder-controlled storage locations independent of the working machine. Record exact bundle SHA-256 hashes and storage locations without publishing sensitive contents.
3. **Clean recovery rehearsal.** Verify every bundle with `git bundle verify`, clone or fetch into a clean temporary repository, enumerate recovered refs and compare every expected SHA exactly. Record commands, hashes, recovered refs and limitations.
4. **Final-head refresh.** Refresh the rehearsal so it includes the final Phase 0A reviewed head `aa0f51ce2e0c793ed5f5a8c05a974806104a651a` and merge commit `8a84d0ec452833ae2bc3030df9202825c9bb5647`; the prior rehearsal does not cover both as final accepted state.
5. **No destructive cleanup.** Do not delete or force-push source branches, PR refs, tags or repository history as part of preservation. Do not merge/close/retarget/edit the six Dutiva draft PRs.
6. **Scope control.** Bundles are source-history preservation, not user-data backup. Do not include production secrets, user databases, keystores or user financial data.
7. **Access and durability decision.** Founder chooses who can read the archives, how long they are retained, and whether they are private or public. Private preservation must not depend on a single laptop, VM, Devin session or GitHub account state.

## 4. Founder decisions required before Phase 0B extraction trial

| Decision | Options | Recommendation / constraint |
| --- | --- | --- |
| Legal license/copyright | Keep proprietary personal source; adopt a new source-available license; adopt an open-source license; defer distribution but preserve privately. | Must be explicit before public distribution, third-party contribution or treating KindBudget as sole independent source. The Dutiva platform license exception is personal and does not automatically license recipients. |
| Android identity/update path | Preserve legacy application ID/signing lineage; use distinct modern ID with encrypted export/import; or another explicitly designed migration path. | Blocks migration design. Distinct application IDs cannot read the legacy Android Keystore-wrapped database key directly. No signing change is authorized here. |
| Initial target matrix | Android-only active target; Android plus browser compile-only; broader platform matrix. | Recommend Android-first. Browser/iOS/Linux/desktop remain deferred unless separate runtime/persistence/security evidence exists. |
| Sync direction | Require `dosync/1` compatibility; design a replacement; explicitly defer multi-device sync. | Must be decided before claiming user migration or feature parity. Do not silently drop existing sync/conflict evidence. |
| Disabled AI disposition | Preserve disabled implementation as test evidence; isolate behind removable adapter/feature; remove with verified migration. | AI remains hidden/disabled because historical model-benefit validation failed. None of these choices enables inference or broadens credential use. |
| Legacy app role | Keep root `app/` as working reference/migration source; optionally move later. | Default remains root `app/`. Any later move is a separate approved change after baseline proof. |
| Tracked public media | Keep, replace with synthetic assets, or remove in a separate history-preserving change. | Privacy decision required before wider release. No history rewrite is assumed. |
| Migration ambition | No user migration yet; encrypted export/import only; direct legacy importer; staged read-only import preview. | Recommend no user migration in the first extraction trial. Importer and parity evidence are separate later gates. |
| Repository ownership activation | KindBudget remains evidence/reference; becomes sole active product source after preservation and extraction validation. | Extraction success alone is not ownership activation. Ownership activation is not migration or user cutover. |

## 5. Bounded Phase 0B extraction-trial proposal, for approval only

If the founder approves a trial after the decisions above, keep it narrow:

1. Use a disposable isolated branch/worktree and the schema-2 extraction inventory as the starting manifest.
2. Preserve upstream-relative trial paths: `apps/economie/`, `core/dutiva-core/`, `core/dutiva-sqlcipher/`, `core/dutiva-types/`, `packages/dutiva_*/`, root Cargo/pub workspaces. Do not rename product/package identifiers or move legacy root `app/` in the trial.
3. Before copying, validate canonical destination paths, slash aliases, case-insensitive filesystem collisions, existing symlinks and path ownership. No extraction target may overwrite or nest inside the legacy application.
4. Prove full Cargo, Dart/Flutter and Flutter Rust Bridge dependency closure in a clean checkout. Static inventory validation is not compiler proof.
5. Regenerate FRB/token outputs with pinned generators and diff-check them; do not treat copied generated files as authoritative without regeneration evidence.
6. Run the agreed Rust, Flutter, Android and static validation gates in the isolated trial. Record exact revisions, counts, artifacts and failures honestly.
7. Stop after the trial report. Do not activate repository ownership, migrate users/data, cut over production, retire either implementation or clean upstream PRs without separate approval.

## 6. Explicit non-authorizations

This packet does not authorize:

- extraction or copying source into KindBudget;
- user-data migration or production cutover;
- production Firebase/Google/signing/hosting/billing/DNS changes;
- AI enablement or endpoint credential use;
- branding/product/package renaming;
- Android signing or application-ID changes;
- merging, closing, retargeting, editing or deleting Dutiva PRs #15/#16/#18/#19/#20/#21;
- retiring the legacy Kotlin app or the Dutiva Flutter/Rust implementation;
- history rewrite or deletion of preservation evidence.

## 7. Post-merge CI evidence

Post-merge `main` points to merge commit `8a84d0ec452833ae2bc3030df9202825c9bb5647`. Main-branch workflow run [`53230936532`](https://github.com/MartinConstantineau-code/KindBudget/actions/runs/53230936532) completed successfully at that exact commit after one failed first attempt in the Android unit job caused by Maven Central HTTP 429 before tests ran; the same run was rerun and all four gates passed. Checkout logs fetched `8a84d0ec452833ae2bc3030df9202825c9bb5647` as `origin/main` directly.

| Gate | Job ID | Exact result |
| --- | ---: | --- |
| Static consistency checks | `164847280023` | Verifier regressions **21/21**; extraction inventory **29 entries**; inventory-validator regressions **6/6**. |
| Firestore emulator contract tests | `164847258969` | Firestore rules **21/21 passed**; shared repository **35/35 executed/passed**, 0 failed/errors/skips across four required classes. Artifact `18438079639` (17,091 bytes, nonexpired). |
| Android emulator regression tests | `164847225533` | Connected tests **14/14 executed/passed**, 0 failed/errors/skips across six required classes. Artifact `18439310053` (25,088 bytes, nonexpired). |
| Android unit tests, APK and lint | `164847223337` | Fresh ordinary unit evidence **305 cases, 287 executed, 287 passed, 0 failed, 0 errored, 18 intentional emulator-dependent skips across 37 classes**; APK/lint completed. Artifact `18438599611` (194,289 bytes, nonexpired). |
