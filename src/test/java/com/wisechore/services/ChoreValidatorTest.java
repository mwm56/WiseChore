package com.wisechore.services;

import com.wisechore.models.Frequency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChoreValidatorTest {

    private final ChoreValidator validator = new ChoreValidator();
    private final LocalDate dueDate = LocalDate.of(2026, 12, 10);

    @Test
    void validate_acceptsValidInputAndReturnsCleanedRoommates() {
        List<String> result = validator.validate("Dishes", Frequency.WEEKLY,
                List.of(" Alex ", "Sam"), dueDate);
        assertEquals(List.of("Alex", "Sam"), result);
    }

    @Test
    void validate_rejectsEmptyRoommateList() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> validator.validate("Dishes", Frequency.WEEKLY, List.of(" ", ""), dueDate));
        assertEquals("Enter at least one roommate.", e.getMessage());
    }

    @Test
    void validate_rejectsDuplicateRoommateIgnoringCase() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> validator.validate("Dishes", Frequency.WEEKLY, List.of("Alex", "alex"), dueDate));
        assertEquals("Roommate 'alex' is listed twice.", e.getMessage());
    }

    @Test
    void validate_rejectsBlankChoreName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> validator.validate("   ", Frequency.WEEKLY, List.of("Alex"), dueDate));
        assertEquals("Chore name cannot be empty.", e.getMessage());
    }

    @Test
    void validate_rejectsMissingDueDate() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> validator.validate("Dishes", Frequency.WEEKLY, List.of("Alex"), null));
        assertEquals("Please enter a due date.", e.getMessage());
    }

    @Test
    void validate_rejectsMissingFrequency() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> validator.validate("Dishes", null, List.of("Alex"), dueDate));
        assertEquals("Please choose a frequency.", e.getMessage());
    }
}