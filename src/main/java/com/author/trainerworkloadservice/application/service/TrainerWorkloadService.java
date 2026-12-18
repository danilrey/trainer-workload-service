package com.author.trainerworkloadservice.application.service;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import java.util.List;

public interface TrainerWorkloadService {
    void processWorkload(WorkloadAction action);

    TrainerWorkload getTrainerWorkload(String trainerUsername);

    int getMonthlyWorkloadDuration(String trainerUsername, int year, int month);

    List<TrainerWorkload> findByTrainerName(String firstName, String lastName);
}
