# NetSSH — Product Requirements Document (PRD)

- **Product:** NetSSH
- **Platform:** Android
- **Status:** In development
- **Document version:** 1.0
- **Source of truth:** This document and the linked project tracking documents in `docs/`

## 1. Product vision

NetSSH is a mobile-first SSH client for network administrators. It should allow a user to securely save server/network-device connection profiles, connect over a local Wi-Fi/LAN or the internet, operate an interactive terminal, and later transfer files through SFTP.

The application is built and distributed from GitHub. Development must remain possible using a smartphone, ChatGPT, and GitHub-hosted automation; a local desktop build environment must not be required for the normal workflow.

## 2. Goals

1. Provide a clean, professional, modern Android interface.
2. Save and manage SSH host profiles locally.
3. Support SSH password and private-key authentication.
4. Verify SSH server host keys and make trust decisions explicit.
5. Provide an interactive terminal with connect/disconnect and command execution.
6. Add SFTP, connection history, and productivity tools in later milestones.
7. Build reproducible APK artifacts using GitHub Actions.
8. Keep implementation incremental, testable, documented, and recoverable.

## 3. Non-goals for the initial release

- Replacing a full desktop terminal or network-management platform.
- Providing an SSH server.
- Storing credentials in plain text or in the host profile database.
- Automatically trusting unknown or changed SSH host keys.
- Running commands automatically without an explicit user action.
- Implementing SNMP monitoring in NetSSH. SNMP belongs to the separate NetSwitch project; future cross-links may be considered without coupling the core SSH client to it.

## 4. Target users and primary scenarios

**Primary user:** network/system administrator using an Android phone.

**Scenarios**
- Create a host profile for a Linux server, router, or switch that exposes SSH.
- Connect from the same Wi-Fi/LAN or a reachable network.
- Authenticate using a password or supported private key.
- Inspect and verify the server fingerprint before trusting it.
- Run commands in a persistent interactive shell.
- Disconnect safely and review connection history.
- Transfer files through SFTP in a later release.

## 5. Functional requirements

### FR-01 — Host profiles
- Create, view, edit, and delete a host profile.
- Required fields: display name, host/IP, port (default 22), username, preferred authentication method.
- Validate non-empty name/host/username and port range 1–65535.
- Persist only connection metadata in local storage.
- Never place password or private-key material in the host profile database.

### FR-02 — Authentication
- Support password authentication.
- Support private-key authentication, initially OpenSSH-compatible key formats supported by the selected SSH library.
- Request secrets only when needed.
- Do not log credentials, private keys, or terminal secrets.
- Keep credential handling isolated from UI and persistence layers.
- Evaluate Android Keystore-backed encryption before persisting any reusable secret. Secret persistence is not required for the first SSH milestone.

### FR-03 — Host identity and trust
- Display the SSH host-key algorithm and fingerprint.
- First connection must require explicit user approval before credentials or commands are sent.
- Store trusted host public-key records in app-private local storage (TASK-SSH-03 implementation uses SharedPreferences).\n- Bridge JSch's synchronous host-key callback to the UI using a bounded wait; do not block the Android main thread.
- A changed host key must block the connection by default and show a clear warning; it must never be accepted through the unknown-key approval callback.
- Provide a deliberate path to review/remove a trusted key.
- Never disable host-key verification as a shortcut.

### FR-04 — SSH connection lifecycle
- Connect and disconnect from a saved host.
- Show connecting, connected, disconnecting, and failed states.
- Handle timeout, authentication failure, unreachable host, and unexpected disconnect.
- Run network operations away from the Android main/UI thread.
- Close SSH channels, sessions, and streams on disconnect and lifecycle cleanup.

### FR-05 — Interactive terminal
- Display terminal output as it arrives.
- Send user input to an interactive PTY shell.
- Support newline/Enter and basic terminal control characters.
- Preserve output order and avoid blocking the UI.
- Show connection state and provide a visible disconnect action.
- Terminal emulation enhancements (ANSI colors, resize, scrollback, keyboard toolbar) may be delivered incrementally.

### FR-06 — SFTP (later milestone)
- Browse remote directories.
- Upload and download files with progress and cancellation.
- Confirm destructive operations.
- Use the same verified SSH session where technically appropriate.

