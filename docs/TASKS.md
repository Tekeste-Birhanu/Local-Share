# Implementation Tasks

## How to use this plan

- Work through tasks in dependency order. Keep task IDs stable as implementation proceeds.
- A task is complete only when every checklist item is done and its stated verification has passed.
- Read the linked requirements and decisions before implementation. Update the source document when an approved behavior or technical decision changes.
- Device-specific networking and SAF behavior must be checked on physical Android devices; emulator success alone is insufficient.

## M1 — Build the app foundation and local session

### T1.1 — Create the Expo and Android project baseline

- [x] Set up the React Native, Expo, and TypeScript application.
- [ ] Configure Android API 29 as the MVP minimum and verify the generated manifest after rebuilding; the Expo build-properties setting is present, but a rebuild has not yet verified it.
- [ ] Configure the Kotlin Expo native module and Android build so native code can be called from TypeScript.
- [x] Set the initial user-facing app version to `1.0.0` and Android `versionCode` to 1; increment `versionCode` for each release.
- [ ] Add the agreed unit and UI test tooling: `jest-expo`, React Native Testing Library, JUnit 4, and AndroidX instrumentation.
- [x] Build and launch a debug app on a physical Android API 37 device; record setup commands in `README.md`.
- [ ] Rebuild after configuring API 29 and verify the generated app manifest reports `minSdk=29`.
- [x] Confirm the app has no mandatory backend, paid API, or cloud service.

**Local setup status:** JDK 17, Node.js 24, Android SDK Platform 37, Build Tools 36, Platform Tools, Command-line Tools, and the Emulator package are installed. `adb` has been verified from the SDK's `platform-tools` directory. The Google Play emulator system image download timed out; an emulator image is optional when using a physical Android device. The user's PowerShell has `ANDROID_HOME` configured; verify environment visibility before running builds from another shell.

**Current status:** A debug build compiled and launched on a physical Android API 37 device. The installed build reported `minSdk=24` despite the API 29 product requirement; `expo-build-properties` is now configured to set API 29. Rebuild and inspect the generated app manifest before counting minimum-API configuration as verified. The Expo module compiled and autolinked; calling its TypeScript binding at runtime and adding the planned test tooling remain outstanding.

### T1.2 — Implement the three-action Home and app navigation

- [ ] Implement Home with only **Send**, **Receive**, and **Files** as primary actions; Send starts a session and Receive scans its QR.
- [ ] Add routes/screens for joining, the active session, and the in-app file manager.
- [ ] Add accessible labels, font scaling support, and loading, empty, and error states for the implemented screens.
- [ ] Verify navigation and screen states with UI tests and on an Android device.

### T1.3 — Create and release the local-only hotspot

- [ ] Implement the Kotlin lifecycle for `WifiManager.startLocalOnlyHotspot`, including permission handling, setup failure, and explicit session shutdown.
- [ ] Keep hotspot credentials in memory only and expose them only to the active session QR/join flow.
- [ ] Verify hotspot creation and release on physical API 29+ devices from more than one manufacturer.
- [ ] Confirm stopping the creator app or hotspot ends the session and notifies connected peers.

### T1.4 — Define and implement QR session pairing

- [ ] Implement the versioned QR payload defined in the QR pairing stack decision and AD-07; validate payload size, version, and fields before use.
- [ ] Render the creator QR and **View QR** affordance; scan it with Expo Camera on a joining device.
- [ ] Request Android hotspot joining from QR details without asking the user to type connection credentials; show Android's system connection prompt if required.
- [ ] Handle QR scan cancellation, malformed or expired invitation data, denied permissions, and connection failure with retry paths.
- [ ] Verify a physical device can scan the QR and request the correct hotspot connection without internet; verify secure session discovery in T1.6.

### T1.5 — Implement session identity, encryption, and roster validation

- [ ] Generate per-session P-256 signing keys in Android Keystore and implement TLS 1.3 peer connections with certificate pinning as specified by AD-05.
- [ ] Verify the QR invitation key and joiner proof before enrolling a device; keep invitation data and private keys out of persistent app data and logs.
- [ ] Sign and verify creator roster updates, including monotonic roster versions and device certificate fingerprints.
- [ ] Reject invalid certificates, signatures, stale roster versions, and peers absent from the active roster.
- [ ] Verify valid and invalid handshakes with Kotlin tests and physical devices; do not use trust-all TLS.

### T1.6 — Discover session peers and manage membership

