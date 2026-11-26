# Media Upload and Coursework Attachment Crosswalk — Pass 9

**Inspection date:** 2026-11-26  
**Web source:** `kenroot316-maker/i-learn` `main`: `apps/api/src/modules/media/media.controller.ts`, `media.service.ts`, `image-file.ts`, and Tasks controller/service.  
**Android source:** `feat/live-school-api-premium-brown-ui`: `MediaApi.kt`, `MediaRepository.kt`, `MediaRepositoryImpl.kt`, `ApiClientFactory.kt`, `RoleWorkspaceRepositories.kt`, `MainActivity.kt`, `TasksViewModel.kt`, `TasksScreen.kt`.  
**Scope:** Static source crosswalk and native implementation. No QA file upload, device workflow or production file operation was performed.

## 1. Server media contract

The web media controller exposes authenticated:
- `POST /v1/media?kind=TASK_SUBMISSION`, multipart field `file`.
- `DELETE /v1/media/:id` to delete an asset uploaded by the caller, or by an administrator.
- `GET /v1/media/:id/url` to mint a short-lived signed URL after visibility checks.
- `GET /v1/media/:id?token=...` to stream bytes under the signed URL.

For a `TASK_SUBMISSION` upload, the controller permits Student and the designated staff roles. The request is tenant-scoped; an uploaded asset is created inside `withTenant(...)`. The task service later validates that every referenced media asset exists inside the same campus transaction before linking it to a learner submission. Enrollment and task ownership are validated by the task lifecycle endpoints.

### Actual file policy

The backend does not currently accept arbitrary PDFs or Office documents. It validates bytes, not client-supplied MIME type or filename. The accepted formats are:
- JPEG (`image/jpeg`)
- PNG (`image/png`)
- WebP (`image/webp`)

Maximum size is 5 MB per image. SVG is rejected. The backend inspects image structure/dimensions and rejects malformed uploads. Therefore mobile currently supports **image attachments only**, not general documents.

### Upload response

The controller returns a `StoredAsset` projection:
`id`, `kind`, `mimeType`, `byteSize`, `width`, `height`, `checksum`, `storageKey`, `createdAt`.

The Android media DTO maps this flat response shape. No raw storage bytes or filesystem path are exposed to the Android client.

## 2. Android media implementation

Added to the working branch:
- `MediaApi`: multipart POST to `v1/media` with authenticated bearer token, authenticated campus header and fixed `TASK_SUBMISSION` kind.
- `MediaRepository` and `MediaRepositoryImpl`: student-role gate, nonblank server-issued campus context, 5 MB limit, JPEG/PNG/WebP MIME allow-list, safe filename filtering and bounded network error mapping.
- `ApiClientFactory.createMediaApi`: validated HTTPS base URL and retry disabled for non-idempotent upload POST.
- `RoleWorkspaceRepositories.media`, `MainActivity` and `RoleHomeScreen`: inject media repository only into authenticated online role workspaces and Tasks ViewModel.
- Student task image picker uses Android's document/content picker, reads the selected content URI, rejects unsupported MIME types and caps reads at 5 MB before upload.
- Supports task-level attachments for `FILE` tasks and question-level attachments for `FILE_UPLOAD` questions.
- Uploaded server asset IDs are attached to the relevant task draft and sent through the existing autosave/submit contract.
- Task-level limit is 20 images; per-question limit is 10, matching the server DTO limits.
- Learners can remove a selected image from the local task draft; that updated draft is autosaved. The media asset itself is currently not deleted from the media store when removed from a draft, so an unlinked asset may remain until media cleanup or a future explicit delete integration.
- Uploads are guarded against concurrent submit, autosave and navigation. Submission is blocked until an upload finishes.
- The UI states explicitly that PDF and Office documents are not accepted by the current API; no false document-picker support is shown.

## 3. Coursework parity status update

| Student workflow | Current Android status | Notes |
|---|---|---|
| Student task list | Partially wired | Feed/cards/counters present; now navigates to detail |
| Learner-safe task detail | Implemented in source, build/QA pending | Server projection omits answer keys and explanations |
| Start/resume attempt | Implemented in source, build/QA pending | Server stamps start and expiry |
| Answer editor | Implemented for multiple choice, multiple answer, true/false, numeric, short/long text and essay | Unsupported file formats are not represented |
| Autosave | Implemented in source, build/QA pending | Debounced, serialized and flush-on-back; server remains authoritative |
| Image uploads | Implemented in source, build/QA pending | JPEG/PNG/WebP only, max 5 MB, authenticated and tenant scoped |
| Image attachments on task-level FILE | Implemented in source, build/QA pending | Requires at least one image before submit |
| Image attachments on required FILE_UPLOAD question | Implemented in source, build/QA pending | Requires at least one image for each required file question |
| Submit and history | Implemented in source, build/QA pending | Explicit confirmation, history read and teacher feedback |
| Server timed attempt | Implemented in source, build/QA pending | Countdown uses server-issued expiry and requests submit at expiry; API decides final outcome |
| PDF/Office documents | Not supported by current backend | Must use web portal only if/when web backend supports the required file types |

## 4. Safety and correctness constraints retained

- The Android app never chooses another student's identity or campus. It uses server-issued user/tenant context from the authenticated session.
- Backend byte sniffing remains the security boundary; client MIME and size validation are only early user feedback.
- Android uploads only `TASK_SUBMISSION`, not AVATAR, ELECTION_BANNER, candidate photo or other media kinds.
- Media asset IDs are linked only by the task service after server tenant and task/submission authorization checks.
- The server, not the handset clock, decides task availability, expiry, late status and acceptance.
- Do not test image upload or submit against production. Use an isolated QA Student account and a QA task fixture.
- No QA workflow or handset upload has been verified by this document.

## 5. QA plan

1. Use isolated QA Student account and a published image-upload task fixture.
2. Test valid JPEG, PNG and WebP each under 5 MB; verify API returns the asset projection and task autosave links the asset ID.
3. Test empty, malformed, SVG, GIF, PDF, Office and greater-than-5MB inputs; verify client rejects unsupported MIME early and API rejects forged MIME/invalid bytes.
4. Test max 20 task-level assets and max 10 per file question; confirm further uploads are blocked and server DTO rejects excess IDs.
5. Test removal of one attachment, autosave, reopening task detail and verifying the removed ID is absent from the saved draft.
6. Verify that an asset from another campus is rejected when linked, and another student's asset is never exposed through learner submission/visibility routes.
7. Start a timed task, edit while autosave is in flight, upload image near expiry and verify server receives final work without racing or duplicate submit.
8. Sign out/switch account and verify no task draft or local asset metadata is visible to the next user.
9. Test upload/submit network failure and recover by reloading task and submission history; never blindly replay an uncertain non-idempotent media upload.

**Status:** Native source implementation added; latest matching CI and QA verification still pending. No production data or file was modified.
