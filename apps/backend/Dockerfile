FROM mirror.gcr.io/library/eclipse-temurin:25-jdk-noble@sha256:0538ad255ad3893e3598b0b46f0314ae258481d483428c28f0ec3743602ac210 AS build
WORKDIR /build
COPY . .
RUN ./gradlew --no-daemon --console=plain -Dorg.gradle.java.installations.auto-download=false -PnativeImage :app:bootJar
RUN java -Djarmode=tools -jar app/build/libs/myGame-backend.jar extract --destination extracted

FROM ghcr.io/graalvm/native-image-community:25i6-25.0.5.1-ol9-20261124@sha256:7d303a2e4e267a65d26bb1f5df5ea647ce24f158b4ec2f908a661928b6764e3a AS native
WORKDIR /native
COPY --from=build /build/extracted/ ./
ARG NATIVE_BUILD_LIMITS="-J-Xmx5632m -J-XX:MaxNewSize=1g --parallelism=2"
RUN native-image ${NATIVE_BUILD_LIMITS} -jar myGame-backend.jar -o myGame-backend

FROM mirror.gcr.io/library/ubuntu:24.04@sha256:b70dd3c4c01054b2d52f59986b17a9b070612a0a8eee1bc8a8dde885bd120e18
RUN useradd --system --uid 10001 --no-create-home backend
WORKDIR /service
COPY --from=native /native/myGame-backend ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["./myGame-backend"]
