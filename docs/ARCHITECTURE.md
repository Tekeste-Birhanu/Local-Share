# Architecture

## 1. Overview

- **Application:** LocalShare, an offline Android app for nearby file sharing.
- **Architecture style:** React Native application with a Kotlin native networking and transfer engine.
- **Deployment target:** Android, minimum API 29 for the MVP. Android API 26–28 support is deferred to a later version. Devices communicate directly over a temporary local Wi-Fi network; there is no mandatory backend.
- **Key constraints:** Multi-recipient concurrent transfers, large files, Android background execution, local-only connectivity, and encrypted peer transfers.

## 2. Technology stack

| Area | Choice | Notes |
|---|---|---|
| Frontend | React Native, Expo, TypeScript | Owns screens, user flows, file selection UI, and presentation of transfer state. |
| Android native integration | Kotlin using an Expo native module | Owns hotspot lifecycle, LAN networking, transfer sockets, local file I/O, and Android background transfer integration. TypeScript sends commands and receives state/progress events; file bytes do not pass through the JS bridge. |
| Backend | None | Devices connect directly over the local network. |
| Network creation | Android `WifiManager.startLocalOnlyHotspot` | Confirmed for Create network; API 26+. Platform/device behavior still needs validation. |
| Network joining | Android `WifiNetworkSpecifier` and `ConnectivityManager.requestNetwork` | API 29+. The QR supplies SSID and credentials; bind sockets to the returned local `Network` so traffic uses the hotspot. Android may display its connection prompt. |
| Session discovery | Android Network Service Discovery (NSD/DNS-SD) | Used internally after QR scan to find the creator's session service; no nearby-device list is shown. Hold a Wi-Fi multicast lock only while needed on Android versions that require it. |
| File transport | Direct TCP sockets with versioned, length-prefixed frames | One independent TLS connection from the sender to each recipient. Files stream sequentially in bounded chunks on each connection. Folder manifests preserve validated relative paths. |
| Transfer encryption | TLS 1.3 with per-device session certificates and roster-based certificate pinning | Each device has a distinct temporary cryptographic identity. The creator's certificate is pinned in the QR; the creator signs roster updates so peers can validate direct device connections. |
| Local storage | SQLite via Room for retry metadata; app-private persistent files for partial bytes; Android Storage Access Framework (SAF) for the visible LocalShare directory | Keep partial files out of cache so the system does not remove them before the 7-day inactivity expiry. Once, grant access to `Documents`; the app creates and manages its fixed `Documents/LocalShare` subfolder. No per-transfer destination choice. |
| QR pairing | Expo Camera for scanning and `react-native-qrcode-svg` for rendering; payload is versioned JSON with hotspot details, session ID, creator certificate fingerprint, and a random 256-bit session invitation key | Scanning requests an Android connection without manual password entry; Android may show a system connection prompt. The invitation key authenticates a joiner inside TLS and expires when the creator ends the session. |
| Installed app APKs | Android `PackageManager` and `ApplicationInfo` APK paths | Query user-installed apps and stream their base and split APK files into the send pipeline. Android 11+ package visibility requirements apply. |
| File integrity | SHA-256 digest per file | The receiver checks final size and digest before making the file visible. |
| Testing | `jest-expo` and React Native Testing Library for TypeScript; JUnit 4 for Kotlin; AndroidX instrumentation on devices | Add device-to-device tests for hotspot, NSD, TLS, and concurrent transfers; emulators alone cannot validate hotspot behavior. |
| Background session and transfers | Android foreground service using the `connectedDevice` service type | Keeps the active local session and transfers visible with a persistent notification; API-specific permissions and lifecycle behavior must be configured. |

No remote service, paid API, cloud storage, or mobile data is required.

## 3. System boundaries

```text
+-----------------------------+
| React Native / Expo         |
| TypeScript UI and app flow  |
+--------------+--------------+
               | Commands and state/progress events
               v
+-----------------------------+        Android platform APIs
| Kotlin native networking    | <----> Hotspot, permissions,
| and transfer engine         |        foreground service, files
+--------------+--------------+
               | Encrypted TCP connections over temporary local Wi-Fi
               v
        +-----------------------+
        | Other LocalShare      |
        | Android devices       |
        +-----------------------+
```

There is no backend trust boundary. Each device is a peer. The native layer owns socket and file-byte operations; the React Native layer receives bounded state and progress updates.

## 4. Modules and responsibilities

