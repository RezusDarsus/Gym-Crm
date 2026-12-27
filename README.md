# Gym CRM

Two Java implementations of trainer registration and session scheduling explore different engineering problems. One keeps related updates consistent in memory. The other exposes an HTTP API backed by PostgreSQL.

| Module | What to inspect | Run from the repository root |
| --- | --- | --- |
| [Core CRM](core/README.md) | Concurrent registrations, session integrity and Spring integration tests | `mvn -pl core clean verify` |
| [REST API](api/README.md) | Spring MVC controllers, relational mappings and training history queries | `mvn -pl api clean verify` |

## Build both

Use JDK 21 and Maven 3.9. The tests run without a PostgreSQL server.

```sh
mvn clean verify
```

To try the in-memory demo, run `mvn -pl core compile exec:java`. To run the API, follow the [database setup](api/README.md#run-locally). The API uses direct password checks and is intended for local practice only.

## Why two modules?

The [core application](core/src/main/java/org/example/facade/GymFacade.java) identifies a training session by its trainer and trainee pair. A second session for that pair is rejected. The [REST service](api/src/main/java/com/rezi/rest/repository/TrainingRepo.java) identifies sessions by training ID and supports filtered histories. Combining those rules would change scheduling behaviour.

The modules share a Maven build and run independently. Each has its own domain classes and services. The API snapshot comes from [SPRING-BOOT-REST-JWT at a77879c](https://github.com/RezusDarsus/SPRING-BOOT-REST-JWT/tree/a77879c).
