# NetSSH

A clean, modern Android SSH client for network administrators.

## Project status

**Version:** 0.2.0 — Host Manager foundation

## Implemented

- Android project foundation with Kotlin and Jetpack Compose
- Clean mobile dashboard and bottom navigation
- Add Host form with name, address, port, username, and authentication preference
- Local SQLite persistence for host profiles
- Host list and delete action
- GitHub Actions debug APK workflow

## Security

Host profiles store connection metadata only. Passwords and private keys are not stored by this milestone. Credential prompts and Android Keystore-backed secret storage will be implemented with SSH authentication.

## Build

Run:

```bash
gradle assembleDebug
```

GitHub Actions builds a debug APK on pushes to `main` and uploads it as the `NetSSH-debug-apk` artifact.

## Roadmap

- [x] Android project foundation
- [x] Initial dashboard and navigation UI
- [x] Add and save SSH host profiles
- [x] Local SQLite host storage
- [x] Delete saved host profiles
- [ ] SSH password and key authentication
- [ ] Host key verification and trust management
- [ ] Interactive terminal sessions
- [ ] SFTP file transfer
- [ ] Connection history and security hardening


## Project documentation

- [Product Requirements Document (PRD)](docs/PRD.md)
- [System architecture and routes](docs/SYSTEM_ROUTE.md)
- [Progress, roadmap, and safe task handoff](docs/PROGRESS.md)
- [Architecture Decision Record template](docs/adr/ADR-000-template.md)

**Development rule:** read the PRD and progress tracker before starting a task. A committed change is not considered verified until GitHub Actions completes successfully and the relevant behavior is tested.
