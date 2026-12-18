package com.author.trainerworkloadservice.domain.validation;

import com.author.trainerworkloadservice.domain.exception.ValidationException;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;

public final class WorkloadValidator {
    public static final int MIN_MONTH = 1;
    public static final int MAX_MONTH = 12;
    public static final int MIN_YEAR = 1900;
    public static final int MAX_YEAR = 9999;
    private static final int MIN_TRAINING_DURATION = 0;

    private static final String ACTION_REQUIRED = "Workload action cannot be null";
    private static final String TRAINER_USERNAME_REQUIRED = "Trainer username is required";
    private static final String TRAINER_FIRST_NAME_REQUIRED = "Trainer first name is required";
    private static final String TRAINER_LAST_NAME_REQUIRED = "Trainer last name is required";
    private static final String TRAINING_DATE_REQUIRED = "Training date is required";
    private static final String TRAINING_DURATION_POSITIVE = "Training duration must be a positive number";
    private static final String ACTION_TYPE_REQUIRED = "Action type is required";
    private static final String INVALID_YEAR_TEMPLATE = "Year must be between %d and %d";
    private static final String INVALID_MONTH_TEMPLATE = "Month must be between %d and %d";

    private WorkloadValidator() {
    }

    public static void validateAction(WorkloadAction action) {
        if (action == null) {
            throw new ValidationException(ACTION_REQUIRED);
        }
        validateUsername(action.trainerUsername());
        validateTrainerName(action.trainerFirstName(), action.trainerLastName());

        if (action.trainingDate() == null) {
            throw new ValidationException(TRAINING_DATE_REQUIRED);
        }

        if (action.trainingDuration() <= MIN_TRAINING_DURATION) {
            throw new ValidationException(TRAINING_DURATION_POSITIVE);
        }

        if (action.actionType() == null) {
            throw new ValidationException(ACTION_TYPE_REQUIRED);
        }
    }

    public static void validateUsername(String username) {
        if (isBlank(username)) {
            throw new ValidationException(TRAINER_USERNAME_REQUIRED);
        }
    }

    public static void validateTrainerName(String firstName, String lastName) {
        if (isBlank(firstName)) {
            throw new ValidationException(TRAINER_FIRST_NAME_REQUIRED);
        }

        if (isBlank(lastName)) {
            throw new ValidationException(TRAINER_LAST_NAME_REQUIRED);
        }
    }

    public static void validateYearAndMonth(int year, int month) {
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new ValidationException(INVALID_YEAR_TEMPLATE.formatted(MIN_YEAR, MAX_YEAR));
        }

        if (month < MIN_MONTH || month > MAX_MONTH) {
            throw new ValidationException(INVALID_MONTH_TEMPLATE.formatted(MIN_MONTH, MAX_MONTH));
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
