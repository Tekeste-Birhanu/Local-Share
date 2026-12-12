# Data Schema

## 1. Purpose and storage boundaries

LocalShare uses SQLite through Android Room to retain only the metadata needed to recover incomplete incoming files. The partial file bytes live in app-private persistent storage, separate from the visible `Documents/LocalShare` directory. Active session membership, QR invitation data, hotspot credentials, and temporary device keys exist only for the active session and are not stored in SQLite.

Each row represents one incoming file on this receiving device, from its first staged byte through successful publication and staging cleanup. Keeping the row through cleanup lets startup recovery distinguish an unfinished receive from a file whose publish already succeeded. The row is then deleted; completed files are managed in the SAF directory.

## 2. Entity: `partial_file`

| Column | SQLite type | Required | Rules |
|---|---|---:|---|
| `partial_id` | `TEXT` | Yes | Primary key; receiver-generated UUID. |
| `file_sha256` | `BLOB` | Yes | Expected SHA-256 digest of the complete file; exactly 32 bytes. |
| `display_name` | `TEXT` | Yes | Original leaf name for display and final naming; untrusted input, never used as the staging filename. |
| `mime_type` | `TEXT` | No | Sender-provided media type, treated as untrusted metadata. |
| `destination_category` | `TEXT` | Yes | One of `Photos`, `Videos`, `Audio`, `Apps`, `Documents`, `Others`, or `Folders`. |
| `relative_path` | `TEXT` | Yes | Validated path relative to the category directory, including the file's leaf name. For a folder send, preserves the relative directory structure beneath `Folders`. Must not be absolute or contain traversal segments. |
| `expected_size_bytes` | `INTEGER` | Yes | Declared complete file size; zero or greater. |
| `durable_bytes_received` | `INTEGER` | Yes | Last durably written byte offset; from zero through `expected_size_bytes`. Defaults to zero. |
| `partial_storage_key` | `TEXT` | Yes | Receiver-generated opaque relative key for app-private staging storage. Never derive this value from a sender-supplied name or path. |
| `state` | `TEXT` | Yes | One of `RECEIVING`, `PAUSED`, `INTERRUPTED`, `FAILED`, `READY_TO_PUBLISH`, `PUBLISHING`, or `CLEANUP_PENDING`. |
| `publication_uri` | `TEXT` | No | SAF URI for the temporary or final destination document created for this row. Persisted when known so recovery can inspect, finish, or remove the same document. |
| `publication_name` | `TEXT` | No | Collision-safe final leaf name, persisted before renaming the verified temporary document. Null before publication begins. |
| `last_error_code` | `TEXT` | No | Stable, non-sensitive error category for the last recoverable failure; never store exception text, file contents, or credentials. Cleared when the operation resumes. |
| `created_at_ms` | `INTEGER` | Yes | Creation time as UTC Unix epoch milliseconds. |
| `last_activity_at_ms` | `INTEGER` | Yes | Time of last accepted transfer progress or explicit resume, as UTC Unix epoch milliseconds. |
| `expires_at_ms` | `INTEGER` | Yes | Expiry time as UTC Unix epoch milliseconds; set to `last_activity_at_ms + 7 days` and extended when transfer activity resumes. |

### SQLite constraints and indexes

```sql
CREATE TABLE partial_file (
  partial_id TEXT NOT NULL PRIMARY KEY,
  file_sha256 BLOB NOT NULL CHECK (length(file_sha256) = 32),
  display_name TEXT NOT NULL,
  mime_type TEXT,
  destination_category TEXT NOT NULL CHECK (
    destination_category IN ('Photos', 'Videos', 'Audio', 'Apps', 'Documents', 'Others', 'Folders')
  ),
  relative_path TEXT NOT NULL,
  expected_size_bytes INTEGER NOT NULL CHECK (expected_size_bytes >= 0),
  durable_bytes_received INTEGER NOT NULL DEFAULT 0 CHECK (
    durable_bytes_received >= 0 AND durable_bytes_received <= expected_size_bytes
  ),
  partial_storage_key TEXT NOT NULL UNIQUE,
  state TEXT NOT NULL CHECK (
    state IN ('RECEIVING', 'PAUSED', 'INTERRUPTED', 'FAILED', 'READY_TO_PUBLISH', 'PUBLISHING', 'CLEANUP_PENDING')
  ),
  publication_uri TEXT,
  publication_name TEXT,
  last_error_code TEXT,
  created_at_ms INTEGER NOT NULL,
  last_activity_at_ms INTEGER NOT NULL,
  expires_at_ms INTEGER NOT NULL,
  CHECK (last_activity_at_ms >= created_at_ms),
  CHECK (expires_at_ms >= last_activity_at_ms),
  CHECK (state NOT IN ('READY_TO_PUBLISH', 'PUBLISHING', 'CLEANUP_PENDING') OR
         durable_bytes_received = expected_size_bytes),
  CHECK (state != 'CLEANUP_PENDING' OR
         (publication_uri IS NOT NULL AND publication_name IS NOT NULL))
);

CREATE INDEX index_partial_file_expiry ON partial_file(expires_at_ms);
CREATE INDEX index_partial_file_state ON partial_file(state);
CREATE INDEX index_partial_file_resume_candidate
  ON partial_file(file_sha256, expected_size_bytes, relative_path);
```

