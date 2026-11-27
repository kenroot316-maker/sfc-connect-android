# Notification inbox pagination

The mobile inbox uses the existing authenticated I-LEARN API. This feature adds no
endpoint and does not create notification records.

## Existing API contract

- `GET /v1/notifications?limit=20&offset=0`
- Required headers: `Authorization: Bearer <session token>` and
  `x-tenant-id: <authenticated campus id>`
- Response: `{ items, total, unreadCount }`
- `limit` is 1–50 (default 20); `offset` is zero-based and non-negative.
- `total` is the number of rows matching the query, independent of the page.
  `unreadCount` is the caller's unread count across the whole inbox.

The API scopes rows to the JWT subject and the selected campus. The app never
chooses a campus or user ID from notification content.

## Mobile behavior

The first refresh loads the newest 20 rows. “Load more notifications” requests
the next page using the server-row offset. The UI retains newest-first order,
deduplicates overlapping IDs, and advances by the number of rows returned by
the server rather than the number of unique rows kept in memory. This handles
overlap when new notifications arrive between offset requests. An empty page
ends pagination.

The 24-hour encrypted offline snapshot stores the visible rows, server total,
and next offset. Older snapshots without pagination metadata remain readable
and start at the number of cached rows. A session change invalidates in-flight
requests so a previous account's response cannot repopulate the current inbox.

## Verification

- `NotificationWindowTest` covers overlap/deduplication, raw offset advancement,
  unread-count refresh, final-page detection, and empty-page termination.
- The API service test asserts deterministic `createdAt DESC, id DESC` ordering
  and negative-offset clamping.
- No production account, production database, payment, attendance, or grade data
  is needed for these checks.

Direct messaging is not included: the current API exposes notifications and
announcements, not a message-thread/send contract.
