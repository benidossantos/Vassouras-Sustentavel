# ---------- Build ----------
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package && cp target/vassouras-sustentavel-api-*.jar app.jar

# ---------- Runtime ----------
FROM eclipse-temurin:21-jre-noble
# postgresql-client-16: necessário para o backup (.dump) pelo painel administrativo
RUN apt-get update \
 && apt-get install -y --no-install-recommends postgresql-client-16 curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --create-home --uid 10001 app \
 && mkdir -p /data/uploads /data/backups && chown -R app:app /data
USER app
WORKDIR /home/app
COPY --from=build /app/app.jar app.jar
ENV UPLOAD_DIR=/data/uploads BACKUP_DIR=/data/backups PG_DUMP_PATH=/usr/bin/pg_dump JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=10 CMD curl -fs http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
