# ---- Build Stage ----
FROM maven:3.9-eclipse-temurin-21-jammy AS builder
WORKDIR /build

# Copy Maven settings (Google Maven Central mirror) and POM first for layer caching
COPY settings.xml pom.xml ./
RUN set -e; \
    attempt=1; delay=10; \
    while true; do \
      set +e; \
      mvn -s settings.xml -B -Daether.connector.http.retryHandlerCount=3 dependency:resolve > /tmp/mvn.log 2>&1; \
      rc=$?; \
      set -e; \
      cat /tmp/mvn.log; \
      if [ "$rc" -eq 0 ]; then rm -f /tmp/mvn.log; break; fi; \
      if [ "$attempt" -lt 3 ] && grep -Eqi "(429|Too Many Requests|502|503|504|Could not transfer|ConnectException|SocketTimeoutException|UnknownHostException|Connection reset|Premature end)" /tmp/mvn.log; then \
        echo "Transient network error while pre-fetching dependencies (attempt $attempt); retrying in ${delay}s..."; \
        attempt=$((attempt + 1)); \
        sleep "$delay"; \
        delay=$((delay * 2)); \
      else \
        rm -f /tmp/mvn.log; \
        echo "Pre-fetch skipped (will resolve during package)."; \
        break; \
      fi; \
    done

COPY src src
RUN set -e; \
    attempt=1; delay=10; \
    while true; do \
      set +e; \
      mvn -s settings.xml -B -Daether.connector.http.retryHandlerCount=3 -DskipTests package > /tmp/mvn.log 2>&1; \
      rc=$?; \
      set -e; \
      cat /tmp/mvn.log; \
      if [ "$rc" -eq 0 ]; then rm -f /tmp/mvn.log; break; fi; \
      if [ "$attempt" -lt 3 ] && grep -Eqi "(429|Too Many Requests|502|503|504|Could not transfer|ConnectException|SocketTimeoutException|UnknownHostException|Connection reset|Premature end)" /tmp/mvn.log; then \
        echo "Transient network error during package (attempt $attempt); retrying in ${delay}s..."; \
        attempt=$((attempt + 1)); \
        sleep "$delay"; \
        delay=$((delay * 2)); \
      else \
        rm -f /tmp/mvn.log; \
        exit "$rc"; \
      fi; \
    done

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=builder /build/target/operations-service-1.0.0.jar /app/app.jar
RUN chown spring:spring /app/app.jar

USER spring:spring

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=55.0 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Dserver.address=0.0.0.0"

EXPOSE 8082

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
