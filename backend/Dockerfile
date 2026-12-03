# ---- Build: Gradle con el wrapper del repo ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Primero solo lo necesario para resolver dependencias: esta capa se cachea.
COPY gradlew gradlew
COPY gradle gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies

# Después el código. Los tests usan Testcontainers y no corren dentro de Docker.
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

# Jar por capas de Spring Boot (dependencies cambia menos que application).
RUN JAR="$(find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -print -quit)" \
    && java -Djarmode=tools -jar "$JAR" extract --layers --launcher --destination /layers

# ---- Runtime: solo JRE, usuario sin privilegios ----
FROM eclipse-temurin:25-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 1001 allinedu \
    && useradd --system --uid 1001 --gid allinedu --home-dir /app --shell /usr/sbin/nologin allinedu

WORKDIR /app
COPY --from=build --chown=allinedu:allinedu /layers/dependencies/ ./
COPY --from=build --chown=allinedu:allinedu /layers/spring-boot-loader/ ./
COPY --from=build --chown=allinedu:allinedu /layers/snapshot-dependencies/ ./
COPY --from=build --chown=allinedu:allinedu /layers/application/ ./

ENV HOME=/app \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
USER allinedu
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
