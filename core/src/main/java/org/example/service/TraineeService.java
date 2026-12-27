package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dao.TraineeDao;
import org.example.dao.TrainingDao;
import org.example.entity.Trainee;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TraineeService {
    private final UserService userService;
    private final TraineeDao traineeDao;
    private final TrainingDao trainingDao;

    public Trainee createTrainee(String firstName, String lastName, String dateOfBirth, String address) {
        String passwordHash = userService.generatePassword();
        // Serialize username selection and insertion across both profile services.
        synchronized (userService) {
            String username = userService.generateUsername(firstName, lastName);
            Trainee trainee = new Trainee(userService.generateTraineeId(), firstName, lastName, username,
                    passwordHash, dateOfBirth, address);
            return traineeDao.saveTrainee(trainee);
        }
    }

    public Optional<Trainee> getTrainee(Long userId) {
        return traineeDao.getTrainee(userId);
    }

    public boolean deleteTrainee(Long userId) {
        synchronized (trainingDao) {
            if (!traineeDao.deleteTrainee(userId)) {
                return false;
            }
            trainingDao.deleteByTraineeId(userId);
            return true;
        }
    }

    public Trainee updateTrainee(Trainee trainee) {
        return traineeDao.updateTrainee(trainee);
    }
}
