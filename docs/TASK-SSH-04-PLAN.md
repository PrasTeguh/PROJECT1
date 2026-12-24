# TASK-SSH-04 — Credentials and Authentication Plan

Status: In progress (implementation and automated CI passed; live endpoint verification pending)
Branch: `feature/ssh-04-authentication`
Base commit: `5b7e06f960b30c80e812d9fb703796f23ca1e44f`

## Goal

Complete secure SSH authentication for saved host profiles while preserving the verified host-key trust boundary established in TASK-SSH-03.

## Current baseline

- Password authentication is already wired through the connect dialog and `SshSessionConnector`.
- Password values are held transiently in Compose state, passed to JSch, and cleared after successful connection/rejection handling; they are not stored in SQLite.
- Host key verification is configured before `Session.connect()`.
- Host profiles already expose an authentication method choice (`Password` / `SSH Key`), but SSH Key is not yet implemented.
- CI baseline: Actions run #57 completed successfully on TASK-SSH-03 commit `dc8c2519f9422deb8afbb51449c19b455b877ef3`.

## Scope

1. Preserve and harden password authentication.
2. Implement user-selected private-key authentication using Android's system document picker.
3. Support encrypted private keys with an explicit passphrase prompt, where supported by the pinned JSch library.
4. Keep private-key bytes and passphrases in memory only for the connection attempt; do not store them in SQLite, logs, analytics, or crash messages.
5. Continue to enforce strict host-key verification before any authentication attempt.
6. Provide safe, actionable authentication error messages without exposing credentials or key material.

## Implementation progress

- [x] Transient password/private-key authentication model.
- [x] JSch connector supports password and public-key authentication modes.
- [x] Android system document picker for private-key selection.
- [x] Optional masked passphrase prompt.
- [x] Bounded 1 MB selected-file reader with a sentinel byte and temporary-buffer wiping.
- [x] Strict host-key verification remains configured before SSH handshake/authentication.
- [x] GitHub Actions #65: initial unit tests, debug APK build, and artifact upload passed.
- [x] Bounded private-key import reader and size-boundary tests added.
- [x] JSch RSA private-key import tests added for unencrypted and passphrase-encrypted key material.
- [x] Temporary passphrase/key buffer cleanup and picker error visibility improved.
- [x] GitHub Actions #79: unit tests, debug APK build, and artifact upload passed.
- [x] GitHub Actions #85/#86/#87: expanded key-format tests, authentication-failure cleanup, unit tests, debug APK build, and artifact upload passed.
- [ ] Live private-key authentication against a test SSH endpoint with a matching authorized public key.

## Planned implementation areas

- `MainActivity.kt`: select credential UI based on the host's configured auth method; launch Android document picker for SSH key files; read selected content only for the active attempt; clear transient buffers/state after completion/cancel.
- `SshSessionConnector.kt`: accept an explicit authentication input (password or private-key bytes/passphrase) and configure JSch identity before connect while retaining strict host-key configuration.
- New credential model/helper: represent password and private-key authentication without persistence or logging.
- Tests: validate authentication input routing, invalid/empty input handling, and safe failure mapping. Add connector-level tests only where the JSch/session APIs can be tested deterministically without a real network.
- `docs/PROGRESS.md`: record commits, CI evidence, manual test evidence, and any environment-dependent exclusions.

## Security requirements

- Never disable strict host-key checking.
- Never send credentials before host-key approval.
- Do not write private key material or passphrases to disk/database/logs.
- Do not retain Android document access beyond the minimum needed for the connection attempt unless a separately reviewed design requires it.
- Do not claim private-key authentication is device-verified until tested against a reachable SSH server configured with the matching public key.
- If key parsing or format support is uncertain, fail safely with a clear message; do not silently fall back to password authentication.

## Acceptance criteria

- Existing password-based connection behavior remains functional.
- SSH Key profiles can select a key file and authenticate using supported key formats.
- Encrypted keys request a passphrase and never persist it.
- Unknown host key approval still occurs before authentication; changed host keys remain blocked.
- Unit tests and GitHub Actions build pass.
- Live private-key authentication is recorded as pending if no authorized test SSH endpoint is available.

## Out of scope

- Interactive terminal/PTY and command streaming (TASK-SSH-05).
- SFTP (TASK-SSH-06).
- Persistent credential storage or automatic key management.


## Latest verification — 2026-12-24

- Runs #85, #86, and #87 completed successfully.
- Latest verified commit: `4023ebd100c0ee742373a414cd54a2ad5e53c22a`.
- Run #87: https://github.com/PrasTeguh/PROJECT1/actions/runs/51501539173.
- Steps verified on run #87: unit tests, debug APK build, and APK artifact upload all succeeded.
- Artifact: `NetSSH-debug-apk` (16,222,853 bytes), SHA-256 `8441458f0c5d0208fd22d5097ab59d3cd06fa880b3fe5196a6ce8a1d202c07bf`, expires 2027-01-07.
- Automated import coverage includes RSA, encrypted RSA, wrong passphrase, ECDSA, and OpenSSH ED25519 fixtures.
- **Remaining acceptance gate:** run the app against a separate authorized SSH endpoint whose `authorized_keys` contains the matching public key. Do not change the production Cisco switch configuration for this test.
- Therefore the implementation and automated CI portion are green; TASK-SSH-04 is not fully closed while live public-key authentication remains unverified.
