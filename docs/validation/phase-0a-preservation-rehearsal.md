# Phase 0A local preservation recovery rehearsal

**Status:** local non-mutating rehearsal evidence only. This is **not** the founder-approved immutable preservation archive, not a remote tag operation, not redundant off-repository storage and not authorization for extraction or cleanup.

Date: 2027-01-01  
Rehearsal directory on the validation VM: `/home/ubuntu/phase0a-preservation-rehearsal`  
Bundle contents were not uploaded or published.

## Commands used

```sh
# In MartinConstantineau-code/KindBudget
refs="main $(git for-each-ref --format='%(refname)' refs/remotes/origin)"
git bundle create /home/ubuntu/phase0a-preservation-rehearsal/kindbudget-all-refs.bundle $refs
git -C /home/ubuntu/repos/KindBudget bundle verify \
  /home/ubuntu/phase0a-preservation-rehearsal/kindbudget-all-refs.bundle
git clone --no-checkout kindbudget-all-refs.bundle kindbudget-clone
# Every refs/remotes/origin/* ref was fetched from the bundle into refs/preservation/*.

# In MartinConstantineau-code/dutiva-platform
git bundle create /home/ubuntu/phase0a-preservation-rehearsal/dutiva-economie-preservation.bundle \
  main \
  refs/remotes/origin/main \
  refs/remotes/origin/devin/1798598515-economie-r1-ledger \
  refs/remotes/origin/devin/1798610400-economie-r1-planning \
  refs/remotes/origin/devin/1798611716-economie-r1-history-data \
  refs/remotes/origin/devin/1798615256-economie-r1-activity \
  refs/remotes/origin/devin/1798619585-economie-r1-ai \
  refs/remotes/origin/devin/1798621500-economie-r1-polish
git -C /home/ubuntu/repos/dutiva-platform bundle verify \
  /home/ubuntu/phase0a-preservation-rehearsal/dutiva-economie-preservation.bundle
git clone --no-checkout dutiva-economie-preservation.bundle dutiva-clone
# Main and the six modernization refs were fetched from the bundle into refs/preservation/*.
```

## Bundle hashes and verification

```text
a01ad814d78ad4cf146253c132cde57145bd404eef8102302d2fe8e3655100e6  dutiva-economie-preservation.bundle
9af2a8dff8424c7f592a3f370a20b6194908b12dc4ed000109f0249e054c93c8  kindbudget-all-refs.bundle
```

KindBudget bundle verification ended: `The bundle records a complete history.` / `The bundle uses this hash algorithm: sha1`. It contained main plus all 29 recovered origin refs.

Dutiva Économie bundle verification ended: `The bundle records a complete history.` / `The bundle uses this hash algorithm: sha1`. It contained the exact platform baseline and all six modernization heads.

## Clean-clone recovery evidence

