# Technical Specification - File Organizer

## 1. System Architecture

The application is a **100% standalone offline cross-platform application** supporting desktop execution (Windows/macOS/Linux via Electron + JVM), native Android mobile execution (`android/` via Kotlin + Jetpack Compose + SQLite WAL), and optional remote browser/container hosting behind Spring Boot or Nginx:

```mermaid
graph TD
    A[Electron Main Process / Browser Client] -->|Spawns in Desktop Mode| B[Spring Boot Backend JVM]
    A -->|Renders UI| C[React + Ant Design + Tailwind SPA]
    C -->|apiClient REST /api/*| B
    C -->|WebSockets /ws/progress| B
    C -->|Electron IPC Dialogs & Help| A
```

- **Frontend Client**: React 19 SPA built with Vite, Ant Design 6, and Tailwind CSS (`ui/src/`). Uses [`apiClient.js`](../ui/src/services/apiClient.js) to automatically resolve same-origin `/api` and `ws(s)://` endpoints when hosted in Docker, Kubernetes, Cloud VMs, or Serverless, while keeping `http://localhost:8080` for Electron/dev mode.
- **Backend Service**: Spring Boot 3.4.3 application powered by Java 21, binding dynamically to `${PORT:8080}`.
- **Database Engine**: SQLite local relational database configured via `${SPRING_DATASOURCE_URL}` / `${APP_DB_PATH:file-organizer.db}` with Write-Ahead Logging (`WAL`) mode and performance PRAGMAs (`cache_size = -64000`, `synchronous = NORMAL`, `temp_store = MEMORY`, `mmap_size = 268435456`, `busy_timeout = 10000`).

---

## 2. Concurrency & Batched Write Queueing

To prevent SQLite database lock collisions (`SQLITE_BUSY`) during rapid concurrent writes, all database modification queries are routed through [`SqliteWriteQueueService`](../server/src/main/java/in/updev/fileorganizer/services/SqliteWriteQueueService.java):

- A single dedicated `sqlite-write-consumer` thread drains up to 100 queued write operations per batch from a `LinkedBlockingQueue` and commits them inside a single transaction.
- If a batch fails, each queued operation is automatically retried in an isolated transaction so valid records still commit cleanly.
- Queue depth and consumer thread health are surfaced live via `/api/telemetry/health-matrix`.

---

## 3. Configurable Storage & Caching (`AppPaths`)

- **Portable Directory Resolution (`AppPaths.java`)**:
  - `APP_DATA_DIR` (property `app.data-dir`): Defaults to `%USERPROFILE%/AppData/Local/file-organizer` on desktop, `/data` in Docker/Kubernetes, `/var/lib/file-organizer/data` on Cloud VMs, `<exe_dir>/data` in Electron Portable mode, and `/tmp/file-organizer` in Serverless containers.
  - `APP_WORKSPACE_DIR` (property `app.workspace-dir`): Defaults to `user.home` or container mount `/workspace`.
- **Subdirectories under `dataDir`**:
  - `reports/`: Diagnostic JSON details of completed scans and operations.
  - `temp/`: Temporary directory for decryption previews.
  - `logs/`: Logback trace files.
  - `preferences.json`: User layout preference rules.
- **Bounded In-Memory Caching**: [`RedisCacheService`](../server/src/main/java/in/updev/fileorganizer/services/RedisCacheService.java) maintains `ConcurrentHashMap` caches capped at `50,000` file metadata entries to protect JVM heap stability.