| Module / area | Responsibility | Important dependencies or boundaries |
|---|---|---|
| TypeScript application | Home Send/Receive flows, connected-device UI, file-manager UI, send controls, and presentation of recipient state. | Send starts a session; Receive scans the creator's QR to join. Calls the Kotlin module through typed commands/events. Must not implement large-file socket streaming in JavaScript. |
| Kotlin network/session module | Create/release the local-only hotspot; advertise the creator session through NSD; join from QR; maintain the signed device roster and each peer's current transfer endpoint. | Uses Android Wi-Fi, NSD, and network-bound sockets. NSD is automatic internal rendezvous, not a user-facing nearby list. |
| Kotlin transfer engine | Run a separate TLS/TCP connection per recipient; frame control messages and file chunks; stream, pause, resume, cancel, retry, and report independent progress. | Owns file-byte I/O, frame validation, encryption, SHA-256 checks, partial data, and concurrency. One peer failure must not stop other peers. |
| Android file integration | Read user-selected content and installed-app APKs; save completed files into categorized LocalShare folders; keep partial content private. | Use Android Photo Picker where available, with SAF as a compatible fallback for media, documents, and folders; use SAF for the fixed visible LocalShare tree and PackageManager to read eligible user-installed base/split APKs. |
| Android background integration | Keep the active session and transfers running while backgrounded or locked and expose persistent notification controls. | Use a `connectedDevice` foreground service with Android-required permissions and notification APIs. |

## 5. Key technical decisions

- **AD-01 — Android-first:** Android is the first platform. The MVP minimum is API 29; API 26–28 support is deferred.
- **AD-02 — UI/native boundary:** TypeScript owns the React Native/Expo UI and user flow. Kotlin owns Android networking, socket transfer, and file-byte operations. The bridge carries commands, metadata, and progress events rather than file bytes.
- **AD-03 — Direct local networking:** Devices communicate without a backend over a temporary local Wi-Fi network. Create network uses Android's local-only hotspot API.
- **AD-04 — Multi-recipient transfer model:** One independent connection and outcome per recipient; the native transfer engine isolates recipient failures.
- **AD-05 — Encrypted transfers and peer identity:** Use TLS 1.3 with per-device certificates for each connection. Generate temporary P-256 signing key pairs in Android Keystore. The QR pins the creator's self-signed TLS certificate by SHA-256 fingerprint. During first join, the client verifies that certificate, sends the invitation key inside TLS, and proves possession of its own private key by signing a fresh 32-byte creator nonce and session ID with `SHA256withECDSA`. The creator signs roster updates with its pinned key over the exact serialized roster bytes. Later direct connections use mutual TLS and accept only device certificate fingerprints in the current signed roster.
- **AD-06 — Open session joining:** Anyone with the active session's QR code may join without creator approval. The creator can remove connected devices and end the session. Removing a device disconnects it but does not prevent it from rejoining with the active QR.
- **AD-07 — QR session key:** Generate a cryptographically random 256-bit invitation key and include it in the session QR. A joiner presents it inside the TLS-protected connection to authenticate session membership. Use certificate-based TLS for connection encryption and peer identity; do not use one shared group key as every device's TLS identity. The invitation key expires when the creator ends the session; anyone with the QR can join while the session is active.
- **AD-08 — Session rendezvous:** The creator advertises one session service with Android NSD/DNS-SD. After the QR-based hotspot connection, the joiner discovers the matching session ID and connects to its advertised endpoint. Bind sockets to the local-only `Network` returned by Android when joining. The creator distributes each member's current transfer-listener endpoint in the signed roster. This is automatic protocol discovery; the app does not show a nearby-device list.
- **AD-09 — Transfer framing and integrity:** TCP uses a four-byte big-endian frame length followed by a protocol version, frame type, and payload. Control frames use UTF-8 JSON and are capped at 64 KiB. File-data frames carry transfer/file IDs, byte offset, and at most 256 KiB of file data. Each connection transfers one file at a time, in order. Reject unsupported versions, malformed frames, and lengths over the relevant cap. Each file manifest includes its display name, optional MIME type, destination category, category-relative path, size, and SHA-256 digest; folder manifests preserve validated relative paths. A receiver publishes the file only after size and digest verification.
- **AD-10 — Android selection and storage:** Use Android Photo Picker for photos/videos where available, with SAF selection as a fallback; use SAF for other documents/folders and content URIs as Kotlin stream inputs. Once, request a persisted SAF tree grant to `Documents`, then create/manage the fixed `Documents/LocalShare` directory under that grant. The app chooses the destination automatically for every received item and limits file-manager operations to `LocalShare`. Publish verified staged files through a dot-prefixed temporary document in the final category directory, then rename it to the collision-safe final name so incomplete content is not shown as a normal file. If the provider cannot reliably rename, keep the verified file staged and report a recoverable destination error.
- **AD-11 — QR and test tooling:** Use Expo Camera for QR scanning and `react-native-qrcode-svg` for displaying the session QR. Use `jest-expo` with React Native Testing Library for TypeScript, JUnit 4 for local Kotlin tests, and AndroidX instrumentation for Android API and on-device tests.
- **AD-12 — Background execution:** Use a `connectedDevice` foreground service for the active local session and transfers, with the persistent notification and permissions required by the running Android version.
- **AD-13 — Transfer initiation by session size:** With exactly two connected devices, either peer may initiate a send, including simultaneous sends in both directions. With three or more connected devices, only the creator may initiate a broadcast to all other devices in the roster; joined devices cannot initiate one-to-one or group sends. Determine eligibility from the current signed roster on the native transfer boundary, not only from UI visibility. A membership change after a send starts affects later sends, not its current recipient set.

