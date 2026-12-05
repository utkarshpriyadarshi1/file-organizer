package in.updev.fileorganizer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Centralized application storage path resolver.
 * Supports desktop defaults (AppData/Local/file-organizer) as well as
 * container, Kubernetes, cloud VM, and serverless overrides via environment variables
 * or Spring properties.
 */
@Component
public class AppPaths {

    private final String dataDir;
    private final String defaultWorkspaceDir;

    public AppPaths(
            @Value("${app.data-dir:${APP_DATA_DIR:}}") String configuredDataDir,
            @Value("${app.workspace-dir:${APP_WORKSPACE_DIR:}}") String configuredWorkspaceDir) {
        String userHome = System.getProperty("user.home", "/tmp");
        this.dataDir = (configuredDataDir != null && !configuredDataDir.trim().isEmpty())
                ? configuredDataDir.trim()
                : Paths.get(userHome, "AppData", "Local", "file-organizer").toString();

        this.defaultWorkspaceDir = (configuredWorkspaceDir != null && !configuredWorkspaceDir.trim().isEmpty())
                ? configuredWorkspaceDir.trim()
                : userHome;
    }

    public String getDataDir() {
        return dataDir;
    }

    public String getDefaultWorkspaceDir() {
        return defaultWorkspaceDir;
    }

    public Path getReportsPath() {
        return Paths.get(dataDir, "reports");
    }

    public String getReportsDir() {
        return getReportsPath().toString();
    }

    public Path getTempPath() {
        return Paths.get(dataDir, "temp");
    }

    public String getTempDir() {
        return getTempPath().toString();
    }

    public Path getLogsPath() {
        return Paths.get(dataDir, "logs");
    }

    public String getLogsDir() {
        return getLogsPath().toString();
    }

    public Path getPreferencesFilePath() {
        return Paths.get(dataDir, "preferences.json");
    }
}
