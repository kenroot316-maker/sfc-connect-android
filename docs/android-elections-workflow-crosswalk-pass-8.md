# Elections and Ballot Integrity Crosswalk — Pass 8

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main`, ElectionsController and ElectionsService  
**Android source:** `feat/live-school-api-premium-brown-ui`, voter/admin APIs, repositories, ViewModels and Compose screens  
**Scope:** Static source review plus mobile implementation hardening. No voter ballot was cast, no QA election was mutated, and no production election data was accessed or changed.

## 1. Server authorization model

The web Elections module is intentionally not protected by one static `@Roles()` list for every route. It uses JWT authentication, tenant context, the campus `elections` feature flag, and election-row permission checks.

- Campus-level managers: `SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`.
- A user appointed as an `ElectionOfficer` may administer the specific election they are appointed to, but does not become a campus-wide manager.
- Election creation and election-officer appointment/removal are campus-manager-only.
- Election admin list returns only elections where the caller is a campus manager or has an officer appointment for that election.
- The server derives voter eligibility from the sealed roll; the Android client cannot self-assign eligibility or supply voter entitlements.
- Election casts are tenant-scoped and performed under an election-row lock in a transaction. Ballot integrity chain and counters are maintained server-side.
- A cast creates an unlinkable ballot record; the server does not store the voter identity on the ballot row. The one-time receipt is returned in the response and is not stored/logged by the election service.
- Receipt verification is a separate operation that accepts the receipt and returns a verification projection.

## 2. Voter workflow — web vs Android

| Operation | Web API | Android state |
|---|---|---|
| Eligible election list | `GET /v1/elections/mine` | Wired: voter list |
| Learner-safe ballot | `GET /v1/elections/:id/ballot` | Wired: ballot and candidate list |
| Select candidates / abstain | Client selection constrained by server-provided `maxSelections` | Wired locally; server revalidates all candidate IDs and abstentions |
| Cast ballot | `POST /v1/elections/:id/vote` | Wired; now requires an explicit review/confirmation step |
| One-time receipt | Returned only by successful cast response | Displayed and copyable; retained in session memory for multiple elections |
| Verify receipt | `POST /v1/elections/:id/verify` | Wired |
| Vote reactions | `POST /v1/elections/:id/reactions` | Not declared in inspected voter Retrofit API |
| Public results / live status | `GET /v1/elections/:id/results`, `live` | Not exposed through voter repository in the inspected API slice |

### Mobile hardening added

- Added a review-and-confirm dialog before vote submission. It summarizes the candidate selection count and blank/abstained positions and warns the user that a cast ballot cannot be changed.
- Added in-flight guards against repeat taps while ballot loading, casting, receipt verification or reconciliation is active.
- Candidate selection is blocked once the ballot is closed, already voted or busy.
- A successful cast marks the currently displayed ballot as already voted immediately, before subsequent list refresh.
- Receipts are retained in a list for the current in-memory session so opening another election does not discard a previously returned receipt. Each receipt is associated with its election ID and has a copy action.
- If the vote request fails, the app re-fetches the ballot status. If the server reports `hasVoted=true` but the response receipt was not received, the UI tells the user not to cast again and to contact the election commission. It does not blindly replay an uncertain ballot request.

### Remaining voter limitations

- One-time receipts are now written to an account-scoped namespace using the existing AES-GCM/Android Keystore encrypted cache. They remain available for up to 365 days and are cleared on sign-out/account replacement. Receipts stay local; they are not sent to analytics or synchronized to another account.
- Each saved receipt has its own verification action that sends its original election ID and receipt code to the server. This avoids accidentally verifying a receipt against whichever ballot happens to be open.
- If secure local persistence fails after the server successfully casts a ballot, the UI warns the voter to copy the one-time receipt immediately before leaving the screen.
- No automated end-to-end ballot has been cast in QA yet. The UI is not marked QA verified.
- The client must never assume that a request timeout means the vote failed. The current reconciliation path checks server ballot status to reduce duplicate-cast risk; QA should specifically test “server committed, response lost” and “server did not commit” cases.
- Server-side eligibility, opening/closing window, sealed-roll rules, maximum selection counts, duplicate vote prevention and receipt validity remain authoritative.

## 3. Election administration — role and scope matrix

| Actor | Web permission | Android entry and current coverage |
|---|---|---|
| `SUPER_ADMIN` | Campus election manager | Election Commission entry; create and manage campus elections |
| `CAMPUS_ADMIN` | Campus election manager | Election Commission entry; create and manage campus elections |
| `REGISTRAR` | Campus election manager | Election Commission entry; create and manage campus elections |
| Any individually appointed `ElectionOfficer` | Manage only the election(s) where appointment exists | New Assigned Election Duties entry; list is server-filtered to caller's appointments |
| Other authenticated roles without an officer appointment | No election admin records | Entry may open but the server-filtered list is empty; no campus-wide permissions granted |
| `STUDENT`, `FACULTY`, `PARENT` | Voter UI when the sealed roll says eligible | Voter Elections entry; the sealed roll remains authoritative |

### Management workflow coverage and gaps

The web supports:
- Admin election list/detail.
- Create and update election settings and eligibility, with eligibility frozen after voter roll sealing.
- Create/update/delete positions and candidates while the election remains configurable.
- Appoint/remove officers, restricted to campus managers.
- Preview/seal voter roll.
- Open, close, publish and cancel lifecycle.
- Admin audit, live turnout, results and ballot chain integrity checks.
- Candidate reactions.

Android has a substantial election-admin screen/repository covering list/detail, create/update settings, positions, candidates, officers, roll, audit, reporting, and lifecycle actions. Still outstanding:
- No dedicated automated QA verification of each manager vs officer capability.
- No media upload for election banners or candidate photos; admin API accepts asset IDs but general mobile media upload is not integrated.
- Reactions not represented in voter API/UI.
- Fine-grained admin UI controls still need line-by-line review against election status and officer-vs-manager permissions. The backend must reject any operation the caller is not appointed for.
- Add negative tests for ordinary role with no appointment, officer of another election, cross-campus election IDs, non-manager officer appointment/removal, edits after roll seal, and lifecycle transitions after close/publish.

## 4. Role navigation adjustment

The mobile service catalog now separates:
- `Election commission` for campus managers (`SUPER_ADMIN`, `CAMPUS_ADMIN`, `REGISTRAR`).
- `Assigned election duties` for other roles, to make individually appointed officer work discoverable.

This navigation choice does not grant permissions. `GET /v1/elections/admin` filters to only the manager's campus elections or the officer's assigned election records. If the server returns no records, the native screen should show an empty state rather than exposing another campus's election data.

## 5. QA verification plan (not yet run)

Use isolated QA election fixtures only:
1. Manager creates a test election, adds positions/candidates and appoints a test officer.
2. Manager opens the roll and verifies the sealed roll count matches the fixture.
3. Appointed officer (not manager) opens only their assigned election and can perform the operations their service permission allows; cannot create another election or appoint officers.
4. Student, Faculty and Parent test accounts see only ballots for which the server roll marks them eligible.
5. Test single-choice, multi-answer, multi-seat positions, blank abstention, candidate ID mismatch, duplicate cast, closed election, feature flag disabled, and cross-campus election ID.
6. Simulate lost response after server cast; verify mobile re-fetches ballot status and does not allow a second cast.
7. Verify receipt once, copy it, open another election, and confirm prior receipt remains visible for that process session.
8. Restart the app and verify that encrypted receipts remain available; sign out or switch accounts and verify they are cleared/not visible to the next account.
9. Verify chain and tally only through server endpoints, without assuming the device is a vote-counting authority.

**No election workflow is QA verified or production verified by this document. No ballot was cast as part of this inspection.**


## Implementation update — receipt persistence

- Added `ElectionReceiptStore`, using `EncryptedOfflineStore`'s AES-GCM encryption and an Android Keystore-held key.
- Receipt namespace: `account:<authenticated user id>:election-receipts`.
- Receipts are deduplicated by election ID and expire from local cache after 365 days.
- The namespace is erased by account cleanup on sign-out/account replacement. The receipt is not persisted in plaintext and is not included in offline action queues.
- Added per-receipt verification using the election ID stored with each receipt.
- CI for this latest encrypted receipt revision is pending; no QA verification has occurred.