```text
kindbudget recovered refs:
17d5c03cd5a73e4742faac9e814854ccfa4838f9 refs/preservation/devin/1798260016-kindbudget-local-backup
2ee879292647e9e00dad3500eb54d614493f9ddb refs/preservation/devin/1798325200-kindbudget-sync-compaction
39c64b63ba8af3de85465a96a4b038fba3a6f3ea refs/preservation/devin/1798300982-kindbudget-atomic-groups
3c15a2ac92b86aaf37ed157ab7f617fffb3ba4d0 refs/preservation/devin/1798287285-kindbudget-drive-adapter
435114223c04467ac00b770bb0ac670a169b006a refs/preservation/devin/1797875714-financial-audit-remediation
51e0790d96191ad837675c453bf3c96d3347fa9c refs/preservation/devin/1797832860-payday-recurring-guidance
5bd5aee2804d49a6f1c6fc13d131a8f882854ce7 refs/preservation/devin/1798036615-full-visual-redesign
5cfcb61db1f5ef153e63c3a8b7bb046d6baa14a4 refs/preservation/improvements/phase-7
66c5de9c7174fcac1e6a0a28a408f9cbe6aeda2e refs/preservation/devin/1798134170-local-first-spending
6f4540cad19057f056e8962d6cafc4fb4dab0a62 refs/preservation/devin/1798057226-final-redesign-pass
7000dfed7d9be580f4c8ad972e2bc6b2950c4bc0 refs/preservation/devin/1798303232-kindbudget-conflict-resolution
82b2d8914eb09271c3355b85bea24c5d20b3e0cc refs/preservation/devin/1798311280-kindbudget-exact-runtime
881b6dcd5a61f942ac0cb17a30a3c3c545ac702f refs/preservation/devin/1798212384-local-account-entry
8ab306cb2aa95f5c0c4e7471260dd09ac7e9cac8 refs/preservation/devin/1798350000-kindbudget-owner-linking
8ce5dfd398b3b583509beaf9ef3602c24f5afac6 refs/preservation/devin/1798168800-shared-core-remaining
93b49cc37e1aced64eb595101841a537de7e469e refs/preservation/devin/1798292339-kindbudget-drive-pairing
94dfe0418484ab5258fd7ceb4c3e33b797c5f6e5 refs/preservation/devin/1798165691-shared-core-coverage
a5d4a5d2873580f79073fecb8bf6aac53cad5199 refs/preservation/devin/1798282821-redact-firestore-error-logs
b1dc7d47ee7191c6b3ad580d9aa3fe870f24ec66 refs/preservation/improvements/coach-audit-fixes
b4fc7f2179452a7d6e6f7769442e22dcf933dfaf refs/preservation/HEAD
b4fc7f2179452a7d6e6f7769442e22dcf933dfaf refs/preservation/main
b583455a36bb6fb797f23fc866df71353546965f refs/preservation/improvements/phases-1-6
b95e60b517625e25b516677fe866aa0222339f0d refs/preservation/devin/1798322493-kindbudget-device-registry
bd61ae46027990f95b4e40fefd195449036ff658 refs/preservation/devin/1797823949-exhaustive-fixes
c730e630f2f00653bdd0e154092fc6c7ef4876f0 refs/preservation/devin/1798256599-kindbudget-sqlcipher
d119129c546e84b58b152ef971ce0abd51eadfbf refs/preservation/devin/1798833562-phase-0a-separation
d5789eb56487b7899faaabfa017e163cc1e309c9 refs/preservation/devin/1798299652-kindbudget-exact-money
df4f3bf18c6f307843851e4d223098d0968a6a65 refs/preservation/devin/1798270800-kindbudget-object-sync
e0eff8c60aa11019bab729ee919b472de51afe29 refs/preservation/devin/1798153139-core-contract-boundary
dutiva recovered refs:
0bf152cb401b0a2a195801d1e51ddf7f2b417620 refs/preservation/devin/1798615256-economie-r1-activity
3af1785f244805ba79703399452bb5c07d93825d refs/preservation/devin/1798611716-economie-r1-history-data
713c0ad12798679f89ab7100de7baf4281a09562 refs/preservation/devin/1798619585-economie-r1-ai
7787972f19d546855b0aeb1ba479632e644d3179 refs/preservation/devin/1798610400-economie-r1-planning
970fb878735fd8e8a223ca2858d3d7550948ba72 refs/preservation/devin/1798598515-economie-r1-ledger
9c6d6792349b01d370aadaa8419fcc357b3cbd4d refs/preservation/devin/1798621500-economie-r1-polish
fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3 refs/preservation/main
```

## Limits

- The bundles prove local recovery rehearsal, not durable disaster recovery. They remain on one VM unless Martin explicitly approves founder-controlled redundant storage locations.
- No remote tags, branches or protected refs were created or changed.
- The Dutiva rehearsal scope is platform `main` plus the six outstanding modernization heads. A complete platform disaster archive may require a broader founder-approved repository archival decision.
- The KindBudget bundle includes the remote `devin/1798833562-phase-0a-separation` ref exactly as it existed remotely before this correction round (`d119129c...`); it is not evidence of the new correction commits.
- No bundle contents, real user data or sensitive historical file payloads are committed here; only ref names, commit hashes, bundle hashes and verification outcomes are recorded.
