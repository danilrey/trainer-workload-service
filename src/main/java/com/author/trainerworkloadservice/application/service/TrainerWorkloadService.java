package com.author.trainerworkloadservice.application.service;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;

public interface TrainerWorkloadService {
    void processWorkload(WorkloadAction action);

    TrainerWorkload getTrainerWorkload(String trainerUsername);

    int getMonthlyWorkloadDuration(String trainerUsername, int year, int month);
}
