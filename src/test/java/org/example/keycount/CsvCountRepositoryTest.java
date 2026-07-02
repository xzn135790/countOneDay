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

    @Test
    public void escapesCommaInKeyNames() throws Exception {
        Path dir = Files.createTempDirectory("key-count-test");
        CsvCountRepository repository = new CsvCountRepository(dir);
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        counts.put("Comma,Key", 3);

        repository.save(LocalDate.of(2026, 7, 2), counts);

        assertEquals(Integer.valueOf(3), repository.load(LocalDate.of(2026, 7, 2)).get("Comma,Key"));
    }
}
