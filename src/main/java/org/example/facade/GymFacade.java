package org.example.facade;

import lombok.RequiredArgsConstructor;
import org.example.entity.Trainee;
import org.example.entity.Trainer;
import org.example.entity.Training;
import org.example.entity.TrainingType;
import org.example.service.TraineeService;
import org.example.service.TrainerService;
import org.example.service.TrainingService;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class GymFacade {
    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public Trainee createTrainee(String firstName, String lastName, String dateOfBirth, String address) {
        return traineeService.createTrainee(firstName, lastName, dateOfBirth, address);
    }

    public Optional<Trainee> getTrainee(Long userId) {
        return traineeService.getTrainee(userId);
    }

    public boolean deleteTrainee(Long userId) {
        return traineeService.deleteTrainee(userId);
    }

    public Trainee updateTrainee(Trainee trainee) {
        return traineeService.updateTrainee(trainee);
    }

    public Trainer createTrainer(String firstName, String lastName, String specialization) {
        return trainerService.createTrainer(firstName, lastName, specialization);
    }

    public Optional<Trainer> getTrainer(Long userId) {
        return trainerService.getTrainer(userId);
    }

    public Trainer updateTrainer(Trainer trainer) {
        return trainerService.updateTrainer(trainer);
    }

    public Training createTraining(Long traineeId, Long trainerId, String trainingName, TrainingType trainingType,
                                   String trainingDate, Duration trainingDuration) {
        return trainingService.createTraining(traineeId, trainerId, trainingName, trainingType, trainingDate,
                trainingDuration);
    }

    public Optional<Training> getTraining(Long traineeId, Long trainerId) {
        return trainingService.getTraining(traineeId, trainerId);
    }
}
