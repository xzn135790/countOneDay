package org.example.keycount;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;

public class AppSettingsTest {
    @Test
    public void persistsSelectedDirectory() throws Exception {
        Path settingsFile = Files.createTempFile("key-count-settings", ".properties");
        Path selected = Files.createTempDirectory("key-count-selected");
        AppSettings settings = new AppSettings(settingsFile);

        settings.saveDirectory(selected);

        AppSettings reloaded = new AppSettings(settingsFile);
        assertEquals(selected, reloaded.resolveSaveDirectory());
    }
}
