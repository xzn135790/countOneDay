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
        BufferedWriter writer = Files.newBufferedWriter(fileFor(date), StandardCharsets.UTF_8);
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

    public Path fileFor(LocalDate date) {
        return directory.resolve(date.toString() + ".csv");
    }

    private String escape(String value) {
        return value.replace("%", "%25").replace(",", "%2C");
    }

    private String unescape(String value) {
        return value.replace("%2C", ",").replace("%25", "%");
    }
}
