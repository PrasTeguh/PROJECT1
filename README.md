# NetSSH

A clean, modern Android SSH client for network administrators.

## Project status

**Version:** 0.1.0 — UI foundation

The first milestone establishes the Android app structure and a clean dashboard experience. SSH transport, host persistence, terminal emulation, and SFTP will be added in subsequent milestones.

## Design direction

- Simple, clean, professional, and modern
- Light workspace UI with blue accents
- Dark interactive terminal (planned)
- Mobile-first navigation

## Build

The project uses Kotlin, Jetpack Compose, and Gradle.

To build a debug APK locally:

```bash
gradle assembleDebug
```

GitHub Actions automatically builds and uploads the debug APK when code is pushed to the `main` branch. You can also trigger the workflow manually from the Actions tab.

## Roadmap

- [x] Android project foundation
- [x] Initial dashboard and navigation UI
- [x] GitHub Actions APK workflow
- [ ] Add and save SSH hosts
- [ ] SSH password and key authentication
- [ ] Interactive terminal sessions
- [ ] SFTP file transfer
- [ ] Connection history and security hardening
