package org.example.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.Trainee;
import org.example.entity.Trainer;
import org.example.entity.TrainingType;
import org.example.service.TraineeService;
import org.example.service.TrainerService;
import org.example.service.TrainingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.ResourceUtils;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Component
public class StorageSeed {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final String seedFilePath;

    public StorageSeed(TraineeService traineeService, TrainerService trainerService, TrainingService trainingService,
                       @Value("${seed.file.path}") String seedFilePath) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.seedFilePath = seedFilePath;
    }

    @PostConstruct
    private void seedStorage() {
        try (InputStream input = ResourceUtils.getURL(seedFilePath).openStream()) {
            SeedData seedData = new ObjectMapper().readValue(input, SeedData.class);
            if (seedData == null || seedData.getTrainees() == null || seedData.getTrainers() == null
                    || seedData.getTrainings() == null) {
                throw new IllegalArgumentException("Expected trainees, trainers and trainings arrays");
            }
            if (Stream.of(seedData.getTrainees(), seedData.getTrainers(), seedData.getTrainings())
                    .flatMap(List::stream).anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Seed arrays must contain objects");
            }

            for (Trainee trainee : seedData.getTrainees()) {
                traineeService.createTrainee(
                        trainee.getFirstName(),
                        trainee.getLastName(),
                        trainee.getDateOfBirth(),
                        trainee.getAddress()
                );
            }

            for (Trainer trainer : seedData.getTrainers()) {
                trainerService.createTrainer(
                        trainer.getFirstName(),
                        trainer.getLastName(),
                        trainer.getSpecialization()
                );
            }

            for (TrainingData training : seedData.getTrainings()) {
                trainingService.createTraining(
                        training.getTraineeId(),
                        training.getTrainerId(),
                        training.getTrainingName(),
                        new TrainingType(training.getTrainingType()),
                        training.getTrainingDate(),
                        Duration.ofMinutes(training.getTrainingDurationMinutes())
                );
            }

            log.info("Loaded {} trainees, {} trainers and {} training sessions",
                    seedData.getTrainees().size(), seedData.getTrainers().size(), seedData.getTrainings().size());
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not load gym seed data from " + seedFilePath, e);
        }
    }

    @Getter
    private static class SeedData {
        private List<Trainee> trainees;
        private List<Trainer> trainers;
        private List<TrainingData> trainings;
    }

    @Getter
    private static class TrainingData {
        private Long traineeId;
        private Long trainerId;
        private String trainingName;
        private String trainingType;
        private String trainingDate;
        private int trainingDurationMinutes;
    }
}
