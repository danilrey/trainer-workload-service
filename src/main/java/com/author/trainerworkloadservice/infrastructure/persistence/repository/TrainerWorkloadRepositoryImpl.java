package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.domain.model.TrainerWorkload;
import com.author.trainerworkloadservice.domain.repository.TrainerWorkloadRepository;
import com.author.trainerworkloadservice.infrastructure.persistence.document.TrainerWorkloadDocument;
import com.author.trainerworkloadservice.infrastructure.persistence.mapper.PersistenceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainerWorkloadRepositoryImpl implements TrainerWorkloadRepository {
    private static final Logger LOG = LoggerFactory.getLogger(TrainerWorkloadRepositoryImpl.class);

    private final SpringDataTrainerWorkloadMongoRepository mongoRepository;

    public TrainerWorkloadRepositoryImpl(SpringDataTrainerWorkloadMongoRepository mongoRepository) {
        this.mongoRepository = mongoRepository;
    }

    @Override
    public Optional<TrainerWorkload> findByTrainerUsername(String trainerUsername) {
        LOG.debug("Querying MongoDB for trainer workload username={}", trainerUsername);

        return mongoRepository.findByTrainerUsername(trainerUsername)
                .map(PersistenceMapper::toDomain);
    }

    @Override
    public List<TrainerWorkload> findByTrainerName(String firstName, String lastName) {
        LOG.debug("Querying MongoDB for trainer workloads firstName={} lastName={}", firstName, lastName);

        return mongoRepository.findByTrainerFirstNameAndTrainerLastName(firstName, lastName).stream()
                .map(PersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public TrainerWorkload save(TrainerWorkload workload) {
        String existingId = mongoRepository.findByTrainerUsername(workload.getTrainerUsername())
                .map(TrainerWorkloadDocument::getId)
                .orElse(null);

        TrainerWorkloadDocument toSave = PersistenceMapper.toDocument(workload, existingId);
        TrainerWorkloadDocument saved = mongoRepository.save(toSave);
        LOG.debug("Saved MongoDB workload document id={} username={}", saved.getId(), saved.getTrainerUsername());

        return PersistenceMapper.toDomain(saved);
    }
}
