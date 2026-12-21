# apps/backend

The api written again in Spring Boot and Java 25, the owner's practice (ADR 069): Hono's `apps/api` serves production with no end date, no client calls this backend, and it is kept ready for a switch. A Gradle project of its own, outside the pnpm workspace and sharing no build with `apps/ai` or `apps/android`. Two modules: `:core`, the `domain` and `application` layers, on `spring-context` and `spring-tx` alone; `:app`, the `infrastructure` layer and Spring Boot, on `:core`. The rules: `.claude/rules/backend-architecture.md`, `java-style.md`, `backend-testing.md`, `naming.md`, `principles.md`. This file holds only the commands and the traps nothing else catches.

## Commands

Run from `apps/backend`. Every Gradle command runs as `taskpolicy -c utility ./gradlew …`: a Gradle daemon keeps the priority it started with, so one run without the prefix leaves a full-priority daemon behind.

- `taskpolicy -c utility ./gradlew check bootJar` — the backend leg, the `apps/backend` row of `.claude/rules/verification.md`: Spotless with google-java-format, Checkstyle with `config/checkstyle/checkstyle.xml`, `checkFilesPerPackage`, the tests, and `app/build/libs/myGame-backend.jar`.
- `taskpolicy -c utility ./gradlew spotlessApply` — formats every Java file in place. Never hand-format: `check` fails on any difference from google-java-format.
- `taskpolicy -c utility ./gradlew :app:test --tests '<Class>'` — one test class.
- The image, from `apps/backend`: `/usr/bin/timeout -k 1 1800 taskpolicy -c utility docker build -t <tag> .`, then `docker run --rm --memory 2g --cpus 1 --network <network> -e PORT=<port> -e SPRING_DATASOURCE_URL=jdbc:postgresql://<postgres container>:5432/<database> -e SPRING_DATASOURCE_USERNAME=<user> -e SPRING_DATASOURCE_PASSWORD=<password> -e SMTP_URL=smtp://<host>:<port> -e MAIL_FROM='myGame <no-reply@mygame.local>' -e WEB_URL=http://localhost:<web port> -p 127.0.0.1:<port>:<port> <tag>`, with the Postgres container on the same Docker network. The memory and the CPU are Vercel's on Hobby. The native build needs about 6 GB of Docker's memory: run nothing heavy beside it. `PORT` defaults to 8080, and `mygame-backend`'s settings set it, since Vercel routes to port 80 without it.
- The deploy, by hand and never by a push: `gh workflow run deploy-backend.yml`, which packs, checks and deploys `trunk`'s tip as `mygame-backend`. What it refuses and when to start it: `.claude/rules/github-workflows.md`, `deploy-backend.yml`.
- `/usr/bin/timeout -k 1 60 scripts/mygame-cross-read http://localhost:<hono port> http://localhost:<java port> http://localhost:<mailpit port>`, from the repo root — each server reads what the other wrote, both ways; its output goes in the pull request that catches Java up at the start of a slice (ADR 069, amendment of 2026-12-20, proposal 3). Start both servers first, each under `/usr/bin/timeout -k 1 <seconds>`, on one migrated local database and one Mailpit: Hono with `dev` (`apps/api/CLAUDE.md`), Java with `java -jar apps/backend/app/build/libs/myGame-backend.jar` on the JDK 25 under `~/.gradle/jdks`, with the variables of the image's command above, their hosts `localhost`. It leaves two players in the database, so never point either server at one whose data matters: it checks the urls, not the databases behind them.
- How many of Hono's operations Java answers: `rg -o '@(Get|Post|Put|Patch|Delete)Mapping' app/src/main -g '*.java' | wc -l`, out of `jq '[.paths[] | keys[]] | length' ../api/openapi.json`.

## Gotchas

- Never add a `package.json` here: pnpm takes every directory with one under `apps/*` as a workspace package.
- Every checkout shares one Gradle daemon per JVM. Never `./gradlew --stop` or kill a daemon you did not start: it kills other checkouts' builds.
- The daemon runs on JDK 25, by `gradle/gradle-daemon-jvm.properties`, since google-java-format runs inside it and parses the Java it formats; the compiler's JDK 25 comes from the toolchain in each module's build file. Both are downloaded by Gradle's toolchain resolver into `~/.gradle/jdks`, never installed on the system. Change the version with `./gradlew updateDaemonJvm --jvm-version=<n>` and the `java` entry of `gradle/libs.versions.toml` together.
- The tests start Postgres and Mailpit in Testcontainers, so `check` needs Docker running; after a run, `docker ps` still lists its three containers for about ten seconds, until Testcontainers' Ryuk removes them.
- Versions live only in `gradle/libs.versions.toml`, each one exact, but for the foojay resolver's, which `settings.gradle.kts` names, since a settings plugin is resolved before the catalog.
- The image runs a native executable and the tests run on the JVM, so `check` stays green over a class the executable lacks. CI's `backend-native` job builds the image on a pull request and probes its container, and sees only what a probe reaches: a new route, or a library or an entity behind one, adds its `probe` line in `.github/workflows/ci.yml`.
- In production `SMTP_URL` should be `smtps://`: `smtp://` encrypts only when the server offers STARTTLS, which an attacker on the network can strip, and `?requireTLS=true` is refused at start.
- The image's beans are fixed while it is built: a property that decides whether a bean exists (`@ConditionalOnProperty`, any `.enabled`, a profile) is read then, and setting it on the container does nothing. A value such as `PORT` or the datasource's is read at start.

A PR adds a gotcha here only when it is a trap no code, rule or test catches, in one line, and never narrates its module.
