# File Organizer

File Organizer is a **100% standalone, offline-first cross-platform application** designed to cleanly organize, deduplicate, analyze, and manage files across **Desktop (Windows, macOS, Linux via Electron + Spring Boot 3.4 / Java 21 + SQLite WAL)** and **Mobile (Native Android app in Kotlin + Jetpack Compose + SQLite WAL)**, with optional container, cluster, cloud VM, and serverless deployment targets.

## Key Features
- **Welcome & Onboarding**: Guided landing page for backend discovery (`/welcome`, `/api/welcome`) and default workspace setup.
- **Clean & Automatic File Organizer**: Rule-based sorting (`{fileType}`, `{extension}`, `{yearMonth}`, etc.) with Dry Run mode and reversible Undo history.
- **Duplicate Cleaner**: Standalone and integrated high-speed duplicate detection using size grouping and parallel hashing.
- **Workspace Explorer & Disk Analyzer**: Physical tree browsing, virtual layout previews, and extracted EXIF/ID3 metadata search.
- **Application Health Matrix & Diagnostics**: Real-time subsystem telemetry (`GET /api/telemetry/health-matrix`) tracking SQLite WAL latency, write-queue depth, cache utilization, worker pool saturation, WebSocket streams, and JVM/disk headroom.
- **Plans & Pricing Tiers**: Configurable **Freemium**, **Basic**, **Pro**, and **Max** plan catalog (`GET /api/pricing/tiers`, `POST /api/pricing/select`).
- **Sync & Incremental Backups**: Mirroring and versioned backups with SHA-256 verification.

## Getting Started

### Prerequisites
- Node.js (v18+)
- Java (v21+)
- Maven (v3.9+)

### Running Locally
Launch development mode from the repository root:

**Windows:**
```shell
.\manager.bat dev
```

**macOS/Linux:**
```shell
./manager.sh dev
```

### Testing & Verification
```shell
# Backend unit tests
mvn -f server/pom.xml test

# Frontend unit tests
npm test --prefix ui -- --run

# Frontend production bundle
npm run build --prefix ui

# Native Android unit tests & debug APK (requires JDK 17+ & Android SDK)
cd android && ./gradlew testDebugUnitTest assembleDebug
```

## Optional Deployments (`deploy/` & `android/`)
See [`deploy/README.md`](deploy/README.md) and [`wiki/scalability-deployment.md`](wiki/scalability-deployment.md) for setup guides covering:
1. **Docker Container** (`deploy/docker/`) — 2-container Nginx+Spring Boot Compose stack or single all-in-one container.
2. **Kubernetes Pod & Cluster** (`deploy/kubernetes/`) — Standalone `Pod` manifest and Kustomize-managed `Deployment` + `Service` + `Ingress` + `PVC`.
3. **Cloud Server / VPS** (`deploy/cloud-server/`) — Ubuntu/Debian `setup-vm.sh`, hardened `systemd` unit, Nginx WebSocket reverse proxy, and `cloud-init.yaml`.
4. **Serverless** (`deploy/serverless/`) — Google Cloud Run, AWS Lambda Web Adapter (`template.yaml`), and Azure Container Apps.
5. **Native Desktop App Executable** (`deploy/native-desktop/`) — Windows NSIS Installer (`.exe`), Portable `.exe`, macOS (`.dmg`/`.zip`), and Linux (`AppImage`/`deb`).
6. **Native Android Mobile App (Kotlin)** (`android/`, [`deploy/mobile-android/`](deploy/mobile-android/README.md)) — Offline-first Kotlin + Jetpack Compose app using Storage Access Framework (`SAF`) and local SQLite WAL.

## Documentation
- [Architecture Overview](wiki/architecture-overview.md)
- [Feature Catalog](wiki/feature-catalog.md)
- [Technical Specification](wiki/technical-specification.md)
- [Scalability & Deployment](wiki/scalability-deployment.md)
- [Application Usage Audit](wiki/application-usage-audit.md)
- [Changelog](wiki/changelog.md)

## Contributing
We welcome contributions from the community! Please read our [Contributing Guidelines](CONTRIBUTING.md) to get started. By participating, you are expected to uphold our [Code of Conduct](CODE_OF_CONDUCT.md).

## Security
For information about our security policies or to report a vulnerability, please see our [Security Policy](SECURITY.md).

## License
This project is licensed under the GPL-3.0 License. See the [LICENSE](LICENSE) file for details.
