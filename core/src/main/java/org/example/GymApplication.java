package org.example;

import org.example.config.AppConfig;
import org.example.entity.Training;
import org.example.entity.TrainingType;
import org.example.facade.GymFacade;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Duration;

public final class GymApplication {
    private GymApplication() {
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);
            var trainee = gym.createTrainee("Jamie", "Morgan", "1999-03-14", "10 Example Road");
            var trainer = gym.createTrainer("Taylor", "Reed", "Strength Training");

            gym.createTraining(trainee.getUserId(), trainer.getUserId(), "Introduction to Strength Training",
                    new TrainingType("Strength Training"), "2025-05-10", Duration.ofMinutes(45));
            Training training = gym.getTraining(trainee.getUserId(), trainer.getUserId()).orElseThrow();

            System.out.printf("Demo session: %s | %s with %s | %s | %d minutes%n",
                    training.getTrainingName(), trainee.getUsername(), trainer.getUsername(),
                    training.getTrainingDate(), training.getTrainingDuration().toMinutes());
        }
    }
}
