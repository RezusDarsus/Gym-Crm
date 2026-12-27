package integration;

import org.example.config.AppConfig;
import org.example.entity.TrainingType;
import org.example.facade.GymFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GymApplicationTest {
    @Test
    void loadsTrainingSessionsWithTheirParticipants() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);

            assertEquals("Sophia.Williams", gym.getTrainee(2L).orElseThrow().getUsername());
            assertEquals("Michael.Davis", gym.getTrainer(1L).orElseThrow().getUsername());
            var yoga = gym.getTraining(2L, 1L).orElseThrow();
            assertEquals("Yoga for Beginners", yoga.getTrainingName());
            assertEquals(Duration.ofMinutes(75), yoga.getTrainingDuration());

            assertEquals("Liam.Anderson", gym.getTrainee(1L).orElseThrow().getUsername());
            assertEquals("Olivia.White", gym.getTrainer(2L).orElseThrow().getUsername());
            assertEquals("Advanced Pilates", gym.getTraining(1L, 2L).orElseThrow().getTrainingName());
        }
    }

    @Test
    void keepsExistingTrainingWhenANewRequestIsRejected() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);
            var type = new TrainingType("Yoga");
            var duration = Duration.ofMinutes(30);

            assertThrows(IllegalArgumentException.class,
                    () -> gym.createTraining(1L, 99L, "Missing trainer", type, "2025-05-10", duration));
            assertThrows(IllegalArgumentException.class,
                    () -> gym.createTraining(1L, 1L, "Invalid date", type, "2025-02-30", duration));
            assertThrows(IllegalArgumentException.class,
                    () -> gym.createTraining(1L, 1L, "Zero duration", type, "2025-05-10", Duration.ZERO));
            assertThrows(IllegalArgumentException.class,
                    () -> gym.createTraining(2L, 1L, "Duplicate session", type, "2025-05-10", duration));

            assertTrue(gym.getTraining(1L, 99L).isEmpty());
            assertTrue(gym.getTraining(1L, 1L).isEmpty());
            assertEquals("Yoga for Beginners", gym.getTraining(2L, 1L).orElseThrow().getTrainingName());
        }
    }

    @Test
    void deletingTraineeRemovesOnlyTheirTrainings() {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);
            var type = new TrainingType("Yoga");
            var duration = Duration.ofMinutes(30);

            gym.createTraining(2L, 2L, "Second session", type, "2025-05-10", duration);
            assertTrue(gym.deleteTrainee(2L));

            assertTrue(gym.getTrainee(2L).isEmpty());
            assertTrue(gym.getTraining(2L, 1L).isEmpty());
            assertTrue(gym.getTraining(2L, 2L).isEmpty());
            assertTrue(gym.getTraining(1L, 2L).isPresent());
            assertThrows(IllegalArgumentException.class,
                    () -> gym.createTraining(2L, 1L, "Deleted trainee", type, "2025-05-10", duration));
        }
    }

    @Test
    void concurrentRegistrationsAcrossRolesUseDifferentUsernames() throws Exception {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GymFacade gym = context.getBean(GymFacade.class);
            var executor = Executors.newFixedThreadPool(2);
            var start = new CountDownLatch(1);
            try {
                var trainee = executor.submit(() -> {
                    start.await();
                    return gym.createTrainee("Robin", "Lee", "1995-05-10", "10 Test Road").getUsername();
                });
                var trainer = executor.submit(() -> {
                    start.await();
                    return gym.createTrainer("Robin", "Lee", "Yoga").getUsername();
                });
                start.countDown();

                assertEquals(Set.of("Robin.Lee", "Robin.Lee1"),
                        Set.copyOf(List.of(trainee.get(20, TimeUnit.SECONDS),
                                trainer.get(20, TimeUnit.SECONDS))));
            } finally {
                executor.shutdownNow();
            }
        }
    }

    @Test
    void failsStartupWhenSeedFileIsMissing(@TempDir Path directory) {
        Path missingFile = directory.resolve("missing-seed.json");
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(
                    new MapPropertySource("testSeed", Map.of("seed.file.path", missingFile.toString())));
            context.register(AppConfig.class);

            var failure = assertThrows(BeanCreationException.class, context::refresh);

            assertTrue(failure.getCause().getMessage().contains(missingFile.toString()));
        }
    }
}
