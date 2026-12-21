FROM eclipse-temurin:21-jdk AS build
LABEL authors="IloveSchnitzel"
WORKDIR /workspace

# Wrapper + Build-Dateien zuerst kopieren, damit die Dependencies gecacht werden
COPY gradlew .
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts ./
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew
RUN ./gradlew dependencies --no-daemon > /dev/null 2>&1 || true

# Danach erst den Quellcode (ändert sich am häufigsten)
COPY src src
RUN ./gradlew bootJar -x test --no-daemon

# ---------- Runtime-Stage ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Nicht als root laufen
RUN groupadd --system app && useradd --system --gid app --no-create-home app

COPY --from=build /workspace/build/libs/*.jar app.jar
USER app

ENV TZ=Europe/Berlin \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]