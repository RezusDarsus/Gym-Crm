# Gym CRM

Gym CRM is a Java application for managing trainee profiles, trainer profiles, and training sessions. It uses Spring Framework for dependency injection and exposes its operations through a single Java facade. The command-line demo runs the same facade that Java callers use.

## Quick start

Install JDK 17 or 21 and Apache Maven 3.9.x. To get a local copy, clone the repository.

```sh
git clone https://github.com/RezusDarsus/Gym_Spring_Project.git
cd Gym_Spring_Project
```

From the directory containing `pom.xml`, build the project and run the demo.

```sh
mvn clean verify
mvn -q compile exec:java
```

The first command runs the tests and builds `target/gym-crm-1.0-SNAPSHOT.jar`. The second starts a Spring context, loads the bundled sample data, and creates and retrieves a session. The last line shows the session details.

```text
Demo session: Introduction to Strength Training | Jamie.Morgan with Taylor.Reed | 2025-05-10 | 45 minutes
```

The demo exits after printing the result. The application uses in-memory storage, so each Spring context starts with a fresh copy of the seed data. Logback writes to the console and to `logs/application.log`.

## Operations

| Record | Operations through `GymFacade` |
| --- | --- |
| Trainee | Create, find by ID, update, and delete |
| Trainer | Create, find by ID, and update |
| Training session | Create and find by trainee and trainer IDs |

Profile IDs are generated independently for each role. Registration derives usernames from `FirstName.LastName` and adds a numeric suffix when either role already uses the name. It generates a random password and stores its BCrypt hash.

A session requires an existing trainee and trainer, a name and type, an ISO date in `YYYY-MM-DD` format, and a positive duration. The `(traineeId, trainerId)` pair uniquely identifies a session. Creating a second session for the same pair raises `IllegalArgumentException`. Deleting a trainee also removes their sessions.

## Architecture

| Layer | Responsibility |
| --- | --- |
| `GymApplication` and `GymFacade` | Start the demo and expose the Java API |
| `service` | Generate profile identifiers, validate sessions, and coordinate changes across records |
| `dao` | Read and write in-memory records backed by concurrent maps |
| `config` and `seed` | Configure Spring, storage, and BCrypt, then load sample data with Jackson |

Java callers can start the same Spring configuration and obtain a facade bean. With the bundled seed data, the following example retrieves a Yoga session.

```java
try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
    GymFacade gym = context.getBean(GymFacade.class);
    Training session = gym.getTraining(2L, 1L).orElseThrow();
    System.out.println(session.getTrainingName());
}
```

The example uses `org.springframework.context.annotation.AnnotationConfigApplicationContext`, `org.example.config.AppConfig`, `org.example.facade.GymFacade`, and `org.example.entity.Training`.

## Seed data

The default `seed.file.path` is `classpath:seed.json`. The bundled file contains two trainees, two trainers, and two sessions. To use another file, pass its path as a Maven system property.

```sh
mvn '-Dseed.file.path=./my-seed.json' -q compile exec:java
```

Use the bundled [`seed.json`](src/main/resources/seed.json) as a template. The root object contains `trainees`, `trainers`, and `trainings` arrays, which can be empty. Session references use the one-based position of each profile in its own array. Each session specifies its duration in minutes. An unreadable or invalid seed file causes startup to fail, with the seed location in the error.

## Tests

```sh
mvn test
```

JUnit and Mockito cover the facade, services, and DAOs. Integration tests start a Spring context and check seed loading, username uniqueness during concurrent registration, invalid and duplicate bookings, and session cleanup when a trainee is deleted.

## Current scope

The application runs as a local Java demo with in-memory records. Persistent storage, HTTP endpoints, a web interface, and a sign-in flow are outside the current implementation. Supporting repeat sessions for the same trainee and trainer would require a session identifier of its own.
