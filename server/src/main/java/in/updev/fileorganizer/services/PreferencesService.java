package in.updev.fileorganizer.services;

import java.io.File;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import in.updev.fileorganizer.config.AppPaths;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PreferencesService {
    private static final Logger logger = LoggerFactory.getLogger(PreferencesService.class);

    private final ObjectMapper objectMapper;
    private final AppPaths appPaths;

    @Data
    public static class AppPreferences {
        private String folderLayoutPattern = "{fileType}/{yearMonth}";
    }

    private AppPreferences preferences = new AppPreferences();

    @PostConstruct
    public void init() {
        loadPreferences();
    }

    public synchronized AppPreferences getPreferences() {
        return preferences;
    }

    public synchronized void savePreferences(AppPreferences newPrefs) {
        if (newPrefs == null)
            return;
        this.preferences = newPrefs;
        File file = appPaths.getPreferencesFilePath().toFile();
        try {
            File dir = file.getParentFile();
            if (dir != null && !dir.exists()) {
                dir.mkdirs();
            }
            objectMapper.writeValue(file, preferences);
            logger.info("Preferences successfully saved to: {}", file.getAbsolutePath());
        } catch (Exception e) {
            logger.error("Failed to save preferences to file: {}", file.getAbsolutePath(), e);
        }
    }

    private void loadPreferences() {
        File file = appPaths.getPreferencesFilePath().toFile();
        try {
            if (file.exists()) {
                this.preferences = objectMapper.readValue(file, AppPreferences.class);
                logger.info("Preferences loaded from: {}", file.getAbsolutePath());
            } else {
                logger.info("No preferences.json found. Using default layout preference: {}",
                        preferences.getFolderLayoutPattern());
                // Save default preference immediately
                savePreferences(this.preferences);
            }
        } catch (Exception e) {
            logger.error("Failed to load preferences from file, resetting to defaults", e);
            this.preferences = new AppPreferences();
        }
    }
}
