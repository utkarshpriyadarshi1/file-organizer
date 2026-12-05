package in.updev.fileorganizer.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppPathsTest {

    @Test
    void usesDesktopDefaultsWhenUnconfigured() {
        String userHome = System.getProperty("user.home", "/tmp");
        AppPaths appPaths = new AppPaths("", "");

        assertEquals(Paths.get(userHome, "AppData", "Local", "file-organizer").toString(), appPaths.getDataDir());
        assertEquals(userHome, appPaths.getDefaultWorkspaceDir());
        assertEquals(Paths.get(userHome, "AppData", "Local", "file-organizer", "reports"), appPaths.getReportsPath());
        assertEquals(Paths.get(userHome, "AppData", "Local", "file-organizer", "temp"), appPaths.getTempPath());
        assertEquals(Paths.get(userHome, "AppData", "Local", "file-organizer", "logs"), appPaths.getLogsPath());
    }

    @Test
    void respectsConfiguredContainerAndCloudOverrides() {
        AppPaths appPaths = new AppPaths(" /data ", " /workspace ");

        assertEquals("/data", appPaths.getDataDir());
        assertEquals("/workspace", appPaths.getDefaultWorkspaceDir());
        assertEquals(Paths.get("/data", "reports"), appPaths.getReportsPath());
        assertEquals(Paths.get("/data", "temp"), appPaths.getTempPath());
        assertEquals(Paths.get("/data", "logs"), appPaths.getLogsPath());
        assertEquals(Paths.get("/data", "preferences.json"), appPaths.getPreferencesFilePath());
    }
}
