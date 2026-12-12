# Product Requirements Document

## 1. Overview
- **Product:** LocalShare
- **Summary:** LocalShare is an offline file-sharing app for nearby Android devices. Its primary differentiator is broadcasting the same selected files to multiple connected devices simultaneously, with independent progress for each recipient.
- **Target users:** People who want to transfer files between nearby Android devices without internet access, mobile data, cloud storage, or an account.
- **Problem:** Nearby file sharing should work without internet or cloud services and should make sending the same content to several devices straightforward, while giving users control over their devices and transfers.

## 2. Goals and scope
- **Goals:**
  - Transfer files locally without internet, mobile data, cloud storage, or a mandatory backend.
  - Connect nearby devices through a temporary local network and broadcast a selected batch to multiple recipients simultaneously.
  - Give senders and recipients independent transfer visibility and controls.
  - Let users browse, open, organize, rename, delete, and re-share received files.
- **In-scope features:**
  - Choose **Send** to start a temporary local network or **Receive** to join by scanning the session QR code.
  - Two-device simultaneous sending in both directions and one-to-many multi-device sends.
  - Send photos, videos, audio, documents, multiple files, folders, and APKs extracted from user-installed apps.
  - Per-recipient transfer progress and speed; group and individual pause/resume/cancel; retry individual files from partial data.
  - Add files to or remove incomplete files from an active send batch.
  - Receive files into categorized LocalShare folders visible in Android file manager, plus a minimal in-app file manager.
  - Persistent Android notifications for background transfers.
- **Out of scope:** Remote transfers, internet-based delivery, and cloud relays. Sharing preinstalled system apps is deferred to a later version.
- **Constraints:** Android-only first release, minimum Android 10 (API 29); Android 8–9 support is deferred to a later version. Stack: React Native with Expo and TypeScript, plus Kotlin for Android-native functionality. The Home action **Send** starts the creator's local-only hotspot; **Receive** scans the creator's QR and requests the Android Wi-Fi connection and automatic local session discovery. Devices transfer directly over separate encrypted TCP connections. No paid APIs or mandatory backend.

## 3. User journeys
- **J-01 — Send or receive a local session:** A user chooses Send to start a temporary network or Receive to scan its QR, then connects with session members without internet access.
- **J-02 — Send to multiple devices:** A user selects a batch and broadcasts it to connected recipients, monitors independent transfer outcomes, and adjusts the active batch or transfer controls.
- **J-03 — Receive files:** A recipient sees transfer progress and completion, controls their own incoming transfer, and accesses files saved locally.
- **J-04 — Manage received files:** A user browses, searches, sorts, opens, organizes, renames, deletes, and re-shares received files.

## 4. Functional requirements
| ID | Requirement | Acceptance criteria |
|---|---|---|
| F-01 | Start or receive a local session | Home offers **Send** and **Receive**. Send starts a temporary network using Android's local-only Wi-Fi hotspot API. Receive scans the session QR and requests connection to the hotspot using its included details; the user does not type a password, though Android may show a system connection prompt. The creator can reopen the QR with **View QR**; it remains valid until the creator ends the session. Devices are identified by Android device name. Joining does not require creator approval. A disconnected or removed device can rejoin before the session ends if it scans the QR again. If the creator's hotspot or LocalShare stops, the session ends for everyone and active transfers stop. |
| F-02 | Select and store files | A user can select one or more photos, videos, audio files, documents, folders, and APKs from apps they installed. Selected files and folders can be combined into one batch. After one Android grant to the Documents folder, LocalShare creates and uses its fixed `Documents/LocalShare` directory. Received individual files are automatically saved there under Photos, Videos, Audio, Apps, Documents, or Others; APKs go under Apps and unrecognized types under Others. Received folders go under Folders with their internal structure preserved. Users do not choose a destination for each transfer. Received APKs are saved only; LocalShare does not offer installation. Incomplete files remain hidden from Android file manager until complete. An incoming, renamed, copied, or moved item that conflicts with an existing name gets a numbered suffix such as `name(01)`; existing items are preserved. |
| F-03 | Send between two devices or broadcast to a group | When exactly two devices are connected, either device can send to the other, including at the same time in both directions. When three or more devices are connected, only the creator can send, and the creator broadcasts one batch to all other connected devices. Joined devices cannot initiate sends while three or more devices are connected. The MVP target is up to 8 devices total: 1 creator and 7 recipients for a group broadcast. Each recipient has a separate connection and independent progress, speed, and outcome. One recipient's failure or disconnect does not stop others. Each recipient sees an incoming-transfer notification with progress and a completion notice, without approving the transfer, and can pause, resume, or stop their own transfer without affecting others. |
| F-04 | Manage session and active batch | Devices can join, disconnect, or rejoin until the creator ends the session. A device joining during an active send receives later sends but not the send already in progress. The session stays open after a send completes. The authorized sender can add files during an active send; each added file is sent to every intended recipient in that send, including recipients that completed earlier files. The sender can remove files that have not completed; removing an in-progress file stops it for all recipients and retains partial data. Completed files cannot be recalled. Different recipients cannot receive different batches in the same send. The creator can disconnect an individual device or end the session; other devices can disconnect themselves. Ending with active transfers warns the creator, then stops the session and all active transfers immediately after confirmation. |
| F-05 | Control and recover transfers | The authorized sender can view per-recipient progress and speed; pause/resume the whole multi-device send or one recipient; cancel the whole send or one recipient; and retry an individual failed file from partial data without changing successfully received files. In a group of three or more connected devices, only the creator has group-send controls; joined devices cannot initiate a send. Recipients can pause, resume, or stop their own incoming transfer. A recipient individually paused remains paused when the group resumes. After an interrupted recipient reconnects during a group send, the creator is asked whether to resume its interrupted file; it does not resume automatically. Partial data remains available after the session ends and is deleted after 7 days without transfer activity; resuming a retry resets the timer. Background transfers show a persistent Android notification with progress and pause/cancel controls. |
| F-06 | Manage received files | The in-app file manager supports browsing and searching received files; sorting by name, date, type, or size; opening files with the Android system-default app for their file type; creating folders, copying files and folders, moving files and folders between folders, renaming files and folders while preserving file extensions, deleting, and re-sharing files. Users can select multiple files and folders to copy, move, or delete together, and can select multiple files to re-share together. Copying or moving into a location with a name conflict uses the numbered-suffix rule, preserving the existing item. It asks for confirmation before deletion, then permanently deletes the selected files or folders; deleting a folder also deletes its contents. Received files are also visible under the LocalShare folder in Android file manager. |

