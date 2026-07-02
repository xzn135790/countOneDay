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

    public synchronized void incrementCurrentDay(String keyName) {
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
            return new RolloverResult(true, previousDate, Collections.unmodifiableMap(previousCounts));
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
