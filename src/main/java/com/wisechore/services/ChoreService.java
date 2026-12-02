package com.wisechore.services;

import com.wisechore.models.Chore;
import com.wisechore.models.Frequency;
import com.wisechore.repositories.ChoreRepository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * SOLID note (Single Responsibility): this class creates and lists chores.
 * The validation rules live in ChoreValidator.
 * SOLID note (Dependency Inversion): the repository and the validator are
 * passed in through the constructor, so tests can supply fakes.
 */
public class ChoreService {

    private final ChoreRepository repository;
    private final ChoreValidator validator;

    public ChoreService(ChoreRepository repository, ChoreValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    public Chore addChore(String name, Frequency frequency, List<String> roommates, LocalDate firstDueDate) {
        List<String> cleaned = validator.validate(name, frequency, roommates, firstDueDate);
        Chore chore = new Chore(name.trim(), frequency, cleaned, cleaned.get(0), firstDueDate);
        repository.add(chore);
        return chore;
    }

    public List<Chore> listChoresByDueDate() {
        List<Chore> chores = repository.getAll();
        chores.sort(Comparator.comparing(Chore::getNextDueDate));
        return chores;
    }
}