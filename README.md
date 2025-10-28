# VSAS (Virtual Scroll Access System)

## Project Description

A digital repository to grant Whiskers access to the library's knowledge, represented as downloadable binary files.

This project is for the SOFT2412/COMP9412 course at the University of Sydney.

## How to Build and Run

### Prerequisites
- Java JDK
- Gradle

### Build
```bash
gradle build
```

### Run
```bash
./gradlew bootRun
```

### Running with profiles (dev vs production)

This project provides two runtime configurations:

- Default (production) - uses SQLite configured in `application.properties`.
- Dev profile - uses H2 in-memory database configured in `application-dev.properties`.

Run locally with H2 (dev):

```bash
# runs with the 'dev' profile which uses H2 in-memory DB
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

Run with default profile (SQLite):

```bash
./gradlew bootRun
```

### Test
```bash
gradle test
```

### Package executable JAR

```bash
./gradlew clean bootJar
```

The runnable JAR will be created under `build/libs/`. Run it with:

```bash
java -jar build/libs/*.jar
```

Notes:
- Uploaded files are stored under `uploads/scrolls` and profile photos under `uploads/profile_photos`.
- Default server port is configured in `src/main/resources/application.properties` (`server.port`).
