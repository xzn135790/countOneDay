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
