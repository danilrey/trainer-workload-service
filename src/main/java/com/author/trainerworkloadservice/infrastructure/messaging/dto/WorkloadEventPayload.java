package com.author.trainerworkloadservice.infrastructure.messaging.dto;

import com.author.trainerworkloadservice.domain.model.ActionType;

import java.time.LocalDate;

public record WorkloadEventPayload(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        Boolean isActive,
        LocalDate trainingDate,
        Integer trainingDuration,
        ActionType actionType) {
}
