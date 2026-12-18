package com.author.trainerworkloadservice.domain.model;

public record WorkloadAdjustmentResult(int year, int month, int updatedDuration, boolean clampedToZero) {
}
