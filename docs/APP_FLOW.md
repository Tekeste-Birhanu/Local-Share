# Application Flow

## 1. Purpose

Describe the main user flows for connecting nearby Android devices, sending and receiving files, and managing received content. Journey IDs correspond to `PRD.md`.

## 2. Navigation map

```text
Home
  ├── Send ────── Active session (start local network)
  ├── Receive ─── QR scanner ── Active session (join)
  │                 ├── View QR / connected devices
  │                 └── Select files ── Active send
  └── Files ── File manager
```

## 3. Main journeys

### J-01 — Send or receive a local session

- **Actor / role:** Network creator or joining device.
- **Entry point:** Home.
- **Preconditions / access:** LocalShare has the Android permissions required for nearby networking.
- **Steps:**
  1. The user chooses **Send** or **Receive**.
  2. On Send, LocalShare starts a temporary local network and opens the active session screen with the session QR. The creator can reopen the QR with **View QR**.
  3. On Receive, the user scans the creator's QR. LocalShare asks Android to connect to the temporary hotspot using details in the QR, without asking the user to type a password. Android may show a system connection prompt.
  4. The active session screen shows connected devices by Android device name. Devices can join, disconnect, and rejoin until the creator ends the session. Removing a device disconnects it but does not prevent it from rejoining with the active QR.
- **Success outcome:** Devices are connected in an internet-free local session and can send files.
- **Failure and recovery:** If network setup or joining fails, explain the problem and let the user retry or return Home. A disconnected device can rejoin while the session remains active. If the creator's hotspot or LocalShare stops unexpectedly, end the session for all devices and stop active transfers.

### J-02 — Send to multiple devices

- **Actor / role:** With exactly two connected devices, either may send to the other, including simultaneously. With three or more connected devices, only the creator can start a broadcast; joined devices cannot initiate sends.
- **Entry point:** **Send files** on the active session screen.
- **Preconditions / access:** The session is active, the sender is authorized for the current membership size, at least one recipient is connected, and the sender has access to selected files.
- **Steps:**
  1. The sender selects files and folders using Android file selection, or chooses APKs from the installed-app list, then confirms once to start the send.
  2. LocalShare sends the same batch to the eligible recipients connected when that send starts, using a separate transfer connection and progress per recipient.
  3. While sending, the sender can add files to the batch or remove files that have not completed. Added files go to all connected session devices, including those that completed earlier files. Removing an in-progress file stops it for all recipients and retains partial data.
  4. If a recipient disconnects, other transfers continue. When that recipient reconnects, LocalShare asks the sender whether to resume its interrupted file.
  5. After a send completes, the session stays open for another send. A device joining during a send can receive later sends, but not that active send.
- **Success outcome:** Each connected recipient receives the selected batch and sees its own progress and outcome.
- **Failure and recovery:** Failed files can be retried individually from partial data. A recipient failure does not interrupt other recipients. Background sends continue with a persistent Android notification and pause/cancel controls.

### J-03 — Receive files

- **Actor / role:** Recipient.
- **Entry point:** Active session or Android transfer notification.
- **Preconditions / access:** The recipient is connected to the sending session. On first receive, they can grant LocalShare access to Documents so it can create the fixed destination folder.
- **Steps:**
  1. On the first receive, LocalShare requests a one-time SAF grant to Documents so it can create its fixed LocalShare folder. The recipient sees an incoming-transfer notification with progress; no transfer approval is required.
  2. The recipient may pause, resume, or stop their own incoming transfer without affecting other recipients.
  3. On completion, LocalShare shows completion and makes the file visible in the corresponding LocalShare folder and in its in-app file manager.
- **Success outcome:** Completed files are available to browse and open with the Android system-default app for their type.
- **Failure and recovery:** Incomplete files stay hidden from Android file manager. Partial data remains available for retry for 7 days without transfer activity. If the recipient reconnects during an active send, the sender decides whether to resume.

### J-04 — Manage received files