### FR-07 — History and productivity (later milestone)
- Record connection metadata and timestamps, not secrets.
- Optional command snippets/favorites.
- Search/filter hosts and history.

## 6. Non-functional requirements

- **Security:** verified host identity, least-privilege data handling, no secret logging, secure defaults.
- **Reliability:** predictable connection cleanup and recoverable errors.
- **Performance:** network I/O must not block UI; terminal output should stream.
- **Compatibility:** Android minSdk 26; target/compile SDK and dependencies are defined in Gradle and must be checked before upgrades.
- **Maintainability:** separate UI, data, and SSH service responsibilities; avoid large all-in-one activities.
- **Accessibility:** readable contrast, touch-friendly controls, scalable text where practical.
- **Build:** GitHub Actions must build a debug APK; release signing must use protected GitHub secrets and must never commit signing keys.

## 7. Proposed architecture

- **Presentation:** Kotlin + Jetpack Compose screens and state holders.
- **Domain:** host and connection models, validation, use cases.
- **Data:** SQLite-backed host metadata repository; later trusted-host and history repositories.
- **SSH layer:** isolated SSH client/service adapter around a maintained Android-compatible SSH library.
- **Security:** host-key verifier/trust repository; Android Keystore integration for any future persisted secrets.
- **Build/CI:** Gradle + GitHub Actions; APK artifact uploaded by workflow.

Dependencies must be selected and version-pinned after checking Android compatibility, maintenance status, license, host-key verification APIs, and private-key support. Do not introduce an SSH library without documenting the decision.

## 8. UX/navigation

Primary bottom navigation:
- **Home:** overview, quick connect, saved-host count, recent activity.
- **Hosts:** saved profiles and add/edit/delete.
- **Activity:** connection history and diagnostic events.
- **Settings:** appearance, terminal preferences, security/trusted-host management.

Selecting a host opens a connection flow. After successful connection, the user enters the terminal screen. Credential and first-time host trust prompts must be explicit and contextual.

## 9. Milestones and acceptance gates

| Milestone | Scope | Exit criteria |
|---|---|---|
| M0 — Foundation | Android project, Compose shell, CI | Debug APK workflow succeeds |
| M1 — Host Manager | Host CRUD and local metadata storage | Create/list/delete works; no secrets stored |
| M2 — SSH security foundation | SSH dependency, host-key verification/trust | Unknown key approval and changed-key rejection tested |
| M3 — SSH authentication | Password and private-key auth | Successful and failed auth paths handled |
| M4 — Terminal | Interactive PTY, output/input, disconnect | Live shell works without UI blocking; cleanup verified |
| M5 — SFTP | Remote browse/upload/download | Transfer progress, cancellation, error handling |
| M6 — Hardening | History, snippets, accessibility, release pipeline | Security and regression checklist passes |

## 10. Definition of Done for every task

A task is complete only when:
1. Its scope and acceptance criteria are recorded.
2. The implementation is committed to GitHub with a clear commit message.
3. GitHub Actions result is checked; build success is not assumed.
4. Relevant manual/test evidence is recorded.
5. Documentation and progress status are updated.
6. No credentials, private keys, tokens, or signing files are committed.
7. The next task can start from a known commit and a clean working tree.

## 11. Security rules (mandatory)

- Never commit passwords, private keys, API tokens, keystores, or signing credentials.
- Never log secrets or full authentication payloads.
- Never use `StrictHostKeyChecking=no` or equivalent insecure bypass in production code.
- Never silently accept a changed host key.
- Keep GitHub Actions secrets out of logs and never echo them.
- Use least-privilege permissions for workflows.
- Treat all terminal output and remote content as untrusted input.

## 12. Open decisions

- Final SSH library and exact pinned version.
- Supported private-key formats and encrypted-key passphrase UX.
- Terminal emulator strategy and ANSI/PTY feature level.
- Trusted-host backup/export policy (host-key trust implementation uses app-private SharedPreferences; backup policy remains to be finalized).
- Release signing and distribution approach.

Each decision must be documented in an Architecture Decision Record (ADR) before it becomes a hard dependency.
