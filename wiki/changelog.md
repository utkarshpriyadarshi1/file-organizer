# Changelog

All notable changes to the **File Organizer** project will be documented in this file.

## [1.0.0] - 2026-12-05
### Added
- **Optional Deployments (`deploy/` & `android/`)**: Added Docker Container (all-in-one & 2-container Compose), Kubernetes Pod & Kustomize manifests, Cloud Server (`setup-vm.sh`, `systemd`, Nginx, `cloud-init`), Serverless (Cloud Run, AWS SAM, Azure Container Apps), Native Desktop Executable (`nsis`, `portable`, `dmg`, `AppImage`, `deb`), and Native Android App (`android/` in Kotlin + Jetpack Compose + SQLite WAL + SAF).
- **Portable Backend Storage & Discovery**: Added `AppPaths` (`APP_DATA_DIR`, `APP_WORKSPACE_DIR`, `APP_DB_PATH`, `PORT`, `APP_MAINTENANCE_ENABLED`) and `WelcomeController` (`/`, `/welcome`, `/api/welcome`, `/api/help/guides`).
- **Frontend Welcome & Onboarding (`Welcome.jsx`)**: Added first-run onboarding screen with default workspace quick configuration, workflow shortcuts, and startup visibility preference.
- **Application Health Matrix & Dashboard (`HealthDashboard.jsx` & `/api/telemetry/health-matrix`)**: Added subsystem diagnostics across SQLite WAL, `SqliteWriteQueueService`, `RedisCacheService`, `BackgroundTaskManager`, `WebSocketHandler`, and JVM/disk resource guards.
- **Plans & Pricing Tiers (`PricingTier`, `PricingService`, `PricingController`, `Pricing.jsx`)**: Added `FREEMIUM`, `BASIC`, `PRO`, and `MAX` tiers with Monthly/Annual billing toggles and SQLite persistence.
- **Frontend UX & Performance Enhancements**: Added centralized `apiClient.js` with dynamic browser/container origin resolution, native Electron folder picker integration in `TaskContext.jsx`, standalone Duplicate Cleaner scan workflow, client-side result pagination in `GenericResultViewer.jsx`, localStorage notification capping (100 items), and view-level `ErrorBoundary` recovery.

## [0.0.7] - 2026-06-24
### Refactored
- Renamed project name, folder, file, and variable configurations from **e-abhilekh** to **File Organizer**.
- Reorganized Java backend source directories and package namespace layout from `com.updevlogics.eabhilekh` to `in.updev.fileorganizer`.
- Renamed SQLite database configuration to `file-organizer.db` and updated AppData folders to `%USERPROFILE%/AppData/Local/file-organizer`.
- Updated code-signing scripts `setup-cert.ps1` and `sign-app.ps1` to produce and utilize `file-organizer-cert.pfx` certificate.
- Refactored frontend views (`Overview.jsx`, `Logs.jsx`, `Help.jsx`, `App.test.js`), manifest descriptors, and package settings to align with the new branding.

## [0.0.3] - 2026-06-14
### Added
- Root-level centralized configuration `app.config.json` defining core app parameters.
- Structured build system folder `builder/` housing cross-platform packaging, version bumping, and self-signed code-signing cert scripts.
- Root wrapper scripts (`dev.bat`, `build.bat`, `clean.bat`, `setup.bat`) for easy developer onboarding.
- Local Font Awesome Free iconography support offline.
- Dynamic help section rendering markdown files from `docs/help` via Electron IPC.

### Changed
- Reorganized codebase directories following standard management layout, removing legacy packaging folders.
- Refactored `VersionInitializer.java` to read configurations directly from `app.config.json`.
