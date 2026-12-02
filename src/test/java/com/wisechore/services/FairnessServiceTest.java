package com.wisechore.services;

import com.wisechore.models.CompletionLog;
import com.wisechore.repositories.InMemoryChoreRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FairnessServiceTest {

    private final InMemoryChoreRepository repository = new InMemoryChoreRepository();
    private final FairnessService service = new FairnessService(repository);

    private void logCompletion(String roommate, LocalDate date) {
        repository.addCompletionLog(new CompletionLog("c1", "Dishes", roommate, date));
    }

    @Test
    void completionCounts_countsCompletionsPerRoommate() {
        logCompletion("Alex", LocalDate.of(2026, 11, 1));
        logCompletion("Alex", LocalDate.of(2026, 11, 8));
        logCompletion("Sam", LocalDate.of(2026, 11, 9));

        Map<String, Integer> counts = service.completionCounts(null);

        assertEquals(2, counts.get("Alex"));
        assertEquals(1, counts.get("Sam"));
    }

    @Test
    void completionCounts_isEmptyWhenNothingWasCompleted() {
        assertTrue(service.completionCounts(null).isEmpty());
    }

    @Test
    void completionCounts_ignoresCompletionsBeforeTheSinceDate() {
        logCompletion("Alex", LocalDate.of(2026, 10, 1));
        logCompletion("Alex", LocalDate.of(2026, 11, 20));

        Map<String, Integer> counts = service.completionCounts(LocalDate.of(2026, 11, 1));

        assertEquals(1, counts.get("Alex"));
    }

    @Test
    void fairnessPercentages_splitsSharesByCompletions() {
        logCompletion("Alex", LocalDate.of(2026, 11, 1));
        logCompletion("Alex", LocalDate.of(2026, 11, 8));
        logCompletion("Alex", LocalDate.of(2026, 11, 15));
        logCompletion("Sam", LocalDate.of(2026, 11, 9));

        Map<String, Double> percentages = service.fairnessPercentages();

        assertEquals(75.0, percentages.get("Alex"));
        assertEquals(25.0, percentages.get("Sam"));
    }
}