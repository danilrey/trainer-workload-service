package com.author.trainerworkloadservice.domain.validation;

import com.author.trainerworkloadservice.domain.exception.ValidationException;
import com.author.trainerworkloadservice.domain.model.ActionType;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorkloadValidatorTest {
    private static final String USERNAME = "John.Doe";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String BLANK = "   ";
    private static final int VALID_YEAR = 2026;
    private static final int INVALID_YEAR_LOW = 1899;
    private static final int INVALID_YEAR_HIGH = 10000;
    private static final int VALID_MONTH = 6;
    private static final int INVALID_MONTH_LOW = 0;
    private static final int INVALID_MONTH_HIGH = 13;
    private static final int VALID_DURATION = 60;
    private static final int ZERO_DURATION = 0;
    private static final int NEGATIVE_DURATION = -15;
    private static final LocalDate TRAINING_DATE = LocalDate.of(2026, 6, 15);

    @Test
    void acceptsValidActionUsernameAndYearMonth() {
        WorkloadAction action = new WorkloadAction(
                USERNAME, FIRST_NAME, LAST_NAME, true, TRAINING_DATE, VALID_DURATION, ActionType.ADD
        );

        assertDoesNotThrow(() -> WorkloadValidator.validateAction(action));
        assertDoesNotThrow(() -> WorkloadValidator.validateUsername(USERNAME));
        assertDoesNotThrow(() -> WorkloadValidator.validateTrainerName(FIRST_NAME, LAST_NAME));
        assertDoesNotThrow(() -> WorkloadValidator.validateYearAndMonth(VALID_YEAR, VALID_MONTH));
    }

    @Test
    void rejectsInvalidActionFields() {
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(null));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(BLANK, FIRST_NAME, LAST_NAME, true, TRAINING_DATE, VALID_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, BLANK, LAST_NAME, true, TRAINING_DATE, VALID_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, FIRST_NAME, BLANK, true, TRAINING_DATE, VALID_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, FIRST_NAME, LAST_NAME, true, null, VALID_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, FIRST_NAME, LAST_NAME, true, TRAINING_DATE, ZERO_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, FIRST_NAME, LAST_NAME, true, TRAINING_DATE, NEGATIVE_DURATION, ActionType.ADD)));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateAction(
                new WorkloadAction(USERNAME, FIRST_NAME, LAST_NAME, true, TRAINING_DATE, VALID_DURATION, null)));
    }

    @Test
    void rejectsInvalidYearAndMonth() {
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateUsername(BLANK));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateTrainerName(BLANK, LAST_NAME));
        assertThrows(ValidationException.class, () -> WorkloadValidator.validateTrainerName(FIRST_NAME, BLANK));
        assertThrows(ValidationException.class,
                () -> WorkloadValidator.validateYearAndMonth(INVALID_YEAR_LOW, VALID_MONTH));
        assertThrows(ValidationException.class,
                () -> WorkloadValidator.validateYearAndMonth(INVALID_YEAR_HIGH, VALID_MONTH));
        assertThrows(ValidationException.class,
                () -> WorkloadValidator.validateYearAndMonth(VALID_YEAR, INVALID_MONTH_LOW));
        assertThrows(ValidationException.class,
                () -> WorkloadValidator.validateYearAndMonth(VALID_YEAR, INVALID_MONTH_HIGH));
    }
}
