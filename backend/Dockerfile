FROM maven:3.10.3-eclipse-temurin-27 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src/main src/main
# Tests need a Docker daemon (Testcontainers), so they run separately. See README.
RUN mvn -B -q package -DskipTests \
    && java -Djarmode=tools -jar target/inventory-backend-1.0.0.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:27-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
