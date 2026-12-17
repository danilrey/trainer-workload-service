package com.author.trainerworkloadservice.domain.repository;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;

import java.util.Optional;

public interface TrainerWorkloadRepository {
    Optional<TrainerWorkload> findByTrainerUsername(String trainerUsername);

    TrainerWorkload save(TrainerWorkload workload);
}
