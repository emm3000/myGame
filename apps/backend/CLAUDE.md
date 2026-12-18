# apps/backend

The backend rebuilt in Spring Boot and Java 25 (ADR 069): a Gradle project of its own, outside the pnpm workspace and sharing no build with `apps/ai` or `apps/android`. Two modules: `:core`, the `domain` and `application` layers, on `spring-context` and `spring-tx` alone; `:app`, the `infrastructure` layer and Spring Boot, on `:core`. The rules: `.claude/rules/backend-architecture.md`, `java-style.md`, `backend-testing.md`, `naming.md`, `principles.md`. This file holds only the commands and the traps nothing else catches.

## Commands

Run from `apps/backend`. Every Gradle command runs as `taskpolicy -c utility ./gradlew …`: a Gradle daemon keeps the priority it started with, so one run without the prefix leaves a full-priority daemon behind.

- `taskpolicy -c utility ./gradlew check bootJar` — the backend leg, the `apps/backend` row of `.claude/rules/verification.md`: Spotless with google-java-format, Checkstyle with `config/checkstyle/checkstyle.xml`, `checkFilesPerPackage`, the tests, and `app/build/libs/myGame-backend.jar`.
- `taskpolicy -c utility ./gradlew spotlessApply` — formats every Java file in place. Never hand-format: `check` fails on any difference from google-java-format.
- `taskpolicy -c utility ./gradlew :app:test --tests '<Class>'` — one test class.

## Gotchas

- Never add a `package.json` here: pnpm takes every directory with one under `apps/*` as a workspace package.
- Every checkout shares one Gradle daemon per JVM. Never `./gradlew --stop` or kill a daemon you did not start: it kills other checkouts' builds.
- The daemon runs on JDK 25, by `gradle/gradle-daemon-jvm.properties`, since google-java-format runs inside it and parses the Java it formats; the compiler's JDK 25 comes from the toolchain in each module's build file. Both are downloaded by Gradle's toolchain resolver into `~/.gradle/jdks`, never installed on the system. Change the version with `./gradlew updateDaemonJvm --jvm-version=<n>` and the `java` entry of `gradle/libs.versions.toml` together.
- The tests start Postgres in Testcontainers, so `check` needs Docker running; after a run, `docker ps` still lists its two containers for about ten seconds, until Testcontainers' Ryuk removes them.
- Versions live only in `gradle/libs.versions.toml`, each one exact, but for the foojay resolver's, which `settings.gradle.kts` names, since a settings plugin is resolved before the catalog.

A PR adds a gotcha here only when it is a trap no code, rule or test catches, in one line, and never narrates its module.
