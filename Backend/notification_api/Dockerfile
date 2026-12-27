# --- build ---------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
# The cache mount keeps downloaded jars even when this step fails, so a retry only fetches what is
# missing. "locked" stops parallel service builds from writing to the shared repository at once.
# The request timeout makes a stalled download fail after 60s (Maven's default is 30 minutes).
RUN --mount=type=cache,id=suvadhari-m2,target=/root/.m2/repository,sharing=locked \
    for attempt in 1 2 3 4 5; do \
      mvn -B -q -Daether.connector.requestTimeout=60000 dependency:go-offline && exit 0; \
      echo "Dependency download failed (attempt $attempt of 5)"; sleep 5; \
    done; exit 1
COPY src ./src
RUN --mount=type=cache,id=suvadhari-m2,target=/root/.m2/repository,sharing=locked \
    mvn -B -q -Daether.connector.requestTimeout=60000 package -DskipTests

# --- run -----------------------------------------------------------------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 notificationapi && mkdir -p /app/logs && chown notificationapi /app/logs
COPY --from=build /workspace/target/notification-api.jar app.jar
USER notificationapi
ENV TZ=UTC \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
EXPOSE 5002
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
