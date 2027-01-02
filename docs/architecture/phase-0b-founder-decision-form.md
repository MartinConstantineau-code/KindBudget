# KindBudget Phase 0B founder decision form

**Status:** concise decision form only. Completing preservation decisions does not authorize extraction; the final extraction-trial authorization is separate.  
**Date prepared:** 2027-01-02

## A. Preservation authorization

| Decision | Founder entry |
| --- | --- |
| Protected refs: approve creation of the proposed preservation refs in KindBudget? | ☐ No ☐ Yes — exact authorization/date: __________ |
| Protected refs: approve creation of the proposed preservation refs in dutiva-platform? | ☐ No ☐ Yes — exact authorization/date: __________ |
| If ruleset protection cannot be proven, choose equivalent immutable mechanism: | ______________________________________________ |
| Archive scope for Dutiva source: | ☐ Économie/product custody only ☐ Broader full-platform disaster recovery ☐ Other: __________ |
| Evidence/CI metadata may be archived with source after redacted scanning? | ☐ No ☐ Yes, private encrypted only |

**Recommendation:** approve uniquely named protected refs only after admin/ruleset feasibility is proven; otherwise use the equivalent immutable mechanism rather than treating mutable tags as immutable.

## B. Two encrypted archive locations

| Field | Location A | Location B |
| --- | --- | --- |
| Non-secret location label | __________________ | __________________ |
| Storage class/device/provider | __________________ | __________________ |
| Encryption mechanism | __________________ | __________________ |
| Key/passphrase holder | __________________ | __________________ |
| Independent failure domain | __________________ | __________________ |
| Read access owner(s) | __________________ | __________________ |
| Retention/deletion rule | __________________ | __________________ |
| Founder recovery/key-access proof completed? | ☐ No ☐ Yes/date ____ | ☐ No ☐ Yes/date ____ |

**Recommendation:** one founder-controlled encrypted offline storage device plus one founder-controlled encrypted private cloud/object location in a separate failure domain. No public or third-party destination by default.

## C. Sensitive-content scan decision

| Decision | Founder entry |
| --- | --- |
| If scan finds only clearly non-sensitive debug/test artifacts, may they remain in private preservation history? | ☐ No ☐ Yes, itemized in redacted register |
| If scan finds live/possibly live secrets, private signing material or personal/user data: | ☐ Stop and remediate ☐ Restricted preservation decision: __________ |
| Approved scanning tools/operator: | ______________________________________________ |

**Recommendation:** never silently rewrite history or claim a sanitized archive. Stop on live/possibly live secrets, unclassified key material or real user data.

## D. Product decisions required before any extraction trial

| Item | Choose | Recommendation |
| --- | --- | --- |
| Source ownership | ☐ Keep KindBudget as evidence/reference ☐ Prepare independent home after extraction acceptance | Prepare independence in principle; activate sole ownership only after extraction success and separate acceptance. |
| License/copyright | ☐ Keep private/proprietary for now ☐ Source-available ☐ Open source ☐ Defer | Preserve existing rights/notices and defer public redistribution until rights/dependency review. No legal determination here. |
| Legacy Android identity | ☐ Preserve ID/signing lineage ☐ Distinct ID with encrypted export/import ☐ Defer | Retain root `app/` unchanged; prefer distinct modern ID only for isolated tests, no release/signing change. |
| Initial platform target | ☐ Android-first ☐ Android+compile-only web ☐ Broader | Android-first runtime proof; no untested platform release claims. |
| Sync | ☐ Require dosync/1 compatibility ☐ Replacement design ☐ Explicitly defer | Defer new sync in extraction trial; preserve evidence and decide before parity/cutover claims. |
| Disabled AI implementation | ☐ Preserve disabled evidence ☐ Isolate removable adapter ☐ Remove with verified migration | Isolate disabled feature if feasible; no inference, endpoints or credential introduction. |
| Tracked media | ☐ Preserve unchanged ☐ Synthetic replacements later ☐ Other | Prefer synthetic replacements before wider release; preserve history now. |
| Migration ambition | ☐ No user migration ☐ Encrypted export/import only ☐ Direct importer later | No real user-data migration in trial; synthetic fixtures only later. |

## E. Separate extraction-trial authorization

Only after preservation passes and the decisions above are complete:

> I authorize only the bounded read/write extraction trial described in `phase-0b-founder-decision-packet.md` and `phase-0b-preservation-preflight.md`. I understand this does not authorize migration, ownership activation, production cutover, upstream cleanup, signing/branding changes, AI enablement or retirement of either implementation.

☐ Not authorized  
☐ Authorized — name/date/exact scope: ______________________________________

**Recommended default:** not authorized until protected/immutable preservation, encrypted redundant archives, sensitive-content scan and stored-copy recovery all pass with exact evidence.