## 6. Data and integration flow

The TypeScript layer receives selected content URIs from Android pickers and passes references/metadata to Kotlin. The creator advertises the session over NSD; a QR-scanning joiner connects to that matching service using the QR-carried invitation key over certificate-verified TLS. The creator registers the joining device's certificate and transfer listener endpoint, signs an updated roster, and distributes it to session members. A sender opens one TLS/TCP connection to each eligible recipient and streams the batch as framed file chunks. Receivers write to app-private partial files, then publish completed content into the fixed `Documents/LocalShare` tree after size and SHA-256 checks. Kotlin emits progress and outcome events to TypeScript for the UI and Android notification. Room stores partial-transfer metadata and expiry state in SQLite; partial file bytes remain in app-private persistent storage until completion or expiry.

## 7. Security

- Treat all connected peers and received metadata as untrusted until the peer handshake and transfer validation succeed.
- Encrypt each TCP connection with TLS 1.3. For initial enrollment, the joiner pins the creator certificate from the QR and proves possession of its own session private key by signing a fresh nonce inside TLS; the creator verifies the QR invitation key and signature before automatically enrolling it. For later peer connections, both sides present their session certificates and verify the exact fingerprints against the latest creator-signed roster. The roster signature covers the session ID, monotonically increasing roster version, device IDs, display names, certificate fingerprints, and current transfer endpoints.
- Anyone with the active session QR may join without creator approval. The QR contains the invitation key and creator certificate fingerprint, so anyone who obtains it can join until the creator ends the session. The creator can remove connected devices; removal disconnects the device and removes it from the current signed roster, but does not prevent it from rejoining with the active QR. Device names are display metadata, not cryptographic identities.
- Validate filenames, paths, sizes, file references, and transfer state before writing. Prevent path traversal and overwriting existing files; apply the numbered-suffix rule for conflicts.
- Keep incomplete content in app-private storage and do not expose it through Android file manager. Move it to its final visible location only after successful validation and completion.
- Keep each private device key in Android Keystore and create it for the active session. Keep the invitation key in memory only; clear it and delete session key aliases when the session ends. Do not log file contents, QR payloads, hotspot credentials, private keys, invitation keys, or sensitive file paths.

## 8. Cross-cutting requirements

- **Errors and logging:** Report per-recipient failures independently. Logs must omit credentials, keys, file contents, and sensitive paths.
- **Validation and data integrity:** Validate TLS identity and signed-roster sequence, sender eligibility under AD-13, peer messages, file metadata, frame lengths, partial offsets, and destination paths in the native boundary. Enforce frame and metadata size limits. Verify the declared file size and SHA-256 digest before publishing completed files.
- **Configuration:** No server secrets or environment-specific service credentials are required. Declare/request Android Wi-Fi and nearby-device permissions for the OS version; request multicast permission/lock only while NSD reception requires it. If targeting Android API 37+, include its local-network permission requirements. Declare `QUERY_ALL_PACKAGES` for the installed-app APK picker on Android 11+; validate distribution-channel policy. The SAF tree grant to `Documents` is a one-time setup permission.
- **Reliability and recovery:** Preserve partial data across session end; expire it after 7 days without transfer activity. A retry resumes only the failed file after sender confirmation on recipient reconnection. Reboot or force-stop ends active transfers. If the creator's hotspot or LocalShare stops, end the session for all devices and stop active transfers. One recipient failure must not stop other transfers.
- **Performance and capacity:** Target up to 8 devices total (1 sender and 7 recipients), subject to host hotspot capability. Avoid copying file bytes through the JS bridge. Measure concurrency and throughput on representative Android devices before finalizing limits.
- **Background work:** Use a `connectedDevice` foreground service and persistent notification for the active local session and transfers; validate required permissions and lifecycle behavior across supported Android versions.

## 9. Implementation validation

- Verify on physical API 29+ devices that QR-triggered hotspot joining, NSD rendezvous, peer-to-peer sockets, Android Keystore certificates, creator-signed roster updates, TLS 1.3 certificate pinning, and the `connectedDevice` foreground service work across manufacturers.
- Confirm hotspot client capacity and whether devices connected to each hotspot can open direct peer sockets. If a device cannot support the eight-device target or direct peer traffic, report the limitation without interrupting established recipients.
- Validate one-time SAF access to `Documents`, including creation of the fixed `LocalShare` tree and copy/move/rename/delete of its folders and files through the Android document provider.
- Validate that the granted document provider can create dot-prefixed temporary documents, keep them hidden in the supported Android file managers, and reliably rename them to final names; do not expose incomplete destination files if it cannot.
- Validate package visibility and access to base/split APK paths for user-installed apps on Android 11+; check the chosen distribution channel's requirements for the necessary package-visibility declaration.
- Do not replace certificate verification with a trust-all TLS configuration. These checks validate the selected architecture; they are not unresolved product decisions.
