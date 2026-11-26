# Android administration: user directory pass 1

## Scope
This pass adds the native user-account directory and core account lifecycle actions using existing I-LEARN API routes. It is an implementation slice, not a claim of complete HR, campus, or superadmin parity.

## Android routes and models
- `GET /v1/users`: searchable directory, with optional role and active-state filters.
- `POST /v1/users`: create an account; when the password is omitted the API generates a strong credential and returns it once.
- `PATCH /v1/users/:id`: update name, role, campus assignment, and active state.
- `PATCH /v1/users/:id/password`: request a server-generated password and show it once.
- `GET /v1/tenancy/campuses`: populate campus assignment choices for Super Admin.

## Role boundaries mirrored in the app
| Action | SUPER_ADMIN | HR_OFFICER | CAMPUS_ADMIN |
|---|---:|---:|---:|
| List/search users | Yes | Yes | Own campus only |
| Create users | Yes | No | Own campus only |
| Change role / active status | Yes | No | Own campus only |
| Reset campus account password | Yes | Yes | Own campus only |
| Reset network-level account password | Yes | No | No |
| Create/assign network-level roles | Yes | No | No |

The API remains authoritative. The UI removes the current account's edit/reset controls and the backend independently blocks self-role changes, self-deactivation, and self-password resets.

## Credential handling
- Create requests omit the password so the server generates a unique strong credential.
- Password reset submits an empty object to request a generated credential.
- The returned password is kept only in an in-memory ViewModel state and a one-time dialog.
- Closing the dialog, navigating away, or signing out clears the ViewModel secret.
- There is no local persistence, account cache, analytics event, or log statement for the generated password.
- The administrator must copy it and deliver it only via the school's approved secure channel.

## Data and limits
- No user or campus records are fabricated.
- No direct database access or production data writes are performed by the app code.
- Account changes are audited by the existing backend.
- The existing `GET /v1/users` response is capped at 300 rows and currently has no pagination parameters. This first screen therefore supports searching/filtering within the returned page; complete large-network directory paging requires a separate backend/API increment.
- There is no delete-user route. The app intentionally does not add one; deactivation is confirmed and retains the account and records.
- Campus/organization creation, feature-flag governance, network metrics, audit search/export, bulk account import, and other superadmin controls are not part of this pass.

## Verification
- Android CI must pass both QA and Live unit tests and package both debug APK variants.
- Device installation and authenticated QA account workflows must still be tested on a real device before claiming end-to-end verification.
