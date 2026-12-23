FROM mirror.gcr.io/library/eclipse-temurin:17-jdk-noble@sha256:1f007816337aa8825999d48a14f2891baee0a52fafe572c17d0b88ddb4163158 AS build
WORKDIR /build
COPY . .
RUN ./gradlew --no-daemon --console=plain :app:bootJar

FROM mirror.gcr.io/library/eclipse-temurin:17-jre-noble@sha256:115348f555cbf3025f5e4815e942538d642038a74976b6236cd6130f3b039004
RUN useradd --system --uid 10001 --no-create-home ai
WORKDIR /service
COPY --from=build /build/app/build/libs/myGame-ai.jar myGame-ai.jar
USER 10001
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx256m", "-jar", "myGame-ai.jar", "serve", \
    "--prompt", "sentence-feedback-1", "--model", "openai/gpt-oss-120b", \
    "--cap-requests", "30", "--cap-tokens", "45000", \
    "--max-completion-tokens", "512", "--reasoning-effort", "low", \
    "--seed", "7", "--temperature", "0", "--top-p", "1"]
