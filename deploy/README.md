# Optional Deployments Guide

File Organizer is a **100% standalone, offline-first cross-platform application** across Desktop (Windows, macOS, Linux) and Android (native Kotlin + Jetpack Compose). In addition, the `deploy/` directory provides **six optional packaging and deployment targets** powered by environment-configurable paths (`APP_DATA_DIR`, `APP_WORKSPACE_DIR`, `APP_DB_PATH`, `PORT`, `APP_MAINTENANCE_ENABLED`), automatic same-origin API/WebSocket resolution in the React UI, Electron NSIS/Portable/macOS/Linux native packaging, and Gradle Android APK builds.

---

## Environment Variables Reference

| Variable | Default (Desktop) | Container / Cloud Recommended | Purpose |
| :--- | :--- | :--- | :--- |
| `PORT` | `8080` | `8080` (or platform-injected `$PORT`) | HTTP & WebSocket server port |
| `APP_DATA_DIR` | `~/AppData/Local/file-organizer` | `/data` (or `/tmp/file-organizer` in serverless) | Reports, temp decryption, logs, `preferences.json` |
| `APP_WORKSPACE_DIR` | `~` (`user.home`) | `/workspace` (or `/tmp/workspace`) | Default browsable workspace root |
| `APP_DB_PATH` | `file-organizer.db` | `/data/file-organizer.db` | SQLite database file path |
| `SPRING_DATASOURCE_URL` | `jdbc:sqlite:${APP_DB_PATH}?journal_mode=WAL&busy_timeout=5000` | Override for custom JDBC flags | Full JDBC datasource URL |
| `APP_MAINTENANCE_ENABLED` | `true` | `true` (`false` in serverless) | Enables/disables 24h cleanup scheduler |

---

## 1. Docker Container (`deploy/docker/`)

### Option A: 2-Container Stack (Nginx Frontend + Spring Boot Backend)
```bash
docker compose -f deploy/docker/docker-compose.yml up -d --build
```
- UI & reverse proxy: `http://localhost:3000`
- Backend API directly: `http://localhost:8080`
- Persistent data volume: `file_organizer_data` mounted at `/data`
- Workspace mount: `${WORKSPACE_DIR:-./workspace}` mounted at `/workspace`

### Option B: Single All-in-One Container
```bash
docker compose -f deploy/docker/docker-compose.yml --profile all-in-one up -d --build
```
Or build & run directly:
```bash
docker build -f deploy/docker/Dockerfile -t file-organizer:latest .
docker run -d --name file-organizer -p 8080:8080 \
  -v file_organizer_data:/data \
  -v /path/to/your/files:/workspace \
  file-organizer:latest
```

---

## 2. Kubernetes Pod (`deploy/kubernetes/`)

First build or push `file-organizer:latest` from `deploy/docker/Dockerfile`.

### Standalone Pod Deployment
```bash
kubectl apply -f deploy/kubernetes/namespace.yaml
kubectl apply -f deploy/kubernetes/configmap.yaml
kubectl apply -f deploy/kubernetes/pvc.yaml
kubectl apply -f deploy/kubernetes/pod.yaml
kubectl apply -f deploy/kubernetes/service.yaml
```
Port-forward to access locally:
```bash
kubectl -n file-organizer port-forward pod/file-organizer-pod 8080:8080
```

### Production Managed Deployment + Ingress (Kustomize)
```bash
kubectl apply -k deploy/kubernetes/
```
> **Note on SQLite Concurrency:** `deployment.yaml` uses `replicas: 1` with `strategy: type: Recreate` so only one pod mounts the ReadWriteOnce `/data` PVC at a time.

---

## 3. Cloud Server / VM (`deploy/cloud-server/`)

Supports AWS EC2, GCP Compute Engine, Azure VM, DigitalOcean Droplets, or any Ubuntu/Debian VPS.

1. Run the automated setup script on your VM:
   ```bash
   sudo bash deploy/cloud-server/setup-vm.sh
   ```
2. This installs Java 21, builds the React + Spring Boot bundle, configures `/etc/file-organizer/env`, enables the hardened `file-organizer.service` systemd daemon, and exposes the app + WebSockets via Nginx on port 80.
3. For fresh cloud VMs, pass `deploy/cloud-server/cloud-init.yaml` as user-data during instance provisioning.

---

## 4. Serverless (`deploy/serverless/`)

Provides scale-to-zero serverless container configurations using `/tmp/file-organizer` ephemeral storage (or EFS/Azure Files if persistence is attached) and `APP_MAINTENANCE_ENABLED=false`.

- **Google Cloud Run (`cloudrun.yaml`)**:
  ```bash
  docker build -f deploy/serverless/Dockerfile.serverless --target cloudrun -t gcr.io/<PROJECT_ID>/file-organizer-serverless:latest .
  docker push gcr.io/<PROJECT_ID>/file-organizer-serverless:latest
  gcloud run services replace deploy/serverless/cloudrun.yaml --region us-central1
  ```
- **AWS Lambda + Lambda Web Adapter (`template.yaml`)**:
  ```bash
  sam build -t deploy/serverless/template.yaml
  sam deploy --guided
  ```
- **Azure Container Apps (`azure-container-app.yaml`)**:
  ```bash
  docker build -f deploy/serverless/Dockerfile.serverless --target cloudrun -t <REGISTRY>.azurecr.io/file-organizer-serverless:latest .
  docker push <REGISTRY>.azurecr.io/file-organizer-serverless:latest
  az containerapp create --resource-group rg-file-organizer --yaml deploy/serverless/azure-container-app.yaml
  ```

---

## 5. Native Desktop App Executable (`deploy/native-desktop/`)

Packages the full Electron desktop shell, React UI, offline help guides, and Spring Boot backend JAR into standalone native executables (`dist/`).

- **Windows Installer & Portable `.exe`**:
  ```cmd
  deploy\native-desktop\package-desktop.bat
  ```
  Or portable `.exe` only:
  ```cmd
  deploy\native-desktop\package-desktop.bat --portable
  ```
- **macOS (`.dmg` / `.zip`) & Linux (`AppImage` / `.deb`)**:
  ```bash
  bash deploy/native-desktop/package-desktop.sh --mac
  bash deploy/native-desktop/package-desktop.sh --linux
  ```
- **UI-only Electron Repackage Scripts**: `npm run package:win --prefix ui`, `npm run package:portable --prefix ui`, `npm run package:mac --prefix ui`, `npm run package:linux --prefix ui`. See [`deploy/native-desktop/README.md`](native-desktop/README.md) for portable data folder behavior and JRE resolution.

---

## 6. Native Android App (Kotlin — `android/` & `deploy/mobile-android/`)

Standalone, offline-first Android application written in **Kotlin + Jetpack Compose (Material 3)** with local SQLite (`WAL`) and Android Storage Access Framework (`SAF`) folder organization & SHA-256 duplicate cleanup.

- **Windows:** `deploy\mobile-android\build-apk.bat`
- **macOS / Linux:** `bash deploy/mobile-android/build-apk.sh`
- **Direct Gradle:** `cd android && ./gradlew testDebugUnitTest assembleDebug`

See [`deploy/mobile-android/README.md`](mobile-android/README.md) for details.

---

## Built-In Diagnostics & Discovery Endpoints
- Welcome HTML / Web UI: `GET /` & `GET /welcome`
- Service Discovery JSON: `GET /api/welcome`
- Fast Probe Heartbeat: `GET /api/telemetry/heartbeat`
- Deep Health Matrix: `GET /api/telemetry/health-matrix`
- Pricing Tiers Catalog: `GET /api/pricing/tiers`
