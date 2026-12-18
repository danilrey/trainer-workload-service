package com.author.trainerworkloadservice.infrastructure.persistence.repository;

import com.author.trainerworkloadservice.infrastructure.persistence.document.TrainerWorkloadDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SpringDataTrainerWorkloadMongoRepository extends MongoRepository<TrainerWorkloadDocument, String> {
    Optional<TrainerWorkloadDocument> findByTrainerUsername(String trainerUsername);

    List<TrainerWorkloadDocument> findByTrainerFirstNameAndTrainerLastName(String trainerFirstName, String trainerLastName);
}
