package org.example.keycount;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

public class KeyCountService {
    private final DailyCountStore store;
    private CsvCountRepository repository;
    private Path saveDirectory;
    private String lastError;

    public KeyCountService(DailyCountStore store, Path saveDirectory) {
        this.store = store;
        setSaveDirectory(saveDirectory);
    }

    public synchronized void loadToday() {
        try {
            store.replaceCounts(repository.load(store.getCurrentDate()));
            lastError = null;
        } catch (IOException e) {
            lastError = "读取今日统计失败: " + e.getMessage();
        }
    }

    public synchronized void recordKey(String keyName) {
        LocalDate today = LocalDate.now();
        DailyCountStore.RolloverResult rollover = store.rolloverIfNeeded(today);
        if (rollover.isRolledOver()) {
            save(rollover.getPreviousDate(), rollover.getPreviousCounts());
        }
        store.incrementCurrentDay(keyName);
    }

    public synchronized boolean saveNow() {
        return save(store.getCurrentDate(), store.snapshot());
    }

    public synchronized void setSaveDirectory(Path saveDirectory) {
        this.saveDirectory = saveDirectory;
        this.repository = new CsvCountRepository(saveDirectory);
    }

    public synchronized Path getSaveDirectory() {
        return saveDirectory;
    }

    public synchronized Map<String, Integer> snapshot() {
        return store.snapshot();
    }

    public synchronized LocalDate getCurrentDate() {
        return store.getCurrentDate();
    }

    public synchronized String getLastError() {
        return lastError;
    }

    private boolean save(LocalDate date, Map<String, Integer> counts) {
        try {
            repository.save(date, counts);
            lastError = null;
            return true;
        } catch (IOException e) {
            lastError = "保存失败: " + e.getMessage();
            return false;
        }
    }
}
