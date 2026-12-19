FROM eclipse-temurin:25-jdk-noble@sha256:0538ad255ad3893e3598b0b46f0314ae258481d483428c28f0ec3743602ac210 AS build
WORKDIR /build
COPY . .
RUN ./gradlew --no-daemon --console=plain -Dorg.gradle.java.installations.auto-download=false :app:bootJar
RUN java -Djarmode=tools -jar app/build/libs/myGame-backend.jar extract --layers --destination extracted

FROM eclipse-temurin:25-jre-noble@sha256:4d4dcd22a86e89648ddee73ca484ae307df38d26c33a7475fe0b0458d2da2c0e AS service
RUN useradd --system --uid 10001 --no-create-home backend
WORKDIR /service
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

FROM service AS training
RUN java -XX:AOTCacheOutput=myGame-backend.aot \
    -Dspring.context.exit=onRefresh \
    -Dspring.datasource.url=jdbc:postgresql://training.invalid/training \
    -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -Dspring.jpa.hibernate.ddl-auto=none \
    -jar myGame-backend.jar

FROM service
COPY --from=training /service/myGame-backend.aot ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:AOTCache=myGame-backend.aot", "-jar", "myGame-backend.jar"]
