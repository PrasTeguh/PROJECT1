# TASK-SSH-05 — Interactive SSH Terminal

Status: Initial implementation and CI build passed; live Android/device verification pending
Branch: `feature/ssh-05-terminal`
Base commit: `41eae54b79d1025bcc307bb186c0ab62c85c89cd`

## Goal

After verified SSH authentication, open an interactive PTY shell in NetSSH. Stream remote output to the Android UI, send user input without blocking the UI thread, and reliably close the shell/channel/session on disconnect or failure.

## Scope and implementation

- [x] Create `SshTerminalController` to own a JSch `ChannelShell` PTY.
- [x] Request an `xterm-256color` PTY and initial 100x30 terminal dimensions.
- [x] Stream output from a dedicated daemon reader thread.
- [x] Send user input through the shell output stream with synchronized writes.
- [x] Bound displayed terminal scrollback to the most recent 120,000 characters in UI state.
- [x] Add a Compose terminal screen with connection status, output pane, command input, send/Enter action, and disconnect action.
- [x] Open the PTY only after the SSH session has authenticated and host-key verification has succeeded.
- [x] Close channel, streams, and session on explicit disconnect, reader termination, and composition disposal.
- [ ] Add/complete deterministic tests for terminal input/output and cleanup where feasible.
- [ ] Verify GitHub Actions unit tests and debug APK build on this branch.
- [ ] Verify live interactive shell on a reachable SSH test endpoint and Android device.

## Security and reliability constraints

- Keep strict host-key verification and existing authentication path unchanged.
- Never log credentials, private-key bytes, passphrases, or terminal input/output.
- Keep blocking connect/read/write operations off the Compose main thread.
- Treat remote output as untrusted plain text; do not interpret it as HTML or executable local content.
- Close the SSH session if PTY creation fails.
- Bound in-memory terminal output; terminal output is not persisted.
- Do not alter production Cisco SSH configuration to enable testing.

## Acceptance criteria

1. A successful verified SSH authentication opens a PTY shell.
2. Initial shell output and subsequent remote output appear in order.
3. User-entered commands are sent with newline/Enter and responses appear in the terminal.
4. The Compose UI remains responsive while SSH I/O is running.
5. Disconnect closes the PTY channel, streams, and SSH session.
6. Remote disconnect or stream error updates UI state and releases resources.
7. Unit tests and GitHub Actions debug APK build pass.
8. Manual Android test against a reachable authorized SSH endpoint is recorded. If unavailable, mark it explicitly pending; do not claim live-shell acceptance.

## Known limitations for this iteration

- This is a basic interactive PTY, not yet a full terminal emulator.
- ANSI escape sequences, terminal resize/orientation handling, cursor positioning, interactive keyboard toolbar (Ctrl/C, Tab, arrows), and advanced scrollback are deferred.
- The current input is line-oriented. Full-screen terminal programs may not behave correctly until a dedicated terminal emulator is integrated.
- PTY integration has not yet been verified against a live SSH endpoint.


## CI verification checkpoint — 2026-12-24

- **Verified branch head:** `80113110bb9cea053662115a9c2f6db92eb599c8`.
- **GitHub Actions:** run #96 completed with `success`; unit tests, debug APK build, and artifact upload all succeeded.
- **Run URL:** https://github.com/PrasTeguh/PROJECT1/actions/runs/51530603940.
- **Artifact:** `NetSSH-debug-apk`, artifact ID `17745022603`, 16,238,291 bytes; expires 2027-01-07.
- **APK SHA-256:** `fd36055ee9bf9d16155f596d9c10a0a4c719062baef36d215ba968cb88f0a846`.
- **Still pending:** manual Android test of interactive shell against a reachable SSH endpoint; input/output, disconnect, remote disconnect, and resource cleanup must be confirmed on-device.
- **Status remains in progress:** a green CI build validates compilation/tests/package generation, not live PTY behavior.
