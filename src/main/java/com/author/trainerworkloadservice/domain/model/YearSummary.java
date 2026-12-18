package com.author.trainerworkloadservice.domain.model;

import java.util.List;

public record YearSummary(int year, List<MonthSummary> months) {
    public YearSummary {
        months = months == null ? List.of() : List.copyOf(months);
    }
}
