# ADR-002: Fail-closed SSH host-key trust

- **Status:** Accepted for implementation
- **Date:** 2026-12-23
- **Related decision:** ADR-001 (JSch library selection)
- **Task:** TASK-SSH-03

## Decision

NetSSH uses a persistent JSch HostKeyRepository backed by the app's SQLite database. Every SSH session must attach this repository and set StrictHostKeyChecking=yes before calling Session.connect().

The repository has three outcomes:

- **Trusted / OK:** the presented public host key exactly matches a stored key for the exact JSch host-key address.
- **Unknown / NOT_INCLUDED:** no key is stored for that host-key address. The connection must stop, show the SHA-256 fingerprint, and wait for explicit user approval.
- **Changed / CHANGED:** at least one key is already trusted for that host-key address, but the presented key does not match. The connection must stop; the ordinary approval action must not accept it.

## Trust flow

1. Construct a SecureHostKeyRepository using the app's HostStore.
2. Attach it to the JSch session with configure(session). This sets the repository and strict host-key checking.
3. Call Session.connect(). JSch performs host-key verification during key exchange before SSH user authentication.
4. If the key is unknown, read pendingHostKey() and show HostKeyApprovalDialog. The UI shows host-key address, key type, and SHA-256 fingerprint.
5. Only the explicit Trust and continue action may call approvePendingUnknownKey(). Reject/dismiss calls rejectPendingKey() and stores nothing.
6. After approval, discard the failed session and create a fresh session for a new handshake. Only then proceed with user authentication.
7. If the key is changed, disconnect. approvePendingUnknownKey() intentionally refuses this state. An operator must independently verify the replacement key, explicitly forget the old host trust, and retry as a first-time trust.

## Storage

- SQLite database version is incremented from 1 to 2.
- Trusted keys are stored in trusted_host_keys, separate from host profiles.
- The primary key is (host_key_address, key_type). A trusted key is never silently replaced.
- The stored record contains the public host-key blob (Base64), key type, SHA-256 fingerprint, and timestamp. It contains no user password or private key.
- Trust is scoped to the exact host-key address provided by JSch, including its non-default-port representation.

## Security properties

- The JSch add() callback is deliberately a no-op; implicit library prompts cannot persist trust.
- No StrictHostKeyChecking=no, accept-all verifier, or automatic key rotation is used.
- Changed keys fail closed, including a server that presents a different key algorithm after a key has already been trusted. This is intentionally conservative and may require an operator-led trust reset during legitimate host-key rotation.
- SHA-256 fingerprint uses unpadded Base64 with the SHA256: prefix.
- Unit tests cover unknown-key approval, matching-key acceptance, changed-key rejection, rejected unknown keys, and exact host-address scoping.

## Scope and remaining validation

This task adds the trust repository, SQLite persistence, reusable approval dialog, and unit tests. It does not yet implement the SSH connection screen or wire the dialog into a live connection attempt; that belongs to the connection/session task. Device testing against a real OpenSSH server is still required to confirm JSch host/port canonicalization and Android runtime behavior.

## References

- [JSch HostKeyRepository API](https://javadoc.io/doc/com.github.mwiede/jsch/latest/com/jcraft/jsch/HostKeyRepository.html)
- [mwiede/jsch](https://github.com/mwiede/jsch)
