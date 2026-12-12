# Design and UX Specification

## 1. Design direction

- **Product feel:** Simple, direct, and familiar to Android users.
- **Design priorities:** Keep sharing actions easy to find; make device and transfer state clear; give users control without adding unnecessary steps.
- **Reference patterns:** Follow standard Android interaction patterns and familiar file-manager behavior.

## 2. Design principles

- Keep Home to the three agreed actions: **Send**, **Receive**, and **Files**. Send starts a session; Receive scans the creator's QR to join one.
- Make multi-device sending the central workflow, with each recipient's progress and controls clearly separated.
- Prefer familiar Android controls and file-manager conventions over custom interactions.
- Explain permissions, failures, and destructive actions in plain language, with a clear next step.

## 3. Visual foundations

- **Typography:** Use Android system typography and a clear hierarchy for screen titles, device names, file names, and supporting status.
- **Color:** Follow the Android system theme where practical. Use semantic status colors with text or icons so status is never communicated by color alone.
- **Spacing:** Use a consistent spacing scale and standard Android control sizing; keep the Home screen uncluttered.
- **Shape and elevation:** Use restrained surfaces and elevation consistent with Android conventions; reserve stronger emphasis for primary actions and active transfer state.
- **Icons and imagery:** Use recognizable Android-style icons with accessible labels. Avoid decorative imagery that competes with file and transfer information.
- **Responsive behavior:** Support Android phone screen sizes and system font scaling without hiding primary actions or transfer controls.

## 4. Components and patterns

| Component / pattern | Purpose | Relevant behavior / variants |
|---|---|---|
| Device row | Identify connected session members. | Show Android device name and connection state; expose creator controls for disconnecting a member. |
| Recipient transfer row | Show independent multi-send status. | Keep progress, speed, outcome, and available per-recipient controls visually associated with that recipient. |
| Persistent transfer notification | Keep background transfers visible and controllable. | Show progress and provide pause/cancel actions. |
| File row | Browse and manage files. | Show file name and useful metadata; support selection and multi-select actions using familiar Android patterns. |

## 5. Screen-specific guidance

### Home

- **Purpose:** Start a session with **Send**, receive a session with **Receive**, or open received files.
- **Layout and hierarchy:** Present **Send**, **Receive**, and **Files** as the only primary actions.
- **Primary action:** **Send** or **Receive**, depending on the user's intent.
- **Related flow:** J-01, J-04 in `APP_FLOW.md`.

### Active session

- **Purpose:** Show the network QR, connected devices, and current sends.
- **Layout and hierarchy:** Make connection state and active transfer state easy to scan. Show per-recipient progress separately.
- **Primary action:** Show **Send files** to the creator when at least one recipient is connected. In a two-device session, show it to either device. When three or more devices are connected, joined devices cannot initiate sends; show a brief explanation in place of the send action.
- **Visual details:** Keep group controls distinct from controls for an individual recipient. The creator's **End session** action is visibly destructive.
- **Related flow:** J-01, J-02, J-03 in `APP_FLOW.md`.

### File manager

- **Purpose:** Browse and manage received content.
- **Layout and hierarchy:** Use a conventional file list with clear folder navigation, search, sorting, and multi-selection actions.
- **Primary action:** Open a file or select items to manage.
- **Related flow:** J-04 in `APP_FLOW.md`.

## 6. Interaction and UI states

- **Interactive states:** Clearly distinguish pressed, selected, disabled, connected, paused, active, completed, and failed states.
- **Operation feedback:** Show visible progress for network setup, joining, file operations, and transfers. Keep active background transfer state in the persistent Android notification.
- **Validation and errors:** State what failed and offer a practical retry or return action. Preserve existing files when a name conflict occurs and show the numbered name assigned.
- **Empty states:** Keep Home focused on its three actions. In an empty session or file manager, briefly state what can happen next.
- **Confirmation:** Confirm permanent file/folder deletion. When ending a session with active transfers, warn that the session and transfers will stop before proceeding.

## 7. Accessibility

- Label all actions and status for Android accessibility services such as TalkBack.
- Maintain readable contrast and do not rely on color alone to communicate transfer or connection state.
- Ensure controls remain usable with system font scaling and touch input.
- Announce meaningful transfer progress, completion, and failure updates without excessive repeated announcements.
- Respect reduced-motion settings where animation is used.

## 8. Content guidelines

- **Tone and terminology:** Use short, plain language and familiar terms. Use the agreed Home actions **Send**, **Receive**, and **Files**, plus **View QR**, **Send files**, and **End session** consistently. Do not label the Home session actions Create or Join.
- **Labels and messages:** Clearly identify which device or recipient an action affects; distinguish group-wide actions from individual transfer controls.
- **Errors:** Explain what happened and what the user can do next. Keep technical details out of user-facing messages unless they help resolve the issue.
