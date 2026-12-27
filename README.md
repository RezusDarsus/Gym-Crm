# Gym CRM

> **Learning history.** This repository preserves an earlier stage of the gym management project. See the [current Spring Boot API](https://github.com/RezusDarsus/SPRING-BOOT-REST-JWT) for endpoints, persistence and test instructions.

Gym CRM is a Java application for registering trainees and trainers and scheduling sessions between them. It uses Spring Framework for dependency injection, Maven for builds, and in-memory storage. The command-line demo loads sample records and runs the same [`GymFacade`](src/main/java/org/example/facade/GymFacade.java) that Java callers use.

## Contents

- [Quick start](#quick-start)
- [What the demo does](#what-the-demo-does)
- [Architecture](#architecture)
- [Domain model and business rules](#domain-model-and-business-rules)
- [Java API](#java-api)
- [Seed data and configuration](#seed-data-and-configuration)
- [Testing](#testing)
- [Build artifacts and logging](#build-artifacts-and-logging)
- [Troubleshooting](#troubleshooting)
- [Current scope and future work](#current-scope-and-future-work)

## Quick start

| Requirement | Details |
| --- | --- |
| JDK | JDK 17 or 21. Maven compiles for Java 17. The build and demo were verified on JDK 21. |
| Apache Maven | Maven 3.9.x. Verification used Maven 3.9.11. |
| Git | Required when cloning from GitHub. |

Check that Maven is using the intended JDK. The `mvn -version` output includes the Java version and Java home Maven uses.

```sh
java -version
mvn -version
```

Clone the repository and run the demo from the directory containing [`pom.xml`](pom.xml).

```sh
git clone https://github.com/RezusDarsus/gym-crm.git
cd gym-crm
mvn -q compile exec:java
```

Maven compiles the application and runs [`org.example.GymApplication`](src/main/java/org/example/GymApplication.java) with its dependencies. The [demo walkthrough](#what-the-demo-does) shows the expected output.

Run the full build separately to execute the tests and package the application.

```sh
mvn clean verify
```

The build produces `target/gym-crm-1.0-SNAPSHOT.jar` and writes test results to `target/surefire-reports/`.

## What the demo does

1. Starts a Spring context with `AppConfig`. During startup, `StorageSeed` loads two trainees, two trainers, and two sessions from the bundled JSON file.
2. Registers Jamie Morgan as a trainee and Taylor Reed as a trainer. Each receives ID `3` within their respective role when using the bundled data.
3. Creates a 45-minute strength training session for the new profiles and retrieves it by their IDs.
4. Prints the session details and closes the context. A new run starts with its own in-memory records.

The demo prints this line after retrieving the session.

```text
Demo session: Introduction to Strength Training | Jamie.Morgan with Taylor.Reed | 2025-05-10 | 45 minutes
```

The date is a fixed fixture. Earlier log lines show the seed counts, profile creation, and training lookup.

## Architecture

The application uses Spring's `AnnotationConfigApplicationContext` and Java configuration. Calls enter through `GymFacade`, domain rules run in the services, and the DAOs operate on in-memory maps. The startup loader calls the same services when it imports a seed file.

```mermaid
flowchart LR
    Demo[GymApplication] --> Facade[GymFacade]
    Caller[Java caller] --> Facade
    Facade --> Services[Trainee, trainer, and training services]
    Seed[StorageSeed] --> Services
    Services --> DAO[Data access objects]
    DAO --> Maps[In-memory maps]
```

| Component | Responsibility |
| --- | --- |
| [`GymApplication`](src/main/java/org/example/GymApplication.java) | Opens and closes the application context and runs the demo workflow. |
| [`GymFacade`](src/main/java/org/example/facade/GymFacade.java) | Provides a single Java entry point for trainee, trainer, and training operations. |
| [`service`](src/main/java/org/example/service) | Implements registration, session validation, and coordination between related records. `UserService` supplies IDs, usernames, and generated password hashes. |
| [`dao`](src/main/java/org/example/dao) | Performs record lookup and mutation. Writes use map operations such as `putIfAbsent` and `replace` to enforce insert and update behavior. |
| [`entity`](src/main/java/org/example/entity) | Defines user profiles, training records, and training types. |
| [`config`](src/main/java/org/example/config) | Defines the component scan, property source, storage maps, and BCrypt encoder. |
| [`StorageSeed`](src/main/java/org/example/seed/StorageSeed.java) | Reads the JSON resource with Jackson during context initialization, then creates profiles and sessions through the services. |
| [`src/test/java`](src/test/java) | Contains DAO, service, facade, and Spring integration tests. |

Three `ConcurrentHashMap` beans hold the data for each context. Trainee and trainer maps use `Long` IDs. The training map uses the ordered pair of profile IDs, represented internally as a string such as `2-1`. Profile registration coordinates username selection and storage across both roles. Session creation and trainee deletion use the same lock so those operations cannot leave a session linked to a deleted trainee.

The Maven build configures Lombok as an annotation processor, JUnit 5 and Mockito for testing, and SLF4J with Logback for runtime logging. Dependency and plugin versions are defined in [`pom.xml`](pom.xml).

## Domain model and business rules

| Type | Data and identity |
| --- | --- |
| `User` | Shared fields for profile ID, first and last names, username, password, and active status. |
| `Trainee` | A user profile with date of birth and address. |
| `Trainer` | A user profile with a specialization. |
| `Training` | A trainee ID, trainer ID, name, training type, date, and `java.time.Duration`. |
| `TrainingType` | A named category such as `Yoga` or `Pilates`. |

### Profile registration

- Trainee and trainer IDs each start at `1` in a fresh context and increment independently. Trainee `1` and trainer `1` are separate records.
- First and last names must both be nonblank. The username starts as `FirstName.LastName`. If it is already in use by either role, registration tries `FirstName.LastName1`, `FirstName.LastName2`, and so on. Matching is case-sensitive.
- New profiles start active. Registration generates a random password and places its BCrypt hash in the profile's password field. The demo displays usernames and session details.
- Date of birth, address, and specialization are stored as supplied strings. The training date has its own validation at session creation.

### Session creation and deletion

- A session requires an existing trainee and trainer, a nonblank name, a nonblank training type, a valid ISO calendar date such as `2025-04-05`, and a positive duration.
- The `(traineeId, trainerId)` pair uniquely identifies a session. A second create call for the same pair throws `IllegalArgumentException` and preserves the first record, even if the second call specifies a different day.
- Deleting a trainee removes all sessions for that trainee. Sessions associated with other trainees remain available.

## Java API

[`GymFacade`](src/main/java/org/example/facade/GymFacade.java) is the application's Java API. Acquire it from an initialized Spring context so the same configuration, repositories, and services are available for every call.

| Operation | Return value and behavior |
| --- | --- |
| `createTrainee(firstName, lastName, dateOfBirth, address)` | Returns the stored `Trainee` with a generated ID and username. |
| `getTrainee(userId)` | Returns `Optional<Trainee>`, which is empty for an unknown ID. |
| `updateTrainee(trainee)` | Stores the supplied profile under its existing ID and returns it. An unknown ID raises `IllegalArgumentException`. |
| `deleteTrainee(userId)` | Returns `true` after removing the trainee and their sessions, or `false` if the trainee was missing. |
| `createTrainer(firstName, lastName, specialization)` | Returns the stored `Trainer` with a generated ID and username. |
| `getTrainer(userId)` | Returns `Optional<Trainer>`, which is empty for an unknown ID. |
| `updateTrainer(trainer)` | Stores the supplied profile under its existing ID and returns it. An unknown ID raises `IllegalArgumentException`. |
| `createTraining(traineeId, trainerId, name, type, date, duration)` | Returns the new `Training`. Invalid input, an unknown participant, or a duplicate pair raises `IllegalArgumentException`. |
| `getTraining(traineeId, trainerId)` | Returns `Optional<Training>`, which is empty when the pair has no session. |

Profile and session objects are mutable and the in-memory DAOs return their stored references. Keep record identifiers stable and use the facade for application operations. Username allocation rules apply to registration. Profile updates store the supplied entity as a whole.

### Example workflow

This Java example registers a trainee, finds the Yoga trainer in the bundled seed, and schedules a session using the returned IDs. It can run on the same application classpath as the demo.

```java
import java.time.Duration;
import org.example.config.AppConfig;
import org.example.entity.TrainingType;
import org.example.facade.GymFacade;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class GymFacadeExample {
    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            var gym = context.getBean(GymFacade.class);
            var trainee = gym.createTrainee("Alex", "Rivera", "1999-08-12", "12 Example Road");
            var trainer = gym.getTrainer(1L).orElseThrow();

            gym.createTraining(trainee.getUserId(), trainer.getUserId(), "Yoga Fundamentals",
                    new TrainingType("Yoga"), "2025-06-10", Duration.ofMinutes(45));

            var session = gym.getTraining(trainee.getUserId(), trainer.getUserId()).orElseThrow();
            System.out.printf("%s on %s (%d minutes)%n", session.getTrainingName(),
                    session.getTrainingDate(), session.getTrainingDuration().toMinutes());
        }
    }
}
```

## Seed data and configuration

[`application.properties`](src/main/resources/application.properties) sets `seed.file.path=classpath:seed.json`. Maven packages this file and [`seed.json`](src/main/resources/seed.json) with the application. The bundled dataset includes these sessions.

| Trainee | Trainer | Session | Date | Duration |
| --- | --- | --- | --- | --- |
| `2` Sophia Williams | `1` Michael Davis | Yoga for Beginners | `2025-04-05` | 75 minutes |
| `1` Liam Anderson | `2` Olivia White | Advanced Pilates | `2025-04-12` | 50 minutes |

### Use a custom seed file

Save a JSON file such as `my-seed.json` in the project directory, then pass its location as a Maven system property. You can also pass an absolute file path. Keep the entire `-D` argument quoted when the path contains spaces.

```sh
mvn -q '-Dseed.file.path=./my-seed.json' compile exec:java
```

The seed document contains three arrays named `trainees`, `trainers`, and `trainings`. Each array can be empty. To start with an empty store, use `{"trainees": [], "trainers": [], "trainings": []}`. The demo still creates its own profiles and session after startup.

Here is a complete custom seed with one record of each kind.

```json
{
  "trainees": [
    {
      "firstName": "Alex",
      "lastName": "Rivera",
      "dateOfBirth": "1999-08-12",
      "address": "12 Example Road"
    }
  ],
  "trainers": [
    {
      "firstName": "Sam",
      "lastName": "Chen",
      "specialization": "Mobility"
    }
  ],
  "trainings": [
    {
      "traineeId": 1,
      "trainerId": 1,
      "trainingName": "Mobility Basics",
      "trainingType": "Mobility",
      "trainingDate": "2025-06-10",
      "trainingDurationMinutes": 30
    }
  ]
}
```

Session references are one-based positions in the two profile arrays. `traineeId: 1` refers to the first trainee, and `trainerId: 1` refers to the first trainer. Update the session references when reordering profiles. Use a positive integer for `trainingDurationMinutes` and unique trainee–trainer pairs. An unreadable file or a record that fails startup validation prevents the context from starting. The exception includes the configured seed location and its underlying cause.

## Testing

Run the complete suite or target the integration tests while working on startup and cross-record behavior.

```sh
mvn clean test
mvn '-Dtest=GymApplicationTest' test
```

| Test group | Coverage |
| --- | --- |
| [DAO tests](src/test/java/dao) | Saving and looking up records, missing records, profile updates, and trainee deletion using actual maps. |
| [Service tests](src/test/java/service) | ID generation, username collisions, password encoder delegation, and trainee and trainer service behavior with mocked dependencies. |
| [Facade tests](src/test/java/facade/GymFacadeTest.java) | Delegation from each public facade operation to its service. |
| [Spring integration tests](src/test/java/integration/GymApplicationTest.java) | Context startup, correct seeded participants, validation and duplicate rejection, deletion of related sessions, concurrent registration, and failure on a missing seed file. |

The merged build passed **46 tests** on JDK 21, including five Spring integration tests. Maven Surefire writes text and XML results to `target/surefire-reports/`. The command-line demo can also be used as a smoke test for the complete startup and session workflow.

## Build artifacts and logging

`mvn clean verify` produces the application JAR at `target/gym-crm-1.0-SNAPSHOT.jar`. To launch the packaged classes directly, supply the JAR and its runtime dependencies on Java's classpath. Maven can resolve and write the dependency classpath for you.

```sh
mvn -q dependency:build-classpath '-DincludeScope=runtime' '-Dmdep.outputFile=target/runtime-classpath.txt'
```

In PowerShell, use `;` as the classpath separator.

```powershell
$dependencies = (Get-Content 'target/runtime-classpath.txt' -Raw).Trim()
java -cp "target/gym-crm-1.0-SNAPSHOT.jar;$dependencies" org.example.GymApplication
```

In Bash, use `:` as the classpath separator.

```bash
dependencies=$(cat target/runtime-classpath.txt)
java -cp "target/gym-crm-1.0-SNAPSHOT.jar:$dependencies" org.example.GymApplication
```

[`logback.xml`](src/main/resources/logback.xml) sends application logs at `INFO` level and above to the console and to `logs/application.log` under the working directory. Maven's `-q` flag reduces Maven output while the application continues to log normally. The `target/` and `logs/` directories are ignored by Git.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| The shell cannot find `mvn` | Confirm Maven's `bin` directory is on `PATH` and run `mvn -version` from the same terminal. |
| Maven uses an unexpected Java version | Check the Java home reported by `mvn -version` and point `JAVA_HOME` to the intended JDK. |
| Maven reports that `pom.xml` is missing | Run the command from the cloned project directory. |
| Startup reports `Could not load gym seed data` | Check the path and JSON syntax first, then inspect the underlying exception for missing arrays, unknown participant IDs, invalid dates, or duplicate sessions. |
| Running the packaged classes reports `NoClassDefFoundError` | Rebuild the runtime classpath and use the launch command for your shell. The project's dependencies must be on the classpath. |
| Test failures scroll past in the console | Inspect the corresponding test report under `target/surefire-reports/`. |

## Current scope and future work

Gym CRM currently provides a local Java API and a reproducible command-line demo. Records live in memory for the lifetime of a Spring context. The current workflow covers registration, profile lookup and update, trainee deletion, and creating and retrieving a session for a trainee–trainer pair.

Future work includes durable storage, HTTP endpoints and a web interface, sign-in and authorization, and a dedicated session ID to support repeat sessions for the same pair. Stronger profile validation and read-only views would also help when exposing the existing application behavior to external callers.
