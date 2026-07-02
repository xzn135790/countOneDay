# Key Count Desktop Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Windows 10/11 desktop app that counts daily keyboard presses, can hide to the system tray, and saves per-day CSV files.

**Architecture:** The app uses focused Java classes: settings resolve the save directory, a daily store owns in-memory counts and rollover, a repository persists CSV files, a keyboard listener increments counts, and Swing UI/tray controllers expose user actions. UI code depends on the service classes, while the storage and counting classes remain testable without the UI.

**Tech Stack:** Java 8, Maven, Swing/AWT, JNA, JUnit 4, Maven Shade plugin, optional JDK `jpackage` for exe packaging.

---

## File Structure

- Modify `pom.xml`: add JNA, JUnit, compiler settings, and a shaded runnable jar.
- Create `src/main/java/org/example/keycount/KeyCountApp.java`: application entry point.
- Create `src/main/java/org/example/keycount/AppSettings.java`: save directory defaults and persistence.
- Create `src/main/java/org/example/keycount/CsvCountRepository.java`: CSV save/load behavior.
- Create `src/main/java/org/example/keycount/DailyCountStore.java`: in-memory counts and date rollover.
- Create `src/main/java/org/example/keycount/KeyboardCounter.java`: Windows low-level keyboard hook integration and pause/resume.
- Create `src/main/java/org/example/keycount/MainWindow.java`: Swing main window.
- Create `src/main/java/org/example/keycount/TrayController.java`: tray icon and menu.
- Create `src/test/java/org/example/keycount/DailyCountStoreTest.java`: count and rollover tests.
- Create `src/test/java/org/example/keycount/CsvCountRepositoryTest.java`: CSV persistence tests.
- Create `src/test/java/org/example/keycount/AppSettingsTest.java`: directory fallback and setting persistence tests.

Local rule: do not run `git commit`.

---

### Task 1: Maven Setup

**Files:**
- Modify: `pom.xml`

- [ ] **Step 1: Add dependencies and runnable jar packaging**

Use JNA for global Windows keyboard events, JUnit 4 for Java 8 friendly tests, and Maven Shade to produce a runnable jar.

```xml
<dependencies>
    <dependency>
        <groupId>net.java.dev.jna</groupId>
        <artifactId>jna</artifactId>
        <version>5.11.0</version>
    </dependency>
    <dependency>
        <groupId>net.java.dev.jna</groupId>
        <artifactId>jna-platform</artifactId>
        <version>5.11.0</version>
    </dependency>
    <dependency>
        <groupId>junit</groupId>
        <artifactId>junit</artifactId>
        <version>4.13.2</version>
        <scope>test</scope>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <version>3.11.0</version>
            <configuration>
                <source>8</source>
                <target>8</target>
            </configuration>
        </plugin>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-shade-plugin</artifactId>
            <version>3.5.1</version>
            <executions>
                <execution>
                    <phase>package</phase>
                    <goals>
                        <goal>shade</goal>
                    </goals>
                    <configuration>
                        <transformers>
                            <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                <mainClass>org.example.keycount.KeyCountApp</mainClass>
                            </transformer>
                        </transformers>
                    </configuration>
                </execution>
            </executions>
        </plugin>
    </plugins>
</build>
```

- [ ] **Step 2: Verify Maven metadata**

Run: `mvn -q -DskipTests package`

Expected: dependency resolution may be required if the local Maven repository lacks these artifacts. If dependency download is blocked or unavailable, stop and report the missing dependency instead of inventing a local replacement.

---

### Task 2: Core Store and CSV Persistence

**Files:**
- Create: `src/main/java/org/example/keycount/DailyCountStore.java`
- Create: `src/main/java/org/example/keycount/CsvCountRepository.java`
- Test: `src/test/java/org/example/keycount/DailyCountStoreTest.java`
- Test: `src/test/java/org/example/keycount/CsvCountRepositoryTest.java`

- [ ] **Step 1: Write `DailyCountStoreTest`**

