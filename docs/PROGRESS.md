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
| Host-key verification | Implemented on feature branch; earlier CI passed, latest hardening CI pending | Persistent trust store, JSch verifier, Compose approval dialog, fail-closed persistence, and unit tests added |
| SSH password authentication | Not started | Pending secure trust flow |
| SSH private-key authentication | Not started | Key format and passphrase UX to decide |
| Interactive terminal | Not started | PTY, streaming output/input, cleanup |
| SFTP | Not started | Depends on stable SSH session layer |
| Connection history | Not started | Metadata only; no secrets |
| Release signing | Not started | Use protected CI secrets only |

**Build verification:** Source implementation has been committed in earlier stages, but this document does not claim that the latest APK build has passed. Check the latest Actions run before using a build as a baseline.

## Milestone tracker

- [x] M0 — Android foundation and GitHub Actions workflow source
- [x] M1 — Host Manager and SQLite host metadata source
- [ ] M2 — SSH dependency decision and host-key verification (source + unit tests implemented; prior CI passed; latest hardening commit and device evidence pending)
- [ ] M3 — Password and private-key authentication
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

- **Branch:** `task-ssh-03-host-key-trust`
- **Scope:** persistent trust of SSH server public host keys and explicit unknown-key approval boundary.
- **Files added:** `security/TrustedHostStore.kt` stores public host-key bytes in app-private SharedPreferences; `security/HostKeyVerifier.kt` installs a JSch HostKeyRepository and UserInfo trust prompt.
- **Trust behavior:** matching key returns OK; unknown key returns NOT_INCLUDED and requires an explicit approval callback; changed key returns CHANGED and is not approved by the callback. Fingerprints are SHA-256 in OpenSSH-style `SHA256:` format.
- **Credential boundary:** this component does not acquire, store, or transmit passwords/private keys. The approval callback must be wired to a user-visible UI prompt and invoked from a worker-thread connection flow.
- **Important integration contract:** configure the JSch instance with `HostKeyVerifier.configure(jsch)`, then configure each session with `configureSession(session)` before `session.connect()`. Do not call `session.connect()` until the approval callback is backed by a real UI confirmation.
- **Validation still required:** Android compile/CI, device-level first-connect approval, matching-key reconnect, changed-key hard rejection, explicit rejection, and confirmation that JSch does not proceed to user authentication before unknown-key approval. No SSH server/device test is claimed yet.
- **Status:** implementation committed to feature branch; pending CI and behavioral validation. Do not mark TASK-SSH-03 complete until all acceptance paths pass.
- **Next:** inspect CI, correct any compile/API issue, then add UI trust prompt integration and tests before merge.


## TASK-SSH-03 follow-up — 2026-12-23

- **Implementation branch:** `task-ssh-03-host-key-trust`; PR: https://github.com/PrasTeguh/PROJECT1/pull/2
- **Added UI bridge:** `HostKeyApprovalCoordinator` publishes the pending host identity to Compose and blocks the JSch worker for a bounded 120 seconds. Timeout, dismissal, and rejection fail closed.
- **Added confirmation UI:** `HostKeyTrustDialog` shows host, key algorithm, and SHA-256 fingerprint with explicit Trust host / Reject actions. It is mounted at the app root.
- **Improved storage seam:** `TrustedHostKeyStore` enables deterministic unit tests; `TrustedHostStore` remains the app-private SharedPreferences implementation.
- **Security cleanup:** pending unknown key bytes are consumed before the UI decision; rejection/timeout cannot leave a reusable pending key. Changed keys return CHANGED and never reach the unknown-key approval callback.
- **Tests added:** approval coordinator approve/reject/timeout; verifier unknown approval, unknown rejection, matching key, and changed-key rejection with existing trust preserved.
- **CI:** base-branch workflow now enables pull_request and runs unit tests before assembleDebug; the feature branch contains the same workflow. No successful run is claimed until GitHub Actions reports completed/success.
- **Integration boundary:** this app does not yet have a live SSH connection/session flow. The UI bridge and verifier are prepared, but the future connection service must pass the same coordinator to HostKeyVerifier and call configure(jsch)/configureSession(session) before connect. No credential or authentication flow is present in TASK-SSH-03.
- **Status:** source and unit tests implemented; awaiting CI compile/test evidence. Device-level validation against an SSH server remains necessary before production release.


## TASK-SSH-03 hardening and CI evidence — 2026-12-23

- **Previous CI run:** GitHub Actions run #34 (`51318764827`) for commit `8eebe9864e6bf17582e176be842e4a11f31d31fd` completed successfully. Both **Run unit tests** and **Build APK** steps passed, and artifact `NetSSH-debug-apk` was uploaded (about 16.2 MB). This proves that commit's unit-test task and debug APK packaging succeeded.
- **Security hardening:** `TrustedHostKeyStore.trust()` now returns a persistence result. The verifier only accepts an unknown key if the user explicitly approves **and** SharedPreferences `commit()` confirms durable storage. A storage failure therefore rejects the host rather than continuing with an unpersisted trust decision.
- **Regression test:** added `storageFailureRejectsApprovedUnknownKey`.
- **Latest source commit:** `31fd87b4ce6ab190ef6be534e573bfba9df2f4e5` (branch `task-ssh-03-host-key-trust`). No Actions run is currently associated with this latest commit; the previous successful run does not validate the new hardening change.
- **Integration gap:** MainActivity currently mounts the dialog, but no connection service exists to pass the coordinator into `HostKeyVerifier` and execute a real SSH connection. This task therefore has not passed device/server end-to-end acceptance.
- **Status:** source implementation and earlier CI are confirmed; latest hardening CI and device-level verification remain open. Keep PR #2 as Draft.


## TASK-SSH-03 acceptance checkpoint — 2026-12-24

- **Implementation branch:** `task-ssh-03-host-key-trust`; PR #2 remains open and unmerged.
- **Latest implementation commit:** `24564a23251aac7ed76017e74442cab518443744`.
- **CI evidence:** GitHub Actions run #40 (`51477478361`) completed with `success` for this exact commit. The `Run unit tests`, `Build APK`, and `Upload APK` steps all passed. [Run #40](https://github.com/PrasTeguh/PROJECT1/actions/runs/51477478361).
- **Implemented flow:** saved host profile → Verify → SSH key exchange → unknown-key SHA-256 confirmation → persist approved public host key → disconnect before user authentication. Matching keys are accepted; changed keys are rejected; rejection, timeout, and persistence failure fail closed.
- **Unit coverage:** explicit approval, explicit rejection, timeout, unknown-key persistence, matching-key acceptance, changed-key rejection with prior trust preserved, and persistence failure.
- **Not yet proven:** live end-to-end behavior on a physical Android device against a reachable SSH server. CI does not prove Android UI interaction, Android networking, SSH server interoperability, or the real first-connect/reconnect/changed-key scenarios.
- **Acceptance decision:** implementation + unit tests + APK build are green, but TASK-SSH-03 is **not fully accepted for handoff** until device/server checks pass. Do not start TASK-SSH-04 yet.
- **Required external test:** install the APK on an Android device and test (1) first connection shows the exact server fingerprint and explicit trust, (2) reconnect with the same key does not prompt, (3) rejection blocks the connection and stores nothing, and (4) a changed server key is blocked without replacing the stored key. The server administrator should provide the expected SHA-256 fingerprint through a trusted channel.
- **Security boundary:** do not send SSH passwords or private keys during TASK-SSH-03; do not treat the Verify action as a logged-in SSH session or terminal.
