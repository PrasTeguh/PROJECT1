# NetSSH — System Route and Architecture

## 1. High-level component route

```mermaid
flowchart TD
    A[Android User] --> UI[Jetpack Compose UI]
    UI --> VM[Screen State / ViewModel]
    VM --> UC[Domain Use Cases]
    UC --> HR[Host Repository]
    HR --> DB[(SQLite: host metadata)]
    UC --> CS[Connection Service]
    CS --> SSH[SSH Client Adapter]
    SSH --> NET[Wi-Fi / LAN / Internet]
    SSH --> TRUST[Host Key Verifier]
    TRUST --> TK[(Trusted Host Keys)]
    SSH --> AUTH[Credential Provider]
    AUTH --> SEC[Android Keystore / in-memory secret]
    SSH --> TERM[Interactive PTY Stream]
    TERM --> UI
    UC --> HIST[Connection History Repository]
    HIST --> HDB[(Local history storage)]
```

The diagram is the target architecture. Components not yet implemented must not be represented as completed features.

## 2. User navigation route

```mermaid
flowchart TD
    HOME[Home] --> HOSTS[Hosts]
    HOSTS --> SELECT[Select saved host]
    HOSTS --> ADD[Add / Edit host]
    SELECT --> VALIDATE[Validate host profile]
    VALIDATE --> CONNECT[Start SSH connection]
    CONNECT --> FIRST{Host key known?}
    FIRST -->|No| FINGERPRINT[Show fingerprint and ask user]
    FINGERPRINT -->|Approve| SAVE[Save trusted fingerprint]
    FINGERPRINT -->|Reject| STOP[Stop connection]
    FIRST -->|Yes and matches| AUTH[Request password or key]
    FIRST -->|Changed| BLOCK[Block and warn]
    SAVE --> AUTH
    AUTH --> RESULT{Authentication succeeds?}
    RESULT -->|No| ERROR[Show safe error]
    RESULT -->|Yes| TERMINAL[Interactive terminal]
    TERMINAL --> DISCONNECT[Disconnect]
    DISCONNECT --> ACTIVITY[Record connection metadata]
```

## 3. Connection sequence and trust boundary

1. UI passes a host profile ID to the connection use case.
2. Repository loads host metadata. It must not return stored passwords/private keys.
3. Connection service validates address, port, and username.
4. SSH transport negotiates the server host key.
5. Host-key verifier compares the key with the trusted-host repository.
6. If unknown, pause and ask the user to approve the displayed fingerprint. Do not send credentials before approval.
7. If changed, abort and show a warning. Never silently replace the trusted key.
8. After trust is established, request the required credential.
9. Authenticate and open a PTY shell.
10. Stream output to the terminal state and send user input through the channel.
11. On disconnect/error, close channel/session/streams and update connection state.
12. Record non-secret connection metadata in history.

## 4. Data ownership

| Data | Storage | Rule |
|---|---|---|
| Host name, address, port, username, auth preference | SQLite | Current implementation |
| Password | Android Keystore-encrypted app-private credential vault (opt-in) | Never in host profile or logs; delete on opt-out/host deletion |
| Private key | Android Keystore-encrypted app-private credential vault (opt-in) | Never in host profile or logs; delete on opt-out/host deletion |
| Trusted host key fingerprint | Local trust store (planned) | Changed key blocks connection |
| Terminal output | UI memory / bounded scrollback | Do not persist by default |
| Connection history | Local database (planned) | No credentials or private key material |
| App signing material | GitHub Actions secrets (future release) | Never commit to repository |

## 5. Module and file layout target

```text
app/src/main/
  AndroidManifest.xml
  java/com/prasteguh/netssh/
    MainActivity.kt                 # App entry and Compose navigation (existing)
    HostStore.kt                    # SQLite host metadata (existing)
    data/
      HostRepository.kt             # Repository abstraction (planned)
      TrustedHostStore.kt           # Trusted host fingerprints (planned)
      ConnectionHistoryStore.kt     # History persistence (planned)
    domain/
      SshHost.kt                    # Domain model (planned; may initially reuse existing model)
      ConnectionState.kt            # Connection state model (planned)
    ssh/
      SshClient.kt                  # SSH library adapter (planned)
      HostKeyVerifier.kt            # Host-key verification (planned)
      CredentialProvider.kt         # Secret acquisition boundary (planned)
      SshSessionManager.kt          # Session lifecycle (planned)
    terminal/
      TerminalScreen.kt             # Terminal UI (planned)
      TerminalController.kt         # PTY input/output bridge (planned)
```

This is a target layout, not a claim that all listed files exist. Keep changes small and avoid moving existing files unless a task explicitly includes refactoring.

## 6. Safe implementation order

1. Inspect current files and latest commit before editing.
2. Check the last GitHub Actions run and establish the baseline build.
3. Document SSH library choice and security API capabilities.
4. Implement host-key verification/trust before enabling credential transmission.
5. Add credential prompts and authentication.
6. Add session lifecycle and terminal streaming.
7. Add SFTP only after stable SSH session management.
8. Add history and polish after core security and reliability are tested.

## 7. Failure routes to handle

- Invalid host/port: reject before network call.
- DNS failure/unreachable host: show actionable network error.
- Timeout: cancel pending connect and close resources.
- Unknown host key: require explicit approval.
- Changed host key: hard stop; require manual investigation.
- Authentication failure: show safe message; do not expose secrets.
- Remote disconnect: return to disconnected state and preserve safe diagnostic context.
- Activity recreation/app background: do not leak session; define explicit session ownership and cleanup behavior.

## 8. Architecture decisions

Record decisions in `docs/adr/` using `ADR-000-template.md`. Include context, options, decision, security implications, and consequences. At minimum, write an ADR for the SSH library and host-key trust strategy before implementation.


## 9. TASK-SSH-05 terminal implementation update

After SSH authentication succeeds and the host key is trusted, NetSSH opens a JSch `ChannelShell` with an `xterm-256color` PTY. A dedicated reader thread streams remote output into bounded Compose state; user input is written on an I/O dispatcher. Explicit disconnect, stream termination, PTY-open failure, and composition disposal close the channel and SSH session. Terminal output remains in memory only and is not persisted.

Current implementation is a basic line-oriented terminal UI, not a full terminal emulator. ANSI rendering, dynamic resize, control-key toolbar, and full-screen TUI compatibility remain future enhancements.


## 10. TASK-SSH-06A — Remember Credentials

The user may explicitly opt in from the password or private-key connection prompt. `CredentialVault` encrypts credential records with AES-GCM; the AES key is generated in Android Keystore and is not exported. Only ciphertext and IV are kept in app-private preferences. On reconnect, the vault is consulted and the existing SSH connector still performs host-key verification before authentication. A failed saved credential is removed and the user is asked to authenticate again. Disabling remember on a successful login or deleting the host removes the saved record. Device-level verification remains an acceptance gate.
