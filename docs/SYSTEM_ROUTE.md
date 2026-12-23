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
    TRUST --> TK[(Trusted Host Keys: app-private SharedPreferences)]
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
5. Host-key verifier compares the raw server public key with the trusted-host repository.
6. If unknown, JSch pauses in strict ask mode and the trust callback must display algorithm + SHA-256 fingerprint. Only explicit approval persists the key and allows the handshake to continue. Do not send credentials before approval.
7. If changed, the repository returns CHANGED and the verifier rejects the prompt. Abort and show a warning. Never silently replace the trusted key.
8. After trust is established, request the required credential.
9. Authenticate and open a PTY shell.
10. Stream output to the terminal state and send user input through the channel.
11. On disconnect/error, close channel/session/streams and update connection state.
12. Record non-secret connection metadata in history.

## 4. Data ownership

| Data | Storage | Rule |
|---|---|---|
| Host name, address, port, username, auth preference | SQLite | Current implementation |
| Password | Memory only initially | Never in host profile or logs |
| Private key | User-selected secure source / memory | Never in host profile or logs |
| Trusted host public key | App-private SharedPreferences (implemented on TASK-SSH-03 branch) | Matching accepted; changed key blocks connection |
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
      TrustedHostStore.kt           # Trusted host public keys (implemented in TASK-SSH-03)\n      HostKeyApprovalCoordinator.kt # Worker-to-Compose explicit decision bridge\n      HostKeyTrustDialog.kt         # Fingerprint confirmation UI
      ConnectionHistoryStore.kt     # History persistence (planned)
    domain/
      SshHost.kt                    # Domain model (planned; may initially reuse existing model)
      ConnectionState.kt            # Connection state model (planned)
    ssh/
      SshClient.kt                  # SSH library adapter (planned)
      HostKeyVerifier.kt            # JSch host-key verification (implemented in TASK-SSH-03)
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
