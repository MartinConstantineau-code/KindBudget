# KindBudget Phase 0B preservation preflight

**Prepared:** 2027-01-02  
**Status:** read-only preparation plan. This document does **not** authorize remote references, ruleset changes, archive transfer, extraction, migration, AI enablement, signing/branding changes, upstream cleanup or production changes.  
**Approved decision-packet merge:** `c88620690c7c50c09241620d26c1f0abdc0305fc`

## 1. Purpose in plain language

Before any Économie source is copied into KindBudget, we must be able to prove three things:

1. the exact source states still exist and cannot be silently overwritten;
2. encrypted copies exist in two independently controlled private locations; and
3. those copies can be restored and do not knowingly carry live secrets or private user data.

This is a gate plan, not execution. Nothing may be uploaded, transferred, protected, deleted, rewritten or extracted until Martin separately authorizes the exact operational step.

## 2. Exact revisions now in preservation scope

These refs were verified read-only on 2027-01-02. The final preflight merge commit, if this preflight is itself approved and merged, must be added to the same scope before archive creation.

| Repository / scope | Exact revision | Required preservation treatment |
| --- | --- | --- |
| KindBudget pre-Phase-0A base `main` | `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` | Immutable reference plus bundle. |
| KindBudget Phase 0A reviewed head | `aa0f51ce2e0c793ed5f5a8c05a974806104a651a` | Immutable reference plus bundle; source branch currently remains. |
| KindBudget Phase 0A merge | `8a84d0ec452833ae2bc3030df9202825c9bb5647` | Immutable reference plus bundle. |
| KindBudget Phase 0B decision-packet head | `9ed581781f4682b1dd0e5bc93647e7936478120a` | Immutable reference plus bundle; source branch currently remains. |
| KindBudget Phase 0B decision-packet merge / current `main` | `c88620690c7c50c09241620d26c1f0abdc0305fc` | Immutable reference plus bundle. |
| dutiva-platform `main` | `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` | Immutable reference plus bundle. |
| dutiva-platform PR #15 head | `970fb878735fd8e8a223ca2858d3d7550948ba72` | Keep draft unchanged; immutable reference plus bundle. |
| dutiva-platform PR #16 head | `7787972f19d546855b0aeb1ba479632e644d3179` | Keep draft unchanged; immutable reference plus bundle. |
| dutiva-platform PR #18 head | `3af1785f244805ba79703399452bb5c07d93825d` | Keep draft unchanged; immutable reference plus bundle. |
| dutiva-platform PR #19 head | `0bf152cb401b0a2a195801d1e51ddf7f2b417620` | Keep draft unchanged; immutable reference plus bundle. |
| dutiva-platform PR #20 head | `713c0ad12798679f89ab7100de7baf4281a09562` | Keep draft unchanged; immutable reference plus bundle. |
| dutiva-platform PR #21 head | `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` | Keep draft unchanged; immutable reference plus bundle. |

Also preserve durable copies or metadata for the exact CI evidence already cited in Phase 0A/0B documentation: run/job IDs, workflow versions, artifact IDs, artifact SHA/size where available, and downloaded non-sensitive validation reports. Artifact retention is time-limited, so do not rely on GitHub artifact URLs as the only evidence.

## 3. Current read-only findings

1. PR #31 was merged at `c88620690c7c50c09241620d26c1f0abdc0305fc`; its reviewed head remained `9ed581781f4682b1dd0e5bc93647e7936478120a`, and the source branch remained undeleted at verification time.
2. The GitHub ruleset endpoint visible to the automation credential returned an empty list for both `MartinConstantineau-code/KindBudget` and `MartinConstantineau-code/dutiva-platform` on 2027-01-02. Branch-protection inspection was not permitted for that credential (HTTP 403). Therefore **no existing protected-reference enforcement is proven**.
3. Founder/admin verification is required before relying on any ruleset or branch/tag protection. Do not treat inability to inspect protection as proof that protection exists or does not exist.
4. The existing bundle rehearsal in `docs/validation/phase-0a-preservation-rehearsal.md` is useful mechanism evidence only. It predates the final Phase 0A head, Phase 0A merge and Phase 0B merge; it is not a redundant founder-controlled archive.
5. The local KindBudget working tree contains an ignored `debug.keystore` file. It is not tracked in the current branch or reachable git history, so it is outside Git bundle scope, but it must be excluded or classified before any broader file-tree evidence archive is created. This fact is recorded without reading or printing key material; no signing change is authorized.
6. No sensitive-content scan, encrypted transfer, remote protected ref, recovery-from-stored-copy or founder key-access proof has been performed yet.

