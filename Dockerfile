FROM eclipse-temurin:27-jdk AS build

WORKDIR /workspace

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY src/main ./src/main

RUN sed -i 's/\r$//' gradlew \
    && chmod +x gradlew \
    && ./gradlew --no-daemon bootJar

FROM eclipse-temurin:27-jre

WORKDIR /app

RUN useradd --system --uid 10001 --create-home spring
COPY --from=build --chown=10001:10001 /workspace/build/libs/app.jar /app/app.jar

USER 10001

EXPOSE 7778

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
