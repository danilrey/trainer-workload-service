package com.author.trainerworkloadservice.domain.model;

import java.time.LocalDate;

public record WorkloadAction(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        boolean active,
        LocalDate trainingDate,
        int trainingDuration,
        ActionType actionType) {
}