- [ ] Advertise and discover the active session through Android NSD/DNS-SD using the QR session identifier.
- [ ] Bind joining and peer sockets to the Android local `Network`; use multicast locking only while NSD requires it.
- [ ] Show connected devices by Android device name; do not add a nearby-device list.
- [ ] Support individual disconnect, self-disconnect, reconnect/rejoin with the active QR, and creator session end.
- [ ] Let a removed device rejoin while the QR remains active; stop accepting joins when the creator ends the session.
- [ ] Verify discovery, reconnect, removal, session end, and failure behavior on physical API 29+ devices.

## M2 — Implement file selection, storage, and two-device transfer

### T2.1 — Implement source selection and batch manifests

- [ ] Select photos and videos with Android Photo Picker where available, falling back to SAF; use SAF for other files/folders and retain content URIs as stream inputs rather than copying whole sources into memory.
- [ ] Add the installed-app picker for user-installed apps and include base and split APK files where available.
- [ ] Build validated file and folder manifests with safe display names, MIME metadata, byte sizes, and SHA-256 digests.
- [ ] Preserve folder-relative paths and map individual files to Photos, Videos, Audio, Apps, Documents, or Others.
- [ ] Handle revoked source access, unreadable files, unsupported items, and source changes before or during sending.
- [ ] Verify single, multi-file, folder, and APK selection on API 29+ devices.

### T2.2 — Create the fixed LocalShare folder through SAF

- [ ] Request the persisted Documents tree grant once and create the fixed `Documents/LocalShare` root and required category folders.
- [ ] Route individual received files to the agreed category and folder sends beneath `Folders`, preserving relative structure.
- [ ] Implement collision-safe numbered suffix naming without overwriting an existing item.
- [ ] Handle revoked grants, unavailable document providers, insufficient storage, and provider operation failures without losing staged data.
- [ ] Verify create, list, read, copy, move, rename, and delete operations through the granted tree on supported devices/providers.

### T2.3 — Implement the Room schema and staged-file lifecycle

- [ ] Create the `partial_file` Room entity, indexes, constraints, and versioned migration approach from `SCHEMA.md`.
- [ ] Store partial bytes under receiver-generated opaque names in app-private persistent storage, never cache or the visible destination tree.
- [ ] Commit byte offsets only after chunk data is durably written; reconcile file length and durable offset at startup.
- [ ] Implement transfer state transitions, bounded error codes, and seven-day expiry from last transfer activity.
- [ ] Implement repeatable expiry cleanup for database rows and staged files; keep credentials, session keys, and QR payloads out of SQLite.
- [ ] Verify migrations, offset recovery, expiry boundaries, and interrupted cleanup with Room/JUnit tests.

### T2.4 — Define and validate the framed transfer protocol

- [ ] Implement the versioned four-byte length-prefixed frame format from AD-09, including the 64 KiB control-frame and 256 KiB data-frame limits.
- [ ] Validate frame versions, types, sizes, IDs, offsets, manifest fields, and state transitions before processing data.
- [ ] Add protocol tests for malformed, truncated, oversized, out-of-order, and unsupported frames.
- [ ] Confirm large files stream in bounded memory without passing file bytes through the JavaScript bridge.

### T2.5 — Send and receive one file over an encrypted peer connection

- [ ] Implement one TLS/TCP listener and sender connection per peer, bound to the session network.
- [ ] Stream a selected file in bounded chunks and write chunks to the receiver's staged file.
- [ ] Verify final size and SHA-256 before a file can be published.
- [ ] Emit typed native-to-TypeScript connection, progress, speed, completion, and error events.
- [ ] Verify photo, video, audio, document, large-file, zero-byte, and APK transfers between physical devices.

### T2.6 — Publish verified files and recover interrupted publication

- [ ] Implement the `READY_TO_PUBLISH`, `PUBLISHING`, and `CLEANUP_PENDING` lifecycle from `SCHEMA.md`.
- [ ] Persist the SAF destination URI, verify published size and digest, and recover interrupted publication without overwriting existing files.
- [ ] Keep incomplete content hidden from the visible destination; remove staged bytes and metadata only after successful publication.
- [ ] Recover safely from process interruption during write, publication, and cleanup; retain verified staged data when publication fails.
- [ ] Verify fault cases with instrumentation on representative SAF providers, including unavailable storage and app termination at each lifecycle boundary.

## M3 — Add transfer controls and multi-device sending

### T3.1 — Add pause, resume, cancel, and per-file retry