- **Actor / role:** Device owner.
- **Entry point:** **Files** on Home.
- **Preconditions / access:** LocalShare has the persisted Android Documents tree grant for its received-file location.
- **Steps:**
  1. The user browses or searches files and sorts by name, date, type, or size.
  2. The user opens a file with its Android system-default app, creates folders, copies or moves files and folders, renames items, or re-shares selected files.
  3. The user can select multiple files and folders for copy, move, or delete, or multiple files to re-share. Name conflicts preserve the existing item and add a numbered suffix, such as `name(01)`.
  4. Before deletion, LocalShare asks for confirmation. Confirming permanently deletes the selected items; deleting a folder also deletes its contents.
- **Success outcome:** Received content is organized and available in LocalShare and Android file manager.
- **Failure and recovery:** Report unsupported file types or file-operation errors clearly and keep the existing item intact if an operation fails.

## 4. Screen and route inventory

| Screen / route | Purpose | Who can access it | Related journeys |
|---|---|---|---|
| Home | Start a session with **Send**, receive a session with **Receive**, or open received files. | Any user | J-01, J-04 |
| Receive | Scan the creator's QR code to connect to a session. | Any user | J-01 |
| Active session | View connected devices, show the creator's QR, send files when allowed by the session-size rule, manage active sends, or end the session. | Connected session members; creator-only actions and send eligibility follow the current membership-size rule. | J-01, J-02, J-03 |
| File manager | Browse and manage received files and folders. | Device owner | J-04 |

## 5. Shared states and edge cases

- **Loading:** Show progress while starting a network, discovering devices, joining, selecting files, or preparing a transfer.
- **Empty:** On Home, show the three primary actions: Send, Receive, and Files. In an active session with no other devices, indicate that LocalShare is waiting for devices.
- **Success / confirmation:** Show connection success, per-recipient transfer progress and outcome, and completion. Confirm before permanent deletion or ending a session with active transfers.
- **Error:** Explain permission denial, unsupported network capability, connection failure, insufficient storage, unsupported file type, or file-operation failure and offer an appropriate retry or return path. If the one-time Documents grant is denied or revoked, explain that LocalShare needs it to create and manage the visible received-file folder.
- **Destructive action:** If the creator ends a session with active transfers, warn first; after confirmation, stop the session and transfers immediately. Confirm file and folder deletion; folder deletion includes its contents.
- **Offline / interrupted:** All sharing works without internet. A recipient disconnect does not stop other transfers. A reconnected recipient's interrupted file resumes only after the sender agrees. Rebooting or force-stopping LocalShare ends active transfers; if the creator's hotspot or LocalShare stops, the session ends for all devices and active transfers stop. Partial data can be retried within its 7-day inactivity window.

## 6. Flow rules

- Home offers the simple primary actions **Send**, **Receive**, and **Files**. Send starts the session; Receive scans the creator's QR to join.
- The active session remains open after a send completes. Only the network creator can end it or disconnect another device; other members can disconnect themselves.
- Devices may join or rejoin until the creator ends the session. Removing a device disconnects it but does not prevent it from rejoining with the active QR. Each send includes devices connected when that send begins.
- With exactly two connected devices, both may send to each other simultaneously. With three or more connected devices, only the creator can initiate a broadcast to all other connected devices; joined devices cannot send.
- Each send targets devices connected when it starts. A device joining during an active send is eligible for later sends only; its arrival does not change the current recipient set.
- Leaving the active session screen does not itself end the network; the creator uses the explicit End session action. If active transfers exist, confirmation is required before ending.
- Group pause/resume applies to the group, while individually paused recipient transfers remain paused when the group resumes. Sender and recipient controls for an individual transfer do not affect other recipients.
- Partial transfer data remains available after session end and expires after 7 days without transfer activity; resuming a retry resets that timer.

## 7. Open questions

- None for the user-facing flows captured here. Technical security and Android compatibility questions are tracked for architecture planning.