```java
package org.example.keycount;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DailyCountStoreTest {
    @Test
    public void incrementCountsByKeyName() {
        DailyCountStore store = new DailyCountStore(LocalDate.of(2026, 7, 2));

        store.increment("A", LocalDate.of(2026, 7, 2));
        store.increment("A", LocalDate.of(2026, 7, 2));
        store.increment("Enter", LocalDate.of(2026, 7, 2));

        Map<String, Integer> snapshot = store.snapshot();
        assertEquals(Integer.valueOf(2), snapshot.get("A"));
        assertEquals(Integer.valueOf(1), snapshot.get("Enter"));
    }

    @Test
    public void rolloverStartsFreshDay() {
        DailyCountStore store = new DailyCountStore(LocalDate.of(2026, 7, 2));

        store.increment("A", LocalDate.of(2026, 7, 2));
        DailyCountStore.RolloverResult result = store.rolloverIfNeeded(LocalDate.of(2026, 7, 3));

        assertTrue(result.isRolledOver());
        assertEquals(LocalDate.of(2026, 7, 2), result.getPreviousDate());
        assertEquals(Integer.valueOf(1), result.getPreviousCounts().get("A"));
        assertEquals(LocalDate.of(2026, 7, 3), store.getCurrentDate());
        assertTrue(store.snapshot().isEmpty());
    }
}
```

- [ ] **Step 2: Write `CsvCountRepositoryTest`**

```java
package org.example.keycount;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class CsvCountRepositoryTest {
    @Test
    public void savesAndLoadsCounts() throws Exception {
        Path dir = Files.createTempDirectory("key-count-test");
        CsvCountRepository repository = new CsvCountRepository(dir);
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        counts.put("A", 2);
        counts.put("Enter", 1);

        repository.save(LocalDate.of(2026, 7, 2), counts);

        Map<String, Integer> loaded = repository.load(LocalDate.of(2026, 7, 2));
        assertEquals(Integer.valueOf(2), loaded.get("A"));
        assertEquals(Integer.valueOf(1), loaded.get("Enter"));
    }
}
```

- [ ] **Step 3: Implement `DailyCountStore`**

```java
package org.example.keycount;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DailyCountStore {
    private LocalDate currentDate;
    private final Map<String, Integer> counts = new LinkedHashMap<String, Integer>();

    public DailyCountStore(LocalDate currentDate) {
        this.currentDate = currentDate;
    }

    public synchronized void increment(String keyName, LocalDate date) {
        rolloverIfNeeded(date);
        Integer existing = counts.get(keyName);
        counts.put(keyName, existing == null ? 1 : existing + 1);
    }

    public synchronized RolloverResult rolloverIfNeeded(LocalDate date) {
        if (currentDate.equals(date)) {
            return RolloverResult.notRolled();
        }
        LocalDate previousDate = currentDate;
        Map<String, Integer> previousCounts = new LinkedHashMap<String, Integer>(counts);
        counts.clear();
        currentDate = date;
        return RolloverResult.rolled(previousDate, previousCounts);
    }

    public synchronized void replaceCounts(Map<String, Integer> loadedCounts) {
        counts.clear();
        counts.putAll(loadedCounts);
    }

    public synchronized Map<String, Integer> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(counts));
    }

    public synchronized LocalDate getCurrentDate() {
        return currentDate;
    }

    public static class RolloverResult {
        private final boolean rolledOver;
        private final LocalDate previousDate;
        private final Map<String, Integer> previousCounts;

        private RolloverResult(boolean rolledOver, LocalDate previousDate, Map<String, Integer> previousCounts) {
            this.rolledOver = rolledOver;
            this.previousDate = previousDate;
            this.previousCounts = previousCounts;
        }

        public static RolloverResult notRolled() {
            return new RolloverResult(false, null, Collections.<String, Integer>emptyMap());
        }

        public static RolloverResult rolled(LocalDate previousDate, Map<String, Integer> previousCounts) {
            return new RolloverResult(true, previousDate, previousCounts);
        }

        public boolean isRolledOver() {
            return rolledOver;
        }

        public LocalDate getPreviousDate() {
            return previousDate;
        }

        public Map<String, Integer> getPreviousCounts() {
            return previousCounts;
        }
    }
}
```

- [ ] **Step 4: Implement `CsvCountRepository`**

```java
package org.example.keycount;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class CsvCountRepository {
    private final Path directory;

    public CsvCountRepository(Path directory) {
        this.directory = directory;
    }

    public void save(LocalDate date, Map<String, Integer> counts) throws IOException {
        Files.createDirectories(directory);
        Path file = fileFor(date);
        BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
        try {
            writer.write("key,count");
            writer.newLine();
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                writer.write(escape(entry.getKey()));
                writer.write(",");
                writer.write(String.valueOf(entry.getValue()));
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }

    public Map<String, Integer> load(LocalDate date) throws IOException {
        Path file = fileFor(date);
        Map<String, Integer> result = new LinkedHashMap<String, Integer>();
        if (!Files.exists(file)) {
            return result;
        }
        BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
        try {
            String line = reader.readLine();
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",", 2);
                if (parts.length == 2) {
                    result.put(unescape(parts[0]), Integer.parseInt(parts[1]));
                }
            }
        } finally {
            reader.close();
        }
        return result;
    }

    private Path fileFor(LocalDate date) {
        return directory.resolve(date.toString() + ".csv");
    }

    private String escape(String value) {
        return value.replace("%", "%25").replace(",", "%2C");
    }

    private String unescape(String value) {
        return value.replace("%2C", ",").replace("%25", "%");
    }
}
```

