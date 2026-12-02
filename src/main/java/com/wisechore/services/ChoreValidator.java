package com.wisechore.services;

import com.wisechore.models.Frequency;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * SOLID note (Single Responsibility): this class owns the rules for what
 * counts as a valid new chore. It does not save, list, rotate, or print
 * anything.
 */
public class ChoreValidator {

    public List<String> validate(String name, Frequency frequency, List<String> roommates, LocalDate firstDueDate) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Chore name cannot be empty.");
        }
        if (name.contains("|")) {
            throw new IllegalArgumentException("Chore name cannot contain the '|' character.");
        }
        if (frequency == null) {
            throw new IllegalArgumentException("Please choose a frequency.");
        }
        if (firstDueDate == null) {
            throw new IllegalArgumentException("Please enter a due date.");
        }

        List<String> cleaned = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String r : roommates) {
            String trimmed = r.trim();
            if (trimmed.isEmpty()) continue;
            if (trimmed.contains("|")) {
                throw new IllegalArgumentException("Roommate names cannot contain the '|' character.");
            }
            if (!seen.add(trimmed.toLowerCase())) {
                throw new IllegalArgumentException("Roommate '" + trimmed + "' is listed twice.");
            }
            cleaned.add(trimmed);
        }
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Enter at least one roommate.");
        }
        return cleaned;
    }
}