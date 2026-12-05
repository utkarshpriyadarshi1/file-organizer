# 5. Native Desktop App Executable Deployment

Builds standalone offline desktop executables powered by **Electron** (`ui/src/electron/`) and an embedded **Spring Boot 3.4 / Java 21** backend JAR (`server/target/`).

## Supported Output Artifacts (`dist/`)

| Platform | Target | Artifact | Notes |
| :--- | :--- | :--- | :--- |
| **Windows** | `nsis` | `File Organizer Setup <version>.exe` | Interactive installer with desktop & Start Menu shortcuts |
| **Windows** | `portable` | `File Organizer-Portable-<version>.exe` | Zero-install portable executable; stores DB & reports in `./data/` beside the `.exe` |
| **macOS** | `dmg`, `zip` | `File Organizer-<version>.dmg` | Native macOS application bundle |
| **Linux** | `AppImage`, `deb` | `File Organizer-<version>.AppImage`, `.deb` | Self-contained Linux executable & Debian package |

## Build Commands

### Full Pipeline (Backend JAR + React UI + Help Docs + Electron Executable)
From the repository root:

**Windows:**
```cmd
deploy\native-desktop\package-desktop.bat
```
Or build only the Windows Portable executable:
```cmd
deploy\native-desktop\package-desktop.bat --portable
```

**macOS / Linux:**
```bash
bash deploy/native-desktop/package-desktop.sh --linux
# or --mac
```

### UI-Only Re-package (after `server/target/file-organizer-*.jar` is built)
```bash
npm run package:win --prefix ui
npm run package:portable --prefix ui
npm run package:mac --prefix ui
npm run package:linux --prefix ui
```

## Portable & Bundled JRE Behavior
- **Portable Mode**: When running as a `portable` executable (`PORTABLE_EXECUTABLE_DIR` set by Electron Builder), [`app_on.js`](../../ui/src/electron/app_on.js) automatically configures `APP_DATA_DIR=<exe_dir>/data`, `APP_DB_PATH=<exe_dir>/data/file-organizer.db`, and `APP_WORKSPACE_DIR=<exe_dir>`.
- **Java Runtime Resolution**: `app_on.js` checks in order:
  1. Embedded JRE (`resources/jre/bin/java[.exe]`)
  2. `JAVA_HOME`
  3. System JDK fallback (`C:\Program Files\Java\jdk-21\bin\java.exe` on Windows or `java` on `PATH`)
- **Code Signing (Windows)**: Automated via [`scripts/sign-app.bat`](../../scripts/sign-app.bat) when executing [`scripts/build.js`](../../scripts/build.js).