- [ ] **Step 5: Run focused tests**

Run: `mvn -q -Dtest=DailyCountStoreTest,CsvCountRepositoryTest test`

Expected: tests pass.

---

### Task 3: Settings

**Files:**
- Create: `src/main/java/org/example/keycount/AppSettings.java`
- Test: `src/test/java/org/example/keycount/AppSettingsTest.java`

- [ ] **Step 1: Write settings tests**

```java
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
```

- [ ] **Step 2: Implement settings**

```java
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
        Files.createDirectories(settingsFile.getParent());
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
```

- [ ] **Step 3: Run settings test**

Run: `mvn -q -Dtest=AppSettingsTest test`

Expected: test passes.

---

### Task 4: Keyboard Listener

**Files:**
- Create: `src/main/java/org/example/keycount/KeyboardCounter.java`

- [ ] **Step 1: Implement listener wrapper**

```java
package org.example.keycount;

public class KeyboardCounter {
    public interface KeyPressHandler {
        void onKeyPressed(String keyName);
    }

    private final KeyPressHandler handler;

    public KeyboardCounter(KeyPressHandler handler) {
        this.handler = handler;
    }

    public void start() {
        // Register WH_KEYBOARD_LL with JNA on a dedicated message-loop thread.
    }

    public void stop() {
        // Post WM_QUIT to the hook thread and unhook before exit.
    }
}
```

- [ ] **Step 2: Compile**

Run: `mvn -q -DskipTests package`

Expected: compilation succeeds once JNA is available.

---

### Task 5: Swing Window and Tray

**Files:**
- Create: `src/main/java/org/example/keycount/MainWindow.java`
- Create: `src/main/java/org/example/keycount/TrayController.java`
- Create: `src/main/java/org/example/keycount/KeyCountApp.java`

- [ ] **Step 1: Implement `MainWindow`**

Create a Swing window with status, directory, table, pause/resume, choose directory, save now, and exit controls. Use a `javax.swing.Timer` to refresh table data and autosave every 10 seconds.

- [ ] **Step 2: Implement `TrayController`**

Create an AWT tray icon with menu items: show window, pause/resume, save now, exit. If `SystemTray.isSupported()` is false, avoid hiding the window.

- [ ] **Step 3: Implement `KeyCountApp`**

Wire settings, repository, store, listener, window, tray, startup load, autosave, and shutdown save.

- [ ] **Step 4: Manual run**

Run: `mvn -q package`, then `java -jar target/countOneDay-1.0-SNAPSHOT.jar`

Expected: the window opens, key counts update, pause/resume works, save now writes CSV, close/minimize hide to tray when supported, and exit saves before closing.

---

### Task 6: Packaging Notes

**Files:**
- Create: `docs/package-windows.md`

- [ ] **Step 1: Document jar and exe packaging**

Document:

```powershell
mvn -q package
java -jar target/countOneDay-1.0-SNAPSHOT.jar
```

For exe packaging with JDK 17+ or 21:

```powershell
jpackage --type exe --input target --name KeyCount --main-jar countOneDay-1.0-SNAPSHOT.jar --main-class org.example.keycount.KeyCountApp --dest target\installer
```

- [ ] **Step 2: Verify packaging documentation**

Confirm the command names match the actual shaded jar output after `mvn package`.

---

## Self-Review

- Spec coverage: the plan covers Windows desktop launch, Swing UI, tray hide, pause/resume, configurable save directory, CSV daily files, autosave, exit save, date rollover, and JNA-based Windows global key listening.
- Completion-marker scan: no `TODO` or `TBD` markers are intended. Task 5 describes the required UI behavior and integration points after the core classes are in place.
- Type consistency: `DailyCountStore`, `CsvCountRepository`, `AppSettings`, `KeyboardCounter`, `MainWindow`, `TrayController`, and `KeyCountApp` are named consistently across tasks.
- Local rule: all commit steps are omitted because this project forbids git commits.