- [ ] Implement sender and recipient controls for pause, resume, and cancel with independent per-recipient state.
- [ ] Ensure group resume does not resume a recipient that was individually paused.
- [ ] Retry only the failed file, resume from a verified durable offset, and ask the sender before resuming after recipient reconnection.
- [ ] Update the seven-day expiry when a retry resumes and preserve unrelated successfully received files.
- [ ] Verify controls and recovery for disconnects, app process loss, storage errors, and sender source changes.

### T3.2 — Broadcast one batch to multiple recipients

- [ ] Send the same batch over independent connections to all recipients connected when the send starts.
- [ ] Support the target of 8 total devices where host hotspot capacity permits; surface connection limits without interrupting existing recipients.
- [ ] Report separate progress, speed, pause/resume/cancel controls, and outcomes for each recipient.
- [ ] Isolate recipient failures so other connections continue; measure throughput and memory use under concurrent large-file sends.
- [ ] Verify on physical devices that recipients can connect to one another through the hotspot and exchange peer traffic as required by the protocol.

### T3.3 — Manage active sends and dynamic membership

- [ ] Enforce the session-size rule from F-03/AD-13: either peer may send in a two-device session, while only the creator may broadcast when three or more devices are connected; joined devices cannot initiate sends in that state.
- [ ] Enforce sender eligibility in the Kotlin transfer engine as well as the UI.
- [ ] Support simultaneous sends in both directions when exactly two devices are connected.
- [ ] Allow connected devices to join during an active send but include them only in later sends.
- [ ] Allow the sender to add files during a send for all connected recipients and remove incomplete files while retaining received partial data.
- [ ] Keep a completed session open for another send; warn before ending with active transfers, then stop all session transfers after confirmation.
- [ ] Resolve the PRD open decision about queuing another sender batch while a multi-recipient send is active before implementing send scheduling.
- [ ] Verify simultaneous two-device sends, reject a joined-device send request when three or more devices are connected, and verify membership changes during active sends, including a third device joining a two-device send.

## M4 — Finish the user experience and prepare the MVP release

### T4.1 — Keep active sessions visible in the background

- [ ] Implement the `connectedDevice` foreground service and Android-required permissions for active sessions and transfers.
- [ ] Show a persistent notification with transfer progress and pause/cancel actions; show incoming progress and completion to recipients.
- [ ] Handle app backgrounding, screen lock, notification permission denial, service termination, reboot, and force-stop according to the documented behavior.
- [ ] Verify notification actions and transfer continuity on API 29+ physical devices.

### T4.2 — Implement received-file browsing and organization

- [ ] Browse and search the SAF-managed LocalShare tree; sort by name, date, type, and size.
- [ ] Open files with the Android system-default app and support creating folders, renaming, copying, moving, and re-sharing files/folders.
- [ ] Support multi-select copy, move, and delete; confirm deletion and delete folder contents when a folder is deleted.
- [ ] Preserve existing files during conflicts and show the assigned numbered suffix.
- [ ] Handle empty folders, provider errors, revoked access, and partial operation failures without losing the original item.
- [ ] Verify operations in LocalShare and Android file manager, including accessibility and large folder behavior.

### T4.3 — Complete end-to-end and device validation

- [ ] Run the complete Send/Receive, file-send, retry, background, and file-management journeys from `APP_FLOW.md` on physical API 29+ devices.
- [ ] Validate hotspot capacity, QR-triggered joining, NSD, direct peer routing, TLS identity, and concurrent sends across representative manufacturers.
- [ ] Exercise storage exhaustion, permission denial/revocation, malformed peer input, disconnects, app process loss, reboot, and SAF-provider failure.
- [ ] Review accessibility, user-facing errors, sensitive logging, package visibility requirements, and data cleanup behavior.
- [ ] Update `PRD.md`, `APP_FLOW.md`, `DESIGN.md`, `ARCHITECTURE.md`, `SCHEMA.md`, and `README.md` if implementation changes approved behavior or decisions.
- [ ] Run configured automated tests, linting, type checks, and release builds; record any unavailable or device-only checks without marking them passed.

## Release checklist

- [ ] All MVP requirements in `PRD.md` are implemented and verified.
- [ ] Applicable automated tests, linting, type checks, and Android release build pass.
- [ ] Physical-device networking and concurrent-transfer checks are complete for the supported API range.
- [ ] File validation, TLS identity, SAF operations, retry recovery, and cleanup behavior have been reviewed.
- [ ] Accessible loading, empty, success, and error states are handled across the main journeys.
- [ ] Documentation and setup instructions match the implementation.
- [ ] Release app version and Android `versionCode` are recorded and incremented for the release.
- [ ] Known device/provider limits are documented before release.
