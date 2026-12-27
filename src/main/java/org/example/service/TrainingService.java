package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dao.TraineeDao;
import org.example.dao.TrainerDao;
import org.example.dao.TrainingDao;
import org.example.entity.Training;
import org.example.entity.TrainingType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TrainingService {
    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;

    public Training createTraining(Long traineeId, Long trainerId, String trainingName, TrainingType trainingType,
                                   String trainingDate, Duration trainingDuration) {
        if (trainingName == null || trainingName.isBlank()) {
            throw new IllegalArgumentException("Training name is required");
        }
        if (trainingType == null || trainingType.getTrainingTypeName() == null
                || trainingType.getTrainingTypeName().isBlank()) {
            throw new IllegalArgumentException("Training type is required");
        }
        if (trainingDuration == null || trainingDuration.isZero() || trainingDuration.isNegative()) {
            throw new IllegalArgumentException("Training duration must be positive");
        }
        if (trainingDate == null) {
            throw new IllegalArgumentException("Training date is required");
        }
        try {
            LocalDate.parse(trainingDate);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Training date must be a valid ISO date (YYYY-MM-DD)", e);
        }

        // Share the lock with trainee deletion so a session cannot be created for a deleted trainee.
        synchronized (trainingDao) {
            if (traineeId == null || traineeDao.getTrainee(traineeId).isEmpty()) {
                throw new IllegalArgumentException("Unknown trainee ID: " + traineeId);
            }
            if (trainerId == null || trainerDao.getTrainer(trainerId).isEmpty()) {
                throw new IllegalArgumentException("Unknown trainer ID: " + trainerId);
            }
            Training training = new Training(traineeId, trainerId, trainingName, trainingType, trainingDate,
                    trainingDuration);
            return trainingDao.saveTraining(training);
        }
    }

    public Optional<Training> getTraining(Long traineeId, Long trainerId) {
        synchronized (trainingDao) {
            return trainingDao.getTraining(traineeId, trainerId);
        }
    }
}
