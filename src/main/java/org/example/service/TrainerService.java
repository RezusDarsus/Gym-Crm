package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.dao.TrainerDao;
import org.example.entity.Trainer;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TrainerService {
    private final UserService userService;
    private final TrainerDao trainerDao;

    public Trainer createTrainer(String firstName, String lastName, String specialization) {
        String passwordHash = userService.generatePassword();
        synchronized (userService) {
            String username = userService.generateUsername(firstName, lastName);
            Trainer trainer = new Trainer(userService.generateTrainerId(), firstName, lastName, username,
                    passwordHash, specialization);
            return trainerDao.saveTrainer(trainer);
        }
    }

    public Optional<Trainer> getTrainer(Long userId) {
        return trainerDao.getTrainer(userId);
    }

    public Trainer updateTrainer(Trainer trainer) {
        return trainerDao.updateTrainer(trainer);
    }
}