The resume index finds possible matches only; a digest, size, and path do not establish sender identity. The sender must confirm resuming after the recipient reconnects. Rows are not unique by digest because the same file may be received more than once. `last_error_code` is a bounded application-defined value such as `STORAGE_UNAVAILABLE`, `SOURCE_CHANGED`, or `DESTINATION_UNAVAILABLE`; do not put raw exception messages there.

## 3. Data lifecycle and invariants

- Staging files use receiver-generated opaque names under app-private persistent storage. Incomplete files are not visible in Android file manager.
- Write each chunk and sync the app-private staging file with `FileDescriptor.sync()` before committing a larger `durable_bytes_received` value in Room. After a crash, truncate staged bytes beyond that durable offset; if the staged file is shorter, lower the offset to its actual length and resume from there. Never report uncommitted bytes as received.
- On app startup, change rows left in `RECEIVING` to `INTERRUPTED`, finish `CLEANUP_PENDING` cleanup, then expire stale incomplete rows before resuming publication or transfer work. Reconcile remaining `PUBLISHING` rows against their SAF document and staged file. Reboot and force-stop end active transfers; saved partial data remains available until expiry.
- Every accepted byte-progress update and explicit retry resume updates `last_activity_at_ms` and sets `expires_at_ms` to seven days after that activity. When an incomplete row expires, delete its staged bytes and any app-created incomplete destination document; cleanup is safe to repeat if interrupted. For `CLEANUP_PENDING`, the destination has already been verified as complete, so finish staged-file cleanup and delete the row without deleting the published file.
- When all bytes arrive, verify the actual staged size and SHA-256 digest, then commit `READY_TO_PUBLISH`. Create a dot-prefixed temporary document in the final category directory, named deterministically from `partial_id`, and persist its URI with state `PUBLISHING` as soon as it is available. If the app stops after creation but before the URI is committed, recovery searches for that exact temporary name and adopts it.
- Copy staged bytes to the temporary document, flush and close it, then reopen and verify its size and SHA-256 digest. Persist a collision-safe `publication_name`, then rename the verified temporary document to that final name. Commit its final URI and `CLEANUP_PENDING` state together. If interrupted before rename, recovery clears and rewrites the temporary document; if interrupted after rename, it finds `publication_name`, verifies the final document, and proceeds to cleanup.
- Remove staged bytes and delete the row only after publication succeeds; if the app stops during cleanup, startup repeats cleanup. For `CLEANUP_PENDING`, never remove the verified published file. A publication error leaves verified staged bytes available, records a stable `last_error_code`, and does not mark the item complete. Never overwrite a pre-existing user file; allocate a numbered suffix before rename and choose another suffix if the provider reports a conflict.
- SAF providers can differ in their support for reliable document creation, truncation, deletion, and rename. Validate these operations on supported providers. If a temporary document cannot be safely cleared or renamed, delete only that app-created temporary document, keep the verified staged file, and report a recoverable destination error rather than exposing incomplete content.
- Validate `destination_category` and every path segment before filesystem operations. Reject absolute paths, `..`, empty or invalid path components, and any resolved target outside the selected category directory. The stored path is relative only.
- Room schema migrations are versioned; add new fields and states through migrations rather than replacing user data. No seed records are required.

## 4. Data minimization

Do not persist the session invitation key, QR payload, hotspot SSID or credentials, private keys, session certificate private material, or ephemeral peer identity in this schema. File names, MIME types, and relative paths are received from other devices and must be validated before use. SQLite stores no file contents; file bytes remain in the protected staging file until verified publication or expiry cleanup.