- **Business rules:**
  - The same selected batch is broadcast to all recipients in a send. Each recipient's transfer is independent, and available sender/network capacity is shared, so recipient speeds can differ.
  - With exactly two connected devices, both may send to each other simultaneously. With three or more connected devices, only the creator may initiate a send, and that send targets all other connected devices. Joined devices cannot send to the creator or to other joined devices in this group state.
  - Group membership is dynamic until the creator ends the session. Each send targets devices connected when that send starts; devices joining mid-send are eligible for later sends only. A send already in progress continues with its original recipients if another device joins.
  - The sender confirms once when starting a send; recipients do not approve each transfer. Users can control their own session and transfers.

## 5. Non-functional requirements (quality requirements)
- **Performance:** Support the MVP target of up to 8 total devices per session, subject to host-device hotspot capability. If a device supports fewer connections, communicate the limit or connection failure without disrupting existing recipients. Do not impose an app-level maximum file size; storage, connectivity, and platform limits apply. Clearly report storage and connectivity failures. Show independent progress and speed per recipient.
- **Security and privacy:** All file transfers must use TLS 1.3 for confidentiality and integrity, with peer identity verified for the active session. Data is transferred and processed locally. The QR invitation remains valid until the creator ends the session; anyone with it can join without approval.
- **Accessibility:** Core file selection, device connection, and transfer controls must have clear accessible labels and be usable with Android assistive technologies.
- **Reliability and recovery:** A recipient failure does not stop transfers to others. Preserve partial data for retry and hide incomplete files from Android file manager. Continue transfers while the app is backgrounded or the screen is locked; force-stopping LocalShare or rebooting the device ends active transfers. If the creator's hotspot or LocalShare stops, the session ends for everyone and active transfers stop. Ending a session with active transfers requires warning and confirmation, then stops them immediately.
- **Other relevant needs:** Give users control over sharing sessions and transfers, including individual device disconnection and per-recipient controls.

## 6. Assumptions and open decisions
- **Assumptions:** Android is the first-release platform, minimum Android 10 (API 29); Android 8–9 support is deferred. The local-only Wi-Fi hotspot API starts a session from the Send action. The MVP targets 8 total devices per session.
- **Dependencies / risks:** Hotspot client capacity, automatic Wi-Fi connection prompts, NSD/multicast behavior, direct peer routing, Android service lifecycle, and Android visibility rules for installed apps vary by device/OS or distribution channel. Device validation is tracked in `ARCHITECTURE.md`.
- **Open decisions:** Whether a sender can queue another batch while their current multi-recipient send is active. This affects transfer scheduling and active-send controls; resolve before implementing the send queue in T3.3. Remaining Android and protocol checks are implementation validation items in `ARCHITECTURE.md`.

## 7. Definition of ready
- [x] The problem, target users, and scope are clear enough to begin.
- [x] Requirements have clear, testable acceptance criteria.
- [x] Important business rules and permissions are defined or explicitly not applicable.
- [x] Decisions that block the first implementation tasks are resolved; remaining device and OS checks are listed as implementation validation in `ARCHITECTURE.md`.
- [x] Relevant design and technical requirements are clear enough to proceed without consequential guesswork.