## 4. Protected-reference preflight

### Proposed refs — do not create before authorization

Use unique annotated tags or equivalent immutable refs. The exact names below avoid ambiguous generic names such as `backup` or `final`.

**KindBudget repository:**

| Proposed ref | Target SHA |
| --- | --- |
| `preservation/phase0a/base-b4fc7f217945-2027-01-02` | `b4fc7f2179452a7d6e6f7769442e22dcf933dfaf` |
| `preservation/phase0a/reviewed-aa0f51ce2e0c-2027-01-02` | `aa0f51ce2e0c793ed5f5a8c05a974806104a651a` |
| `preservation/phase0a/merge-8a84d0ec4528-2027-01-02` | `8a84d0ec452833ae2bc3030df9202825c9bb5647` |
| `preservation/phase0b/reviewed-9ed581781f46-2027-01-02` | `9ed581781f4682b1dd0e5bc93647e7936478120a` |
| `preservation/phase0b/merge-c88620690c7c-2027-01-02` | `c88620690c7c50c09241620d26c1f0abdc0305fc` |

**dutiva-platform repository:**

| Proposed ref | Target SHA |
| --- | --- |
| `preservation/economie/main-fa29fc1ea881-2027-01-02` | `fa29fc1ea8815b9fe41ab2a4510d07413e4ae0b3` |
| `preservation/economie/pr15-970fb878735f-2027-01-02` | `970fb878735fd8e8a223ca2858d3d7550948ba72` |
| `preservation/economie/pr16-7787972f19d5-2027-01-02` | `7787972f19d546855b0aeb1ba479632e644d3179` |
| `preservation/economie/pr18-3af1785f2448-2027-01-02` | `3af1785f244805ba79703399452bb5c07d93825d` |
| `preservation/economie/pr19-0bf152cb401b-2027-01-02` | `0bf152cb401b0a2a195801d1e51ddf7f2b417620` |
| `preservation/economie/pr20-713c0ad12798-2027-01-02` | `713c0ad12798679f89ab7100de7baf4281a09562` |
| `preservation/economie/pr21-9c6d6792349b-2027-01-02` | `9c6d6792349b01d370aadaa8419fcc357b3cbd4d` |

### Required protection evidence

Before treating these refs as immutable, record all of the following:

1. the authenticated actor and permission level used to create or inspect them;
2. exact ruleset/branch/tag protection API responses showing update and deletion restrictions;
3. whether organization owners/admins can bypass the restriction;
4. exact created ref name, object type, target SHA and annotated-tag object SHA;
5. a non-destructive verification plan for restriction enforcement. Do not test deletion or force-update on the real preservation refs. If GitHub cannot demonstrate adequate enforcement, use a founder-approved equivalent immutable archive mechanism instead and document why refs are only convenient names, not immutability proof.

No remote ref, tag, ruleset or branch-protection change is authorized by this preflight.

## 5. Two independent encrypted archive locations

Martin must choose exact private destinations. Recommended pattern:

| Slot | Recommended class | Minimum requirements |
| --- | --- | --- |
| Archive location A | Founder-controlled encrypted offline removable storage, such as a LUKS or VeraCrypt volume physically controlled by Martin | Encryption before writing; key/passphrase held by Martin; device not the build VM; physical loss/theft considered; recovery tested on a clean machine or clean user environment. |
| Archive location B | Founder-controlled encrypted private cloud/object storage in a separate account, provider or failure domain, preferably with versioning/object-lock | Encryption before upload; private ACL; no public or third-party default sharing; separate credentials/device failure domain; version retention and deletion rules recorded; recovery downloaded back and tested. |

Required evidence for each location:

- non-secret location identifier chosen by Martin;
- encryption mechanism and key holder, never the key or passphrase;
- independent failure-domain explanation;
- read/write/access owner and retention rule;
- SHA-256 of every encrypted archive object;
- date and actor of upload/write;
- recovery verification performed from the stored copy, not from the original local bundle.

Do not send bundles to a public repository, public issue/PR/comment, shared chat, third-party scanner or generic AI service. Do not store unencrypted bundles or keys beside the encrypted archives.

## 6. Archive content and creation gate

After Martin authorizes archive creation, refresh rather than reuse the prior rehearsal:

