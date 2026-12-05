# Feature Catalog - File Organizer

## 1. Automatic File Organizer

The Automatic File Organizer categorizes loose files in a source directory and moves them into a structured catalog in the destination directory.

- **Dynamic Segment-Based Routing**: Files are organized using customizable patterns containing placeholders:
  - `{fileType}`: File MIME class (e.g. `image/png`, `application/pdf`).
  - `{extension}`: Suffix class (e.g. `png`, `pdf`).
  - `{year}`, `{month}`, `{day}`: Last modified timestamps.
  - `{yearMonth}`: Convenient grouping `YYYY-MM`.
- **Integrity Enforcement & Safety**: Files are moved using atomic copy-verify-delete methods or same-filesystem atomic renames.
- **Reversal History**: The database registers every moved path, enabling a polymorphic **Undo** tool to revert changes.

---

## 2. Duplicate Cleaner

Detects duplicate items on disk to clean up storage—available both as a standalone workflow in `Duplicates.jsx` and integrated with Organizer scans.

- **Parallel Scanning**: Walks the tree in a single pass (`FileUtils.getAllRegularFileEntries`) to group files by size first while bypassing 0-byte files.
- **Fast Fingerprinting**: Calculates checksums in parallel only on size-matched candidates, with **Keep Oldest**, **Keep Latest**, skip/target folder filters, and paginated result review.

---

## 3. Workspace Explorer & Disk Analyzer

An interactive tree browser and storage visualizer embedded in the control center UI.

- **Physical Mode**: Directly explores files and directories as they exist on disk using native Electron dialogs or the REST directory browser.
- **Virtual Preview**: Virtually structures folder paths under layout rule segments before executing actions, allowing immediate visual configuration of presets.
- **Metadata Indexing**: Extracts EXIF and ID3 attributes and enables multi-criteria search.

---

## 4. Welcome & Onboarding (`Welcome.jsx` & `WelcomeController.java`)

Provides dedicated welcome pages for both web/desktop UI users and direct backend visitors.

- **Frontend Onboarding**: Shows system connectivity, allows setting the default workspace folder inline, links to workflow cards, and persists startup visibility preferences.
- **Backend Welcome & Help Discovery**: Serves the bundled SPA or a standalone HTML diagnostic welcome page at `/` and `/welcome`, JSON endpoint discovery at `/api/welcome`, and offline Markdown guides at `/api/help/guides` for container/cloud deployments.

---

## 5. Application Health Matrix & Diagnostics (`HealthDashboard.jsx`)

Real-time observability dashboard backed by `GET /api/telemetry/health-matrix` and `GET /api/telemetry/report`.

- **Subsystem Matrix**: Monitors **SQLite Persistence Engine** (connectivity, query latency, WAL mode), **Serialized Write Queue** (consumer liveness, queue depth), **In-Memory Metadata Cache**, **Background Task Pool**, **WebSocket Progress Stream**, and **JVM & Disk Resource Guard**.
- **Resource & Telemetry Gauges**: Live JVM heap usage, workspace/data free disk space, task success rate, indexed file count, 5-second auto-refresh toggle, and diagnostic JSON export.

---

## 6. Plans & Pricing Tiers (`Pricing.jsx` & `PricingController.java`)

Configurable four-tier capability matrix stored in SQLite (`pricing_tier`, `pricing_billing_cycle`):

- **Freemium** (\$0/mo): Core local organization, basic duplicate detection, up to 5,000 files/scan, 1 worker, Desktop.
- **Basic** (\$9/mo): Up to 50,000 files/scan, 2 concurrent workers, incremental backups/sync, custom layouts, Desktop & Docker.
- **Pro** (\$24/mo, recommended): Up to 500,000 files/scan, 4 concurrent workers, parallel hashing, Health Matrix, Desktop, Docker & Cloud VM.
- **Max** (\$59/mo): Unlimited files/scan, up to 8 workers, full reversal audit & encrypted locker, Kubernetes Pod & Serverless support.
