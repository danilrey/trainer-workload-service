package com.author.trainerworkloadservice.application.service.impl;

import com.author.trainerworkloadservice.application.service.TrainerWorkloadService;
import com.author.trainerworkloadservice.domain.exception.ResourceNotFoundException;
import com.author.trainerworkloadservice.domain.model.ActionType;
import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.model.WorkloadAction;
import com.author.trainerworkloadservice.domain.model.WorkloadAdjustmentResult;
import com.author.trainerworkloadservice.domain.repository.TrainerWorkloadRepository;
import com.author.trainerworkloadservice.domain.validation.WorkloadValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TrainerWorkloadServiceImpl implements TrainerWorkloadService {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerWorkloadServiceImpl.class);
    private static final String TRAINER_WORKLOAD_NOT_FOUND_TEMPLATE = "Trainer workload not found: %s";

    private final TrainerWorkloadRepository workloadRepository;

    public TrainerWorkloadServiceImpl(TrainerWorkloadRepository workloadRepository) {
        this.workloadRepository = workloadRepository;
    }

    @Override
    public void processWorkload(WorkloadAction action) {
        WorkloadValidator.validateAction(action);

        LOG.info("Processing workload action={} trainer={} date={} duration={}",
                action.actionType(), action.trainerUsername(), action.trainingDate(), action.trainingDuration());

        Optional<TrainerWorkload> existing = workloadRepository.findByTrainerUsername(action.trainerUsername());

        if (action.actionType() == ActionType.DELETE && existing.isEmpty()) {
            LOG.warn("Skipping DELETE workload action because trainer={} has no stored workload",
                    action.trainerUsername());

            return;
        }

        TrainerWorkload workload = existing.orElseGet(() -> {
            LOG.debug("Creating new workload record for trainer={}", action.trainerUsername());

            return TrainerWorkload.create(action);
        });

        WorkloadAdjustmentResult result = workload.applyAction(action);

        if (result.clampedToZero()) {
            LOG.warn("Clamped workload duration to zero for trainer={} year={} month={} on DELETE of duration={}",
                    action.trainerUsername(), result.year(), result.month(), action.trainingDuration());
        }

        workloadRepository.save(workload);
        LOG.info("Updated workload for trainer={} year={} month={} summaryDuration={}",
                action.trainerUsername(), result.year(), result.month(), result.updatedDuration());
    }

    @Override
    public TrainerWorkload getTrainerWorkload(String trainerUsername) {
        WorkloadValidator.validateUsername(trainerUsername);
        LOG.debug("Fetching full workload summary for trainer={}", trainerUsername);

        return findRequiredWorkload(trainerUsername);
    }

    @Override
    public int getMonthlyWorkloadDuration(String trainerUsername, int year, int month) {
        WorkloadValidator.validateUsername(trainerUsername);
        WorkloadValidator.validateYearAndMonth(year, month);
        LOG.debug("Fetching monthly workload duration for trainer={} year={} month={}", trainerUsername, year, month);

        TrainerWorkload workload = findRequiredWorkload(trainerUsername);
        int duration = workload.getMonthlyDuration(year, month);

        LOG.info("Retrieved monthly workload for trainer={} year={} month={} summaryDuration={}",
                trainerUsername, year, month, duration);

        return duration;
    }

    @Override
    public List<TrainerWorkload> findByTrainerName(String firstName, String lastName) {
        WorkloadValidator.validateTrainerName(firstName, lastName);
        LOG.debug("Searching trainer workloads by firstName={} lastName={}", firstName, lastName);

        List<TrainerWorkload> results = workloadRepository.findByTrainerName(firstName, lastName);
        LOG.info("Found {} trainer workload(s) for firstName={} lastName={}", results.size(), firstName, lastName);

        return results;
    }

    private TrainerWorkload findRequiredWorkload(String trainerUsername) {
        return workloadRepository.findByTrainerUsername(trainerUsername)
                .orElseThrow(() -> {
                    LOG.warn("Workload summary not found for trainer={}", trainerUsername);

                    return new ResourceNotFoundException(
                            TRAINER_WORKLOAD_NOT_FOUND_TEMPLATE.formatted(trainerUsername));
                });
    }
}
