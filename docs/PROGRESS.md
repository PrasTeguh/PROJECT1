# NetSSH — Progress, Roadmap, and Safe Task Handoff

Last reviewed: 2026-12-23

## Current baseline

Repository: [PrasTeguh/PROJECT1](https://github.com/PrasTeguh/PROJECT1)  
Primary branch: `main`  
App: Android / Kotlin / Jetpack Compose  
Build: GitHub Actions debug APK workflow

## Progress status

| Area | Status | Notes |
|---|---|---|
| Android project foundation | Done in source | Gradle/Kotlin/Compose project created |
| Main dashboard/navigation | Done in source | Initial Home, Hosts, Activity, Settings UI |
| Host Manager | Done in source | Add/list/delete host profiles |
| Local host storage | Done in source | SQLite stores connection metadata |
| Credential storage | Not started | Password/private key are not stored |
| SSH library selection | Selected for integration spike | JSch maintained fork 2.28.9; Android runtime validation remains required |
| Host-key verification | Implemented; Android connection test passed | Persistent JSch repository, explicit unknown-key approval, changed-key block, SHA-256 fingerprint; changed-key hardware test excluded due to limited access to production Cisco SSH configuration |
| SSH password authentication | Implemented; Android connection test passed | Prompted at connect time; transient in memory; not persisted or logged |
| SSH private-key authentication | Implemented; automated tests and APK build passed | Android document picker, encrypted-key passphrase, RSA/ECDSA/ED25519 import tests; live endpoint test pending |
| Interactive terminal | Not started | PTY, streaming output/input, cleanup |
| SFTP | Not started | Depends on stable SSH session layer |
| Connection history | Not started | Metadata only; no secrets |
| Release signing | Not started | Use protected CI secrets only |

**Build verification:** Source implementation has been committed in earlier stages, but this document does not claim that the latest APK build has passed. Check the latest Actions run before using a build as a baseline.

## Milestone tracker

- [x] M0 — Android foundation and GitHub Actions workflow source
- [x] M1 — Host Manager and SQLite host metadata source
- [x] M2 — SSH dependency decision and host-key verification (implementation, CI, and successful Android SSH connection; changed-key hardware test explicitly excluded)
- [ ] M3 — Password and private-key authentication (implementation and CI passed; live key-auth test pending)
- [ ] M4 — Interactive terminal and session lifecycle
- [ ] M5 — SFTP
- [ ] M6 — History, hardening, and release readiness

A checked item means implementation exists in source, not automatically that all acceptance tests passed. Build/test evidence must be recorded separately.

## Next task queue

### TASK-SSH-01 — Establish build baseline
- Inspect the latest GitHub Actions run.
- Fix any build failure before adding new features.
- Record run URL, commit SHA, status, and failure details (if any).
- Acceptance: latest baseline build is green, or a documented blocker exists.

### TASK-SSH-02 — Choose SSH library and document ADR
- Compare Android compatibility, maintenance, license, password auth, private-key formats, PTY shell, host-key verification, and dependency footprint.
- Pin a verified version.
- Acceptance: ADR approved and dependency resolves in CI.

### TASK-SSH-03 — Implement host-key trust
- Create trusted-host model and storage.
- Show fingerprint before any credential is transmitted.
- Approve unknown key explicitly; reject changed key.
- Acceptance: unknown, matching, changed, and rejected-key paths tested.

### TASK-SSH-04 — Implement credentials and authentication
- Add password prompt and private-key selection/import flow.
- Keep secrets out of SQLite, logs, analytics, and crash messages.
- Acceptance: successful and failed auth paths tested on a reachable test SSH server.

### TASK-SSH-05 — Implement session lifecycle and terminal
- Connect/disconnect state, PTY, output streaming, input handling, timeouts, cancellation, cleanup.
- Acceptance: interactive shell works; no main-thread network I/O; resources close on disconnect/error.

### TASK-SSH-06 — SFTP and later capabilities
- Browse, upload/download, progress, cancellation, confirmations.
- Acceptance: transfer tests and regression build pass.

## Safe task execution protocol

For every task, follow this sequence:

1. **Read first:** inspect PRD, this progress file, system route, current source files, and latest commit.
2. **Baseline:** inspect GitHub Actions status and identify the exact base commit.
3. **Scope:** make one task-sized change. Do not mix unrelated refactors or features.
4. **Plan:** list files to add/change and acceptance checks before editing.
5. **Security review:** verify no secrets, unsafe host-key bypass, or unnecessary permissions are introduced.
6. **Implement:** commit with a descriptive message; prefer a feature branch and pull request for risky changes. Never overwrite a file without fetching its current SHA.
7. **Build:** wait for GitHub Actions to complete; inspect logs/artifact on failure. A queued/running build is not a pass.
8. **Verify:** test the relevant behavior or explicitly label it untested if no device/test server is available.
9. **Update docs:** update this file, PRD if requirements changed, and ADRs when a decision is made.
10. **Handoff:** record completed task ID, commit SHA, build run URL/status, remaining risks, and the exact next task.

## Change safety rules

- Do not edit multiple unrelated features in one task.
- Do not force-push or rewrite the main branch history.
- Fetch the latest file and blob SHA before updating an existing file.
- Do not run concurrent writes against the same path.
- Keep `main` buildable; use a feature branch for complex SSH/security work.
- Do not delete or rename existing files without checking references and build impact.
- Never claim a task is done solely because code was committed.
- Never claim APK success until Actions reports `completed / success`.
- Never commit credentials, private keys, keystores, tokens, or local secret files.
- If a task fails, stop feature work, preserve logs, fix the smallest root cause, and rerun CI.

## Handoff template

Copy this section into the next task update:

```text
Task ID:
Scope:
Base commit:
Files changed:
Commit:
GitHub Actions run:
Build status:
Tests/manual checks:
Security review:
Known issues:
Next task:
```

## Links

- [Repository](https://github.com/PrasTeguh/PROJECT1)
- [Actions](https://github.com/PrasTeguh/PROJECT1/actions)
- [Commits](https://github.com/PrasTeguh/PROJECT1/commits/main)
- [PRD](PRD.md)
- [System route](SYSTEM_ROUTE.md)


## CI verification snapshot — 2026-12-23

- Run #5 (source commit `772b3c3eb5d0a21afbb605d4491251e84b0be9af`) completed with **failure**. The failing step was **Build APK**; upload was skipped. The exact Gradle error still needs inspection.
- Documentation commits triggered later runs #6–#9. At the time of this snapshot, the newest run #9 was **queued**, so it is not evidence of a successful build.
- Run #5: https://github.com/PrasTeguh/PROJECT1/actions/runs/51307898612
- Newest run at snapshot: https://github.com/PrasTeguh/PROJECT1/actions/runs/51308807678

**Priority:** TASK-SSH-01 is a release gate. Inspect the failing Build APK logs and restore a green build before adding SSH dependencies or connection code. Do not mark M0/M1 build-verified until a completed successful run exists.


## TASK-SSH-01 result — 2026-12-23

- **Root cause:** Kotlin compilation errors in `MainActivity.kt`: missing `mutableStateOf` import (causing the state declarations to fail type resolution) and unsafe smart-cast use of delegated Compose state for the validation message.
- **Fix commit:** `e6825a170c5302f5803299485f546036493c3134`
- **Changes:** added the missing Compose runtime import and rendered the nullable validation message through a safe `let` binding. No SSH dependencies or unrelated refactors were introduced.
- **CI verification:** GitHub Actions run #12 completed with **success**; job **Build debug APK** succeeded.
- **Run URL:** https://github.com/PrasTeguh/PROJECT1/actions/runs/51309114505
- **Acceptance:** baseline debug APK build is green. This confirms CI compilation and APK packaging; it does not replace on-device functional testing.
- **Next task:** TASK-SSH-02 — compare Android-compatible SSH libraries and record the selected dependency and host-key verification strategy in an ADR before adding the dependency.


## TASK-SSH-02 implementation snapshot — 2026-12-23

- **Decision:** selected maintained JSch fork (mwiede) version 2.28.9 from Maven Central for an Android integration spike.
- **ADR:** [ADR-001 — SSH library selection](adr/ADR-001-ssh-library.md).
- **Dependency:** added pinned `com.github.mwiede:jsch:2.28.9` to `app/build.gradle.kts`.
- **Comparison:** Apache MINA SSHD was not selected because its own Android support notes state Android compatibility is not actively tested or a stated project goal. SSHJ was not selected because this evaluation found no demonstrated Android-first advantage over JSch.
- **Security constraints:** host-key trust must be explicit; unknown keys require user approval before credentials, changed keys must abort; no permissive host-key bypass; credentials remain transient and out of SQLite/logs.
- **Compatibility caveat:** Java implementation does not certify Android runtime or modern algorithm/provider compatibility. Device-level tests for password/key auth, host-key states, PTY, and SFTP remain required. Bouncy Castle is not added without a separate compatibility/size/provider review.
- **Files changed:** `app/build.gradle.kts`, `docs/adr/ADR-001-ssh-library.md`.
- **Build status:** dependency-resolution and APK build verification is pending GitHub Actions after these commits. Do not mark TASK-SSH-02 complete until the run is completed successfully.
- **Next task:** after CI passes, TASK-SSH-03 — implement persistent host-key trust and unknown/matching/changed/rejected key flows.


## TASK-SSH-03 implementation snapshot — 2026-12-23

- **Branch:** feature/ssh-03-host-key-verification (pending CI and review).
- **Implementation:** added SecureHostKeyRepository implementing JSch HostKeyRepository, backed by HostStore and SQLite table trusted_host_keys (database version 2).
- **Policy:** exact matching key returns OK; first-seen key returns NOT_INCLUDED and is exposed as a pending SHA-256 fingerprint; any mismatch for an already trusted host returns CHANGED and cannot be approved through the normal approval method.
- **Strict mode:** configure(session) attaches the repository and sets StrictHostKeyChecking=yes. The JSch add() callback is a no-op so trust is persisted only by explicit app approval.
- **UI:** added reusable HostKeyApprovalDialog for unknown and changed keys. It is not yet wired to a live SSH connection screen because that screen does not exist in the current app; connection wiring remains a later task.
- **Tests:** added JVM unit tests for first-seen approval, exact match, changed-key rejection, rejected unknown key, and exact host-address scoping. CI workflow updated to run testDebugUnitTest before APK packaging and to include feature branches / pull requests.
- **ADR:** ADR-002 — Fail-closed SSH host-key trust (docs/adr/ADR-002-host-key-trust.md).
- **Security caveat:** changed keys and new algorithms are blocked until an operator independently verifies and explicitly forgets old trust. No auto-rotation is allowed.
- **Verification:** pending CI. Also requires on-device testing with a real SSH server to verify JSch host/port representation and Android cryptographic-provider compatibility.
- **Next:** pass CI, review the PR, then wire the trust dialog into a live SSH connection attempt before implementing authentication.


## TASK-SSH-03 follow-up — SSH algorithm policy foundation — 2026-12-24

- Added `SshAlgorithmPolicy.kt` on `feature/ssh-03-host-key-verification`.
- Modern JSch KEX defaults are retained. Legacy policy appends only `diffie-hellman-group14-sha1` to the per-session KEX list.
- `diffie-hellman-group1-sha1` is filtered out in both modes.
- Added `SshAlgorithmPolicyTest.kt` covering modern defaults, legacy opt-in, duplicate prevention, and unconditional group1-sha1 exclusion.
- Commits: `7bc54efbe9565a383ae8a7fbbf395877651effb0` (policy), `794f8fb2ae8bc9d0d750b4836ee692df59436667` (tests).
- **Not yet complete:** the profile-level toggle is not yet stored in SQLite or exposed in the Host form, and there is no live SSH connection/session screen to consume the policy. The host-key approval dialog is also not wired to a real handshake.
- **Verification:** no GitHub Actions run was returned for the latest commit at the time of this update. Compilation and test results are therefore unverified; no APK is claimed.
- **Remaining acceptance work:** persist a per-host legacy flag with a safe DB migration; add a clearly labelled Host form toggle defaulting off; apply `SshAlgorithmPolicy.configure(session, host.legacySshCompatibility)` before connect; verify the trust prompt is handled before authentication; run JVM tests and APK build in CI; test against a real legacy SSH endpoint and a modern SSH server.

### TASK-SSH-03 follow-up — per-host compatibility configuration

- Added `legacy_ssh_compatibility` to the host profile schema with a SQLite v2 → v3 migration; existing hosts default to `false`.
- Added the Legacy SSH Compatibility switch to the Add Host dialog. It is off by default and shown on saved host cards when enabled.
- Added `SshConnectionSecurity.configure(session, host, hostKeyRepository)` as the single pre-connect security configuration entry point. It always applies strict host-key checking and applies the per-host KEX policy.
- `diffie-hellman-group14-sha1` is opt-in; `diffie-hellman-group1-sha1` remains excluded.

### TASK-SSH-03 follow-up — live SSH handshake integration

- Added `SshSessionConnector.kt` to create a JSch session, apply `SshConnectionSecurity.configure(...)` before `Session.connect()`, and close failed sessions.
- Added a Connect action to saved host cards and a password prompt. The password remains transient in Compose state and is not written to SQLite or logs.
- Wired the first-seen host-key failure to `HostKeyApprovalDialog`. The first handshake stops at strict host-key verification; after explicit approval the fingerprint is persisted and the connection handshake is retried. Password authentication therefore occurs only after host-key approval.
- A changed host key remains fail-closed: the dialog offers disconnect only and does not expose the normal approval path.
- A successful handshake is retained as an active SSH session and can be disconnected from the connection status dialog.
- The selected per-host KEX compatibility policy and strict host-key repository are applied on every connection attempt before network connect.
- Commits: connector `0f432dba1d0d0ffc68b75dbfcd00fd46a88c6474`; integration and follow-up fixes are recorded in subsequent branch commits.
- Scope note: this connection path currently uses password authentication. SSH private-key authentication and an interactive terminal/PTY are separate follow-on work and are not part of the host-key verification acceptance criteria.

**Acceptance still pending:** GitHub Actions must complete successfully for the latest branch head. Real Android-device testing against a modern SSH server and the target Cisco switch is also required to validate Android provider support, host/port key identity formatting, unknown-key approval, changed-key blocking, and reconnect behavior. Do not claim hardware acceptance until those tests are run.


## TASK-SSH-03 closure — 2026-12-24

- **Status:** Implementation complete; functional Android SSH connection test reported successful by the user.
- **Branch:** `feature/ssh-03-host-key-verification`.
- **Verified CI:** GitHub Actions run #57 completed with `success` on commit `dc8c2519f9422deb8afbb51449c19b455b877ef3`. Unit tests, debug APK build, and artifact upload succeeded.
- **Implemented scope:** persistent trusted host keys; SHA-256 fingerprints; explicit approval for first-seen keys; changed-key detection and fail-closed behavior; strict host-key checking; per-host legacy KEX opt-in; live password-authenticated SSH handshake; transient password handling.
- **Manual evidence:** user confirmed successful SSH connection from Android using the generated debug APK.
- **Explicitly excluded manual test:** changing the SSH host key on the production Cisco Catalyst 2960X. User does not have full administrative access to safely modify the switch's SSH key. No production switch configuration was changed.
- **Remaining validation note:** changed-key rejection and legacy algorithm negotiation are covered by implementation/policy tests where applicable, but not verified by deliberately rotating the production switch key. This is a documented environmental limitation, not a claim of hardware acceptance for that scenario.
- **Scope boundary:** private-key authentication and interactive terminal/PTY are not part of TASK-SSH-03; they remain follow-on tasks.
- **Closure decision:** TASK-SSH-03 is closed for the current project phase with the above test exclusion recorded. Reopen the excluded hardware test only when a disposable SSH test endpoint or authorized maintenance window is available.
- **Next task:** TASK-SSH-04 — credentials and authentication, beginning with private-key authentication design/implementation and regression coverage for the existing password flow.

### TASK-SSH-04 execution plan

- Preserve the existing password prompt and transient-only secret handling.
- Inspect JSch-supported private-key APIs and Android file-picker/content-URI constraints before implementation.
- Support user-selected private-key import without writing raw private-key material to SQLite, logs, or analytics.
- Handle encrypted private keys with an explicit passphrase prompt; keep key and passphrase transient unless a separately reviewed secure-storage design is approved.
- Keep host-key verification mandatory before authentication.
- Add unit tests for credential selection/validation and safe error mapping where practical.
- Acceptance: password and supported private-key authentication paths build and pass automated tests; live private-key authentication must be marked pending until a reachable test server with a matching authorized public key is available.


## TASK-SSH-04 started — 2026-12-24

- **Branch:** `feature/ssh-04-authentication`, created from TASK-SSH-03 closure commit `5b7e06f960b30c80e812d9fb703796f23ca1e44f`.
- **Baseline:** TASK-SSH-03 Actions run #57 is completed/successful; run URL: https://github.com/PrasTeguh/PROJECT1/actions/runs/51490700837.
- **Source review:** confirmed password authentication is already integrated; the existing host form exposes `SSH Key`, but the connector currently accepts password only.
- **Plan:** `docs/TASK-SSH-04-PLAN.md` records implementation scope, security requirements, planned files, and acceptance criteria.
- **Implementation status:** private-key authentication has not yet been implemented. The next code change will introduce an explicit credential input model and Android document-picker flow while preserving host-key verification before authentication.


### TASK-SSH-04 implementation update — 2026-12-24

- Added `SshAuthentication` transient credential model for password and private-key authentication.
- Updated `SshSessionConnector` to configure JSch for the selected authentication method:
  - Password mode retains password authentication.
  - Private-key mode loads the selected key bytes into JSch and uses public-key authentication.
  - Optional key passphrase is supplied only for the active attempt.
  - `SshConnectionSecurity.configure(...)` remains applied before `Session.connect()`, preserving strict host-key checking.
- Added Android system document picker flow for SSH Key host profiles, a masked optional passphrase prompt, and a 1 MB input limit.
- Key bytes are held in transient UI/authentication state only; no database schema or credential persistence was added.
- **Automated verification:** GitHub Actions run #65 completed successfully for source commit `5942adc225c695518cae2a9d04885a5974de43ae`; unit tests, debug APK build, and artifact upload all passed.
- **Artifact:** `NetSSH-debug-apk` from run #65 (expires 2027-01-07); run URL: https://github.com/PrasTeguh/PROJECT1/actions/runs/51498145213.
- **Still pending:** dedicated private-key test coverage, validation against representative private-key formats (including encrypted keys), and live authentication against a test SSH server with a matching authorized public key. TASK-SSH-04 is not complete yet.


### TASK-SSH-04 hardening update — 2026-12-24

- Added bounded private-key file reading (BoundedPrivateKeyReader) that rejects empty files and files larger than 1 MB while limiting temporary buffering to 1 MB + 1 byte; temporary read buffer is wiped after use.
- Added JVM tests for normal, empty, maximum-size, and oversized private-key file input.
- Added JSch-generated RSA private-key import tests for both unencrypted and passphrase-encrypted keys. The encrypted fixture uses JSch's supported writePrivateKey(OutputStream, byte[]) API.
- Improved transient credential cleanup: imported key bytes are wiped on cancel, connection success/failure, and when selecting a replacement key; temporary passphrase bytes passed to JSch are wiped immediately after identity import. Pending key material is retained only across the explicit unknown-host-key approval retry.
- Added a visible error dialog for document-picker/read failures.
- CI: Runs #70–#77 are being evaluated for successive commits; the latest branch-head run #77 is queued/in progress at this update. Do not treat this as a pass until a run for the latest source commit reports completed/success.
- Still pending: live public-key authentication against an authorized test SSH endpoint. Production Cisco SSH configuration must not be modified for this test.


### TASK-SSH-04 follow-up — 2026-12-24

- GitHub Actions run #79 completed successfully on commit `6fb656fa70d9766fc0a8550153fd026c01eb6c50`; unit tests, debug APK build, and artifact upload all passed. Artifact: `NetSSH-debug-apk`, 16,222,679 bytes, expires 2027-01-07. Run: https://github.com/PrasTeguh/PROJECT1/actions/runs/51498916664.
- Expanded private-key tests now verify JSch identity registration for RSA, ECDSA, and ED25519 keys; encrypted RSA import; and rejection of an incorrect passphrase. These test changes are being checked by Actions run #80.
- Password and passphrase state is now cleared after an authentication failure; this follow-up is being checked by Actions run #81.
- **Still not complete:** live public-key authentication against a separate authorized SSH test endpoint. The production Cisco Catalyst 2960X is not to be reconfigured for this test. No live private-key authentication claim is made until such an endpoint is available.
- Current branch remains `feature/ssh-04-authentication`; no merge to `main` has been performed.


### TASK-SSH-04 test follow-up — 2026-12-24

- Expanded key import tests exposed a limitation in JSch's test-key generation path: its Ed25519 KeyPair object does not implement the private-key serialization method used to generate a fixture. This was a test-fixture issue, not a runtime app failure.
- Replaced the attempted generated Ed25519 key with a static, non-production OpenSSH Ed25519 test fixture; kept generated RSA and ECDSA import tests, encrypted RSA import, and wrong-passphrase rejection checks.
- Runs #80–#84 failed while exercising the unsupported Ed25519 fixture-generation path and/or earlier revisions of the same test. Fixes are committed; runs #85 (ECDSA test correction) and #86 (OpenSSH Ed25519 fixture) are in progress and must pass before declaring the expanded test set green.
- A further UI hardening change clears the password when the password dialog is dismissed; its verification is included in subsequent CI runs.


### TASK-SSH-04 verification checkpoint — 2026-12-24

- **Branch:** `feature/ssh-04-authentication`; current verified commit: `4023ebd100c0ee742373a414cd54a2ad5e53c22a`.
- **CI:** GitHub Actions runs #85, #86, and #87 completed with `success`. Run #87 includes successful unit tests, debug APK build, and artifact upload.
- **Latest run:** https://github.com/PrasTeguh/PROJECT1/actions/runs/51501539173.
- **Artifact:** `NetSSH-debug-apk`, 16,222,853 bytes; SHA-256 `8441458f0c5d0208fd22d5097ab59d3cd06fa880b3fe5196a6ce8a1d202c07bf`; expires 2027-01-07.
- **Automated key coverage:** generated RSA and ECDSA private-key import; encrypted RSA import; wrong-passphrase rejection; static OpenSSH ED25519 private-key import; bounded file-reader boundary cases.
- **Implementation review:** strict host-key verification is still configured before the SSH network handshake; key/passphrase data is transient and no credential persistence was introduced.
- **Still pending:** end-to-end public-key authentication against a separate authorized SSH test endpoint with the matching public key. The production Cisco Catalyst 2960X must not be reconfigured to perform this test.
- **Decision:** implementation and CI build/test are green, but TASK-SSH-04 remains open until the live private-key authentication test can be performed or the project explicitly accepts a documented test-environment exclusion.


## TASK-SSH-05 started — 2026-12-24

- **Branch:** `feature/ssh-05-terminal`, created from TASK-SSH-04 implementation branch head `41eae54b79d1025bcc307bb186c0ab62c85c89cd`. No changes were made to `main`.
- **Plan:** `docs/TASK-SSH-05-PLAN.md` defines PTY session lifecycle, streaming, input, cleanup, security constraints, and acceptance gates.
- **Initial implementation:** added `SshTerminalController.kt` for JSch PTY shell ownership, background output reader, synchronized input writes, and cleanup; added `TerminalScreen.kt`; wired successful SSH authentication to open the terminal in `MainActivity.kt`.
- **UI behavior:** terminal displays bounded output (last 120,000 characters), sends line input with newline, exposes connection status and Disconnect.
- **Security:** existing strict host-key verification and password/private-key authentication path is preserved; no credential persistence or terminal output persistence introduced.
- **Not yet verified:** GitHub Actions for this branch and live interactive PTY behavior on Android/test server. Do not treat implementation as complete until CI and manual test evidence are recorded.
- **Known limitations:** basic line-oriented PTY UI only; ANSI rendering, dynamic PTY resize, Ctrl/C/Tab/arrow toolbar, and full-screen terminal application compatibility are deferred.
- **Next:** run CI, inspect/fix compilation and tests, then produce a debug APK for user testing. No production Cisco configuration changes.


### TASK-SSH-05 CI verification — 2026-12-24

- **Latest verified implementation/docs commit:** `80113110bb9cea053662115a9c2f6db92eb599c8`.
- **GitHub Actions run #96:** completed `success`; unit tests, debug APK build, and artifact upload all passed.
- **Run:** https://github.com/PrasTeguh/PROJECT1/actions/runs/51530603940.
- **Artifact:** `NetSSH-debug-apk`, ID `17745022603`, 16,238,291 bytes; expires 2027-01-07.
- **APK SHA-256:** `fd36055ee9bf9d16155f596d9c10a0a4c719062baef36d215ba968cb88f0a846`.
- **Remaining gate:** manual Android interactive PTY test against a reachable SSH server. TASK-SSH-05 remains in progress until terminal input/output and disconnect cleanup are verified on-device.


## TASK-SSH-06A — Remember Credentials (in progress)

- Dedicated branch: `feature/ssh-06a-remember-credentials`.
- Added an opt-in credential vault using AES-GCM; the encryption key is generated and retained by Android Keystore.
- Passwords, private-key bytes, and private-key passphrases are encrypted before being stored in app-private SharedPreferences. The host SQLite profile remains metadata-only.
- On reconnect, the app attempts the saved credential after the normal SSH host-key verification path. If saved authentication fails, the saved record is deleted and the user is prompted to authenticate again.
- Turning off “Ingat kredensial” on a successful connection deletes the saved record. Deleting a host also deletes its credential record.
- Security caveats and acceptance checks: validate Android Keystore behavior on device, verify password and private-key reconnect flows, verify wrong-password fallback, opt-out, host deletion, app reinstall/Keystore invalidation, and confirm no secret is logged or written to SQLite.
- **Not complete yet:** CI build/test and Android device verification are still required. Do not treat the feature as released until those gates pass.
