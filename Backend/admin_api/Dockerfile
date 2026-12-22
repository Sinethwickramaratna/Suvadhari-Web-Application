# --- build ---------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# --- run -----------------------------------------------------------------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 adminapi && mkdir -p /app/logs && chown adminapi /app/logs
COPY --from=build /workspace/target/admin-api.jar app.jar
USER adminapi
ENV TZ=UTC \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"
EXPOSE 5000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
