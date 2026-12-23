# ADR-001: Select JSch (mwiede fork) for the Android SSH client

- **Status:** Accepted for integration spike; Android runtime compatibility remains a release gate
- **Date:** 2026-12-23
- **Decision owners:** NetSSH project
- **Task:** TASK-SSH-02

## Context

NetSSH is a native Android Kotlin/Jetpack Compose application (minSdk 26, Java/Kotlin target 17). It needs SSH password authentication, private-key authentication, server host-key verification, interactive PTY shell sessions, and later SFTP. The library must be usable from Android and resolvable from Maven Central. Host-key checks must never be bypassed.

## Candidates

| Candidate | Android fit | Capabilities / trade-offs | Decision |
|---|---|---|---|
| **JSch maintained fork (mwiede)** | Pure Java and comparatively small integration surface; still requires device-level compatibility testing | SSH client API, password and public-key authentication, known-host repository, shell channel with PTY, SFTP channel. Maintained fork improves algorithm support and security defaults over abandoned upstream JSch. Documentation is less extensive than larger frameworks. | **Selected** |
| Apache MINA SSHD | Project documentation explicitly says Android compatibility/usability is not actively tested or a stated support goal; platform-specific issues and dependencies require extra work | Broad SSH client/server feature set, but higher integration and Android compatibility risk for this app. | Not selected |
| SSHJ | JVM-oriented SSH client option; Android compatibility, dependency footprint, and required API behavior need a separate proof before adoption | Potentially capable, but no demonstrated advantage over the selected Java library for this Android-first scope in this evaluation. | Not selected |

## Decision

Use **com.github.mwiede:jsch:2.28.9** from Maven Central. Pin the exact version; do not use dynamic versions or JitPack.

Reasons:
1. The project describes itself as a maintained fork of JSch and documents security/algorithm improvements, including RSA SHA-2 support and secure defaults.
2. Its Java implementation offers a relatively small dependency and integration surface for an Android app.
3. JSch's API model provides the required primitives: password authentication, identity/private-key authentication, host-key repository/known-host handling, shell channels with PTY, and SFTP channels.
4. The artifact is published on Maven Central. The published metadata identifies Revised BSD and ISC component licenses; retain the upstream license notices in any redistributed notices bundle.

## Required security design

- Configure a persistent HostKeyRepository / known-host store. Do not use StrictHostKeyChecking=no, permissive callbacks, or an always-accept verifier.
- For an unknown host, obtain and display the server key type and SHA-256 fingerprint before credentials are transmitted. Only an explicit user approval may persist the key and continue.
- If a previously trusted host presents a different key, abort the connection and show a clear changed-key warning. Never silently replace a key.
- Passwords and decrypted private-key material are transient runtime inputs only; do not put them in host-profile SQLite rows, logs, analytics, crash reports, or source control.
- Keep all network operations off the Android main thread. Add connection/read timeouts, cancellation, and deterministic channel/session cleanup.
- Do not enable deprecated algorithms globally to make legacy servers connect. Any compatibility exception requires a separate documented decision and explicit user warning.

## Compatibility caveats and validation gates

- Java bytecode compatibility does not by itself prove Android runtime compatibility. Android's cryptographic providers and multi-release JAR behavior can differ from a desktop JVM.
- The upstream README notes that Ed25519 and Curve25519 support can depend on newer Java runtimes or Bouncy Castle. Do not add Bouncy Castle blindly: first verify Android provider behavior, APK size, duplicate-provider conflicts, and licensing.
- TASK-SSH-02 CI proves artifact resolution and APK packaging only. Before shipping, test on supported Android devices against OpenSSH servers for password auth, supported private-key formats, host-key unknown/match/changed/rejected paths, PTY interaction, disconnect, and SFTP.
- If the selected version fails Android runtime tests or lacks a required modern key algorithm without unsafe workarounds, reassess the library before TASK-SSH-03/04.

## Consequences

- Adds one pinned runtime dependency: com.github.mwiede:jsch:2.28.9.
- Host-key trust and credentials remain separate implementation tasks; this ADR does not claim that SSH connections are implemented.
- The library is approved for an integration spike, not yet certified for every Android device or key format.

## References

- [mwiede/jsch project and README](https://github.com/mwiede/jsch)
- [Maven Central artifact metadata](https://central.sonatype.com/artifact/com.github.mwiede/jsch)
- [Apache MINA SSHD Android support notes](https://github.com/apache/mina-sshd/blob/master/docs/android.md)
