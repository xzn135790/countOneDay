package org.example.keycount;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class AppSettings {
    private static final String SAVE_DIR_KEY = "saveDirectory";

    private final Path settingsFile;

    public AppSettings(Path settingsFile) {
        this.settingsFile = settingsFile;
    }

    public static AppSettings defaultSettings() {
        return new AppSettings(Paths.get(System.getProperty("user.home"), ".key-count", "settings.properties"));
    }

    public Path resolveSaveDirectory() {
        Properties properties = loadProperties();
        String configured = properties.getProperty(SAVE_DIR_KEY);
        if (configured != null && configured.trim().length() > 0) {
            return Paths.get(configured);
        }

        Path desktop = Paths.get(System.getProperty("user.home"), "Desktop", "key-count");
        try {
            Files.createDirectories(desktop);
            return desktop;
        } catch (IOException ignored) {
            return Paths.get(System.getProperty("user.home"), "key-count");
        }
    }

    public void saveDirectory(Path directory) throws IOException {
        Path parent = settingsFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Properties properties = loadProperties();
        properties.setProperty(SAVE_DIR_KEY, directory.toAbsolutePath().toString());

        OutputStream output = Files.newOutputStream(settingsFile);
        try {
            properties.store(output, "Key Count settings");
        } finally {
            output.close();
        }
    }

    private Properties loadProperties() {
        Properties properties = new Properties();
        if (!Files.exists(settingsFile)) {
            return properties;
        }

        try {
            InputStream input = Files.newInputStream(settingsFile);
            try {
                properties.load(input);
            } finally {
                input.close();
            }
        } catch (IOException ignored) {
            return new Properties();
        }
        return properties;
    }
}