1. fetch and enumerate exact source refs;
2. create one KindBudget source-history bundle and one Dutiva Économie-scope bundle with explicit ref lists;
3. create a small preservation-evidence archive containing redacted CI metadata, validation documentation, exact run/job/artifact IDs and non-sensitive validation reports needed for later review;
4. scan the exact bundle/evidence payloads before transfer as described below;
5. encrypt each payload before it leaves the validation machine;
6. record SHA-256 before encryption, SHA-256 after encryption, encryption method, archive size and recipient location class;
7. upload/write only to the two founder-approved locations; and
8. recover from those stored copies in a clean temporary environment.

Scope decision required before creation: whether the Dutiva bundle is only the Économie preservation scope above or a broader full-platform disaster-recovery archive. Do not silently expand scope. No production database, user financial data, signing key, live service secret or production system backup belongs in this preservation scope.

## 7. Full-history sensitive-content and privacy scan

Git bundles include reachable history. A clean current working tree is not evidence that history is safe. Before any transfer, scan the exact bundle contents and report only redacted evidence.

Minimum scan layers:

1. **History-aware automated secrets scan** over every ref intended for the bundle, using at least one maintained scanner such as `gitleaks` or `trufflehog`, plus a second independent scanner or manual targeted pass where feasible.
2. **Targeted keyword/file scan** for private keys, tokens, passwords, keystores, certificates, `.env` files, Firebase/Google service files, SQLCipher/passphrase material, cloud credentials, Android signing material and bearer tokens.
3. **Binary and data-artifact inventory** for `.keystore`, `.jks`, `.p12`, `.pem`, `.db`, `.sqlite`, backup/export files, archives and large media. The presence of a file is not automatically a leak; it must be classified.
4. **Personal-data review** for user financial data, real names/contact details, personal media, device identifiers, account identifiers and production configuration that is not needed for source preservation.
5. **Redacted finding register** containing only file path, commit SHA, scanner/rule or classification, line number where safe, and a short redacted fingerprint/hash. Never copy the secret or personal payload into the report.

Stop conditions:

- any live or possibly live credential;
- any private release signing key or keystore whose status cannot be proven non-sensitive;
- any real user financial/personal data;
- any production database/backup artifact; or
- scanner failure/incomplete history coverage.

On a stop condition, do not transfer the archive, do not rewrite history silently, and do not claim sanitization. Martin must choose a restricted-preservation or remediation path after reviewing redacted evidence.

## 8. Recovery verification

Recovery is part of preservation, not an optional later check. Required proof for every stored copy:

1. copy or download the encrypted object back from the actual storage location into a clean temporary area;
2. verify encrypted-object SHA-256;
3. decrypt using Martin-approved access without exposing the key in logs;
4. verify decrypted payload SHA-256;
5. run `git bundle verify` for Git bundles;
6. clone or fetch into a clean temporary repository;
7. enumerate recovered refs and compare every expected target SHA exactly;
8. for CI/evidence archives, unpack in a clean area and verify file count plus recorded hashes; and
9. record exact commands, dates, actor, expected SHAs, recovered SHAs, differences and limitations.

A successful local clone from the original unencrypted bundle is insufficient. The proof must use the stored copy from each independent location.

## 9. Evidence checklist before extraction can even be proposed

| Evidence item | Required before extraction | Current status |
| --- | --- | --- |
| Exact current refs re-verified | Yes | Planned; initial read-only values recorded above. |
| Protected refs or equivalent immutable mechanism authorized | Yes | Not authorized/created. |
| Protection enforcement inspected with adequate permission | Yes | Blocked/unproven; available automation token lacked branch-protection permission. |
| Two founder-controlled encrypted locations chosen | Yes | Decision form pending. |
| Full-history sensitive scan completed with redacted register | Yes | Not started. |
| Founder key/access recovery confirmed | Yes | Not started. |
| Fresh bundles include final accepted refs | Yes | Not started. |
| Stored-copy recovery passes from both locations | Yes | Not started. |
| Archive scope explicitly recorded as product custody vs full-platform disaster recovery | Yes | Decision form pending. |
| Founder separately authorizes bounded extraction trial | Yes | Not authorized. |

## 10. Immediate stop rules

Stop and return to Martin if any of these occur:

- a scan finds or cannot classify potential secrets/personal data;
- protected-ref enforcement cannot be demonstrated and no equivalent immutable mechanism is approved;
- either archive location is unavailable, shared, public or not independently controlled;
- recovery from either stored copy fails;
- any upstream PR head or platform main SHA changes unexpectedly;
- a step would require rewriting history, deleting refs, modifying upstream PRs, touching production, changing signing/branding/application identity, enabling AI or migrating user data.

Phase 0B extraction remains unauthorized even if every preservation item passes; passing preservation only makes a separate bounded-trial decision possible.
